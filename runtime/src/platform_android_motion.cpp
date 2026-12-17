// Android six-axis motion backend:
//   - Device sensors via ASensorManager (gyroscope, accelerometer, game rotation vector)
//   - External Bluetooth controller sensors via Android 12+ InputDevice.getSensorManager() JNI bridge
//   - Display-rotation-aware landscape axis remapping (ROTATION_90 / ROTATION_270)
//   - Virtual stick / touch-drag fallback + recentering
#include <android/looper.h>
#include <android/sensor.h>
#include <jni.h>
#include <pthread.h>

#include <atomic>
#include <cmath>
#include <cstring>
#include <mutex>

#include <nx/runtime.h>

#include "motion.h"
#include "platform.h"
#include "platform_android.h"

namespace nx::plat {

namespace {

std::mutex g_motion_mu;
motion::Processor g_proc;
bool g_config_loaded = false;

// Latest device sensor readings (already remapped to Switch HID frame)
motion::RawSensorInput g_dev_raw{};
uint64_t g_dev_last_ns = 0;

// Latest external Bluetooth controller sensor readings (already in Switch HID frame)
motion::RawSensorInput g_bt_raw{};
uint64_t g_bt_last_ns = 0;

// Virtual touch drag accumulator (written from input thread, consumed by read_motion)
float g_touch_dx = 0.0f;
float g_touch_dy = 0.0f;

// Sensor thread lifecycle
std::atomic<bool> g_want_active{false};
std::atomic<bool> g_paused{false};
std::atomic<bool> g_thread_started{false};
std::atomic<int> g_display_rot{1};  // default ROTATION_90 (standard landscape)
std::atomic<int32_t> g_bt_device_id{-1};
std::atomic<int32_t> g_bt_attached_id{-1};
ALooper* g_sensor_looper = nullptr;
std::mutex g_looper_mu;

void reload_config_locked() {
    g_proc.set_config(motion::load_config_from_env());
    g_config_loaded = true;
}

int query_display_rotation(JNIEnv* env) {
    android_app* app = android_app_ptr();
    if (!app || !app->activity || !app->activity->clazz) return 1;
    jobject act = app->activity->clazz;
    jclass act_cls = env->GetObjectClass(act);
    if (!act_cls) return 1;

    int rot = 1;
    int sdk = android_get_device_api_level();
    jobject display = nullptr;
    if (sdk >= 30) {
        jmethodID get_display = env->GetMethodID(act_cls, "getDisplay", "()Landroid/view/Display;");
        if (env->ExceptionCheck()) {
            env->ExceptionClear();
            get_display = nullptr;
        }
        if (get_display) {
            display = env->CallObjectMethod(act, get_display);
            if (env->ExceptionCheck()) {
                env->ExceptionClear();
                display = nullptr;
            }
        }
    }
    if (!display) {
        jmethodID get_wm = env->GetMethodID(act_cls, "getWindowManager", "()Landroid/view/WindowManager;");
        if (env->ExceptionCheck()) {
            env->ExceptionClear();
            get_wm = nullptr;
        }
        if (get_wm) {
            jobject wm = env->CallObjectMethod(act, get_wm);
            if (env->ExceptionCheck()) {
                env->ExceptionClear();
                wm = nullptr;
            }
            if (wm) {
                jclass wm_cls = env->GetObjectClass(wm);
                jmethodID get_def = env->GetMethodID(wm_cls, "getDefaultDisplay", "()Landroid/view/Display;");
                if (env->ExceptionCheck()) {
                    env->ExceptionClear();
                    get_def = nullptr;
                }
                if (get_def) {
                    display = env->CallObjectMethod(wm, get_def);
                    if (env->ExceptionCheck()) {
                        env->ExceptionClear();
                        display = nullptr;
                    }
                }
                env->DeleteLocalRef(wm_cls);
                env->DeleteLocalRef(wm);
            }
        }
    }
    if (display) {
        jclass disp_cls = env->GetObjectClass(display);
        jmethodID get_rot = env->GetMethodID(disp_cls, "getRotation", "()I");
        if (!env->ExceptionCheck() && get_rot) {
            rot = env->CallIntMethod(display, get_rot);
            if (env->ExceptionCheck()) {
                env->ExceptionClear();
                rot = 1;
            }
        } else {
            env->ExceptionClear();
        }
        env->DeleteLocalRef(disp_cls);
        env->DeleteLocalRef(display);
    }
    env->DeleteLocalRef(act_cls);
    return rot;
}

void attach_bt_controller_jni(JNIEnv* env, int32_t device_id, bool enable) {
    if (android_get_device_api_level() < 31) return;
    android_app* app = android_app_ptr();
    if (!app || !app->activity || !app->activity->clazz) return;

    jobject act = app->activity->clazz;
    jclass act_cls = env->GetObjectClass(act);
    jmethodID get_cl = env->GetMethodID(act_cls, "getClassLoader", "()Ljava/lang/ClassLoader;");
    if (env->ExceptionCheck() || !get_cl) {
        env->ExceptionClear();
        env->DeleteLocalRef(act_cls);
        return;
    }
    jobject cl = env->CallObjectMethod(act, get_cl);
    env->DeleteLocalRef(act_cls);
    if (env->ExceptionCheck() || !cl) {
        env->ExceptionClear();
        return;
    }

    jclass cl_cls = env->GetObjectClass(cl);
    jmethodID load_cls = env->GetMethodID(cl_cls, "loadClass", "(Ljava/lang/String;)Ljava/lang/Class;");
    env->DeleteLocalRef(cl_cls);
    jstring cls_name = env->NewStringUTF("git.imnathanzero.royalerecomp.ControllerMotionBridge");
    jobject bridge_obj = load_cls ? env->CallObjectMethod(cl, load_cls, cls_name) : nullptr;
    env->DeleteLocalRef(cls_name);
    env->DeleteLocalRef(cl);
    if (env->ExceptionCheck() || !bridge_obj) {
        env->ExceptionClear();
        return;
    }

    jclass bridge_cls = static_cast<jclass>(bridge_obj);
    if (enable && device_id >= 0) {
        jmethodID start_m = env->GetStaticMethodID(bridge_cls, "attach", "(I)V");
        if (!env->ExceptionCheck() && start_m) {
            env->CallStaticVoidMethod(bridge_cls, start_m, jint(device_id));
        }
    } else {
        jmethodID stop_m = env->GetStaticMethodID(bridge_cls, "detach", "()V");
        if (!env->ExceptionCheck() && stop_m) {
            env->CallStaticVoidMethod(bridge_cls, stop_m);
        }
    }
    if (env->ExceptionCheck()) env->ExceptionClear();
    env->DeleteLocalRef(bridge_cls);
}

void wake_sensor_looper() {
    std::lock_guard lk(g_looper_mu);
    if (g_sensor_looper) ALooper_wake(g_sensor_looper);
}

void* sensor_thread_main(void*) {
    set_thread_name("nx_motion");
    ALooper* looper = ALooper_prepare(ALOOPER_PREPARE_ALLOW_NON_CALLBACKS);
    {
        std::lock_guard lk(g_looper_mu);
        g_sensor_looper = looper;
    }

    JNIEnv* env = nullptr;
    android_app* app = android_app_ptr();
    JavaVM* vm = (app && app->activity) ? app->activity->vm : nullptr;
    bool attached = false;
    if (vm && vm->AttachCurrentThread(&env, nullptr) == JNI_OK) {
        attached = true;
    }

    ASensorManager* mgr = ASensorManager_getInstanceForPackage("git.imnathanzero.royalerecomp");
    const ASensor* gyro = mgr ? ASensorManager_getDefaultSensor(mgr, ASENSOR_TYPE_GYROSCOPE) : nullptr;
    const ASensor* accel = mgr ? ASensorManager_getDefaultSensor(mgr, ASENSOR_TYPE_ACCELEROMETER) : nullptr;
    // ASENSOR_TYPE_GAME_ROTATION_VECTOR = 15 (no magnetometer drift), fallback to ROTATION_VECTOR = 11
    const ASensor* rotvec = mgr ? ASensorManager_getDefaultSensor(mgr, 15) : nullptr;
    if (!rotvec && mgr) rotvec = ASensorManager_getDefaultSensor(mgr, 11);

    ASensorEventQueue* queue = mgr ? ASensorManager_createEventQueue(mgr, looper, 1, nullptr, nullptr) : nullptr;
    nx::log("motion: device sensors gyro=%d accel=%d rotvec=%d", gyro != nullptr, accel != nullptr, rotvec != nullptr);

    bool enabled = false;
    uint64_t last_rot_check_ns = 0;

    while (true) {
        const bool should_enable = g_want_active.load() && !g_paused.load();

        // Update device sensor registration on state transitions
        if (queue && should_enable != enabled) {
            if (should_enable) {
                if (gyro) {
                    ASensorEventQueue_enableSensor(queue, gyro);
                    ASensorEventQueue_setEventRate(queue, gyro, 5000);  // 200 Hz
                }
                if (accel) {
                    ASensorEventQueue_enableSensor(queue, accel);
                    ASensorEventQueue_setEventRate(queue, accel, 5000);  // 200 Hz
                }
                if (rotvec) {
                    ASensorEventQueue_enableSensor(queue, rotvec);
                    ASensorEventQueue_setEventRate(queue, rotvec, 10000);  // 100 Hz
                }
                if (env) g_display_rot.store(query_display_rotation(env));
            } else {
                if (gyro) ASensorEventQueue_disableSensor(queue, gyro);
                if (accel) ASensorEventQueue_disableSensor(queue, accel);
                if (rotvec) ASensorEventQueue_disableSensor(queue, rotvec);
            }
            enabled = should_enable;
        }

        // Update Bluetooth controller sensor attachment when device or active state changes
        if (env) {
            int32_t want_bt = should_enable ? g_bt_device_id.load() : -1;
            int32_t cur_bt = g_bt_attached_id.load();
            if (want_bt != cur_bt) {
                attach_bt_controller_jni(env, want_bt, want_bt >= 0);
                g_bt_attached_id.store(want_bt);
            }
        }

        // Refresh display rotation every ~1s while active (handles flipping between landscape & reverse-landscape)
        uint64_t now = monotonic_ns();
        if (enabled && env && now - last_rot_check_ns > 1'000'000'000ull) {
            g_display_rot.store(query_display_rotation(env));
            last_rot_check_ns = now;
        }

        int ident = ALooper_pollOnce(enabled ? 10 : 200, nullptr, nullptr, nullptr);
        if (ident == 1 && queue) {
            ASensorEvent evs[32];
            ssize_t n = 0;
            while ((n = ASensorEventQueue_getEvents(queue, evs, 32)) > 0) {
                int rot = g_display_rot.load();
                std::lock_guard lk(g_motion_mu);
                for (ssize_t i = 0; i < n; i++) {
                    const ASensorEvent& e = evs[i];
                    if (e.type == ASENSOR_TYPE_GYROSCOPE) {
                        g_dev_raw.gyro_rads = motion::remap_android_to_switch({e.data[0], e.data[1], e.data[2]}, rot);
                        g_dev_raw.has_gyro = true;
                        g_dev_last_ns = monotonic_ns();
                    } else if (e.type == ASENSOR_TYPE_ACCELEROMETER) {
                        motion::Vec3 g{
                            e.data[0] / motion::kGravityMs2,
                            e.data[1] / motion::kGravityMs2,
                            e.data[2] / motion::kGravityMs2,
                        };
                        g_dev_raw.accel_g = motion::remap_android_to_switch(g, rot);
                        g_dev_raw.has_accel = true;
                        g_dev_last_ns = monotonic_ns();
                    } else if (e.type == 15 || e.type == 11) {
                        // Rotation vector: data[0..2] = (x,y,z), data[3] = w (or sqrt(1 - x^2 - y^2 - z^2))
                        float x = e.data[0], y = e.data[1], z = e.data[2];
                        float w = e.data[3];
                        if (w == 0.0f) {
                            float rem = 1.0f - (x * x + y * y + z * z);
                            w = rem > 0.0f ? std::sqrt(rem) : 0.0f;
                        }
                        g_dev_raw.orientation = motion::remap_android_quat_to_switch({x, y, z, w}, rot);
                        g_dev_raw.has_orientation = true;
                        g_dev_last_ns = monotonic_ns();
                    }
                }
            }
        }
    }

    if (attached && vm) vm->DetachCurrentThread();
    return nullptr;
}

void ensure_sensor_thread() {
    if (g_thread_started.exchange(true)) return;
    pthread_t th{};
    pthread_create(&th, nullptr, sensor_thread_main, nullptr);
    pthread_detach(th);
}

}  // namespace

void motion_set_active(bool active) {
    ensure_sensor_thread();
    g_want_active.store(active);
    if (active) {
        std::lock_guard lk(g_motion_mu);
        reload_config_locked();
        g_proc.recenter();
    }
    wake_sensor_looper();
}

void motion_pause(bool paused) {
    g_paused.store(paused);
    wake_sensor_looper();
}

void motion_recenter() {
    std::lock_guard lk(g_motion_mu);
    g_proc.recenter();
}

void motion_note_controller(int32_t device_id) {
    if (g_bt_device_id.exchange(device_id) != device_id) {
        wake_sensor_looper();
    }
}

void motion_add_touch_drag(float dx_norm, float dy_norm) {
    std::lock_guard lk(g_motion_mu);
    g_touch_dx += dx_norm;
    g_touch_dy += dy_norm;
}

void read_motion(MotionState& m) {
    ensure_sensor_thread();
    PadState p{};
    read_pad(p);

    const uint64_t now = monotonic_ns();
    constexpr uint64_t kStaleNs = 500'000'000ull;  // 500 ms

    std::lock_guard lk(g_motion_mu);
    if (!g_config_loaded) reload_config_locked();

    // L3 + R3 live recenter shortcut
    static bool prev_recenter = false;
    bool recenter_combo = (p.buttons & kStickL) && (p.buttons & kStickR);
    if (recenter_combo && !prev_recenter) {
        g_proc.recenter();
    }
    prev_recenter = recenter_combo;

    const auto src = g_proc.config().source;
    const bool bt_fresh = (g_bt_last_ns != 0 && now - g_bt_last_ns < kStaleNs) && (g_bt_raw.has_gyro || g_bt_raw.has_accel);
    const bool dev_fresh = (g_dev_last_ns != 0 && now - g_dev_last_ns < kStaleNs) && (g_dev_raw.has_gyro || g_dev_raw.has_accel);

    motion::RawSensorInput hw{};
    if (src == motion::Source::Controller) {
        if (bt_fresh) hw = g_bt_raw;
        else if (dev_fresh) hw = g_dev_raw;  // fallback if controller has no sensors
    } else if (src == motion::Source::Device) {
        if (dev_fresh) hw = g_dev_raw;
    } else if (src == motion::Source::Auto) {
        if (bt_fresh) hw = g_bt_raw;
        else if (dev_fresh) hw = g_dev_raw;
    }

    motion::VirtualInput virt{};
    virt.stick_x = float(p.rx) / float(kStickMax);
    virt.stick_y = float(p.ry) / float(kStickMax);
    virt.touch_dx = g_touch_dx;
    virt.touch_dy = g_touch_dy;
    g_touch_dx = 0.0f;
    g_touch_dy = 0.0f;

    auto out = g_proc.update(hw, virt, now);
    m.ax = out.accel_g.x;
    m.ay = out.accel_g.y;
    m.az = out.accel_g.z;
    m.gx = out.angular_vel_rev.x;
    m.gy = out.angular_vel_rev.y;
    m.gz = out.angular_vel_rev.z;
    m.angle_x = out.angle_rev.x;
    m.angle_y = out.angle_rev.y;
    m.angle_z = out.angle_rev.z;
    std::memcpy(m.direction, out.direction.data(), sizeof(m.direction));
    m.connected = out.connected;
}

}  // namespace nx::plat

