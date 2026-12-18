package git.imnathanzero.royalerecomp

import java.io.BufferedReader
import java.io.File
import java.io.FileOutputStream
import java.io.FileReader
import java.io.FileWriter
import java.io.IOException
import java.io.InputStream
import java.util.Locale
import java.util.zip.ZipInputStream

/**
 * Discovers, inspects, orders, enables/disables, and imports mod packages under
 * Internal storage/RoyaleRecomp/mods/, sharing the exact mods/mods.txt manifest
 * and mods/.loaded.tsv runtime report format with runtime/src/modloader.cpp.
 */
object ModManager {

    private val CPK_BIND_ROOTS = setOf(
        "PATCH1", "BASE",
        "EN", "FR", "DE", "IT", "ES",
        "JA", "JP", "KO", "KR", "ZH", "CHS", "CHT", "CH",
        "MOVIE_JE", "MOVIE_J", "SOUND_E", "SOUND_J"
    )

    private val CPK_ARCHIVE_DIRS = setOf(
        "ALL_USEU.CPK", "ALL_USEU",
        "ALL_JP.CPK", "ALL_JP",
        "ALL_ASIA.CPK", "ALL_ASIA",
        "ALL.CPK", "ALL",
        "PATCH1.CPK"
    )

    private val P5R_ASSET_DIRS = setOf(
        "BATTLE", "BTL", "BUSTUP", "BUTTON", "CALENDAR", "CAMERA", "CAMP",
        "COMBINE", "COMMUNITY", "CUTIN", "DEVICE", "EFFECT", "ENV", "EVENT",
        "EVENT_DATA", "EVTCMR", "FACILITY", "FIELD", "FLSBACK", "FONT", "FTD",
        "GAME", "IMAGE", "INIT", "LICENSE", "MESSAGE", "MSG", "MINIGAME",
        "MISC", "MISSION", "MODEL", "MOVIE", "MYPALACE", "NETWORK", "RESIDENT",
        "RESOURCE", "SAMPLE", "SCHEDULER", "SCRIPT", "SHADER", "SOUND",
        "SPLINE", "SPR", "STAFF_ROLL", "SWORDTRACK", "TEX", "TITLE", "TUTORIAL", "UI"
    )

    private val METADATA_FILES = setOf(
        "PACKAGE.XML", "MODCONFIG.JSON", "PREVIEW.PNG", "PREVIEW.JPG", "PREVIEW.JPEG",
        "PREVIEW.WEBP", "ICON.PNG", "README.MD", "README.TXT", "CHANGELOG.MD",
        "LICENSE", "LICENSE.TXT", ".DS_STORE", "THUMBS.DB", "DESKTOP.INI", "CONFIG.YAML"
    )

    private const val MAX_ZIP_BYTES = 2L shl 30 // 2 GiB safety bound

    data class ModItem(
        val id: String,
        val displayName: String,
        val author: String,
        val version: String,
        val enabled: Boolean,
        val looseCpkFiles: Int,
        val romfsFiles: Int,
        val exefsPatches: Int,
        val verifiedLoadedLastRun: Boolean,
        val conflictCount: Int = 0
    ) {
        val totalModFiles: Int get() = looseCpkFiles + romfsFiles + exefsPatches

        fun summaryLine(): String {
            val parts = ArrayList<String>(4)
            if (looseCpkFiles > 0) {
                parts.add(if (looseCpkFiles == 1) "1 Aemulus CPK file" else "$looseCpkFiles Aemulus CPK files")
            }
            if (romfsFiles > 0) {
                parts.add(if (romfsFiles == 1) "1 RomFS file" else "$romfsFiles RomFS files")
            }
            if (exefsPatches > 0) {
                parts.add(if (exefsPatches == 1) "1 ExeFS patch" else "$exefsPatches ExeFS patches")
            }
            if (parts.isEmpty()) {
                parts.add("No recognized P5R files found")
            }
            return parts.joinToString(" · ")
        }

        fun metaLine(): String? {
            val bits = ArrayList<String>(3)
            if (author.isNotBlank()) bits.add("by $author")
            if (version.isNotBlank()) bits.add("v$version")
            if (displayName != id) bits.add(id)
            return if (bits.isEmpty()) null else bits.joinToString(" · ")
        }
    }

