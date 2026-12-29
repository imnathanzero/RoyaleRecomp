// On-demand Maxwell -> SPIR-V shader translation at runtime (adapted from nxdevxz/p4g-android, MIT).
#pragma once
#include <cstddef>
#include <cstdint>
#include <string>

namespace nx::nvn::local {
bool available(std::string& error);
bool compile(const std::string& directory, const uint8_t* code, uint32_t size,
             const uint8_t* control, size_t control_size, std::string& hash, std::string& error);
bool valid(const std::string& directory, const std::string& hash);
}  // namespace nx::nvn::local
