package com.example.healthconnect

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager

class StepSensorManager(private val context: Context) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private var stepCounterSensor: Sensor? = null
    private var stepDetectorSensor: Sensor? = null

    private var initialStepCount: Int = -1
    private var currentSteps: Int = 0

    var onStepCountUpdate: ((Int) -> Unit)? = null

    fun start() {
        // Try to get step counter sensor first
        stepCounterSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)

        if (stepCounterSensor != null) {
            sensorManager.registerListener(
                this,
                stepCounterSensor,
                SensorManager.SENSOR_DELAY_UI
            )
        } else {
            // Fallback to step detector
            stepDetectorSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR)
            if (stepDetectorSensor != null) {
                sensorManager.registerListener(
                    this,
                    stepDetectorSensor,
                    SensorManager.SENSOR_DELAY_UI
                )
            }
        }
    }

    fun stop() {
        sensorManager.unregisterListener(this)
    }

    fun getCurrentSteps(): Int = currentSteps

    fun resetSteps() {
        initialStepCount = -1
        currentSteps = 0
    }

    override fun onSensorChanged(event: SensorEvent?) {
        event?.let {
            when (it.sensor.type) {
                Sensor.TYPE_STEP_COUNTER -> {
                    val totalSteps = it.values[0].toInt()
                    if (initialStepCount < 0) {
                        initialStepCount = totalSteps
                    }
                    currentSteps = totalSteps - initialStepCount
                    onStepCountUpdate?.invoke(currentSteps)
                }
                Sensor.TYPE_STEP_DETECTOR -> {
                    // Each event is one step
                    currentSteps++
                    onStepCountUpdate?.invoke(currentSteps)
                }
                else -> { /* Ignore other sensors */ }
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // Not needed
    }

    fun isAvailable(): Boolean {
        return stepCounterSensor != null || stepDetectorSensor != null
    }
}
