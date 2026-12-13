#include "modloader.h"

#include <fcntl.h>
#if defined(_WIN32)
#include <io.h>
#else
#include <unistd.h>
#endif

#include <algorithm>
#include <cctype>
#include <cstdio>
#include <cstring>
#include <ctime>
#include <fstream>
#include <map>
#include <set>
#include <unordered_map>

namespace fs = std::filesystem;

namespace nx::modloader {

namespace {

std::string to_utf8(const fs::path& p) {
    auto u = p.u8string();
    return std::string(u.begin(), u.end());
}

std::string to_upper_ascii(std::string s) {
    for (char& ch : s) ch = char(std::toupper(static_cast<unsigned char>(ch)));
    return s;
}

std::string to_lower_ascii(std::string s) {
    for (char& ch : s) ch = char(std::tolower(static_cast<unsigned char>(ch)));
    return s;
}

std::string trim(const std::string& s) {
    size_t a = 0, b = s.size();
    while (a < b && (s[a] == ' ' || s[a] == '\t' || s[a] == '\r' || s[a] == '\n')) a++;
    while (b > a && (s[b - 1] == ' ' || s[b - 1] == '\t' || s[b - 1] == '\r' || s[b - 1] == '\n')) b--;
    return s.substr(a, b - a);
}

uint16_t be16(const uint8_t* p) { return uint16_t((uint16_t(p[0]) << 8) | p[1]); }
uint32_t be32(const uint8_t* p) {
    return (uint32_t(p[0]) << 24) | (uint32_t(p[1]) << 16) | (uint32_t(p[2]) << 8) | p[3];
}
uint64_t be64(const uint8_t* p) { return (uint64_t(be32(p)) << 32) | be32(p + 4); }
uint32_t le32(const uint8_t* p) {
    return uint32_t(p[0]) | (uint32_t(p[1]) << 8) | (uint32_t(p[2]) << 16) | (uint32_t(p[3]) << 24);
}
uint64_t le64(const uint8_t* p) { return uint64_t(le32(p)) | (uint64_t(le32(p + 4)) << 32); }

void put_be16(std::vector<uint8_t>& b, uint16_t v) {
    b.push_back(uint8_t(v >> 8));
    b.push_back(uint8_t(v));
}
void put_be32(std::vector<uint8_t>& b, uint32_t v) {
    b.push_back(uint8_t(v >> 24));
    b.push_back(uint8_t(v >> 16));
    b.push_back(uint8_t(v >> 8));
    b.push_back(uint8_t(v));
}
void put_be64(std::vector<uint8_t>& b, uint64_t v) {
    put_be32(b, uint32_t(v >> 32));
    put_be32(b, uint32_t(v));
}
void put_le32(std::vector<uint8_t>& b, uint32_t v) {
    b.push_back(uint8_t(v));
    b.push_back(uint8_t(v >> 8));
    b.push_back(uint8_t(v >> 16));
    b.push_back(uint8_t(v >> 24));
}
void put_le64(std::vector<uint8_t>& b, uint64_t v) {
    put_le32(b, uint32_t(v));
    put_le32(b, uint32_t(v >> 32));
}

uint64_t align_up(uint64_t x, uint64_t a) { return (x + a - 1) & ~(a - 1); }

// Known top-level CRI CPK bind directories in Persona 5 Royal (all regional releases).
bool is_cpk_bind_root(const std::string& upper_seg) {
    static const std::set<std::string> kRoots = {
        "PATCH1", "BASE",
        "EN", "FR", "DE", "IT", "ES",
        "JA", "JP", "KO", "KR", "ZH", "CHS", "CHT", "CH",
        "MOVIE_JE", "MOVIE_J", "SOUND_E", "SOUND_J"
    };
    return kRoots.count(upper_seg) > 0;
}

bool is_cpk_archive_dir_name(const std::string& upper_seg) {
    static const std::set<std::string> kArchives = {
        "ALL_USEU.CPK", "ALL_USEU",
        "ALL_JP.CPK", "ALL_JP",
        "ALL_ASIA.CPK", "ALL_ASIA",
        "ALL.CPK", "ALL",
        "PATCH1.CPK"
    };
    return kArchives.count(upper_seg) > 0;
}

// Second-level asset folders inside P5R's CPK (verified from ALL_USEU.CPK TOC + common Aemulus aliases).
bool is_p5r_asset_dir(const std::string& upper_seg) {
    static const std::set<std::string> kAssets = {
        "BATTLE", "BTL", "BUSTUP", "BUTTON", "CALENDAR", "CAMERA", "CAMP",
        "COMBINE", "COMMUNITY", "CUTIN", "DEVICE", "EFFECT", "ENV", "EVENT",
        "EVENT_DATA", "EVTCMR", "FACILITY", "FIELD", "FLSBACK", "FONT", "FTD",
        "GAME", "IMAGE", "INIT", "LICENSE", "MESSAGE", "MSG", "MINIGAME",
        "MISC", "MISSION", "MODEL", "MOVIE", "MYPALACE", "NETWORK", "RESIDENT",
        "RESOURCE", "SAMPLE", "SCHEDULER", "SCRIPT", "SHADER", "SOUND",
        "SPLINE", "SPR", "STAFF_ROLL", "SWORDTRACK", "TEX", "TITLE", "TUTORIAL", "UI"
    };
    return kAssets.count(upper_seg) > 0;
}

bool is_metadata_filename(const std::string& upper_file) {
    static const std::set<std::string> kMeta = {
        "PACKAGE.XML", "MODCONFIG.JSON", "PREVIEW.PNG", "PREVIEW.JPG", "PREVIEW.JPEG",
        "PREVIEW.WEBP", "ICON.PNG", "README.MD", "README.TXT", "CHANGELOG.MD",
        "LICENSE", "LICENSE.TXT", ".DS_STORE", "THUMBS.DB", "DESKTOP.INI", "CONFIG.YAML"
    };
    return kMeta.count(upper_file) > 0;
}

std::vector<std::string> split_slash(const std::string& path) {
    std::vector<std::string> parts;
    std::string cur;
    for (char ch : path) {
        if (ch == '/' || ch == '\\') {
            if (!cur.empty()) {
                parts.push_back(std::move(cur));
                cur.clear();
            }
        } else {
            cur.push_back(ch);
        }
    }
    if (!cur.empty()) parts.push_back(std::move(cur));
    return parts;
}

std::string extract_xml_tag(const std::string& text, const char* tag) {
    std::string lo = to_lower_ascii(text);
    std::string open_t = "<" + to_lower_ascii(tag) + ">";
    std::string close_t = "</" + to_lower_ascii(tag) + ">";
    auto p1 = lo.find(open_t);
    if (p1 == std::string::npos) return {};
    p1 += open_t.size();
    auto p2 = lo.find(close_t, p1);
    if (p2 == std::string::npos || p2 < p1) return {};
    return trim(text.substr(p1, p2 - p1));
}

std::string extract_json_string(const std::string& text, const char* key) {
    std::string needle = "\"" + std::string(key) + "\"";
    auto p = text.find(needle);
    if (p == std::string::npos) return {};
    p = text.find(':', p + needle.size());
    if (p == std::string::npos) return {};
    p = text.find('"', p + 1);
    if (p == std::string::npos) return {};
    std::string out;
    for (size_t i = p + 1; i < text.size(); i++) {
        if (text[i] == '\\' && i + 1 < text.size()) {
            out.push_back(text[++i]);
        } else if (text[i] == '"') {
            return trim(out);
        } else {
            out.push_back(text[i]);
        }
    }
    return {};
}

void read_mod_metadata(ModEntry& m) {
    m.display_name = m.id;
    std::error_code ec;
    for (const auto& entry : fs::directory_iterator(m.dir, ec)) {
        if (!entry.is_regular_file(ec)) continue;
        std::string fn = to_lower_ascii(to_utf8(entry.path().filename()));
        if (fn == "package.xml") {
            std::ifstream f(entry.path(), std::ios::binary);
            std::string content((std::istreambuf_iterator<char>(f)), std::istreambuf_iterator<char>());
            std::string name = extract_xml_tag(content, "name");
            std::string author = extract_xml_tag(content, "author");
            std::string ver = extract_xml_tag(content, "version");
            if (!name.empty()) m.display_name = name;
            if (!author.empty()) m.author = author;
            if (!ver.empty()) m.version = ver;
            return;
        }
        if (fn == "modconfig.json") {
            std::ifstream f(entry.path(), std::ios::binary);
            std::string content((std::istreambuf_iterator<char>(f)), std::istreambuf_iterator<char>());
            std::string name = extract_json_string(content, "ModName");
            std::string author = extract_json_string(content, "ModAuthor");
            std::string ver = extract_json_string(content, "ModVersion");
            if (!name.empty()) m.display_name = name;
            if (!author.empty()) m.author = author;
            if (!ver.empty()) m.version = ver;
        }
    }
}

void collect_loose_tree(const fs::path& base_dir, const std::string& prefix_rel,
                        bool under_explicit_cpk_bind, const std::string& mod_id,
                        std::vector<LooseFile>& out,
                        std::vector<fs::path>* out_cpks = nullptr) {
    std::error_code ec;
    if (!fs::is_directory(base_dir, ec)) return;
    for (auto it = fs::recursive_directory_iterator(base_dir, fs::directory_options::skip_permission_denied, ec);
         it != fs::recursive_directory_iterator(); it.increment(ec)) {
        if (ec || !it->is_regular_file(ec)) continue;
        std::string ext = to_lower_ascii(to_utf8(it->path().extension()));
        if (ext == ".cpk") {
            if (out_cpks) out_cpks->push_back(it->path());
            continue;
        }
        fs::path rel_p = fs::relative(it->path(), base_dir, ec);
        if (ec || rel_p.empty()) continue;
        std::string rel = to_utf8(rel_p);
        if (!prefix_rel.empty()) rel = prefix_rel + "/" + rel;
        std::string cdir, cfile;
        if (!map_loose_cpk_path(rel, under_explicit_cpk_bind, cdir, cfile)) continue;
        uint64_t fsz = uint64_t(it->file_size(ec));
        if (ec) continue;
        out.push_back({std::move(cdir), std::move(cfile), it->path(), fsz, mod_id});
    }
}

void scan_cpk_container_dir(const fs::path& cpk_dir, const std::string& mod_id,
                            std::vector<LooseFile>& out_loose,
                            std::vector<fs::path>* out_cpks = nullptr) {
    std::error_code ec;
    if (!fs::is_directory(cpk_dir, ec)) return;
    for (const auto& sub : fs::directory_iterator(cpk_dir, ec)) {
        if (sub.is_regular_file(ec)) {
            if (to_lower_ascii(to_utf8(sub.path().extension())) == ".cpk" && out_cpks) {
                out_cpks->push_back(sub.path());
            }
            continue;
        }
        if (!sub.is_directory(ec)) continue;
        std::string sub_name = to_utf8(sub.path().filename());
        if (sub_name.empty() || sub_name[0] == '.') continue;
        std::string up = to_upper_ascii(sub_name);
        if (is_cpk_bind_root(up)) {
            // e.g. CPK/BASE/... or CPK/EN/... -> keep the bind root prefix
            collect_loose_tree(sub.path(), up, true, mod_id, out_loose, out_cpks);
        } else {
            // e.g. CPK/ALL_USEU.CPK/... or CPK/MyCustomBind/... -> strip container folder name
            collect_loose_tree(sub.path(), "", true, mod_id, out_loose, out_cpks);
        }
    }
}

void collect_exefs_dir(const fs::path& d, std::vector<fs::path>& out) {
    std::error_code ec;
    if (!fs::is_directory(d, ec)) return;
    for (const auto& e : fs::directory_iterator(d, ec)) {
        if (!e.is_regular_file(ec)) continue;
        std::string ext = to_lower_ascii(to_utf8(e.path().extension()));
        if (ext == ".ips" || ext == ".pchtxt") out.push_back(e.path());
    }
}

void scan_p5r_output_dir(const fs::path& dir, ModEntry& m) {
    std::error_code ec;
    if (!fs::is_directory(dir, ec)) return;
    for (const auto& entry : fs::directory_iterator(dir, ec)) {
        std::string raw = to_utf8(entry.path().filename());
        if (raw.empty() || raw[0] == '.') continue;
        std::string lo = to_lower_ascii(raw);
        std::string up = to_upper_ascii(raw);
        if (entry.is_regular_file(ec)) {
            std::string ext = to_lower_ascii(to_utf8(entry.path().extension()));
            if (ext == ".cpk") m.mod_cpks.push_back(entry.path());
            else if (ext == ".ips" || ext == ".pchtxt") m.exefs_patches.push_back(entry.path());
            continue;
        }
        if (!entry.is_directory(ec)) continue;
        if (lo == "bind") {
            collect_loose_tree(entry.path(), "", true, m.id, m.loose_cpk_files, &m.mod_cpks);
        } else if (lo == "exefs" || lo == "exefs_patches") {
            collect_exefs_dir(entry.path(), m.exefs_patches);
        } else if (lo == "romfs") {
            m.romfs_roots.push_back(entry.path());
        } else if (up == "CPK") {
            scan_cpk_container_dir(entry.path(), m.id, m.loose_cpk_files, &m.mod_cpks);
        } else if (is_cpk_bind_root(up) || is_p5r_asset_dir(up)) {
            collect_loose_tree(entry.path(), up, true, m.id, m.loose_cpk_files, &m.mod_cpks);
        }
    }
}

void scan_single_mod(ModEntry& m) {
    read_mod_metadata(m);
    std::error_code ec;

    // 1. ExeFS patches and packed mod CPKs (e.g. mods.cpk) at top level
    collect_exefs_dir(m.dir, m.exefs_patches);
    for (const auto& child : fs::directory_iterator(m.dir, ec)) {
        if (child.is_regular_file(ec)) {
            std::string ext = to_lower_ascii(to_utf8(child.path().extension()));
            if (ext == ".cpk") m.mod_cpks.push_back(child.path());
            continue;
        }
        if (!child.is_directory(ec)) continue;
        std::string lo = to_lower_ascii(to_utf8(child.path().filename()));
        if (lo == "exefs" || lo == "exefs_patches") {
            collect_exefs_dir(child.path(), m.exefs_patches);
        }
    }

    // 2. Inspect top-level children for RomFS, Reloaded-II P5REssentials/CPK, Aemulus CPK/ & p5r/bind+mods.cpk, and direct loose roots
    for (const auto& child : fs::directory_iterator(m.dir, ec)) {
        if (!child.is_directory(ec)) continue;
        std::string raw_name = to_utf8(child.path().filename());
        if (raw_name.empty() || raw_name[0] == '.') continue;
        std::string lo = to_lower_ascii(raw_name);
        std::string up = to_upper_ascii(raw_name);

        if (lo == "exefs" || lo == "exefs_patches") continue;

        if (lo == "p5r") {
            scan_p5r_output_dir(child.path(), m);
            continue;
        }

        if (lo == "bind") {
            collect_loose_tree(child.path(), "", true, m.id, m.loose_cpk_files, &m.mod_cpks);
            continue;
        }

        if (lo == "romfs") {
            m.romfs_roots.push_back(child.path());
            // Also check for loose directories placed under romfs/CPK/<Dir>/... or romfs/<CpkRoot>/...
            for (const auto& rsub : fs::directory_iterator(child.path(), ec)) {
                if (!rsub.is_directory(ec)) continue;
                std::string rname = to_utf8(rsub.path().filename());
                std::string rup = to_upper_ascii(rname);
                if (rup == "CPK") {
                    scan_cpk_container_dir(rsub.path(), m.id, m.loose_cpk_files, &m.mod_cpks);
                } else if (rup == "P5R") {
                    scan_p5r_output_dir(rsub.path(), m);
                } else if (is_cpk_bind_root(rup) || is_p5r_asset_dir(rup)) {
                    collect_loose_tree(rsub.path(), rup, true, m.id, m.loose_cpk_files, &m.mod_cpks);
                }
            }
            continue;
        }

        if (lo == "p5ressentials" || lo == "p5rpc.modloader") {
            for (const auto& esub : fs::directory_iterator(child.path(), ec)) {
                if (esub.is_directory(ec) && to_upper_ascii(to_utf8(esub.path().filename())) == "CPK") {
                    scan_cpk_container_dir(esub.path(), m.id, m.loose_cpk_files, &m.mod_cpks);
                }
            }
            continue;
        }

        if (up == "CPK") {
            // Check if there are packed full-replacement CPKs (ALL_USEU/PATCH1) vs mod CPKs & loose subdirs
            bool has_base_cpk = false;
            for (const auto& csub : fs::directory_iterator(child.path(), ec)) {
                if (csub.is_regular_file(ec) && to_upper_ascii(to_utf8(csub.path().extension())) == ".CPK") {
                    std::string fn_up = to_upper_ascii(to_utf8(csub.path().filename()));
                    if (fn_up == "ALL_USEU.CPK" || fn_up == "ALL_JP.CPK" || fn_up == "ALL_ASIA.CPK" ||
                        fn_up == "ALL.CPK" || fn_up == "PATCH1.CPK") {
                        has_base_cpk = true;
                    }
                }
            }
            if (has_base_cpk) m.romfs_roots.push_back(m.dir);
            scan_cpk_container_dir(child.path(), m.id, m.loose_cpk_files, &m.mod_cpks);
            continue;
        }

        if (lo == "app_config") {
            m.romfs_roots.push_back(m.dir);
            continue;
        }

        if (is_cpk_archive_dir_name(up)) {
            collect_loose_tree(child.path(), "", true, m.id, m.loose_cpk_files);
            continue;
        }

        if (is_cpk_bind_root(up) || is_p5r_asset_dir(up)) {
            collect_loose_tree(child.path(), up, false, m.id, m.loose_cpk_files);
            continue;
        }
    }

    std::sort(m.exefs_patches.begin(), m.exefs_patches.end());
    std::sort(m.mod_cpks.begin(), m.mod_cpks.end());
    m.mod_cpks.erase(std::unique(m.mod_cpks.begin(), m.mod_cpks.end()), m.mod_cpks.end());
    std::sort(m.romfs_roots.begin(), m.romfs_roots.end());
    m.romfs_roots.erase(std::unique(m.romfs_roots.begin(), m.romfs_roots.end()), m.romfs_roots.end());
}

// ---- CRI @UTF parsing & building helpers ----------------------------------------------------------------------

struct BaseTocEntry {
    std::string dir;
    std::string file;
    uint32_t comp_size = 0;
    uint32_t extract_size = 0;
    uint64_t abs_offset = 0;
};

bool parse_base_cpk_entries(const BaseCpkSource& base, std::vector<BaseTocEntry>& out) {
    if (base.size < 0x820 || !base.read) return false;
    uint8_t head[16] = {};
    if (base.read(0, head, 16) != 16 || std::memcmp(head, "CPK ", 4) != 0) return false;
    uint64_t hsz = le64(head + 8);
    if (hsz < 0x40 || hsz > (16u << 20)) return false;
    std::vector<uint8_t> hd(static_cast<size_t>(hsz));
    if (base.read(16, hd.data(), hd.size()) != hd.size()) return false;
    if (std::memcmp(hd.data(), "@UTF", 4) != 0) {
        uint32_t m = 0x655F;
        for (uint8_t& b : hd) b ^= uint8_t(m), m *= 0x4115;
        if (std::memcmp(hd.data(), "@UTF", 4) != 0) return false;
    }

    auto parse_table = [](const std::vector<uint8_t>& d,
                          std::vector<std::map<std::string, std::pair<uint64_t, std::string>>>& rows_out) -> bool {
        if (d.size() < 0x20 || std::memcmp(d.data(), "@UTF", 4) != 0) return false;
        const uint8_t* p = d.data();
        size_t b = 8;
        size_t rows_off = b + be16(p + 10), str_off = b + be32(p + 12);
        uint16_t ncols = be16(p + 24), row_len = be16(p + 26);
        uint32_t nrows = be32(p + 28);
        auto cstr = [&](uint32_t o) -> std::string {
            size_t s = str_off + o;
            if (s >= d.size()) return {};
            size_t e = s;
            while (e < d.size() && p[e]) e++;
            return std::string(reinterpret_cast<const char*>(p + s), e - s);
        };
        auto val = [&](int t, size_t pos, std::pair<uint64_t, std::string>& v) -> size_t {
            switch (t) {
                case 0: case 1: v.first = pos < d.size() ? p[pos] : 0; return 1;
                case 2: case 3: v.first = pos + 2 <= d.size() ? be16(p + pos) : 0; return 2;
                case 4: case 5: case 8: v.first = pos + 4 <= d.size() ? be32(p + pos) : 0; return 4;
                case 6: case 7: case 9: v.first = pos + 8 <= d.size() ? be64(p + pos) : 0; return 8;
                case 0xA: v.second = pos + 4 <= d.size() ? cstr(be32(p + pos)) : std::string(); return 4;
                case 0xB: v.first = pos + 8 <= d.size() ? be32(p + pos + 4) : 0; return 8;
            }
            return 0;
        };
        struct Col { std::string n; int st, t; std::pair<uint64_t, std::string> c; };
        std::vector<Col> cols;
        size_t pos = 0x20;
        for (int i = 0; i < ncols && pos + 5 <= d.size(); i++) {
            uint8_t f = p[pos];
            Col c{cstr(be32(p + pos + 1)), f & 0xF0, f & 0x0F, {}};
            pos += 5;
            if (c.st == 0x30 || c.st == 0x70) pos += val(c.t, pos, c.c);
            cols.push_back(std::move(c));
        }
        rows_out.resize(nrows);
        for (uint32_t r = 0; r < nrows; r++) {
            size_t q = rows_off + size_t(r) * row_len;
            if (q + row_len > d.size()) break;
            for (const auto& c : cols) {
                if (c.st == 0x50) q += val(c.t, q, rows_out[r][c.n]);
                else if (c.st == 0x30 || c.st == 0x70) rows_out[r][c.n] = c.c;
            }
        }
        return true;
    };

    std::vector<std::map<std::string, std::pair<uint64_t, std::string>>> hrows;
    if (!parse_table(hd, hrows) || hrows.empty()) return false;
    uint64_t toc_off = hrows[0]["TocOffset"].first;
    uint64_t content_off = hrows[0]["ContentOffset"].first;
    if (!toc_off) return false;
    // CRI CPK FileOffset is relative to the end of the fixed 0x800-byte CPK header
    // sector even when Align > 0x800 pushes TocOffset to e.g. 0x1000 (CPKMC2.49+).
    uint64_t raw_base = content_off ? std::min(toc_off, content_off) : toc_off;
    uint64_t base_off = std::min<uint64_t>(raw_base, 0x800);

    uint8_t th[16] = {};
    if (base.read(toc_off, th, 16) != 16 || std::memcmp(th, "TOC ", 4) != 0) return false;
    uint64_t tsz = le64(th + 8);
    if (tsz < 0x20 || tsz > (64u << 20)) return false;
    std::vector<uint8_t> td(static_cast<size_t>(tsz));
    if (base.read(toc_off + 16, td.data(), td.size()) != td.size()) return false;
    if (std::memcmp(td.data(), "@UTF", 4) != 0) {
        uint32_t m = 0x655F;
        for (uint8_t& b : td) b ^= uint8_t(m), m *= 0x4115;
    }

    std::vector<std::map<std::string, std::pair<uint64_t, std::string>>> trows;
    if (!parse_table(td, trows)) return false;
    if (content_off && raw_base > base_off) {
        uint64_t min_foff = UINT64_MAX;
        for (auto& r : trows) {
            if (!r["FileName"].second.empty())
                min_foff = std::min(min_foff, r["FileOffset"].first);
        }
        if (min_foff != UINT64_MAX && base_off + min_foff < content_off &&
            raw_base + min_foff >= content_off) {
            base_off = raw_base;
        }
    }
    for (auto& r : trows) {
        BaseTocEntry e;
        e.dir = to_upper_ascii(r["DirName"].second);
        e.file = to_upper_ascii(r["FileName"].second);
        e.comp_size = uint32_t(r["FileSize"].first);
        e.extract_size = uint32_t(r["ExtractSize"].first ? r["ExtractSize"].first : r["FileSize"].first);
        e.abs_offset = base_off + r["FileOffset"].first;
        if (!e.file.empty()) out.push_back(std::move(e));
    }
    return true;
}

class StringPool {
public:
    StringPool() {
        add("<NULL>");
    }
    uint32_t add(const std::string& s) {
        auto it = offsets_.find(s);
        if (it != offsets_.end()) return it->second;
        uint32_t off = uint32_t(buf_.size());
        buf_.insert(buf_.end(), s.begin(), s.end());
        buf_.push_back(0);
        offsets_[s] = off;
        return off;
    }
    const std::vector<uint8_t>& bytes() const { return buf_; }
private:
    std::vector<uint8_t> buf_;
    std::unordered_map<std::string, uint32_t> offsets_;
};

void wrap_cri_chunk(const char magic[4], const std::vector<uint8_t>& utf, std::vector<uint8_t>& dst) {
    dst.insert(dst.end(), magic, magic + 4);
    put_le32(dst, 0x000000FFu);
    put_le64(dst, uint64_t(utf.size()));
    dst.insert(dst.end(), utf.begin(), utf.end());
}

// Builds CpkHeader @UTF matching Persona 5 Royal's exact 44-column schema (verified against CPK/PATCH1.CPK).
std::vector<uint8_t> build_cpk_header_utf(uint64_t content_off, uint64_t content_size,
                                          uint64_t toc_off, uint64_t toc_size,
                                          uint64_t etoc_off, uint64_t etoc_size,
                                          uint64_t enabled_packed, uint64_t enabled_data,
                                          uint32_t file_count) {
    struct HCol { const char* name; uint8_t storage; uint8_t type; };
    static const HCol kCols[44] = {
        {"UpdateDateTime", 0x50, 0x6}, {"FileSize", 0x10, 0x6}, {"ContentOffset", 0x50, 0x6},
        {"ContentSize", 0x50, 0x6}, {"TocOffset", 0x50, 0x6}, {"TocSize", 0x50, 0x6},
        {"TocCrc", 0x10, 0x4}, {"HtocOffset", 0x10, 0x6}, {"HtocSize", 0x10, 0x6},
        {"EtocOffset", 0x50, 0x6}, {"EtocSize", 0x50, 0x6}, {"ItocOffset", 0x10, 0x6},
        {"ItocSize", 0x10, 0x6}, {"ItocCrc", 0x10, 0x4}, {"GtocOffset", 0x10, 0x6},
        {"GtocSize", 0x10, 0x6}, {"GtocCrc", 0x10, 0x4}, {"HgtocOffset", 0x10, 0x6},
        {"HgtocSize", 0x10, 0x6}, {"EnabledPackedSize", 0x50, 0x6}, {"EnabledDataSize", 0x50, 0x6},
        {"TotalDataSize", 0x10, 0x6}, {"Tocs", 0x10, 0x4}, {"Files", 0x50, 0x4},
        {"Groups", 0x50, 0x4}, {"Attrs", 0x50, 0x4}, {"TotalFiles", 0x10, 0x4},
        {"Directories", 0x10, 0x4}, {"Updates", 0x10, 0x4}, {"Version", 0x50, 0x2},
        {"Revision", 0x50, 0x2}, {"Align", 0x50, 0x2}, {"Sorted", 0x50, 0x2},
        {"EnableFileName", 0x50, 0x2}, {"EID", 0x10, 0x2}, {"CpkMode", 0x50, 0x4},
        {"Tvers", 0x50, 0xA}, {"Comment", 0x10, 0xA}, {"Codec", 0x50, 0x4},
        {"DpkItoc", 0x50, 0x4}, {"EnableTocCrc", 0x50, 0x2}, {"EnableFileCrc", 0x50, 0x2},
        {"CrcMode", 0x50, 0x4}, {"CrcTable", 0x50, 0xB}
    };

    StringPool sp;
    uint32_t tname = sp.add("CpkHeader");
    std::vector<uint8_t> schema;
    for (const auto& c : kCols) {
        schema.push_back(uint8_t(c.storage | c.type));
        put_be32(schema, sp.add(c.name));
    }
    uint32_t tvers_str = sp.add("CPKMC2.50.01, DLL3.30.01");

    std::vector<uint8_t> row;
    put_be64(row, 1);                // UpdateDateTime
    put_be64(row, content_off);      // ContentOffset
    put_be64(row, content_size);     // ContentSize
    put_be64(row, toc_off);          // TocOffset
    put_be64(row, toc_size);         // TocSize
    put_be64(row, etoc_off);         // EtocOffset
    put_be64(row, etoc_size);        // EtocSize
    put_be64(row, enabled_packed);   // EnabledPackedSize
    put_be64(row, enabled_data);     // EnabledDataSize
    put_be32(row, file_count);       // Files
    put_be32(row, 0);                // Groups
    put_be32(row, 0);                // Attrs
    put_be16(row, 7);                // Version
    put_be16(row, 14);               // Revision
    put_be16(row, 512);              // Align
    put_be16(row, 1);                // Sorted
    put_be16(row, 1);                // EnableFileName
    put_be32(row, 1);                // CpkMode (1 = Filename TOC)
    put_be32(row, tvers_str);        // Tvers
    put_be32(row, 0);                // Codec
    put_be32(row, 0);                // DpkItoc
    put_be16(row, 0);                // EnableTocCrc
    put_be16(row, 0);                // EnableFileCrc
    put_be32(row, 0);                // CrcMode
    put_be32(row, 0);                // CrcTable offset
    put_be32(row, 0);                // CrcTable size

    uint16_t rows_rel = uint16_t(24 + schema.size());
    uint32_t str_rel = uint32_t(rows_rel + row.size());
    uint32_t data_rel = uint32_t(align_up(str_rel + sp.bytes().size(), 8));

    std::vector<uint8_t> out;
    out.insert(out.end(), {'@', 'U', 'T', 'F'});
    put_be32(out, data_rel);
    put_be16(out, 0);
    put_be16(out, rows_rel);
    put_be32(out, str_rel);
    put_be32(out, data_rel);
    put_be32(out, tname);
    put_be16(out, 44);
    put_be16(out, uint16_t(row.size()));
    put_be32(out, 1);
    out.insert(out.end(), schema.begin(), schema.end());
    out.insert(out.end(), row.begin(), row.end());
    out.insert(out.end(), sp.bytes().begin(), sp.bytes().end());
    out.resize(8 + data_rel, 0);
    return out;
}

struct TocRowSpec {
    std::string dir;
    std::string file;
    uint32_t comp_size = 0;
    uint32_t extract_size = 0;
    uint64_t rel_offset = 0;  // Relative to TocOffset (0x800)
    uint32_t id = 0;
};

std::vector<uint8_t> build_toc_utf(const std::vector<TocRowSpec>& rows) {
    struct TCol { const char* name; uint8_t storage; uint8_t type; };
    static const TCol kCols[7] = {
        {"DirName", 0x50, 0xA}, {"FileName", 0x50, 0xA},
        {"FileSize", 0x50, 0x4}, {"ExtractSize", 0x50, 0x4},
        {"FileOffset", 0x50, 0x6}, {"ID", 0x50, 0x4},
        {"UserString", 0x10, 0xA}
    };

    StringPool sp;
    uint32_t tname = sp.add("CpkTocInfo");
    std::vector<uint8_t> schema;
    for (const auto& c : kCols) {
        schema.push_back(uint8_t(c.storage | c.type));
        put_be32(schema, sp.add(c.name));
    }

    std::vector<uint8_t> row_bytes;
    row_bytes.reserve(rows.size() * 28);
    for (const auto& r : rows) {
        uint32_t d_off = sp.add(r.dir);
        uint32_t f_off = sp.add(r.file);
        put_be32(row_bytes, d_off);
        put_be32(row_bytes, f_off);
        put_be32(row_bytes, r.comp_size);
        put_be32(row_bytes, r.extract_size);
        put_be64(row_bytes, r.rel_offset);
        put_be32(row_bytes, r.id);
    }

    uint16_t rows_rel = uint16_t(24 + schema.size());
    uint32_t str_rel = uint32_t(rows_rel + row_bytes.size());
    uint32_t data_rel = uint32_t(align_up(str_rel + sp.bytes().size(), 8));

    std::vector<uint8_t> out;
    out.reserve(8 + data_rel);
    out.insert(out.end(), {'@', 'U', 'T', 'F'});
    put_be32(out, data_rel);
    put_be16(out, 0);
    put_be16(out, rows_rel);
    put_be32(out, str_rel);
    put_be32(out, data_rel);
    put_be32(out, tname);
    put_be16(out, 7);
    put_be16(out, 28);
    put_be32(out, uint32_t(rows.size()));
    out.insert(out.end(), schema.begin(), schema.end());
    out.insert(out.end(), row_bytes.begin(), row_bytes.end());
    out.insert(out.end(), sp.bytes().begin(), sp.bytes().end());
    out.resize(8 + data_rel, 0);
    return out;
}

std::vector<uint8_t> build_etoc_utf(uint32_t file_count) {
    StringPool sp;
    uint32_t tname = sp.add("CpkEtocInfo");
    std::vector<uint8_t> schema;
    schema.push_back(0x56);
    put_be32(schema, sp.add("UpdateDateTime"));
    schema.push_back(0x5A);
    put_be32(schema, sp.add("LocalDir"));
    uint32_t empty_str = sp.add("");

    uint32_t nrows = file_count + 1;
    std::vector<uint8_t> row_bytes;
    row_bytes.reserve(size_t(nrows) * 12);
    for (uint32_t i = 0; i < nrows; i++) {
        put_be64(row_bytes, 0);
        put_be32(row_bytes, empty_str);
    }

    uint16_t rows_rel = uint16_t(24 + schema.size());
    uint32_t str_rel = uint32_t(rows_rel + row_bytes.size());
    uint32_t data_rel = uint32_t(align_up(str_rel + sp.bytes().size(), 8));

    std::vector<uint8_t> out;
    out.insert(out.end(), {'@', 'U', 'T', 'F'});
    put_be32(out, data_rel);
    put_be16(out, 0);
    put_be16(out, rows_rel);
    put_be32(out, str_rel);
    put_be32(out, data_rel);
    put_be32(out, tname);
    put_be16(out, 2);
    put_be16(out, 12);
    put_be32(out, nrows);
    out.insert(out.end(), schema.begin(), schema.end());
    out.insert(out.end(), row_bytes.begin(), row_bytes.end());
    out.insert(out.end(), sp.bytes().begin(), sp.bytes().end());
    out.resize(8 + data_rel, 0);
    return out;
}

}  // namespace

bool map_loose_cpk_path(const std::string& rel_slash_path, bool under_explicit_cpk_bind,
                        std::string& out_dir, std::string& out_file) {
    auto parts = split_slash(rel_slash_path);
    if (parts.empty()) return false;
    for (const auto& seg : parts) {
        if (seg == "." || seg == "..") return false;
    }

    std::string file_up = to_upper_ascii(parts.back());
    if (parts.size() == 1 && is_metadata_filename(file_up)) return false;
    if (file_up == ".DS_STORE" || file_up == "THUMBS.DB" || file_up == "DESKTOP.INI") return false;

    std::vector<std::string> up_parts;
    up_parts.reserve(parts.size());
    for (const auto& s : parts) up_parts.push_back(to_upper_ascii(s));

    // Strip leading archive container names if present (e.g. ALL_USEU.CPK/BASE/...)
    if (up_parts.size() >= 2 && is_cpk_archive_dir_name(up_parts[0])) {
        up_parts.erase(up_parts.begin());
    }
    if (up_parts.empty()) return false;

    // Determine CRI root directory: if already prefixed by a known CPK root (PATCH1, BASE, EN, SOUND_E, ...),
    // preserve that exact root; otherwise map under PATCH1/ (priority #1 universal override in P5R).
    if (!is_cpk_bind_root(up_parts[0])) {
        if (!under_explicit_cpk_bind && (up_parts.size() < 2 || !is_p5r_asset_dir(up_parts[0]))) {
            return false;
        }
        up_parts.insert(up_parts.begin(), "PATCH1");
    }

    if (up_parts.size() < 2) return false;
    out_file = up_parts.back();
    out_dir.clear();
    for (size_t i = 0; i + 1 < up_parts.size(); i++) {
        if (i > 0) out_dir.push_back('/');
        out_dir += up_parts[i];
    }
    return true;
}

std::vector<ModEntry> scan_all_mods(const fs::path& data_root) {
    std::error_code ec;
    fs::path mods_root = data_root / "mods";
    if (!fs::is_directory(mods_root, ec)) return {};

    // Discover all mod directories on disk
    std::map<std::string, fs::path> on_disk;
    for (const auto& e : fs::directory_iterator(mods_root, ec)) {
        if (!e.is_directory(ec)) continue;
        std::string name = to_utf8(e.path().filename());
        if (name.empty() || name[0] == '.') continue;
        std::string lo = to_lower_ascii(name);
        if (lo == "romfs" || lo == "exefs" || lo == "exefs_patches") continue;
        on_disk[name] = e.path();
    }
    if (on_disk.empty()) return {};

    // Read <data_root>/mods/mods.txt (line format: "1|FolderName" or "0|FolderName", top = highest priority #1)
    std::vector<ModEntry> ordered;
    std::set<std::string> seen;
    fs::path manifest = mods_root / "mods.txt";
    if (fs::is_regular_file(manifest, ec)) {
        std::ifstream f(manifest);
        std::string line;
        while (std::getline(f, line)) {
            line = trim(line);
            if (line.empty() || line[0] == '#') continue;
            auto sep = line.find('|');
            if (sep == std::string::npos) sep = line.find('\t');
            if (sep == std::string::npos) continue;
            std::string flag = trim(line.substr(0, sep));
            std::string id = trim(line.substr(sep + 1));
            auto it = on_disk.find(id);
            if (it == on_disk.end() || !seen.insert(id).second) continue;
            ModEntry m;
            m.id = id;
            m.dir = it->second;
            m.enabled = (flag == "1" || to_lower_ascii(flag) == "true" || flag == "+");
            scan_single_mod(m);
            ordered.push_back(std::move(m));
        }
    }

    // Append any newly added mod folders not yet listed in mods.txt
    for (const auto& [id, dir] : on_disk) {
        if (!seen.insert(id).second) continue;
        ModEntry m;
        m.id = id;
        m.dir = dir;
        m.enabled = (id[0] != '_');
        scan_single_mod(m);
        ordered.push_back(std::move(m));
    }

    return ordered;
}

void write_loaded_state(const fs::path& data_root,
                        const std::vector<ModEntry>& mods_high_to_low,
                        size_t active_cpk_overrides,
                        size_t applied_exefs_patches) {
    std::error_code ec;
    fs::path mods_root = data_root / "mods";
    if (!fs::is_directory(mods_root, ec)) return;

    size_t enabled_cnt = 0;
    for (const auto& m : mods_high_to_low) {
        if (m.enabled) enabled_cnt++;
    }

    fs::path out_path = mods_root / ".loaded.tsv";
    std::ofstream out(out_path, std::ios::binary | std::ios::trunc);
    if (!out) return;
    out << "timestamp=" << long(std::time(nullptr))
        << "\ttotal=" << mods_high_to_low.size()
        << "\tenabled=" << enabled_cnt
        << "\tcpk_overrides=" << active_cpk_overrides
        << "\texefs_applied=" << applied_exefs_patches << "\n";
    for (const auto& m : mods_high_to_low) {
        out << m.id << "\t" << (m.enabled ? 1 : 0)
            << "\t" << (m.loose_cpk_files.size() + m.mod_cpks.size())
            << "\t" << m.romfs_roots.size()
            << "\t" << m.exefs_patches.size() << "\n";
    }
}

VirtualCpk::~VirtualCpk() = default;

std::shared_ptr<VirtualCpk> VirtualCpk::build(const BaseCpkSource* base_patch1,
                                              const std::vector<LooseFile>& loose_low_to_high,
                                              std::string& error,
                                              const std::vector<fs::path>& extra_cpks_low_to_high) {
    if (loose_low_to_high.empty() && extra_cpks_low_to_high.empty()) return nullptr;

    struct MergedItem {
        std::string dir;
        std::string file;
        std::string full_key;
        bool is_loose = false;
        uint32_t comp_size = 0;
        uint32_t extract_size = 0;
        uint64_t base_abs_off = 0;
        std::string host_path;
    };

    std::map<std::string, MergedItem> merged;

    if (base_patch1 && base_patch1->size > 0 && base_patch1->read) {
        std::vector<BaseTocEntry> base_entries;
        if (parse_base_cpk_entries(*base_patch1, base_entries)) {
            for (auto& b : base_entries) {
                std::string full = b.dir.empty() ? b.file : (b.dir + "/" + b.file);
                merged[full] = {b.dir, b.file, full, false, b.comp_size, b.extract_size, b.abs_offset, {}};
            }
        }
    }

    size_t loose_applied = 0;
    for (const auto& cpk_path : extra_cpks_low_to_high) {
        std::error_code ec;
        if (!fs::is_regular_file(cpk_path, ec)) continue;
        std::string host_p = to_utf8(cpk_path);
        uint64_t cpk_sz = uint64_t(fs::file_size(cpk_path, ec));
        if (ec || cpk_sz < 0x820) continue;
        BaseCpkSource src;
        src.size = cpk_sz;
        src.read = [host_p](uint64_t off, void* dst, uint64_t len) -> uint64_t {
            FILE* f = std::fopen(host_p.c_str(), "rb");
            if (!f) return 0;
            std::fseek(f, 0, SEEK_END);
            std::fseek(f, long(off), SEEK_SET);
            size_t r = std::fread(dst, 1, static_cast<size_t>(len), f);
            std::fclose(f);
            return uint64_t(r);
        };
#if !defined(_WIN32)
        src.read = [host_p](uint64_t off, void* dst, uint64_t len) -> uint64_t {
            int fd = ::open(host_p.c_str(), O_RDONLY | O_CLOEXEC);
            if (fd < 0) return 0;
            uint8_t* out = static_cast<uint8_t*>(dst);
            uint64_t done = 0;
            while (done < len) {
                ssize_t r = ::pread(fd, out + done, static_cast<size_t>(len - done), static_cast<off_t>(off + done));
                if (r <= 0) break;
                done += uint64_t(r);
            }
            ::close(fd);
            return done;
        };
#endif
        std::vector<BaseTocEntry> cpk_entries;
        if (parse_base_cpk_entries(src, cpk_entries)) {
            for (const auto& b : cpk_entries) {
                std::string dir = b.dir;
                if (dir.empty()) {
                    dir = "PATCH1";
                } else {
                    auto slash = dir.find('/');
                    std::string first = slash == std::string::npos ? dir : dir.substr(0, slash);
                    if (!is_cpk_bind_root(first)) dir = "PATCH1/" + dir;
                }
                std::string full = dir + "/" + b.file;
                auto it = merged.find(full);
                if (it == merged.end() || !it->second.is_loose) loose_applied++;
                merged[full] = {dir, b.file, full, true, b.comp_size, b.extract_size, b.abs_offset, host_p};
            }
        }
    }

    for (const auto& lf : loose_low_to_high) {
        if (lf.size > 0xFFFFFFFFull) {
            error = "loose CPK file exceeds 4 GiB limit: " + to_utf8(lf.host_path);
            return nullptr;
        }
        std::string full = lf.cpk_dir.empty() ? lf.cpk_file : (lf.cpk_dir + "/" + lf.cpk_file);
        auto it = merged.find(full);
        if (it == merged.end() || !it->second.is_loose) loose_applied++;
        uint32_t sz32 = uint32_t(lf.size);
        merged[full] = {lf.cpk_dir, lf.cpk_file, full, true, sz32, sz32, 0, to_utf8(lf.host_path)};
    }

    // std::map<std::string, MergedItem> is already strictly sorted in unsigned ASCII byte order of full_key
    // ("DIR/FILE")! Verify std::string comparison uses unsigned char ordering just in case char is signed:
    std::vector<MergedItem> sorted_items;
    sorted_items.reserve(merged.size());
    for (auto& [k, v] : merged) sorted_items.push_back(std::move(v));
    std::sort(sorted_items.begin(), sorted_items.end(), [](const MergedItem& a, const MergedItem& b) {
        const size_t n = std::min(a.full_key.size(), b.full_key.size());
        int cmp = std::memcmp(a.full_key.data(), b.full_key.data(), n);
        return cmp != 0 ? (cmp < 0) : (a.full_key.size() < b.full_key.size());
    });

    constexpr uint64_t kTocOffset = 0x800;
    // Build dummy TOC first to measure exact TOC size (sizes/offsets are fixed-width columns so TOC byte length is invariant!)
    std::vector<TocRowSpec> specs(sorted_items.size());
    for (size_t i = 0; i < sorted_items.size(); i++) {
        specs[i].dir = sorted_items[i].dir;
        specs[i].file = sorted_items[i].file;
        specs[i].comp_size = sorted_items[i].comp_size;
        specs[i].extract_size = sorted_items[i].extract_size;
        specs[i].rel_offset = 0;
        specs[i].id = uint32_t(i);
    }
    std::vector<uint8_t> dummy_toc = build_toc_utf(specs);
    const uint64_t toc_chunk_size = 16 + uint64_t(dummy_toc.size());
    const uint64_t content_offset = align_up(kTocOffset + toc_chunk_size, 0x800);

    auto vcpk = std::make_shared<VirtualCpk>();
    if (base_patch1) vcpk->base_ = *base_patch1;
    vcpk->entry_count_ = sorted_items.size();
    vcpk->loose_count_ = loose_applied;

    uint64_t cursor = content_offset;
    uint64_t enabled_packed = 0, enabled_data = 0;
    for (size_t i = 0; i < sorted_items.size(); i++) {
        const auto& item = sorted_items[i];
        cursor = align_up(cursor, 512);
        specs[i].rel_offset = cursor - kTocOffset;
        enabled_packed += item.comp_size;
        enabled_data += item.extract_size;

        if (item.comp_size > 0) {
            Span sp;
            sp.start = cursor;
            sp.size = item.comp_size;
            if (item.is_loose) {
                sp.kind = SpanKind::HostLooseFile;
                sp.src_offset = item.base_abs_off;
                sp.host_path = item.host_path;
            } else {
                sp.kind = SpanKind::BaseCpk;
                sp.src_offset = item.base_abs_off;
            }
            vcpk->spans_.push_back(std::move(sp));
        }
        cursor = align_up(cursor + item.comp_size, 512);
    }

    const uint64_t etoc_offset = align_up(std::max(cursor, content_offset + 512), 0x800);
    const uint64_t content_size = etoc_offset - content_offset;

    std::vector<uint8_t> toc_utf = build_toc_utf(specs);
    std::vector<uint8_t> etoc_utf = build_etoc_utf(uint32_t(sorted_items.size()));
    const uint64_t etoc_chunk_size = 16 + uint64_t(etoc_utf.size());

    std::vector<uint8_t> hdr_utf = build_cpk_header_utf(
        content_offset, content_size, kTocOffset, toc_chunk_size,
        etoc_offset, etoc_chunk_size, enabled_packed, enabled_data,
        uint32_t(sorted_items.size()));

    vcpk->header_and_toc_.reserve(static_cast<size_t>(content_offset));
    wrap_cri_chunk("CPK ", hdr_utf, vcpk->header_and_toc_);
    if (vcpk->header_and_toc_.size() > kTocOffset) {
        error = "CPK header exceeded 0x800 bytes";
        return nullptr;
    }
    vcpk->header_and_toc_.resize(static_cast<size_t>(kTocOffset), 0);
    wrap_cri_chunk("TOC ", toc_utf, vcpk->header_and_toc_);
    vcpk->header_and_toc_.resize(static_cast<size_t>(content_offset), 0);

    wrap_cri_chunk("ETOC", etoc_utf, vcpk->etoc_block_);

    // Insert memory spans for header+TOC and ETOC and sort all spans by start offset for O(log N) reads.
    vcpk->spans_.insert(vcpk->spans_.begin(), Span{0, vcpk->header_and_toc_.size(), SpanKind::MemoryHeader, 0, {}});
    vcpk->spans_.push_back(Span{etoc_offset, vcpk->etoc_block_.size(), SpanKind::MemoryEtoc, 0, {}});
    std::sort(vcpk->spans_.begin(), vcpk->spans_.end(),
              [](const Span& a, const Span& b) { return a.start < b.start; });

    vcpk->total_size_ = etoc_offset + vcpk->etoc_block_.size();
    return vcpk;
}

uint64_t VirtualCpk::read_host_file(const std::string& path, uint64_t off, void* dst, uint64_t len) const {
#if !defined(_WIN32)
    std::shared_ptr<int> holder;
    {
        std::lock_guard lk(fd_lock_);
        uint64_t tick = ++fd_clock_;
        for (auto& c : fd_cache_) {
            if (c.path == path && c.fd_holder && *c.fd_holder >= 0) {
                c.last_use = tick;
                holder = c.fd_holder;
                break;
            }
        }
        if (!holder) {
            int raw_fd = ::open(path.c_str(), O_RDONLY | O_CLOEXEC);
            if (raw_fd < 0) return 0;
            holder = std::shared_ptr<int>(new int(raw_fd), [](int* p) {
                if (p && *p >= 0) ::close(*p);
                delete p;
            });
            if (fd_cache_.size() < 16) {
                fd_cache_.push_back({path, holder, tick});
            } else {
                auto oldest = std::min_element(fd_cache_.begin(), fd_cache_.end(),
                                               [](const CachedFd& a, const CachedFd& b) { return a.last_use < b.last_use; });
                *oldest = {path, holder, tick};
            }
        }
    }
    uint8_t* out = static_cast<uint8_t*>(dst);
    uint64_t done = 0;
    while (done < len) {
        ssize_t r = ::pread(*holder, out + done, static_cast<size_t>(len - done), static_cast<off_t>(off + done));
        if (r <= 0) break;
        done += uint64_t(r);
    }
    return done;
#else
    FILE* f = _wfopen(fs::u8path(path).c_str(), L"rb");
    if (!f) return 0;
    _fseeki64(f, static_cast<int64_t>(off), SEEK_SET);
    size_t r = std::fread(dst, 1, static_cast<size_t>(len), f);
    std::fclose(f);
    return uint64_t(r);
#endif
}

uint64_t VirtualCpk::read(uint64_t offset, void* dst, uint64_t len) const {
    if (offset >= total_size_ || len == 0) return 0;
    uint64_t end = std::min(total_size_, offset + len);
    uint64_t total_len = end - offset;
    uint8_t* out = static_cast<uint8_t*>(dst);
    // Unmapped alignment padding gaps read as 0, matching CRI's 512-byte zero-padded CPK blocks.
    std::memset(out, 0, static_cast<size_t>(total_len));

    auto it = std::upper_bound(spans_.begin(), spans_.end(), offset,
                               [](uint64_t pos, const Span& s) { return pos < s.start; });
    if (it != spans_.begin()) --it;

    for (; it != spans_.end() && it->start < end; ++it) {
        uint64_t s_end = it->start + it->size;
        if (s_end <= offset) continue;
        uint64_t seg_start = std::max(offset, it->start);
        uint64_t seg_end = std::min(end, s_end);
        uint64_t seg_len = seg_end - seg_start;
        uint64_t rel = seg_start - it->start;
        uint8_t* target = out + (seg_start - offset);

        switch (it->kind) {
            case SpanKind::MemoryHeader:
                std::memcpy(target, header_and_toc_.data() + rel, static_cast<size_t>(seg_len));
                break;
            case SpanKind::MemoryEtoc:
                std::memcpy(target, etoc_block_.data() + rel, static_cast<size_t>(seg_len));
                break;
            case SpanKind::BaseCpk:
                if (base_.read) base_.read(it->src_offset + rel, target, seg_len);
                break;
            case SpanKind::HostLooseFile:
                read_host_file(it->host_path, it->src_offset + rel, target, seg_len);
                break;
        }
    }
    return total_len;
}

}  // namespace nx::modloader
