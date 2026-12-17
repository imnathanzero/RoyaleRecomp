#include "motion.h"

#include <algorithm>
#include <cmath>
#include <cstdio>
#include <cstdlib>
#include <cstring>

namespace nx::motion {

namespace {

// Rotation from screen coordinates (+X right, +Y up, +Z out) to Switch HID (+X right, +Y forward/-Z, +Z up/+Y)
// is -90 degrees around X: (sx, sy, sz) -> (sx, -sz, sy).
// Combined with Android display rotation from natural portrait sensor coords:
//   rot 0 (0 deg):   sx =  ax, sy =  ay, sz = az  -> ( ax, -az,  ay)
//   rot 1 (90 deg):  sx = -ay, sy =  ax, sz = az  -> (-ay, -az,  ax)
//   rot 2 (180 deg): sx = -ax, sy = -ay, sz = az  -> (-ax, -az, -ay)
//   rot 3 (270 deg): sx =  ay, sy = -ax, sz = az  -> ( ay, -az, -ax)
Quat rotation_z(float rad) {
    float h = rad * 0.5f;
    return {0.0f, 0.0f, std::sin(h), std::cos(h)};
}

Quat rotation_x(float rad) {
    float h = rad * 0.5f;
    return {std::sin(h), 0.0f, 0.0f, std::cos(h)};
}

}  // namespace

Vec3 remap_android_to_switch(Vec3 a, int display_rotation) {
    float sx = a.x, sy = a.y, sz = a.z;
    switch (display_rotation & 3) {
        case 1:  // ROTATION_90 (standard landscape)
            sx = -a.y;
            sy = a.x;
            break;
        case 2:  // ROTATION_180
            sx = -a.x;
            sy = -a.y;
            break;
        case 3:  // ROTATION_270 (reverse landscape)
            sx = a.y;
            sy = -a.x;
            break;
        default:  // ROTATION_0
            break;
    }
    return {sx, -sz, sy};
}

Quat remap_android_quat_to_switch(Quat android_q, int display_rotation) {
    // Rotate device frame by display_rotation around Z, then -90 deg around X to align with Switch HID frame.
    constexpr float kHalfPi = 1.5707963267948966f;
    float z_angle = 0.0f;
    switch (display_rotation & 3) {
        case 1: z_angle = -kHalfPi; break;
        case 2: z_angle = 2.0f * kHalfPi; break;
        case 3: z_angle = kHalfPi; break;
        default: break;
    }
    Quat q_disp = rotation_z(z_angle);
    Quat q_align = rotation_x(-kHalfPi);
    Quat q_basis = quat_mul(q_align, q_disp);
    return quat_normalize(quat_mul(quat_mul(q_basis, quat_normalize(android_q)), quat_conjugate(q_basis)));
}

Quat quat_normalize(Quat q) {
    float n = std::sqrt(q.x * q.x + q.y * q.y + q.z * q.z + q.w * q.w);
    if (n < 1e-6f) return {0.0f, 0.0f, 0.0f, 1.0f};
    float inv = 1.0f / n;
    return {q.x * inv, q.y * inv, q.z * inv, q.w * inv};
}

Quat quat_conjugate(Quat q) {
    return {-q.x, -q.y, -q.z, q.w};
}

Quat quat_mul(Quat a, Quat b) {
    return {
        a.w * b.x + a.x * b.w + a.y * b.z - a.z * b.y,
        a.w * b.y - a.x * b.z + a.y * b.w + a.z * b.x,
        a.w * b.z + a.x * b.y - a.y * b.x + a.z * b.w,
        a.w * b.w - a.x * b.x - a.y * b.y - a.z * b.z,
    };
}

std::array<float, 9> quat_to_direction_matrix(Quat q) {
    q = quat_normalize(q);
    const float xx = q.x * q.x, yy = q.y * q.y, zz = q.z * q.z;
    const float xy = q.x * q.y, xz = q.x * q.z, yz = q.y * q.z;
    const float wx = q.w * q.x, wy = q.w * q.y, wz = q.w * q.z;
    // nn::hid::DirectionState stores 3 basis vectors (x, y, z) consecutively:
    // x = (m00, m10, m20), y = (m01, m11, m21), z = (m02, m12, m22) (column-major / basis vectors).
    return {
        1.0f - 2.0f * (yy + zz), 2.0f * (xy + wz),        2.0f * (xz - wy),
        2.0f * (xy - wz),        1.0f - 2.0f * (xx + zz), 2.0f * (yz + wx),
        2.0f * (xz + wy),        2.0f * (yz - wx),        1.0f - 2.0f * (xx + yy),
    };
}

Config load_config_from_env() {
    Config c;
    if (const char* e = std::getenv("NX_MOTION_ENABLE")) {
        c.enabled = (std::strcmp(e, "0") != 0 && std::strcmp(e, "false") != 0);
    }
    if (const char* e = std::getenv("NX_MOTION_SOURCE")) {
        int v = std::atoi(e);
        if (v >= 0 && v <= 3) c.source = static_cast<Source>(v);
    }
    if (const char* e = std::getenv("NX_MOTION_SENSITIVITY")) {
        int v = std::clamp(std::atoi(e), 25, 300);
        c.sensitivity = float(v) / 100.0f;
    }
    if (const char* e = std::getenv("NX_MOTION_BIAS")) {
        float bx = 0.0f, by = 0.0f, bz = 0.0f;
        if (std::sscanf(e, "%f,%f,%f", &bx, &by, &bz) == 3) {
            c.bias_x = bx;
            c.bias_y = by;
            c.bias_z = bz;
        }
    }
    return c;
}

void Processor::set_config(const Config& cfg) {
    cfg_ = cfg;
}

void Processor::recenter() {
    ref_inv_q_ = quat_conjugate(quat_normalize(current_q_));
    has_ref_ = true;
    angle_rev_ = {0.0f, 0.0f, 0.0f};
}

void Processor::start_calibration() {
    cal_count_ = 1;
    cal_sum_ = {0.0f, 0.0f, 0.0f};
    recenter();
}

OutputState Processor::update(const RawSensorInput& hw, const VirtualInput& virt, uint64_t now_ns) {
    OutputState out;
    if (!cfg_.enabled) {
        out.connected = false;
        return out;
    }

    float dt = 0.016f;
    if (last_ns_ != 0 && now_ns > last_ns_) {
        dt = float(now_ns - last_ns_) * 1e-9f;
        if (dt > 0.1f) dt = 0.016f;
    }
    last_ns_ = now_ns;

    const bool use_hw = (cfg_.source != Source::Virtual) && (hw.has_gyro || hw.has_accel);
    out.using_hardware = use_hw;

    Vec3 gyro_rads{0.0f, 0.0f, 0.0f};
    Vec3 accel_g{0.0f, 0.0f, 1.0f};

    if (use_hw) {
        if (hw.has_gyro) {
            // Optional zero-bias calibration when requested
            if (cal_count_ > 0 && cal_count_ <= kCalSamples) {
                cal_sum_.x += hw.gyro_rads.x;
                cal_sum_.y += hw.gyro_rads.y;
                cal_sum_.z += hw.gyro_rads.z;
                if (cal_count_ == kCalSamples) {
                    float inv = 1.0f / float(kCalSamples);
                    cfg_.bias_x = cal_sum_.x * inv;
                    cfg_.bias_y = cal_sum_.y * inv;
                    cfg_.bias_z = cal_sum_.z * inv;
                    cal_count_ = 0;
                } else {
                    cal_count_++;
                }
            }
            gyro_rads.x = (hw.gyro_rads.x - cfg_.bias_x) * cfg_.sensitivity;
            gyro_rads.y = (hw.gyro_rads.y - cfg_.bias_y) * cfg_.sensitivity;
            gyro_rads.z = (hw.gyro_rads.z - cfg_.bias_z) * cfg_.sensitivity;
            // Small deadband to suppress micro-jitter when holding steady
            constexpr float kGyroDeadband = 0.012f;  // ~0.7 deg/s
            if (std::abs(gyro_rads.x) < kGyroDeadband) gyro_rads.x = 0.0f;
            if (std::abs(gyro_rads.y) < kGyroDeadband) gyro_rads.y = 0.0f;
            if (std::abs(gyro_rads.z) < kGyroDeadband) gyro_rads.z = 0.0f;
        }
        if (hw.has_accel) {
            accel_g = hw.accel_g;
        }
    } else {
        // Virtual gyro from right analog stick + right-half touch drag
        // Stick: full deflection = ~0.35 rev/s (~126 deg/s) at 100% sensitivity
        constexpr float kStickMaxRads = 0.35f * kTwoPi;
        // Touch drag: normalized delta across screen -> angular velocity
        constexpr float kTouchGainRads = 1.8f * kTwoPi;
        float inv_dt = (dt > 1e-4f) ? (1.0f / dt) : 60.0f;
        float touch_vx = std::clamp(virt.touch_dx * inv_dt, -2.0f, 2.0f);
        float touch_vy = std::clamp(virt.touch_dy * inv_dt, -2.0f, 2.0f);

        // Pitch (Switch +X): stick_y up -> positive pitch; touch drag up (dy < 0) -> positive pitch
        gyro_rads.x = (virt.stick_y * kStickMaxRads - touch_vy * kTouchGainRads) * cfg_.sensitivity;
        // Roll (Switch +Y): zero in virtual mode
        gyro_rads.y = 0.0f;
        // Yaw (Switch +Z): stick_x right -> negative Z rotation (clockwise from above); touch drag right -> -Z
        gyro_rads.z = (-virt.stick_x * kStickMaxRads - touch_vx * kTouchGainRads) * cfg_.sensitivity;
        accel_g = {0.0f, 0.0f, 1.0f};
    }

    // Convert angular velocity from rad/s to Switch revolutions/s
    out.angular_vel_rev = {
        gyro_rads.x * kRadToRev,
        gyro_rads.y * kRadToRev,
        gyro_rads.z * kRadToRev,
    };

    // Integrate angle (in revolutions)
    angle_rev_.x += out.angular_vel_rev.x * dt;
    angle_rev_.y += out.angular_vel_rev.y * dt;
    angle_rev_.z += out.angular_vel_rev.z * dt;
    out.angle_rev = angle_rev_;

    // Update orientation quaternion: prefer hardware rotation vector if available, else integrate gyro
    if (use_hw && hw.has_orientation) {
        current_q_ = quat_normalize(hw.orientation);
    } else {
        float wx = gyro_rads.x * dt;
        float wy = gyro_rads.y * dt;
        float wz = gyro_rads.z * dt;
        float theta = std::sqrt(wx * wx + wy * wy + wz * wz);
        if (theta > 1e-6f) {
            float s = std::sin(theta * 0.5f) / theta;
            Quat dq{wx * s, wy * s, wz * s, std::cos(theta * 0.5f)};
            current_q_ = quat_normalize(quat_mul(current_q_, dq));
        }
    }

    if (!has_ref_) {
        ref_inv_q_ = quat_conjugate(current_q_);
        has_ref_ = true;
    }

    Quat rel_q = quat_normalize(quat_mul(ref_inv_q_, current_q_));
    out.direction = quat_to_direction_matrix(rel_q);
    out.accel_g = accel_g;
    out.connected = true;
    return out;
}

}  // namespace nx::motion
