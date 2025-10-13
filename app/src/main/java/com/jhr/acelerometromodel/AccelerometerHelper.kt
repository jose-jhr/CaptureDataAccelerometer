package com.jhr.acelerometromodel

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.util.Log


interface ResultListener {
    fun onResult(x: Float, y: Float, z: Float)
}

class AccelerometerHelper(
    context: Context,
    private val frequencyHz: Float = 50f,      // frecuencia deseada en Hz
    private val onDataUpdate: (x: Float, y: Float, z: Float) -> Unit
) : SensorEventListener {



    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private var resultListener: ResultListener? = null

    fun initAccelerometer(resultListener: ResultListener){
        this.resultListener = resultListener
    }


    fun start() {
        // Convertimos Hz a microsegundos para el delay
        val delayMicroseconds = (1_000_000 / frequencyHz).toInt()
        sensorManager.registerListener(this, accelerometer, delayMicroseconds)
    }



    fun stop() {
        //sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent) {
        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]
        //resultListener?.onResult(x, y, z)
        onDataUpdate(x, y, z)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // Puedes manejar cambios de precisión si quieres
    }
}
