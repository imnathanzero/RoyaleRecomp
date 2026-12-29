// On-demand Maxwell -> SPIR-V shader translation at runtime (adapted from nxdevxz/p4g-android, MIT).
#include "nvn_local_shader.h"
#include "nvn_shaders.h"

#include <dlfcn.h>
#include <pthread.h>

#include <cstring>
#include <filesystem>
#include <fstream>
#include <functional>
#include <mutex>
#include <vector>

namespace nx::nvn::local {
namespace {
using Convert = int (*)(const uint8_t*, int, const uint8_t*, int, const char*, const char*, char*, int);
std::mutex g_lock;
Convert g_translator = nullptr;
// NativeAOT libraries must stay loaded for the lifetime of the process.
void* g_handle = nullptr;

bool run_on_worker(const std::function<bool()>& fn, std::string& error) {
    // NVN callbacks may run on an NCE guest stack. NativeAOT must attach to a real
    // host pthread with a known stack; give its recursive compiler 8 MiB.
    struct Task {
        const std::function<bool()>& fn;
        std::string& error;
        bool result = false;
    } task{fn, error};
    pthread_attr_t attr;
    if (pthread_attr_init(&attr)) {
        error = "Cannot initialize shader worker";
        return false;
    }
    int setup = pthread_attr_setstacksize(&attr, 8 * 1024 * 1024);
    pthread_t thread{};
    int rc = setup ? setup
                   : pthread_create(
                         &thread, &attr,
                         [](void* p) -> void* {
                             auto& t = *static_cast<Task*>(p);
                             try {
                                 t.result = t.fn();
                             } catch (const std::exception& e) {
                                 t.error = e.what();
                             } catch (...) {
                                 t.error = "Unexpected shader worker failure";
                             }
                             return nullptr;
                         },
                         &task);
    pthread_attr_destroy(&attr);
    if (rc) {
        error = "Cannot start shader worker: " + std::to_string(rc);
        return false;
    }
    pthread_join(thread, nullptr);
    return task.result;
}

bool load_translator(std::string& error) {
    if (g_translator) return true;
    if (!g_handle) g_handle = dlopen("libspirvharness.so", RTLD_NOW | RTLD_LOCAL);
    if (!g_handle) {
        const char* e = dlerror();
        error = e ? e : "Cannot load Maxwell translator (libspirvharness.so)";
        return false;
    }
    auto version = reinterpret_cast<int (*)()>(dlsym(g_handle, "spirv_harness_api_version"));
    auto fn = reinterpret_cast<Convert>(dlsym(g_handle, "spirv_harness_translate"));
    if (!version || !fn || version() != 1) {
        error = "Incompatible Maxwell translator (missing spirv_harness_translate)";
        return false;
    }
    g_translator = fn;
    return true;
}

uint32_t read_word(const uint8_t* p) {
    uint32_t v;
    std::memcpy(&v, p, 4);
    return v;
}
}  // namespace

bool available(std::string& error) {
    std::lock_guard guard(g_lock);
    return run_on_worker([&] { return load_translator(error); }, error);
}

bool valid(const std::string& dir, const std::string& hash) {
    if (hash.size() != 16 || hash.find_first_not_of("0123456789abcdef") != std::string::npos) return false;
    std::ifstream resources(dir + "/" + hash + ".resources", std::ios::binary);
    if (!resources) return false;  // Empty is valid for a shader with no descriptors.
    std::ifstream f(dir + "/" + hash + ".spv", std::ios::binary | std::ios::ate);
    if (!f) return false;
    auto n = f.tellg();
    if (n < 20 || n > 32 * 1024 * 1024 || n % 4) return false;
    std::vector<uint8_t> data(static_cast<size_t>(n));
    f.seekg(0);
    if (!f.read(reinterpret_cast<char*>(data.data()), n) || read_word(data.data()) != 0x07230203 ||
        !read_word(data.data() + 12) || read_word(data.data() + 16))
        return false;
    size_t at = 5, words = data.size() / 4;
    while (at < words) {
        size_t count = read_word(data.data() + at * 4) >> 16;
        if (!count || count > words - at) return false;
        at += count;
    }
    return at == words;
}

bool compile(const std::string& dir, const uint8_t* code, uint32_t size, const uint8_t* ctrl, size_t ctrl_size,
             std::string& hash, std::string& error) {
    std::lock_guard guard(g_lock);
    return run_on_worker(
        [&] {
            if (!code || !ctrl || size < 8 || size > 16u * 1024 * 1024 || ctrl_size < 0x758 || ctrl_size > 0x880) {
                error = "Invalid Maxwell shader length";
                return false;
            }
            if (!load_translator(error)) return false;
            hash = shader_hash(code, size);
            std::error_code ec;
            std::filesystem::create_directories(dir, ec);
            if (ec) {
                error = "Cannot create shader cache: " + ec.message();
                return false;
            }
            char message[2048] = {};
            const std::string output = dir + "/" + hash + ".spv";
            const std::string metadata = dir + "/" + hash + ".resources";
            if (g_translator(code, int(size), ctrl, int(ctrl_size), output.c_str(), metadata.c_str(), message,
                             sizeof message)) {
                error = message[0] ? message : "Maxwell translation failed";
                return false;
            }
            if (!valid(dir, hash)) {
                error = "Generated shader failed structural validation";
                return false;
            }
            // Append to results.tsv for compatibility with offline-translated cache layout;
            // sidecar .resources remains authoritative for on-demand modules.
            const std::string table = dir + "/results.tsv";
            bool header = !std::filesystem::exists(table);
            std::ifstream r(metadata, std::ios::binary);
            std::string resources((std::istreambuf_iterator<char>(r)), {});
            std::ofstream t(table, std::ios::app);
            if (header) t << "hash\tresources\n";
            t << hash << '\t' << resources << '\n';
            t.flush();
            if (!t) {
                error = "Cannot save generated resource mappings";
                return false;
            }
            return true;
        },
        error);
}
}  // namespace nx::nvn::local
