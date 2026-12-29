package git.imnathanzero.royalerecomp

/**
 * Lightweight JNI bridge into libp5r.so (running inside the isolated ":game" process)
 * for live in-game sidebar toggles, pause gating, gyro recentering, and clean exit.
 */
object GameBridge {
    init {
        System.loadLibrary("p5r")
    }

    @JvmStatic external fun nativeSetFpsOverlay(on: Boolean)
    @JvmStatic external fun nativeSetFsr(on: Boolean)
    @JvmStatic external fun nativeSetBloomDisabled(off: Boolean)
    @JvmStatic external fun nativeSetTouchEnabled(on: Boolean)
    @JvmStatic external fun nativeSetTouchOpacity(pct: Int)
    @JvmStatic external fun nativeReloadTouchLayout()
    @JvmStatic external fun nativeRecenterGyro()
    @JvmStatic external fun nativeSetMuted(muted: Boolean)
    @JvmStatic external fun nativeSetPaused(paused: Boolean)
    @JvmStatic external fun nativePrepareExit()
    @JvmStatic external fun nativeGetShaderStats(out: LongArray): Boolean
    @JvmStatic external fun nativeGetFpsStats(out: LongArray): Boolean
}
