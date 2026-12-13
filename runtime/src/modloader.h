// Native Aemulus / Reloaded-II loose-file CPK overlay and unified Modloader manifest.
//
// Persona 5 Royal keeps its 94k assets inside CRIWARE CPK archives (CPK/PATCH1.CPK bound at priority #1, followed by
// CPK/ALL_USEU.CPK, ALL_JP.CPK, or ALL_ASIA.CPK) and searches bound virtual directories in priority order:
//   1. PATCH1   2. <LANG> (EN/FR/DE/IT/ES/JA/KO/CHS/CHT)   3. BASE   4. MOVIE_JE/MOVIE_J   5. SOUND_E/SOUND_J
//
// Loose-file mods (Aemulus Package Manager, Reloaded-II P5REssentials/CPK, or loose asset folders under mods/<Mod>/)
// are mounted natively at boot by synthesizing an in-memory CRI @UTF header + TOC + ETOC for rom:/CPK/PATCH1.CPK and
// streaming file spans directly from the loose mod files on disk (zero repacking, zero disk duplication).
#pragma once

#include <cstdint>
#include <filesystem>
#include <functional>
#include <memory>
#include <mutex>
#include <string>
#include <vector>

namespace nx::modloader {

struct LooseFile {
    std::string cpk_dir;       // Uppercase CRI directory, e.g. "PATCH1/MODEL/CHARACTER/0001" or "EN/INIT"
    std::string cpk_file;      // Uppercase CRI filename, e.g. "C0001_001_00.GMD"
    std::filesystem::path host_path;
    uint64_t size = 0;
    std::string mod_id;
};

struct ModEntry {
    std::string id;            // Folder name under <data_root>/mods/<id>
    std::string display_name;  // From Package.xml / ModConfig.json, or id
    std::string author;
    std::string version;
    std::filesystem::path dir;
    bool enabled = true;

    std::vector<std::filesystem::path> romfs_roots;
    std::vector<std::filesystem::path> exefs_patches;
    std::vector<std::filesystem::path> mod_cpks;  // Packed CPK overlays (e.g. p5r/mods.cpk, mods.cpk)
    std::vector<LooseFile> loose_cpk_files;
};

struct BaseCpkSource {
    uint64_t size = 0;
    std::function<uint64_t(uint64_t off, void* dst, uint64_t len)> read;
};

class VirtualCpk {
public:
    VirtualCpk() = default;
    ~VirtualCpk();
    VirtualCpk(const VirtualCpk&) = delete;
    VirtualCpk& operator=(const VirtualCpk&) = delete;

    static std::shared_ptr<VirtualCpk> build(const BaseCpkSource* base_patch1,
                                             const std::vector<LooseFile>& loose_low_to_high,
                                             std::string& error,
                                             const std::vector<std::filesystem::path>& extra_cpks_low_to_high = {});

    uint64_t size() const { return total_size_; }
    size_t entry_count() const { return entry_count_; }
    size_t loose_override_count() const { return loose_count_; }

    uint64_t read(uint64_t offset, void* dst, uint64_t len) const;

private:
    enum class SpanKind { MemoryHeader, MemoryEtoc, BaseCpk, HostLooseFile };

    struct Span {
        uint64_t start = 0;
        uint64_t size = 0;
        SpanKind kind = SpanKind::MemoryHeader;
        uint64_t src_offset = 0;
        std::string host_path;
    };

    struct CachedFd {
        std::string path;
        std::shared_ptr<int> fd_holder;
        uint64_t last_use = 0;
    };

    uint64_t total_size_ = 0;
    size_t entry_count_ = 0;
    size_t loose_count_ = 0;
    std::vector<uint8_t> header_and_toc_;
    std::vector<uint8_t> etoc_block_;
    BaseCpkSource base_;
    std::vector<Span> spans_;

    mutable std::mutex fd_lock_;
    mutable uint64_t fd_clock_ = 0;
    mutable std::vector<CachedFd> fd_cache_;

    uint64_t read_host_file(const std::string& path, uint64_t off, void* dst, uint64_t len) const;
};

// Scans <data_root>/mods (honoring <data_root>/mods/mods.txt enable/disable flags and priority order: top line = #1
// highest priority). Returns all discovered mod packages from highest priority (#1) to lowest priority.
std::vector<ModEntry> scan_all_mods(const std::filesystem::path& data_root);

// Writes <data_root>/mods/.loaded.tsv so the Android Launcher Modloader UI can show verified runtime load state.
void write_loaded_state(const std::filesystem::path& data_root,
                        const std::vector<ModEntry>& mods_high_to_low,
                        size_t active_cpk_overrides,
                        size_t applied_exefs_patches = 0);

// Maps a relative path inside an Aemulus / Reloaded-II mod package to an uppercase CRI (DirName, FileName) pair.
// Returns false if the file is package metadata or not a valid CPK asset path.
bool map_loose_cpk_path(const std::string& rel_slash_path, bool under_explicit_cpk_bind,
                        std::string& out_dir, std::string& out_file);

}  // namespace nx::modloader
