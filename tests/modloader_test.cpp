#include <cstdio>
#include <cstdlib>
#include <cstring>
#include <filesystem>
#include <fstream>
#include <string>
#include <vector>

#include "../runtime/src/modloader.h"

namespace fs = std::filesystem;

#define CHECK(cond) do { if (!(cond)) { std::fprintf(stderr, "CHECK failed at line %d: %s\n", __LINE__, #cond); std::abort(); } } while (0)

namespace {

uint16_t be16(const uint8_t* p) { return uint16_t((uint16_t(p[0]) << 8) | p[1]); }
uint32_t be32(const uint8_t* p) {
    return (uint32_t(p[0]) << 24) | (uint32_t(p[1]) << 16) | (uint32_t(p[2]) << 8) | p[3];
}
uint64_t be64(const uint8_t* p) { return (uint64_t(be32(p)) << 32) | be32(p + 4); }
void put_be64(uint8_t* p, uint64_t v) {
    for (int i = 7; i >= 0; --i) {
        p[i] = uint8_t(v & 0xFF);
        v >>= 8;
    }
}

// Convert a VirtualCpk-generated archive (TocOffset=0x800) into a 4K-aligned CPKMC layout
// (TocOffset=0x1000, ContentOffset shifted by +0x800, but TOC FileOffset still anchored to 0x800).
void convert_cpk_to_4k_toc_align(std::vector<uint8_t>& cpk) {
    CHECK(cpk.size() > 0x810 && std::memcmp(cpk.data(), "CPK ", 4) == 0);
    uint8_t* hp = cpk.data() + 16;
    CHECK(std::memcmp(hp, "@UTF", 4) == 0);
    size_t h_rows = 8 + be32(hp + 8);
    size_t h_str = 8 + be32(hp + 12);
    uint16_t ncols = be16(hp + 24);
    size_t pos = 32;
    size_t row_off = h_rows;
    auto col_sz = [](uint8_t tp) -> size_t {
        switch (tp) {
            case 0: case 1: return 1;
            case 2: case 3: return 2;
            case 4: case 5: case 8: case 10: return 4;
            case 6: case 7: case 11: return 8;
            default: return 0;
        }
    };
    bool patched_toc = false, patched_content = false;
    for (uint16_t c = 0; c < ncols; ++c) {
        uint8_t fl = hp[pos++];
        if (fl == 0) fl = hp[pos++];
        uint32_t noff = be32(hp + pos);
        pos += 4;
        std::string name(reinterpret_cast<const char*>(hp + h_str + noff));
        uint8_t st = (fl >> 4) & 0xF;
        uint8_t tp = fl & 0xF;
        size_t sz = col_sz(tp);
        CHECK(sz > 0);
        uint8_t* val_ptr = nullptr;
        if (st == 3 || st == 7) {
            val_ptr = hp + pos;
            pos += sz;
        } else if (st == 5) {
            val_ptr = hp + row_off;
            row_off += sz;
        }
        if (val_ptr && sz == 8 && name == "TocOffset") {
            CHECK(be64(val_ptr) == 0x800);
            put_be64(val_ptr, 0x1000);
            patched_toc = true;
        } else if (val_ptr && sz == 8 && name == "ContentOffset") {
            put_be64(val_ptr, be64(val_ptr) + 0x800);
            patched_content = true;
        }
    }
    CHECK(patched_toc && patched_content);

    cpk.insert(cpk.begin() + 0x800, 0x800, 0);
    CHECK(std::memcmp(cpk.data() + 0x1000, "TOC ", 4) == 0);
    uint8_t* tp = cpk.data() + 0x1010;
    CHECK(std::memcmp(tp, "@UTF", 4) == 0);
    size_t t_rows = 8 + be32(tp + 8);
    uint16_t row_len = be16(tp + 26);
    uint32_t nrows = be32(tp + 28);
    CHECK(row_len == 28);
    for (uint32_t r = 0; r < nrows; ++r) {
        uint8_t* foff_ptr = tp + t_rows + size_t(r) * row_len + 16;
        put_be64(foff_ptr, be64(foff_ptr) + 0x800);
    }
}
uint64_t le64(const uint8_t* p) {
    uint64_t v = 0;
    for (int i = 0; i < 8; i++) v |= uint64_t(p[i]) << (8 * i);
    return v;
}

void write_text(const fs::path& p, const std::string& content) {
    fs::create_directories(p.parent_path());
    std::ofstream f(p, std::ios::binary | std::ios::trunc);
    CHECK(f.good());
    f.write(content.data(), static_cast<std::streamsize>(content.size()));
}

struct ParsedTocRow {
    std::string dir;
    std::string file;
    uint32_t comp_size = 0;
    uint32_t extract_size = 0;
    uint64_t rel_off = 0;
    uint32_t id = 0;
};

std::vector<ParsedTocRow> parse_virtual_cpk_toc(const nx::modloader::VirtualCpk& cpk) {
    uint8_t hdr[16] = {};
    CHECK(cpk.read(0, hdr, 16) == 16);
    CHECK(std::memcmp(hdr, "CPK ", 4) == 0);

    uint8_t thdr[16] = {};
    CHECK(cpk.read(0x800, thdr, 16) == 16);
    CHECK(std::memcmp(thdr, "TOC ", 4) == 0);
    uint64_t tsz = le64(thdr + 8);
    std::vector<uint8_t> td(static_cast<size_t>(tsz));
    CHECK(cpk.read(0x810, td.data(), td.size()) == td.size());
    CHECK(std::memcmp(td.data(), "@UTF", 4) == 0);

    const uint8_t* p = td.data();
    size_t base = 8;
    size_t rows_off = base + be16(p + 10);
    size_t str_off = base + be32(p + 12);
    uint16_t ncols = be16(p + 24);
    uint16_t row_len = be16(p + 26);
    uint32_t nrows = be32(p + 28);
    CHECK(ncols == 7 && row_len == 28);

    auto cstr = [&](uint32_t o) {
        size_t s = str_off + o;
        CHECK(s < td.size());
        size_t e = s;
        while (e < td.size() && p[e]) e++;
        return std::string(reinterpret_cast<const char*>(p + s), e - s);
    };

    std::vector<ParsedTocRow> rows;
    std::string prev_full;
    for (uint32_t r = 0; r < nrows; r++) {
        size_t q = rows_off + size_t(r) * row_len;
        ParsedTocRow row;
        row.dir = cstr(be32(p + q));
        row.file = cstr(be32(p + q + 4));
        row.comp_size = be32(p + q + 8);
        row.extract_size = be32(p + q + 12);
        row.rel_off = be64(p + q + 16);
        row.id = be32(p + q + 24);

        std::string full = row.dir.empty() ? row.file : (row.dir + "/" + row.file);
        if (r > 0) {
            CHECK(prev_full < full);
        }
        prev_full = full;
        rows.push_back(std::move(row));
    }
    return rows;
}

}  // namespace

