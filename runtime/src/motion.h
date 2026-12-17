// General-purpose six-axis motion processing: coordinate remapping, gyro bias calibration,
// orientation fusion/recentering, and virtual stick/touch gyro fallback.
// Output follows Nintendo Switch nn::hid::SixAxisSensorState conventions:
//   +X = right, +Y = forward, +Z = up (proper right-handed frame)
//   acceleration:    G (1.0 = 9.80665 m/s^2)
//   angularVelocity: revolutions/second (1.0 = 2*pi rad/s)
//   angle:           revolutions (integrated angularVelocity)
//   direction:       3x3 orthonormal rotation matrix (rows = x, y, z basis vectors)
#pragma once

#include <array>
#include <cstdint>

namespace nx::motion {

constexpr float kGravityMs2 = 9.80665f;
constexpr float kTwoPi = 6.28318530717958647692f;
constexpr float kRadToRev = 1.0f / kTwoPi;

enum class Source : int {
    Auto = 0,        // External controller sensors -> Device sensors -> Virtual stick/touch
    Device = 1,      // Android phone/tablet gyro + accel + rotation vector
    Controller = 2,  // External Bluetooth controller motion sensors (Android 12+ InputDevice)
    Virtual = 3,     // Right stick / touchscreen drag virtual gyro
};

struct Config {
    bool enabled = true;
    Source source = Source::Auto;
    float sensitivity = 1.0f;  // 0.5 .. 2.5 (from NX_MOTION_SENSITIVITY 50..250)
    float bias_x = 0.0f;  // rad/s in remapped Switch frame
    float bias_y = 0.0f;
    float bias_z = 0.0f;
};

struct Quat {
    float x = 0.0f, y = 0.0f, z = 0.0f, w = 1.0f;
};

struct Vec3 {
    float x = 0.0f, y = 0.0f, z = 0.0f;
};

struct RawSensorInput {
    // Already in Switch coordinate frame (+X right, +Y forward, +Z up)
    Vec3 accel_g{0.0f, 0.0f, 1.0f};      // in G
    Vec3 gyro_rads{0.0f, 0.0f, 0.0f};    // in rad/s
    Quat orientation{0.0f, 0.0f, 0.0f, 1.0f};
    bool has_accel = false;
    bool has_gyro = false;
    bool has_orientation = false;
};

struct VirtualInput {
    float stick_x = 0.0f;     // -1 .. +1 (right stick horizontal)
    float stick_y = 0.0f;     // -1 .. +1 (right stick vertical)
    float touch_dx = 0.0f;    // normalized screen-width drag delta since last tick
    float touch_dy = 0.0f;    // normalized screen-height drag delta since last tick
};

struct OutputState {
    Vec3 accel_g{0.0f, 0.0f, 1.0f};
    Vec3 angular_vel_rev{0.0f, 0.0f, 0.0f};
    Vec3 angle_rev{0.0f, 0.0f, 0.0f};
    std::array<float, 9> direction{1, 0, 0, 0, 1, 0, 0, 0, 1};
    bool connected = true;
    bool using_hardware = false;
};

// Remap an Android sensor 3-vector from natural portrait sensor coordinates
// (+X right, +Y up, +Z out of screen) into Switch HID coordinates (+X right, +Y forward, +Z up)
// accounting for Android Surface rotation (0=0deg, 1=90deg landscape, 2=180deg, 3=270deg rev-landscape).
Vec3 remap_android_to_switch(Vec3 android_vec, int display_rotation);

// Remap an Android rotation-vector quaternion (x, y, z, w) into Switch HID coordinates.
Quat remap_android_quat_to_switch(Quat android_q, int display_rotation);

Quat quat_normalize(Quat q);
Quat quat_conjugate(Quat q);
Quat quat_mul(Quat a, Quat b);
std::array<float, 9> quat_to_direction_matrix(Quat q);

// Load Config from NX_MOTION_* environment variables (set from config.txt on Android).
Config load_config_from_env();

class Processor {
public:
    void set_config(const Config& cfg);
    const Config& config() const { return cfg_; }

    // Recenter orientation to identity and clear integrated angle.
    void recenter();

    // Begin collecting stationary gyro samples to update zero-drift bias.
    void start_calibration();
    bool is_calibrating() const { return cal_count_ > 0 && cal_count_ < kCalSamples; }

    // Step processor with current hardware/virtual inputs and return Switch-ready state.
    OutputState update(const RawSensorInput& hw, const VirtualInput& virt, uint64_t now_ns);

private:
    static constexpr int kCalSamples = 60;

    Config cfg_{};
    uint64_t last_ns_ = 0;
    Quat current_q_{0.0f, 0.0f, 0.0f, 1.0f};
    Quat ref_inv_q_{0.0f, 0.0f, 0.0f, 1.0f};
    bool has_ref_ = false;
    Vec3 angle_rev_{0.0f, 0.0f, 0.0f};

    // Calibration accumulator
    int cal_count_ = 0;
    Vec3 cal_sum_{0.0f, 0.0f, 0.0f};
};

}  // namespace nx::motion
