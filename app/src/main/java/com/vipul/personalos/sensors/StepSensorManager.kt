package com.vipul.personalos.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.vipul.personalos.data.PersonalOSStorage
import com.vipul.personalos.widget.WidgetRefresher

class StepSensorManager(
    private val context: Context,
    private val storage: PersonalOSStorage,
    private val onStepsUpdated: (Int) -> Unit
) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val stepSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
    private var registered = false

    fun hasHardwareSensor(): Boolean = stepSensor != null

    fun start() {
        if (!registered && stepSensor != null) {
            sensorManager.registerListener(this, stepSensor, SensorManager.SENSOR_DELAY_UI)
            registered = true
        }
    }

    fun stop() {
        if (registered) {
            sensorManager.unregisterListener(this)
            registered = false
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        val total = event?.values?.firstOrNull()?.toInt() ?: return
        val updated = storage.recordHardwareStepTotal(total)
        WidgetRefresher.refreshAll(context)
        onStepsUpdated(updated)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
