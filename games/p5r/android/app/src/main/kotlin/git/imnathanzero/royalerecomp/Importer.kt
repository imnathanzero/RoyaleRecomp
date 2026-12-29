package git.imnathanzero.royalerecomp

/**
 * JNI bridge to libp5rimport.so (games/p5r/import/p5r_import_jni.cpp),
 * loaded primarily inside ImportService's isolated ":import" process.
 */
object Importer {
    init {
        System.loadLibrary("p5rimport")
    }

    @JvmStatic
    external fun run(
        nspFd: Int,
        nspName: String,
        keysPath: String,
        titleKeysPath: String,
        dataDir: String,
        workDir: String,
        jobs: Int
    ): Int

    @JvmStatic
    external fun installGame(
        nspFd: Int,
        nspName: String,
        updateFd: Int,
        updateName: String,
        keysPath: String,
        titleKeysPath: String,
        installDir: String,
        dataDir: String
    ): Int

    @JvmStatic
    external fun extractControl(
        nspFd: Int,
        nspName: String,
        keysPath: String,
        titleKeysPath: String,
        dataDir: String
    ): Boolean

    @JvmStatic
    external fun progress(): IntArray

    @JvmStatic
    external fun error(): String
}