    data class LoadedRuntimeReport(
        val timestampSec: Long,
        val enabledModsCount: Int,
        val activeCpkOverrides: Int,
        val loadedIds: Set<String>
    )

    data class ScanSnapshot(
        val mods: List<ModItem>,
        val lastRun: LoadedRuntimeReport?,
        val manifestModifiedAfterRun: Boolean
    )

    fun modsDir(dataRoot: File = Launcher.dataDir()): File = File(dataRoot, "mods")

    fun manifestFile(dataRoot: File = Launcher.dataDir()): File = File(modsDir(dataRoot), "mods.txt")

    fun loadedStateFile(dataRoot: File = Launcher.dataDir()): File = File(modsDir(dataRoot), ".loaded.tsv")

    fun scan(dataRoot: File = Launcher.dataDir()): ScanSnapshot {
        val root = modsDir(dataRoot)
        val lastRun = readLoadedReport(loadedStateFile(dataRoot))
        val manifest = manifestFile(dataRoot)
        val modifiedAfter = lastRun != null && manifest.isFile && (manifest.lastModified() / 1000L) > lastRun.timestampSec

        if (!root.isDirectory) {
            return ScanSnapshot(emptyList(), lastRun, modifiedAfter)
        }

        val onDisk = LinkedHashMap<String, File>()
        root.listFiles()
            ?.filter { it.isDirectory && !it.name.startsWith(".") }
            ?.filter {
                val lo = it.name.lowercase(Locale.ROOT)
                lo != "romfs" && lo != "exefs" && lo != "exefs_patches"
            }
            ?.sortedBy { it.name }
            ?.forEach { onDisk[it.name] = it }

        if (onDisk.isEmpty()) {
            return ScanSnapshot(emptyList(), lastRun, modifiedAfter)
        }

        val orderedPrefs = readManifestEntries(manifest)
        val seen = HashSet<String>()
        val items = ArrayList<ModItem>(onDisk.size)

        for ((id, enabled) in orderedPrefs) {
            val dir = onDisk[id] ?: continue
            if (!seen.add(id)) continue
            items.add(inspectPackage(id, dir, enabled, lastRun?.loadedIds?.contains(id) == true))
        }

        for ((id, dir) in onDisk) {
            if (!seen.add(id)) continue
            val defaultEnabled = !id.startsWith("_")
            items.add(inspectPackage(id, dir, defaultEnabled, lastRun?.loadedIds?.contains(id) == true))
        }

        val withConflicts = applyConflicts(items, onDisk)
        return ScanSnapshot(withConflicts, lastRun, modifiedAfter)
    }

    private fun applyConflicts(items: List<ModItem>, onDisk: Map<String, File>): List<ModItem> {
        val enabledItems = items.filter { it.enabled && it.totalModFiles > 0 }
        if (enabledItems.size < 2) return items
        val modPaths = HashMap<String, Set<String>>(enabledItems.size)
        val pathRefCount = HashMap<String, Int>()
        for (m in enabledItems) {
            val dir = onDisk[m.id] ?: continue
            val paths = collectNormalizedModPaths(dir)
            modPaths[m.id] = paths
            for (p in paths) {
                pathRefCount[p] = (pathRefCount[p] ?: 0) + 1
            }
        }
        return items.map { m ->
            if (!m.enabled) m
            else {
                val paths = modPaths[m.id] ?: emptySet()
                val conflicts = paths.count { (pathRefCount[it] ?: 0) > 1 }
                if (conflicts == m.conflictCount) m else m.copy(conflictCount = conflicts)
            }
        }
    }

