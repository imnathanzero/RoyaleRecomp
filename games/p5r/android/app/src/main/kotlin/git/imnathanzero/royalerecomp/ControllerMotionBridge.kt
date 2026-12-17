package git.imnathanzero.royalerecomp

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.view.InputDevice

/**
 * Bridges external Bluetooth/USB gamepad motion sensors (Android 12+ InputDevice.getSensorManager)
 * into native runtime/src/platform_android_motion.cpp.
 */
object ControllerMotionBridge {
    private var activeManager: SensorManager? = null
    private var activeDeviceId: Int = -1

    private val listener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            if (event.values.size < 3) return
            nativeOnControllerSensor(event.sensor.type, event.values[0], event.values[1], event.values[2])
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    @JvmStatic
    external fun nativeOnControllerSensor(sensorType: Int, x: Float, y: Float, z: Float)

    @JvmStatic
    @Synchronized
    fun attach(deviceId: Int) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        if (deviceId == activeDeviceId && activeManager != null) return
        detach()
        val dev = InputDevice.getDevice(deviceId) ?: return
        val sm = dev.sensorManager
        val gyro = sm.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
        val accel = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (gyro == null && accel == null) return
        if (gyro != null) sm.registerListener(listener, gyro, SensorManager.SENSOR_DELAY_GAME)
        if (accel != null) sm.registerListener(listener, accel, SensorManager.SENSOR_DELAY_GAME)
        activeManager = sm
        activeDeviceId = deviceId
    }

    @JvmStatic
    @Synchronized
    fun detach() {
        try {
            activeManager?.unregisterListener(listener)
        } catch (_: Throwable) {
        }
        activeManager = null
        activeDeviceId = -1
    }
}
