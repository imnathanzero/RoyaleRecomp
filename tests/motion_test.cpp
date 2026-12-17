#include <cmath>
#include <cstdio>
#include <cstdlib>

#include "motion.h"

namespace {

int g_fail = 0;

void check(bool ok, const char* msg) {
    if (!ok) {
        std::fprintf(stderr, "FAIL: %s\n", msg);
        g_fail++;
    }
}

bool near(float a, float b, float eps = 1e-4f) {
    return std::abs(a - b) <= eps;
}

void test_landscape_remap() {
    using namespace nx::motion;
    // ROTATION_90 (standard landscape): Android +X is screen-up, -Y is screen-right, +Z is out of screen.
    // Upright gravity in Android portrait coords is (+1G, 0, 0) -> Switch +Z (+1G).
    Vec3 g90 = remap_android_to_switch({1.0f, 0.0f, 0.0f}, 1);
    check(near(g90.x, 0.0f) && near(g90.y, 0.0f) && near(g90.z, 1.0f), "ROTATION_90 gravity -> +Z");

    // ROTATION_270 (reverse landscape): Android -X is screen-up, +Y is screen-right.
    Vec3 g270 = remap_android_to_switch({-1.0f, 0.0f, 0.0f}, 3);
    check(near(g270.x, 0.0f) && near(g270.y, 0.0f) && near(g270.z, 1.0f), "ROTATION_270 gravity -> +Z");

    // Screen-right in ROTATION_90 is Android -Y -> Switch +X
    Vec3 r90 = remap_android_to_switch({0.0f, -1.0f, 0.0f}, 1);
    check(near(r90.x, 1.0f) && near(r90.y, 0.0f) && near(r90.z, 0.0f), "ROTATION_90 right -> +X");

    // Screen-out (+Z) -> Switch -Y (since +Y is forward into screen)
    Vec3 out90 = remap_android_to_switch({0.0f, 0.0f, 1.0f}, 1);
    check(near(out90.x, 0.0f) && near(out90.y, -1.0f) && near(out90.z, 0.0f), "ROTATION_90 out -> -Y");
}

void test_quat_and_recenter() {
    using namespace nx::motion;
    Processor p;
    Config cfg;
    cfg.source = Source::Device;
    p.set_config(cfg);

    RawSensorInput hw{};
    hw.has_gyro = true;
    hw.has_accel = true;
    hw.has_orientation = true;
    hw.orientation = quat_normalize({0.1f, 0.2f, 0.3f, 0.9f});
    hw.gyro_rads = {kTwoPi * 0.5f, 0.0f, 0.0f};  // 0.5 rev/s pitch

    uint64_t t = 1'000'000'000ull;
    auto s1 = p.update(hw, {}, t);
    check(near(s1.angular_vel_rev.x, 0.5f, 1e-3f), "gyro rad/s -> rev/s");
    // First frame auto-recenters to identity
    check(near(s1.direction[0], 1.0f) && near(s1.direction[4], 1.0f) && near(s1.direction[8], 1.0f),
          "initial recenter gives identity direction");

    // Rotate further, verify orthonormal direction matrix
    hw.orientation = quat_normalize({0.4f, -0.2f, 0.5f, 0.7f});
    auto s2 = p.update(hw, {}, t + 16'000'000ull);
    float dot00 = s2.direction[0] * s2.direction[0] + s2.direction[1] * s2.direction[1] + s2.direction[2] * s2.direction[2];
    float dot01 = s2.direction[0] * s2.direction[3] + s2.direction[1] * s2.direction[4] + s2.direction[2] * s2.direction[5];
    check(near(dot00, 1.0f, 1e-3f) && near(dot01, 0.0f, 1e-3f), "direction matrix is orthonormal");

    // Recenter brings direction back to identity and resets angle
    p.recenter();
    auto s3 = p.update(hw, {}, t + 32'000'000ull);
    check(near(s3.direction[0], 1.0f) && near(s3.direction[4], 1.0f) && near(s3.direction[8], 1.0f),
          "recenter resets direction to identity");
}

void test_virtual_and_accel() {
    using namespace nx::motion;
    Processor p;
    Config cfg;
    cfg.source = Source::Auto;
    cfg.sensitivity = 1.5f;
    p.set_config(cfg);

    // No hardware sensors -> automatic virtual fallback
    VirtualInput v{};
    v.stick_x = 1.0f;
    v.stick_y = 0.5f;
    uint64_t t = 2'000'000'000ull;
    auto s = p.update({}, v, t);
    check(!s.using_hardware && s.connected, "auto fallback to virtual gyro");
    check(s.angular_vel_rev.x > 0.2f, "stick Y drives Switch pitch (vel.x)");
    check(s.angular_vel_rev.z < -0.4f, "stick X drives Switch yaw (vel.z)");
    float rest_mag2 = s.accel_g.x * s.accel_g.x + s.accel_g.y * s.accel_g.y + s.accel_g.z * s.accel_g.z;
    check(near(rest_mag2, 1.0f, 1e-3f), "rest acceleration is 1G");
}

void test_physical_accel_and_disabled() {
    using namespace nx::motion;
    Processor p;
    Config cfg;
    cfg.source = Source::Device;
    p.set_config(cfg);

    RawSensorInput hw{};
    hw.has_accel = true;
    hw.accel_g = {0.0f, 2.0f, 1.0f};
    auto s = p.update(hw, {}, 3'000'000'000ull);
    float mag2 = s.accel_g.x * s.accel_g.x + s.accel_g.y * s.accel_g.y + s.accel_g.z * s.accel_g.z;
    check(mag2 >= 2.25f, "physical acceleration passes through unmodified");

    cfg.enabled = false;
    p.set_config(cfg);
    auto s_off = p.update(hw, {}, 3'016'000'000ull);
    check(!s_off.connected, "disabled motion reports disconnected");
}

}  // namespace

int main() {
    test_landscape_remap();
    test_quat_and_recenter();
    test_virtual_and_accel();
    test_physical_accel_and_disabled();
    if (g_fail) {
        std::fprintf(stderr, "%d motion test(s) failed\n", g_fail);
        return 1;
    }
    std::printf("motion_test: all checks passed\n");
    return 0;
}
