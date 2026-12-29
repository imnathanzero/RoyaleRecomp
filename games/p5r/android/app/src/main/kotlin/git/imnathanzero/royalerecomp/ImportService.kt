package git.imnathanzero.royalerecomp

import android.app.Service
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.os.Process
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Headless shader-translation worker running in its own ":import" process so
 * libspirvharness.so (NativeAOT) memory is fully reclaimed on completion or cancel.
 */
class ImportService : Service() {
    companion object {
        const val MSG_START = 1
        const val MSG_CANCEL = 2
        const val MSG_PROGRESS = 3
        const val MSG_DONE = 4

        const val KEY_URI = "uri"
        const val KEY_NAME = "name"
        const val KEY_UPDATE_URI = "update_uri"
        const val KEY_UPDATE_NAME = "update_name"
        const val KEY_MODE = "mode"
        const val KEY_INSTALL_DIR = "install_dir"
        const val KEY_KEYS = "keys"
        const val KEY_TITLE_KEYS = "title_keys"
        const val KEY_DATA_DIR = "data_dir"
        const val KEY_WORK_DIR = "work_dir"
        const val KEY_JOBS = "jobs"

        const val KEY_PHASE = "phase"
        const val KEY_DONE = "done"
        const val KEY_TOTAL = "total"
        const val KEY_ERROR = "error"
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private val inFlight = AtomicBoolean(false)
    private val cancelled = AtomicBoolean(false)
    private var clientMessenger: Messenger? = null
    private var workerThread: Thread? = null

    private val pollRunnable = object : Runnable {
        override fun run() {
            if (!inFlight.get() || cancelled.get()) return
            val p = try {
                Importer.progress()
            } catch (_: Exception) {
                return
            }
            sendMessage(
                MSG_PROGRESS,
                arg1 = p.getOrElse(0) { 0 },
                data = Bundle().apply {
                    putInt(KEY_PHASE, p.getOrElse(0) { 0 })
                    putInt(KEY_DONE, p.getOrElse(1) { 0 })
                    putInt(KEY_TOTAL, p.getOrElse(2) { 0 })
                }
            )
            mainHandler.postDelayed(this, 300)
        }
    }

    private val incomingHandler = object : Handler(Looper.getMainLooper()) {
        override fun handleMessage(msg: Message) {
            when (msg.what) {
                MSG_START -> {
                    clientMessenger = msg.replyTo
                    startImport(msg.data)
                }
                MSG_CANCEL -> {
                    cancelled.set(true)
                    mainHandler.removeCallbacks(pollRunnable)
                    workerThread?.interrupt()
                    stopSelf()
                    mainHandler.postDelayed({ Process.killProcess(Process.myPid()) }, 50)
                }
                else -> super.handleMessage(msg)
            }
        }
    }

    private val serviceMessenger = Messenger(incomingHandler)

    override fun onBind(intent: Intent?): IBinder = serviceMessenger.binder

    override fun onUnbind(intent: Intent?): Boolean {
        if (inFlight.get()) {
            cancelled.set(true)
            mainHandler.removeCallbacks(pollRunnable)
            mainHandler.postDelayed({ Process.killProcess(Process.myPid()) }, 50)
        }
        return false
    }

    override fun onDestroy() {
        mainHandler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    private fun sendMessage(what: Int, arg1: Int = 0, data: Bundle? = null) {
        val target = clientMessenger ?: return
        try {
            val m = Message.obtain(null, what, arg1, 0)
            if (data != null) m.data = data
            target.send(m)
        } catch (_: Exception) {
        }
    }

    private fun startImport(args: Bundle) {
        if (!inFlight.compareAndSet(false, true)) return
        cancelled.set(false)

        val uriStr = args.getString(KEY_URI).orEmpty()
        val name = args.getString(KEY_NAME).orEmpty()
        val updateUriStr = args.getString(KEY_UPDATE_URI).orEmpty()
        val updateName = args.getString(KEY_UPDATE_NAME).orEmpty()
        val mode = args.getString(KEY_MODE).orEmpty().ifBlank { "shaders" }
        val installDir = args.getString(KEY_INSTALL_DIR).orEmpty()
        val keysPath = args.getString(KEY_KEYS).orEmpty()
        val titleKeysPath = args.getString(KEY_TITLE_KEYS).orEmpty()
        val dataDir = args.getString(KEY_DATA_DIR).orEmpty()
        val workDir = args.getString(KEY_WORK_DIR).orEmpty()
        val jobs = args.getInt(KEY_JOBS, maxOf(2, Runtime.getRuntime().availableProcessors()))

        mainHandler.removeCallbacks(pollRunnable)
        mainHandler.postDelayed(pollRunnable, 200)

        workerThread = Thread {
            var rc = 1
            var error = ""
            try {
                val uri = Uri.parse(uriStr)
                contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                    if (mode == "install") {
                        val updPfd = if (updateUriStr.isNotBlank()) {
                            contentResolver.openFileDescriptor(Uri.parse(updateUriStr), "r")
                        } else null
                        try {
                            rc = Importer.installGame(
                                pfd.fd,
                                name,
                                updPfd?.fd ?: -1,
                                updateName,
                                keysPath,
                                titleKeysPath,
                                installDir,
                                dataDir
                            )
                        } finally {
                            try { updPfd?.close() } catch (_: Exception) {}
                        }
                        if (rc != 0) error = Importer.error().ifBlank { "Game extraction failed" }
                    } else {
                        rc = Importer.run(
                            pfd.fd,
                            name,
                            keysPath,
                            titleKeysPath,
                            dataDir,
                            workDir,
                            jobs
                        )
                        if (rc != 0) error = Importer.error().ifBlank { "Shader translation failed" }
                    }
                } ?: run {
                    error = "Cannot open selected game file"
                }
            } catch (e: Exception) {
                error = e.message?.takeIf { it.isNotBlank() } ?: "Unknown error"
            } finally {
                inFlight.set(false)
            }

            if (cancelled.get()) {
                try {
                    File(workDir).deleteRecursively()
                    File(dataDir, "spirv.new").deleteRecursively()
                    if (installDir.isNotBlank()) File("$installDir.new").deleteRecursively()
                } catch (_: Exception) {
                }
                return@Thread
            }

            val finalRc = rc
            val finalErr = error
            mainHandler.post {
                mainHandler.removeCallbacks(pollRunnable)
                sendMessage(
                    MSG_DONE,
                    arg1 = finalRc,
                    data = Bundle().apply { putString(KEY_ERROR, finalErr) }
                )
                stopSelf()
                mainHandler.postDelayed({ Process.killProcess(Process.myPid()) }, 200)
            }
        }.apply {
            this.name = "p5r-import-worker"
            start()
        }
    }
}