// JNI callback from ControllerMotionBridge.kt for Android 12+ Bluetooth controller sensors
extern "C" JNIEXPORT void JNICALL
Java_git_imnathanzero_royalerecomp_ControllerMotionBridge_nativeOnControllerSensor(
    JNIEnv*, jclass, jint sensor_type, jfloat x, jfloat y, jfloat z) {
    using namespace nx::plat;
    std::lock_guard lk(g_motion_mu);
    // Android InputDevice controller sensors follow Android controller coords (+X right, +Y up/back, +Z out/up).
    // Map to Switch HID (+X right, +Y forward, +Z up): (x, -z, y) matches standard DualSense/Pro orientation.
    if (sensor_type == ASENSOR_TYPE_GYROSCOPE) {
        g_bt_raw.gyro_rads = {x, -z, y};
        g_bt_raw.has_gyro = true;
        g_bt_last_ns = monotonic_ns();
    } else if (sensor_type == ASENSOR_TYPE_ACCELEROMETER) {
        g_bt_raw.accel_g = {
            x / nx::motion::kGravityMs2,
            -z / nx::motion::kGravityMs2,
            y / nx::motion::kGravityMs2,
        };
        g_bt_raw.has_accel = true;
        g_bt_last_ns = monotonic_ns();
    }
}
