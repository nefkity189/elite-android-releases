package com.elite.sch.app.ui.components

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.Surface
import android.view.WindowManager
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.elite.sch.app.ui.state.MapPoint

internal fun normalizeHeading(degrees: Float): Float = (degrees % 360f + 360f) % 360f
internal fun headingDifference(from: Float, to: Float): Float = (to - from + 540f) % 360f - 180f
internal fun cardinalHeading(degrees: Float): String = listOf("N", "NE", "L", "SE", "S", "SO", "O", "NO")[((normalizeHeading(degrees) + 22.5f) / 45f).toInt() % 8]

data class CompassReading(val heading: Float? = null, val needsCalibration: Boolean = false)

@Composable
fun rememberDeviceCompass(location: MapPoint?, onReading: (CompassReading) -> Unit): java.util.concurrent.atomic.AtomicReference<CompassReading> {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val declination = remember(location?.latitude, location?.longitude, location?.altitude) {
        location?.let { GeomagneticField(it.latitude.toFloat(), it.longitude.toFloat(), (it.altitude ?: 0.0).toFloat(), System.currentTimeMillis()).declination } ?: 0f
    }
    val latestDeclination by rememberUpdatedState(declination)
    val reading = remember { java.util.concurrent.atomic.AtomicReference(CompassReading()) }
    val latestOnReading by rememberUpdatedState(onReading)
    fun publish(value: CompassReading) { reading.set(value); latestOnReading(value) }
    DisposableEffect(context, lifecycle) {
        val manager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensor = manager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            ?: manager.getDefaultSensor(Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR)
        val accelerometer = if (sensor == null) manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) else null
        val magnetometer = if (sensor == null) manager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) else null
        var gravity: FloatArray? = null
        var magnetic: FloatArray? = null
        val matrix = FloatArray(9)
        val remapped = FloatArray(9)
        val orientation = FloatArray(3)
        var lastUpdate = 0L
        var smooth: Float? = null
        val listener = object : SensorEventListener {
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
                publish(reading.get().copy(needsCalibration = accuracy == SensorManager.SENSOR_STATUS_UNRELIABLE))
                if (accuracy == SensorManager.SENSOR_STATUS_UNRELIABLE) smooth = null
            }
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_ACCELEROMETER -> gravity = event.values.clone()
                    Sensor.TYPE_MAGNETIC_FIELD -> magnetic = event.values.clone()
                }
                if (event.timestamp - lastUpdate < 50_000_000L) return
                if (sensor != null) SensorManager.getRotationMatrixFromVector(matrix, event.values)
                else {
                    val g = gravity ?: return
                    val m = magnetic ?: return
                    if (!SensorManager.getRotationMatrix(matrix, null, g, m)) return
                }
                lastUpdate = event.timestamp
                @Suppress("DEPRECATION")
                val rotation = (context.getSystemService(Context.WINDOW_SERVICE) as WindowManager).defaultDisplay.rotation
                val axes = when (rotation) {
                    Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
                    Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
                    Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
                    else -> SensorManager.AXIS_X to SensorManager.AXIS_Y
                }
                SensorManager.remapCoordinateSystem(matrix, axes.first, axes.second, remapped)
                SensorManager.getOrientation(remapped, orientation)
                val heading = normalizeHeading(Math.toDegrees(orientation[0].toDouble()).toFloat() + latestDeclination)
                val next = smooth?.let { normalizeHeading(it + headingDifference(it, heading) * 0.5f) } ?: heading
                smooth = next
                publish(CompassReading(next, needsCalibration = event.accuracy == SensorManager.SENSOR_STATUS_UNRELIABLE))
            }
        }
        fun start() {
            if (sensor != null) manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
            else if (accelerometer != null && magnetometer != null) {
                manager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_GAME)
                manager.registerListener(listener, magnetometer, SensorManager.SENSOR_DELAY_GAME)
            }
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> start()
                Lifecycle.Event.ON_PAUSE -> { manager.unregisterListener(listener); smooth = null; publish(CompassReading()) }
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) start()
        onDispose { lifecycle.removeObserver(observer); manager.unregisterListener(listener) }
    }
    return reading
}