    private fun collectNormalizedModPaths(modDir: File): Set<String> {
        val out = HashSet<String>()
        fun addRelTree(base: File, prefix: String) {
            val stack = ArrayDeque<Pair<File, String>>()
            stack.add(base to prefix)
            while (stack.isNotEmpty()) {
                val (cur, pfx) = stack.removeLast()
                for (f in (cur.listFiles() ?: emptyArray())) {
                    if (f.name.startsWith(".")) continue
                    val next = if (pfx.isEmpty()) f.name.uppercase(Locale.ROOT) else "$pfx/${f.name.uppercase(Locale.ROOT)}"
                    if (f.isDirectory) {
                        stack.add(f to next)
                    } else if (f.isFile && !METADATA_FILES.contains(f.name.uppercase(Locale.ROOT))) {
                        out.add(next)
                    }
                }
            }
        }
        for (child in (modDir.listFiles() ?: emptyArray())) {
            if (!child.isDirectory || child.name.startsWith(".")) continue
            val lo = child.name.lowercase(Locale.ROOT)
            val up = child.name.uppercase(Locale.ROOT)
            when {
                lo == "p5r" -> {
                    val bind = File(child, "bind")
                    if (bind.isDirectory) addRelTree(bind, "")
                }
                lo == "romfs" -> {
                    for (rk in (child.listFiles() ?: emptyArray())) {
                        if (!rk.isDirectory || rk.name.startsWith(".")) continue
                        val rup = rk.name.uppercase(Locale.ROOT)
                        if (CPK_BIND_ROOTS.contains(rup) || P5R_ASSET_DIRS.contains(rup)) {
                            addRelTree(rk, rup)
                        }
                    }
                }
                CPK_BIND_ROOTS.contains(up) || P5R_ASSET_DIRS.contains(up) -> addRelTree(child, up)
            }
        }
        return out
    }

    fun readManifestEntries(manifest: File): List<Pair<String, Boolean>> {
        if (!manifest.canRead()) return emptyList()
        val out = ArrayList<Pair<String, Boolean>>()
        try {
            BufferedReader(FileReader(manifest)).use { br ->
                while (true) {
                    val raw = br.readLine() ?: break
                    val line = raw.trim()
                    if (line.isEmpty() || line.startsWith("#")) continue
                    var sep = line.indexOf('|')
                    if (sep < 0) sep = line.indexOf('\t')
                    if (sep <= 0) continue
                    val flag = line.substring(0, sep).trim().lowercase(Locale.ROOT)
                    val id = line.substring(sep + 1).trim()
                    if (id.isEmpty()) continue
                    val enabled = flag == "1" || flag == "true" || flag == "+"
                    out.add(id to enabled)
                }
            }
        } catch (_: Exception) {
        }
        return out
    }