int main() {
    fs::path tmp = fs::temp_directory_path() / "royalerecomp_modloader_test";
    std::error_code ec;
    fs::remove_all(tmp, ec);
    fs::create_directories(tmp / "mods");

    // 1. Test path normalization across Aemulus & Reloaded-II layouts
    {
        std::string d, f;
        CHECK(nx::modloader::map_loose_cpk_path("MODEL/CHARACTER/0001/C0001.GMD", false, d, f));
        CHECK(d == "PATCH1/MODEL/CHARACTER/0001" && f == "C0001.GMD");

        CHECK(nx::modloader::map_loose_cpk_path("en/init/dat.pak", false, d, f));
        CHECK(d == "EN/INIT" && f == "DAT.PAK");

        CHECK(nx::modloader::map_loose_cpk_path("ALL_USEU.CPK/BASE/FONT/FONT0.FNT", true, d, f));
        CHECK(d == "BASE/FONT" && f == "FONT0.FNT");

        CHECK(!nx::modloader::map_loose_cpk_path("Package.xml", false, d, f));
        CHECK(!nx::modloader::map_loose_cpk_path("../escape/file.bin", true, d, f));
    }

    // 2. Create 4 test mods:
    //    - HighPriorityAemulus (Aemulus Package.xml + direct MODEL/ + EN/)
    //    - LowPriorityReloaded (ModConfig.json + P5REssentials/CPK/CustomBind/MODEL/ overridden by HighPriority)
    //    - DisabledViaManifest (enabled=0 in mods.txt, must be skipped)
    //    - _LegacyDisabled (unlisted in mods.txt, starts with '_', must default to disabled)
    write_text(tmp / "mods" / "HighPriorityAemulus" / "Package.xml",
               "<Metadata><Name>Joker Coat Overhaul</Name><Author>PhantomModder</Author><Version>2.1</Version></Metadata>");
    write_text(tmp / "mods" / "HighPriorityAemulus" / "model" / "character" / "0001" / "c0001.gmd", "HIGH_PRIORITY_GMD_PAYLOAD");
    write_text(tmp / "mods" / "HighPriorityAemulus" / "EN" / "INIT" / "DAT.PAK", "ENGLISH_DAT_PAK");

    write_text(tmp / "mods" / "LowPriorityReloaded" / "ModConfig.json",
               "{\n  \"ModName\": \"Base Costume Pack\",\n  \"ModAuthor\": \"VelvetDev\",\n  \"ModVersion\": \"1.0.0\"\n}");
    write_text(tmp / "mods" / "LowPriorityReloaded" / "P5REssentials" / "CPK" / "Costumes" / "MODEL" / "CHARACTER" / "0001" / "C0001.GMD",
               "LOW_PRIORITY_SHOULD_LOSE");
    write_text(tmp / "mods" / "LowPriorityReloaded" / "P5REssentials" / "CPK" / "Costumes" / "BUSTUP" / "B001.BIN",
               "BUSTUP_PAYLOAD_BYTES_12345");

    write_text(tmp / "mods" / "DisabledViaManifest" / "CPK" / "ALL_USEU.CPK" / "BASE" / "FIELD" / "F001.PAC",
               "DISABLED_SHOULD_NOT_LOAD");

    write_text(tmp / "mods" / "_LegacyDisabled" / "SOUND" / "BGM.ACB",
               "LEGACY_DISABLED_SHOULD_NOT_LOAD");

    write_text(tmp / "mods" / "mods.txt",
               "1|HighPriorityAemulus\n"
               "0|DisabledViaManifest\n"
               "1|LowPriorityReloaded\n");

    auto mods = nx::modloader::scan_all_mods(tmp);
    CHECK(mods.size() == 4);
    CHECK(mods[0].id == "HighPriorityAemulus" && mods[0].enabled);
    CHECK(mods[0].display_name == "Joker Coat Overhaul" && mods[0].author == "PhantomModder" && mods[0].version == "2.1");
    CHECK(mods[1].id == "DisabledViaManifest" && !mods[1].enabled);
    CHECK(mods[2].id == "LowPriorityReloaded" && mods[2].enabled);
    CHECK(mods[2].display_name == "Base Costume Pack" && mods[2].author == "VelvetDev");
    CHECK(mods[3].id == "_LegacyDisabled" && !mods[3].enabled);

    // Collect enabled loose files from lowest priority to highest priority
    std::vector<nx::modloader::LooseFile> loose;
    for (auto it = mods.rbegin(); it != mods.rend(); ++it) {
        if (!it->enabled) continue;
        loose.insert(loose.end(), it->loose_cpk_files.begin(), it->loose_cpk_files.end());
    }

    std::string err;
    auto vcpk = nx::modloader::VirtualCpk::build(nullptr, loose, err);
    CHECK(vcpk != nullptr && err.empty());
    CHECK(vcpk->entry_count() == 3);

    auto rows = parse_virtual_cpk_toc(*vcpk);
    CHECK(rows.size() == 3);

    // Verify contents of each entry via VirtualCpk::read
    for (const auto& r : rows) {
        std::string buf(r.comp_size, '\0');
        uint64_t got = vcpk->read(0x800 + r.rel_off, buf.data(), r.comp_size);
        CHECK(got == r.comp_size);
        std::string full = r.dir + "/" + r.file;
        if (full == "EN/INIT/DAT.PAK") {
            CHECK(buf == "ENGLISH_DAT_PAK");
        } else if (full == "PATCH1/BUSTUP/B001.BIN") {
            CHECK(buf == "BUSTUP_PAYLOAD_BYTES_12345");
        } else if (full == "PATCH1/MODEL/CHARACTER/0001/C0001.GMD") {
            // HighPriorityAemulus (#1) MUST win over LowPriorityReloaded (#3)!
            CHECK(buf == "HIGH_PRIORITY_GMD_PAYLOAD");
        } else {
            CHECK(false);
        }
    }

    nx::modloader::write_loaded_state(tmp, mods, vcpk->loose_override_count(), 0);
    CHECK(fs::is_regular_file(tmp / "mods" / ".loaded.tsv"));

    // 3. Test Aemulus Switch output layout: p5r/bind/ (including packed *.cpk inside bind/) + p5r/mods.cpk
    {
        fs::path tmp2 = fs::temp_directory_path() / "royalerecomp_p5r_bind_test";
        fs::remove_all(tmp2, ec);
        fs::create_directories(tmp2 / "mods" / "SwitchOutputMod" / "p5r" / "bind" / "EN" / "MSG");
        write_text(tmp2 / "mods" / "SwitchOutputMod" / "p5r" / "bind" / "EN" / "MSG" / "M01.BMD", "BIND_LOOSE_BMD");

        // Build a real mods.cpk containing BASE/INIT/TABLE.TBL and EN/MSG/M01.BMD (bind/ should override mods.cpk)
        fs::path cpk_src1 = tmp2 / "_src_tbl.bin";
        fs::path cpk_src2 = tmp2 / "_src_m01.bin";
        fs::path cpk_src3 = tmp2 / "_src_cap.bin";
        write_text(cpk_src1, "MODS_CPK_TABLE_DATA");
        write_text(cpk_src2, "MODS_CPK_OLD_M01");
        write_text(cpk_src3, "BIND_CAPACITY_CPK_DATA");
        std::vector<nx::modloader::LooseFile> pack_src = {
            {"BASE/INIT", "TABLE.TBL", cpk_src1, 19, "pack"},
            {"EN/MSG", "M01.BMD", cpk_src2, 16, "pack"}
        };
        auto packed_mods_cpk = nx::modloader::VirtualCpk::build(nullptr, pack_src, err);
        CHECK(packed_mods_cpk != nullptr && err.empty());
        {
            std::vector<uint8_t> cpk_bytes(static_cast<size_t>(packed_mods_cpk->size()));
            CHECK(packed_mods_cpk->read(0, cpk_bytes.data(), cpk_bytes.size()) == cpk_bytes.size());
            std::ofstream out_cpk(tmp2 / "mods" / "SwitchOutputMod" / "p5r" / "mods.cpk", std::ios::binary | std::ios::trunc);
            out_cpk.write(reinterpret_cast<const char*>(cpk_bytes.data()), static_cast<std::streamsize>(cpk_bytes.size()));
            CHECK(out_cpk.good());
        }

        // Also place a packed .cpk inside p5r/bind/ (like 225_p5r_capacity.cpk)
        std::vector<nx::modloader::LooseFile> bind_cpk_src = {
            {"PATCH1/INIT", "CAP.BIN", cpk_src3, 22, "pack2"}
        };
        auto packed_bind_cpk = nx::modloader::VirtualCpk::build(nullptr, bind_cpk_src, err);
        CHECK(packed_bind_cpk != nullptr && err.empty());
        {
            std::vector<uint8_t> cpk_bytes(static_cast<size_t>(packed_bind_cpk->size()));
            CHECK(packed_bind_cpk->read(0, cpk_bytes.data(), cpk_bytes.size()) == cpk_bytes.size());
            // Exercise 4K-aligned CPKMC layout (TocOffset=0x1000, FileOffset relative to 0x800)
            convert_cpk_to_4k_toc_align(cpk_bytes);
            std::ofstream out_cpk(tmp2 / "mods" / "SwitchOutputMod" / "p5r" / "bind" / "225_p5r_capacity.cpk",
                                 std::ios::binary | std::ios::trunc);
            out_cpk.write(reinterpret_cast<const char*>(cpk_bytes.data()), static_cast<std::streamsize>(cpk_bytes.size()));
            CHECK(out_cpk.good());
        }

        auto sw_mods = nx::modloader::scan_all_mods(tmp2);
        CHECK(sw_mods.size() == 1);
        CHECK(sw_mods[0].loose_cpk_files.size() == 1);
        CHECK(sw_mods[0].mod_cpks.size() == 2);

        auto merged_vcpk = nx::modloader::VirtualCpk::build(
            nullptr, sw_mods[0].loose_cpk_files, err, sw_mods[0].mod_cpks);
        CHECK(merged_vcpk != nullptr && err.empty());
        CHECK(merged_vcpk->entry_count() == 3);

        auto sw_rows = parse_virtual_cpk_toc(*merged_vcpk);
        CHECK(sw_rows.size() == 3);
        for (const auto& r : sw_rows) {
            std::string buf(r.comp_size, '\0');
            CHECK(merged_vcpk->read(0x800 + r.rel_off, buf.data(), r.comp_size) == r.comp_size);
            std::string full = r.dir + "/" + r.file;
            if (full == "BASE/INIT/TABLE.TBL") {
                CHECK(buf == "MODS_CPK_TABLE_DATA");
            } else if (full == "EN/MSG/M01.BMD") {
                CHECK(buf == "BIND_LOOSE_BMD");
            } else if (full == "PATCH1/INIT/CAP.BIN") {
                CHECK(buf == "BIND_CAPACITY_CPK_DATA");
            } else {
                CHECK(false);
            }
        }
        fs::remove_all(tmp2, ec);
    }

    fs::remove_all(tmp, ec);
    std::printf("modloader_test: all Aemulus loose-file & VirtualCpk checks passed!\n");
    return 0;
}
