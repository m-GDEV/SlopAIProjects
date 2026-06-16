package com.sleepfade.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.E
import kotlin.math.ln

data class FadeState(
    val isRunning: Boolean = false,
    val volume: Int = 0,
    val maxVolume: Int = 1,
    val elapsed: Long = 0L,
    val duration: Long = 0L,
    val curveType: Int = FadeService.CURVE_LINEAR,
    val cancelled: Boolean = false
) {
    val volumePercent: Int
        get() = if (maxVolume > 0) volume * 100 / maxVolume else 0

    val displayPercent: Int
        get() {
            if (duration <= 0L) return volumePercent
            val progress = elapsed.toDouble().coerceAtMost(duration.toDouble()) / duration
            return FadeService.calculatePercent(progress, curveType)
        }

    val isCompleted: Boolean
        get() = !isRunning && !cancelled && elapsed >= duration && duration > 0
}

class FadeService : Service() {

    private lateinit var audioManager: AudioManager
    private lateinit var devicePolicyManager: DevicePolicyManager
    private var componentName: ComponentName? = null
    private var fadeJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    override fun onCreate() {
        super.onCreate()
        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        devicePolicyManager = getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        componentName = ComponentName(this, SleepFadeDeviceAdminReceiver::class.java)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> stopFade()
            else -> {
                val duration = intent?.getLongExtra(EXTRA_DURATION, DEFAULT_DURATION)
                    ?: return START_NOT_STICKY
                val curveType = intent?.getIntExtra(EXTRA_CURVE, CURVE_EXPONENTIAL)
                    ?: CURVE_EXPONENTIAL
                startFade(duration, curveType)
            }
        }
        return START_NOT_STICKY
    }

    private fun startFade(duration: Long, curveType: Int) {
        fadeJob?.cancel()
        val thisFadeId = ++currentFadeId

        val startVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        val maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)

        if (startVolume == 0) {
            lockScreen()
            stopSelf()
            return
        }

        startForeground(NOTIFICATION_ID, createNotification(startVolume * 100 / maxVolume))

        _state.postValue(
            FadeState(
                isRunning = true, volume = startVolume, maxVolume = maxVolume,
                elapsed = 0L, duration = duration, curveType = curveType
            )
        )

        fadeJob = scope.launch {
            val startTime = System.currentTimeMillis()
            val interval = 200L
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            while (isActive) {
                val elapsed = System.currentTimeMillis() - startTime
                if (elapsed >= duration) break

                val progress = elapsed.toDouble() / duration
                val targetPercent = calculateVolume(progress, curveType)
                val targetVolume = (startVolume * targetPercent).toInt().coerceIn(0, maxVolume)

                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, targetVolume, 0)

                val currentVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                if (currentVolume > targetVolume + 1) {
                    if (thisFadeId == currentFadeId) {
                        _state.postValue(
                            FadeState(
                                isRunning = false, volume = currentVolume, maxVolume = maxVolume,
                                elapsed = elapsed, duration = duration,
                                curveType = curveType, cancelled = true
                            )
                        )
                    }
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                    return@launch
                }

                if (thisFadeId == currentFadeId) {
                    _state.postValue(
                        FadeState(
                            isRunning = true, volume = currentVolume, maxVolume = maxVolume,
                            elapsed = elapsed, duration = duration, curveType = curveType
                        )
                    )
                }

                val displayPct = (targetPercent * 100).toInt().coerceIn(0, 100)
                nm.notify(NOTIFICATION_ID, createNotification(displayPct))
                delay(interval)
            }

            if (!isActive || thisFadeId != currentFadeId) return@launch

            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, 0, 0)
            lockScreen()

            if (thisFadeId == currentFadeId) {
                _state.postValue(
                    FadeState(
                        isRunning = false, volume = 0, maxVolume = maxVolume,
                        elapsed = duration, duration = duration, curveType = curveType
                    )
                )
            }

            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private fun calculateVolume(progress: Double, curveType: Int): Double {
        return when (curveType) {
            CURVE_LINEAR -> 1.0 - progress
            CURVE_EXPONENTIAL -> (1.0 - progress) * (1.0 - progress)
            CURVE_LOGARITHMIC -> 1.0 - ln(1.0 + progress * (E - 1.0))
            else -> 1.0 - progress
        }
    }

    private fun lockScreen() {
        val cn = componentName ?: return
        if (devicePolicyManager.isAdminActive(cn)) {
            devicePolicyManager.lockNow()
        }
    }

    private fun stopFade() {
        fadeJob?.cancel()
        fadeJob = null
        val currentVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        val maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        _state.postValue(
            FadeState(
                isRunning = false, volume = currentVolume, maxVolume = maxVolume,
                elapsed = 0L, duration = 0L, cancelled = true
            )
        )
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        fadeJob?.cancel()
        scope.cancel()
        super.onDestroy()
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID, "Sleep Fade", NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Shows Sleep Fade volume status"
            setShowBadge(false)
        }
        (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
            .createNotificationChannel(channel)
    }

    private fun createNotification(volumePercent: Int): Notification {
        val stopIntent = Intent(this, FadeService::class.java).apply { action = ACTION_STOP }
        val stopPendingIntent = PendingIntent.getService(
            this, 0, stopIntent, PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Sleep Fade")
            .setContentText("Volume: $volumePercent%")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setOngoing(true)
            .setSilent(true)
            .addAction(android.R.drawable.ic_media_pause, "Stop", stopPendingIntent)
            .build()
    }

    companion object {
        private val _state = MutableLiveData<FadeState>()
        val state: LiveData<FadeState> = _state
        private var currentFadeId = 0L

        private const val NOTIFICATION_ID = 1
        private const val CHANNEL_ID = "sleep_fade_channel"
        const val ACTION_STOP = "com.sleepfade.app.STOP"
        const val EXTRA_DURATION = "duration"
        const val EXTRA_CURVE = "curve"
        const val CURVE_LINEAR = 0
        const val CURVE_EXPONENTIAL = 1
        const val CURVE_LOGARITHMIC = 2
        private const val DEFAULT_DURATION = 15 * 60 * 1000L

        fun calculatePercent(progress: Double, curveType: Int): Int {
            val targetPercent = when (curveType) {
                CURVE_LINEAR -> 1.0 - progress
                CURVE_EXPONENTIAL -> (1.0 - progress) * (1.0 - progress)
                CURVE_LOGARITHMIC -> 1.0 - ln(1.0 + progress * (E - 1.0))
                else -> 1.0 - progress
            }
            return (targetPercent * 100).toInt().coerceIn(0, 100)
        }
    }
}