    fun writeManifest(mods: List<ModItem>, dataRoot: File = Launcher.dataDir()): Boolean {
        val dir = modsDir(dataRoot)
        if (!dir.isDirectory && !dir.mkdirs()) return false
        val manifest = manifestFile(dataRoot)
        return try {
            FileWriter(manifest, false).use { w ->
                w.write("# RoyaleRecomp Modloader manifest (top = highest priority)\n")
                for (m in mods) {
                    w.write(if (m.enabled) "1|" else "0|")
                    w.write(m.id)
                    w.write("\n")
                }
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    fun setEnabled(mods: List<ModItem>, id: String, enabled: Boolean): List<ModItem> =
        mods.map { if (it.id == id) it.copy(enabled = enabled) else it }

    fun setAllEnabled(mods: List<ModItem>, enabled: Boolean): List<ModItem> =
        mods.map { it.copy(enabled = enabled) }

    fun movePriority(mods: List<ModItem>, index: Int, delta: Int): List<ModItem> {
        val target = index + delta
        if (index !in mods.indices || target !in mods.indices) return mods
        val copy = ArrayList(mods)
        val item = copy.removeAt(index)
        copy.add(target, item)
        return copy
    }

    fun deleteMod(id: String, dataRoot: File = Launcher.dataDir()): Boolean {
        if (id.isBlank() || id == "." || id == ".." || id.contains('/') || id.contains('\\')) {
            return false
        }
        val base = modsDir(dataRoot)
        val target = File(base, id)
        return try {
            val baseCanon = base.canonicalFile
            val targetCanon = target.canonicalFile
            if (targetCanon.parentFile != baseCanon || !targetCanon.isDirectory) {
                false
            } else {
                targetCanon.deleteRecursively()
            }
        } catch (_: Exception) {
            false
        }
    }

    fun readLoadedReport(file: File): LoadedRuntimeReport? {
        if (!file.canRead()) return null
        return try {
            BufferedReader(FileReader(file)).use { br ->
                val header = br.readLine()?.trim() ?: return null
                var ts = 0L
                var enabledCnt = 0
                var cpkCnt = 0
                for (part in header.split('\t')) {
                    val eq = part.indexOf('=')
                    if (eq <= 0) continue
                    val k = part.substring(0, eq)
                    val v = part.substring(eq + 1)
                    when (k) {
                        "timestamp" -> ts = v.toLongOrNull() ?: 0L
                        "enabled" -> enabledCnt = v.toIntOrNull() ?: 0
                        "cpk_overrides" -> cpkCnt = v.toIntOrNull() ?: 0
                    }
                }
                val loaded = LinkedHashSet<String>()
                while (true) {
                    val line = br.readLine()?.trim() ?: break
                    if (line.isEmpty()) continue
                    val cols = line.split('\t')
                    if (cols.size >= 2 && cols[1] == "1") {
                        loaded.add(cols[0])
                    }
                }
                LoadedRuntimeReport(ts, enabledCnt, cpkCnt, loaded)
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Extracts a mod ZIP archive into mods/<sanitizedZipBaseName>/ (flattening a single top-level wrapper
     * directory if the ZIP already wraps all contents in one folder).
     */
    fun importZip(inputFn: () -> InputStream?, zipDisplayName: String, dataRoot: File = Launcher.dataDir()): String {
        val entries = ArrayList<String>()
        var totalSize = 0L
        val firstStream = inputFn() ?: throw IOException("Cannot open the selected ZIP file.")
        ZipInputStream(firstStream).use { zis ->
            while (true) {
                val e = zis.nextEntry ?: break
                if (e.isDirectory) continue
                val norm = e.name.replace('\\', '/').trimStart('/')
                if (norm.isEmpty() || norm.startsWith("__MACOSX/") || norm.endsWith(".DS_Store")) continue
                if (norm.split('/').any { it == ".." }) throw IOException("ZIP archive contains unsafe relative paths.")
                entries.add(norm)
                if (e.size > 0) totalSize += e.size
                if (entries.size > 25000 || totalSize > MAX_ZIP_BYTES) {
                    throw IOException("ZIP archive is too large to import directly.")
                }
            }
        }
        if (entries.isEmpty()) throw IOException("The selected ZIP archive contains no files.")

        // Determine if all entries share a single top-level wrapper folder that is NOT itself a P5R asset/mod keyword.
        val firstSegs = entries.map { it.substringBefore('/', "") }.toSet()
        val singleRoot = if (firstSegs.size == 1) firstSegs.first() else ""
        val singleUp = singleRoot.uppercase(Locale.ROOT)
        val stripWrapper = singleRoot.isNotEmpty() &&
            entries.all { it.contains('/') } &&
            singleUp != "P5R" && singleUp != "BIND" &&
            singleUp != "CPK" && singleUp != "ROMFS" && singleUp != "EXEFS" &&
            singleUp != "EXEFS_PATCHES" && singleUp != "P5RESSENTIALS" &&
            singleUp != "P5RPC.MODLOADER" && singleUp != "APP_CONFIG" &&
            !CPK_BIND_ROOTS.contains(singleUp) &&
            !CPK_ARCHIVE_DIRS.contains(singleUp) &&
            !P5R_ASSET_DIRS.contains(singleUp)

        val rawName = if (stripWrapper) {
            singleRoot
        } else {
            zipDisplayName.removeSuffix(".zip").removeSuffix(".ZIP").trim()
        }
        val safeFolder = sanitizeModFolderName(rawName).ifEmpty { "ImportedMod" }
        val modsRoot = modsDir(dataRoot)
        if (!modsRoot.isDirectory && !modsRoot.mkdirs()) {
            throw IOException("Cannot create ${modsRoot.absolutePath}")
        }

        var destDir = File(modsRoot, safeFolder)
        var suffix = 2
        while (destDir.exists()) {
            destDir = File(modsRoot, "${safeFolder}_$suffix")
            suffix++
        }
        if (!destDir.mkdirs()) throw IOException("Cannot create mod folder ${destDir.name}")

        val buf = ByteArray(1 shl 16)
        val secondStream = inputFn() ?: throw IOException("Cannot reopen the selected ZIP file.")
        ZipInputStream(secondStream).use { zis ->
            while (true) {
                val e = zis.nextEntry ?: break
                if (e.isDirectory) continue
                val norm = e.name.replace('\\', '/').trimStart('/')
                if (norm.isEmpty() || norm.startsWith("__MACOSX/") || norm.endsWith(".DS_Store")) continue
                val rel = if (stripWrapper) norm.substringAfter('/') else norm
                if (rel.isEmpty() || rel.split('/').any { it == ".." }) continue
                val outFile = File(destDir, rel)
                val parent = outFile.parentFile
                if (parent != null && !parent.isDirectory && !parent.mkdirs()) {
                    throw IOException("Cannot create directory ${parent.name}")
                }
                FileOutputStream(outFile).use { fos ->
                    while (true) {
                        val n = zis.read(buf)
                        if (n <= 0) break
                        fos.write(buf, 0, n)
                    }
                }
            }
        }
        return destDir.name
    }

    private fun sanitizeModFolderName(raw: String): String {
        val cleaned = raw.replace(Regex("[\\\\/:*?\"<>|\\x00-\\x1F]"), "_").trim().trim('.')
        return if (cleaned.startsWith("_")) cleaned.trimStart('_').ifEmpty { "Mod" } else cleaned
    }

    private fun inspectPackage(id: String, dir: File, enabled: Boolean, verifiedLoaded: Boolean): ModItem {
        var displayName = id
        var author = ""
        var version = ""

        val topFiles = dir.listFiles() ?: emptyArray()
        for (f in topFiles) {
            if (!f.isFile) continue
            val lo = f.name.lowercase(Locale.ROOT)
            if (lo == "package.xml") {
                val text = readSmallText(f)
                extractXmlTag(text, "name")?.takeIf { it.isNotBlank() }?.let { displayName = it }
                extractXmlTag(text, "author")?.takeIf { it.isNotBlank() }?.let { author = it }
                extractXmlTag(text, "version")?.takeIf { it.isNotBlank() }?.let { version = it }
                break
            } else if (lo == "modconfig.json") {
                val text = readSmallText(f)
                extractJsonString(text, "ModName")?.takeIf { it.isNotBlank() }?.let { displayName = it }
                extractJsonString(text, "ModAuthor")?.takeIf { it.isNotBlank() }?.let { author = it }
                extractJsonString(text, "ModVersion")?.takeIf { it.isNotBlank() }?.let { version = it }
            }
        }

        var exefsCount = countExefsInDir(dir)
        var looseCpkCount = countCpkArchivesInDir(dir)
        var romfsCount = 0

        for (child in topFiles) {
            if (!child.isDirectory || child.name.startsWith(".")) continue
            val lo = child.name.lowercase(Locale.ROOT)
            val up = child.name.uppercase(Locale.ROOT)

            when {
                lo == "exefs" || lo == "exefs_patches" -> {
                    exefsCount += countExefsInDir(child)
                }
                lo == "p5r" -> {
                    val pKids = child.listFiles() ?: emptyArray()
                    for (pk in pKids) {
                        val plo = pk.name.lowercase(Locale.ROOT)
                        val pup = pk.name.uppercase(Locale.ROOT)
                        if (pk.isFile) {
                            if (plo.endsWith(".cpk")) looseCpkCount++
                            else if (plo.endsWith(".ips") || plo.endsWith(".pchtxt")) exefsCount++
                        } else if (pk.isDirectory && !pk.name.startsWith(".")) {
                            when {
                                plo == "bind" -> looseCpkCount += countLooseFilesRecursive(pk)
                                plo == "exefs" || plo == "exefs_patches" -> exefsCount += countExefsInDir(pk)
                                plo == "romfs" -> romfsCount += countRegularFilesRecursive(pk)
                                pup == "CPK" -> {
                                    for (ck in (pk.listFiles() ?: emptyArray())) {
                                        if (ck.isFile && ck.name.uppercase(Locale.ROOT).endsWith(".CPK")) romfsCount++
                                        else if (ck.isDirectory && !ck.name.startsWith(".")) looseCpkCount += countLooseFilesRecursive(ck)
                                    }
                                }
                                CPK_BIND_ROOTS.contains(pup) || P5R_ASSET_DIRS.contains(pup) -> {
                                    looseCpkCount += countLooseFilesRecursive(pk)
                                }
                            }
                        }
                    }
                }
                lo == "bind" -> {
                    looseCpkCount += countLooseFilesRecursive(child)
                }
                lo == "romfs" -> {
                    val rKids = child.listFiles() ?: emptyArray()
                    for (rk in rKids) {
                        val rup = rk.name.uppercase(Locale.ROOT)
                        if (rk.isDirectory && rup == "CPK") {
                            for (ck in (rk.listFiles() ?: emptyArray())) {
                                if (ck.isFile && ck.name.uppercase(Locale.ROOT).endsWith(".CPK")) {
                                    romfsCount++
                                } else if (ck.isDirectory && !ck.name.startsWith(".")) {
                                    looseCpkCount += countLooseFilesRecursive(ck)
                                }
                            }
                        } else if (rk.isDirectory && rk.name.equals("p5r", ignoreCase = true)) {
                            for (pk in (rk.listFiles() ?: emptyArray())) {
                                val plo = pk.name.lowercase(Locale.ROOT)
                                if (pk.isFile && plo.endsWith(".cpk")) looseCpkCount++
                                else if (pk.isDirectory && plo == "bind") looseCpkCount += countLooseFilesRecursive(pk)
                                else romfsCount += countRegularFilesRecursive(pk)
                            }
                        } else if (rk.isDirectory && (CPK_BIND_ROOTS.contains(rup) || P5R_ASSET_DIRS.contains(rup))) {
                            looseCpkCount += countLooseFilesRecursive(rk)
                        } else {
                            romfsCount += countRegularFilesRecursive(rk)
                        }
                    }
                }
                lo == "p5ressentials" || lo == "p5rpc.modloader" -> {
                    for (ek in (child.listFiles() ?: emptyArray())) {
                        if (ek.isDirectory && ek.name.equals("CPK", ignoreCase = true)) {
                            for (sub in (ek.listFiles() ?: emptyArray())) {
                                if (sub.isDirectory && !sub.name.startsWith(".")) {
                                    looseCpkCount += countLooseFilesRecursive(sub)
                                }
                            }
                        }
                    }
                }
                up == "CPK" -> {
                    for (ck in (child.listFiles() ?: emptyArray())) {
                        if (ck.isFile && ck.name.uppercase(Locale.ROOT).endsWith(".CPK")) {
                            romfsCount++
                        } else if (ck.isDirectory && !ck.name.startsWith(".")) {
                            looseCpkCount += countLooseFilesRecursive(ck)
                        }
                    }
                }
                lo == "app_config" -> {
                    romfsCount += countRegularFilesRecursive(child)
                }
                CPK_ARCHIVE_DIRS.contains(up) || CPK_BIND_ROOTS.contains(up) || P5R_ASSET_DIRS.contains(up) -> {
                    looseCpkCount += countLooseFilesRecursive(child)
                }
            }
        }

        return ModItem(
            id = id,
            displayName = displayName,
            author = author,
            version = version,
            enabled = enabled,
            looseCpkFiles = looseCpkCount,
            romfsFiles = romfsCount,
            exefsPatches = exefsCount,
            verifiedLoadedLastRun = verifiedLoaded
        )
    }

    private fun countExefsInDir(dir: File): Int =
        dir.listFiles()?.count {
            it.isFile && (it.name.endsWith(".ips", ignoreCase = true) || it.name.endsWith(".pchtxt", ignoreCase = true))
        } ?: 0

    private fun countCpkArchivesInDir(dir: File): Int =
        dir.listFiles()?.count {
            it.isFile && it.name.endsWith(".cpk", ignoreCase = true)
        } ?: 0

    private fun countRegularFilesRecursive(f: File): Int {
        if (f.isFile) {
            val up = f.name.uppercase(Locale.ROOT)
            return if (up == ".DS_STORE" || up == "THUMBS.DB" || up == "DESKTOP.INI") 0 else 1
        }
        if (!f.isDirectory || f.name.startsWith(".")) return 0
        var sum = 0
        for (k in (f.listFiles() ?: emptyArray())) sum += countRegularFilesRecursive(k)
        return sum
    }

    private fun countLooseFilesRecursive(dir: File): Int {
        var count = 0
        val stack = ArrayDeque<File>()
        stack.add(dir)
        while (stack.isNotEmpty()) {
            val cur = stack.removeLast()
            for (f in (cur.listFiles() ?: emptyArray())) {
                if (f.name.startsWith(".")) continue
                if (f.isDirectory) {
                    stack.add(f)
                } else if (f.isFile) {
                    val up = f.name.uppercase(Locale.ROOT)
                    if (!METADATA_FILES.contains(up)) count++
                }
            }
        }
        return count
    }

    private fun readSmallText(file: File): String = try {
        val max = minOf(file.length(), 65536L).toInt()
        val bytes = ByteArray(max)
        file.inputStream().use { it.read(bytes) }
        String(bytes, Charsets.UTF_8)
    } catch (_: Exception) {
        ""
    }

    internal fun extractXmlTag(xml: String, tag: String): String? {
        val lo = xml.lowercase(Locale.ROOT)
        val open = "<${tag.lowercase(Locale.ROOT)}>"
        val close = "</${tag.lowercase(Locale.ROOT)}>"
        val i1 = lo.indexOf(open)
        if (i1 < 0) return null
        val start = i1 + open.length
        val i2 = lo.indexOf(close, start)
        if (i2 < start) return null
        return xml.substring(start, i2).trim()
    }

    internal fun extractJsonString(json: String, key: String): String? {
        val needle = "\"$key\""
        val p0 = json.indexOf(needle)
        if (p0 < 0) return null
        val colon = json.indexOf(':', p0 + needle.length)
        if (colon < 0) return null
        val q1 = json.indexOf('"', colon + 1)
        if (q1 < 0) return null
        val sb = StringBuilder()
        var i = q1 + 1
        while (i < json.length) {
            val c = json[i]
            if (c == '\\' && i + 1 < json.length) {
                sb.append(json[i + 1])
                i += 2
            } else if (c == '"') {
                return sb.toString().trim()
            } else {
                sb.append(c)
                i++
            }
        }
        return null
    }
}
