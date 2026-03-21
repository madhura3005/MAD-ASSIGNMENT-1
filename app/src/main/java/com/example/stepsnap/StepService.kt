package com.example.stepsnap

import android.R
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat

class StepService : Service(), SensorEventListener {
    private var sensorManager: SensorManager? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager
        val stepSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)

        // Registering the sensor
        sensorManager?.registerListener(this, stepSensor, SensorManager.SENSOR_DELAY_UI)

        // Creating the Foreground Notification
        startForeground(1, createNotification("StepSnap is tracking your steps!"))

        return START_STICKY
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type == Sensor.TYPE_STEP_COUNTER) {
            val totalSteps = event.values[0].toInt()
            val prefs = getSharedPreferences("StepSnapPrefs", MODE_PRIVATE)

            // Calculate current steps based on a baseline
            var initial = prefs.getInt("initial_steps", -1)
            if (initial == -1) {
                initial = totalSteps
                prefs.edit().putInt("initial_steps", initial).apply()
            }

            val current = totalSteps - initial
            prefs.edit().putInt("saved_steps", current).apply()

            // Broadcast the update to MainActivity
            val updateIntent = Intent("STEP_UPDATE")
            updateIntent.setPackage(packageName) // Security: Send only to this app
            updateIntent.putExtra("steps", current)
            sendBroadcast(updateIntent)
        }
    }

    private fun createNotification(content: String): Notification {
        val channelId = "steps_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val chan =
                NotificationChannel(channelId, "Step Tracker", NotificationManager.IMPORTANCE_LOW)
            val service = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            service.createNotificationChannel(chan)
        }
        return NotificationCompat.Builder(this, channelId)
            .setContentTitle("Step Counter Active")
            .setContentText(content)
            .setSmallIcon(R.drawable.ic_menu_mylocation)
            .setOngoing(true)
            .build()
    }

    override fun onBind(intent: Intent?): IBinder? = null
    override fun onAccuracyChanged(s: Sensor?, a: Int) {}
}