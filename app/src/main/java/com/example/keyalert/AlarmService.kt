package com.example.keyalert

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraManager
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.core.app.NotificationCompat

class AlarmService : Service() {

    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var cameraManager: CameraManager? = null
    private var cameraId: String? = null

    private var isAlarmRunning = false

    // 🔊 Volume Protection
    private var volumeThread: Thread? = null
    private var audioManager: AudioManager? = null
    private var maxVolume = 0

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {

        when (intent?.action) {

            "START_ALARM" -> startAlarm()

            "STOP_ALARM" -> stopAlarm()
        }

        return START_STICKY
    }

    private fun startAlarm() {

        // Prevent duplicate alarms
        if (isAlarmRunning) return

        isAlarmRunning = true

        startForegroundService()

        // 🔊 AUDIO MANAGER
        audioManager =
            getSystemService(Context.AUDIO_SERVICE) as AudioManager

        maxVolume =
            audioManager!!.getStreamMaxVolume(AudioManager.STREAM_ALARM)

        try {

            // Exit silent mode
            audioManager?.ringerMode =
                AudioManager.RINGER_MODE_NORMAL

            // Set max volume
            audioManager?.setStreamVolume(
                AudioManager.STREAM_ALARM,
                maxVolume,
                0
            )

        } catch (e: Exception) {
            e.printStackTrace()
        }

        // 🔊 PLAY CUSTOM SIREN
        try {

            mediaPlayer = MediaPlayer().apply {

                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(
                            AudioAttributes.CONTENT_TYPE_SONIFICATION
                        )
                        .build()
                )

                val afd =
                    resources.openRawResourceFd(R.raw.siren)

                setDataSource(
                    afd.fileDescriptor,
                    afd.startOffset,
                    afd.length
                )

                afd.close()

                isLooping = true

                prepare()

                start()
            }

        } catch (e: Exception) {
            e.printStackTrace()
        }

        // 🔊 CONTINUOUS VOLUME PROTECTION
        volumeThread = Thread {

            try {

                while (isAlarmRunning) {

                    val currentVolume =
                        audioManager?.getStreamVolume(
                            AudioManager.STREAM_ALARM
                        )

                    // If thief decreases volume
                    if (
                        currentVolume != null &&
                        currentVolume < maxVolume
                    ) {

                        audioManager?.setStreamVolume(
                            AudioManager.STREAM_ALARM,
                            maxVolume,
                            0
                        )
                    }

                    Thread.sleep(100)
                }

            } catch (_: Exception) {
            }
        }

        volumeThread?.start()

        // 📳 VIBRATION
        vibrator =
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator

        val pattern = longArrayOf(0, 500, 500)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            vibrator?.vibrate(
                VibrationEffect.createWaveform(pattern, 0)
            )

        } else {

            @Suppress("DEPRECATION")
            vibrator?.vibrate(pattern, 0)
        }

        // 🔦 FLASHLIGHT STROBE
        cameraManager =
            getSystemService(Context.CAMERA_SERVICE)
                    as CameraManager

        try {

            cameraId =
                cameraManager?.cameraIdList?.get(0)

            Thread {

                try {

                    while (isAlarmRunning) {

                        cameraId?.let {
                            cameraManager?.setTorchMode(it, true)
                        }

                        Thread.sleep(200)

                        cameraId?.let {
                            cameraManager?.setTorchMode(it, false)
                        }

                        Thread.sleep(200)
                    }

                } catch (_: Exception) {
                }

            }.start()

        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun stopAlarm() {

        isAlarmRunning = false

        // Stop media player
        mediaPlayer?.stop()

        mediaPlayer?.release()

        mediaPlayer = null

        // Stop vibration
        vibrator?.cancel()

        // Stop flashlight
        try {

            cameraId?.let {
                cameraManager?.setTorchMode(it, false)
            }

        } catch (_: Exception) {
        }

        // Stop volume protection
        volumeThread = null

        // Stop foreground service
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {

            stopForeground(STOP_FOREGROUND_REMOVE)

        } else {

            @Suppress("DEPRECATION")
            stopForeground(true)
        }

        stopSelf()
    }

    private fun startForegroundService() {

        val channelId = "alarm_channel"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            val channel = NotificationChannel(
                channelId,
                "Sentinel Alarm",
                NotificationManager.IMPORTANCE_HIGH
            )

            val manager =
                getSystemService(NotificationManager::class.java)

            manager.createNotificationChannel(channel)
        }

        val notification: Notification =
            NotificationCompat.Builder(this, channelId)
                .setContentTitle(
                    "Sentinel Anti-Theft Active"
                )
                .setContentText(
                    "Alarm is sounding!"
                )
                .setSmallIcon(
                    android.R.drawable.ic_lock_idle_alarm
                )
                .setPriority(
                    NotificationCompat.PRIORITY_HIGH
                )
                .setCategory(
                    NotificationCompat.CATEGORY_ALARM
                )
                .setOngoing(true)
                .build()

        startForeground(1, notification)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {

        stopAlarm()

        super.onDestroy()
    }
}