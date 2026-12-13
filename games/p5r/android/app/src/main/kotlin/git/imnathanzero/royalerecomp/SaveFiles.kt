package git.imnathanzero.royalerecomp

import android.content.ContentResolver
import android.net.Uri
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TreeSet
import java.util.regex.Pattern
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Imports and exports Switch save folders (DATA01..DATAnn and SYSTEM) under
 * Internal storage/RoyaleRecomp/user/save, backing up existing saves first.
 */
object SaveFiles {
    private val MARK = Pattern.compile("(?:^|/)(DATA\\d\\d|SYSTEM)/")
    private val SLOT = Pattern.compile("(?:^|/)DATA(\\d\\d)/")
    private const val MAX_BYTES = 256L shl 20

    class Result {
        var files: Int = 0
        val slots: TreeSet<String> = TreeSet()
        var backup: String? = null
    }

    fun saveDir(): File = File(Launcher.dataDir(), "user/save")

    private fun stamp(): String = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())

    private fun prefix(paths: List<String>): String? {
        var best: String? = null
        for (p in paths) {
            val m = MARK.matcher(p)
            if (m.find()) {
                val pre = p.substring(0, m.start(1))
                if (best == null || pre.length < best.length) best = pre
            }
        }
        return best
    }

    private fun target(path: String, prefix: String): String? {
        if (!path.startsWith(prefix)) return null
        val rel = path.substring(prefix.length)
        if (rel.isEmpty() || rel.startsWith("/") || rel.contains("..") || rel.contains("\\")) return null
        if (rel.startsWith("__MACOSX/") || rel.endsWith(".DS_Store")) return null
        return rel
    }

    private fun copy(input: InputStream, out: OutputStream) {
        val buf = ByteArray(1 shl 16)
        while (true) {
            val n = input.read(buf)
            if (n <= 0) break
            out.write(buf, 0, n)
        }
    }

    private fun copyTree(from: File, to: File) {
        if (from.isDirectory) {
            if (!to.isDirectory && !to.mkdirs()) throw IOException("cannot make $to")
            from.listFiles()?.forEach { copyTree(it, File(to, it.name)) }
        } else {
            FileInputStream(from).use { inp -> FileOutputStream(to).use { out -> copy(inp, out) } }
        }
    }

    private fun hasFiles(dir: File): Boolean {
        val kids = dir.listFiles() ?: return false
        return kids.any { it.isFile || hasFiles(it) }
    }

    private fun backup(): String? {
        val src = saveDir()
        if (!hasFiles(src)) return null
        val name = "save_backup_${stamp()}"
        copyTree(src, File(Launcher.dataDir(), "user/$name"))
        return name
    }

    private fun write(r: Result, rel: String, input: InputStream) {
        val out = File(saveDir(), rel)
        val dir = out.parentFile
        if (dir != null && !dir.isDirectory && !dir.mkdirs()) throw IOException("cannot make $dir")
        FileOutputStream(out).use { copy(input, it) }
        r.files++
        val m = SLOT.matcher(rel)
        if (m.find()) m.group(1)?.let { r.slots.add(it) }
    }

    fun importZip(cr: ContentResolver, uri: Uri): Result? {
        val names = mutableListOf<String>()
        var total = 0L
        ZipInputStream(cr.openInputStream(uri) ?: throw IOException("cannot open ZIP")).use { z ->
            while (true) {
                val e = z.nextEntry ?: break
                if (!e.isDirectory) {
                    names.add(e.name.replace('\\', '/'))
                    total += maxOf(0L, e.size)
                }
            }
        }
        val pre = prefix(names)
        if (pre == null || total > MAX_BYTES) return null
        val r = Result().apply { backup = backup() }
        ZipInputStream(cr.openInputStream(uri) ?: throw IOException("cannot open ZIP")).use { z ->
            while (true) {
                val e = z.nextEntry ?: break
                if (e.isDirectory) continue
                val rel = target(e.name.replace('\\', '/'), pre)
                if (rel != null) write(r, rel, z)
            }
        }
        return r
    }

    private fun listTree(cr: ContentResolver, tree: Uri, docId: String, path: String, out: MutableMap<String, Uri>) {
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, docId)
        val cols = arrayOf(Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME, Document.COLUMN_MIME_TYPE)
        cr.query(children, cols, null, null, null)?.use { c ->
            while (c.moveToNext()) {
                val id = c.getString(0)
                val name = c.getString(1)
                val mime = c.getString(2)
                if (Document.MIME_TYPE_DIR == mime) {
                    listTree(cr, tree, id, "$path$name/", out)
                } else {
                    out["$path$name"] = DocumentsContract.buildDocumentUriUsingTree(tree, id)
                }
                if (out.size > 4096) throw IOException("too many files: is this a save folder?")
            }
        } ?: throw IOException("cannot list the folder")
    }

    fun importTree(cr: ContentResolver, tree: Uri): Result? {
        val root = DocumentsContract.getTreeDocumentId(tree)
        var rootName = ""
        cr.query(
            DocumentsContract.buildDocumentUriUsingTree(tree, root),
            arrayOf(Document.COLUMN_DISPLAY_NAME),
            null,
            null,
            null
        )?.use { c ->
            if (c.moveToFirst()) rootName = c.getString(0) ?: ""
        }
        val files = LinkedHashMap<String, Uri>()
        listTree(cr, tree, root, "$rootName/", files)
        val pre = prefix(files.keys.toList()) ?: return null
        val r = Result().apply { backup = backup() }
        for ((k, v) in files) {
            val rel = target(k, pre) ?: continue
            cr.openInputStream(v)?.use { write(r, rel, it) }
        }
        return r
    }

    private fun zipTree(z: ZipOutputStream, dir: File, path: String) {
        dir.listFiles()?.forEach { k ->
            if (k.isDirectory) {
                zipTree(z, k, "$path${k.name}/")
            } else {
                z.putNextEntry(ZipEntry("$path${k.name}"))
                FileInputStream(k).use { copy(it, z) }
                z.closeEntry()
            }
        }
    }

    fun export(): File? {
        if (!hasFiles(saveDir())) return null
        val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        if (!dir.isDirectory && !dir.mkdirs()) throw IOException("cannot make $dir")
        val out = File(dir, "RoyaleRecomp-saves-${stamp()}.zip")
        ZipOutputStream(FileOutputStream(out)).use { zipTree(it, saveDir(), "save/") }
        return out
    }
}
