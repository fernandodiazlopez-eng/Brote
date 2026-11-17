package com.upgrade.fitness.service

import android.app.*
import android.content.*
import android.os.*
import androidx.core.app.NotificationCompat
import com.upgrade.fitness.MainActivity
import com.upgrade.fitness.audio.AudioRouter
import com.upgrade.fitness.util.VibrationHelper

class TimerForegroundService : Service() {
    companion object {
        const val ACTION_START_TIMER = "com.upgrade.fitness.START_TIMER"
        const val ACTION_STOP_TIMER = "com.upgrade.fitness.STOP_TIMER"
        const val ACTION_ALARM_TRIGGERED = "com.upgrade.fitness.ALARM_TRIGGERED"
        const val EXTRA_DURATION_SECONDS = "seconds"
        const val EXTRA_LABEL = "label"
        const val CHANNEL_ID = "upgrade_timer_v2"
        const val NOTIFICATION_ID = 1001
        @Volatile var isRunning = false; private set
        @Volatile var isRinging = false; private set
        @Volatile var endEpochMs = 0L; private set
        fun snapshot(context: Context): String {
            val saved = context.getSharedPreferences("native_timer", Context.MODE_PRIVATE)
            val boot = android.provider.Settings.Global.getInt(context.contentResolver, "boot_count", -1)
            val savedEnd = if (saved.getInt("boot", -2) == boot) saved.getLong("end", 0) else 0
            return org.json.JSONObject().apply {
                put("running", isRunning || savedEnd > System.currentTimeMillis())
                put("ringing", isRinging)
                put("endEpochMs", if (isRunning) endEpochMs else savedEnd)
            }.toString()
        }
    }
    private lateinit var audio: AudioRouter
    private lateinit var vibration: VibrationHelper
    private lateinit var alarms: AlarmManager
    private lateinit var notifications: NotificationManager
    private var ticker: CountDownTimer? = null
    private var wake: PowerManager.WakeLock? = null
    private var pending: PendingIntent? = null
    private var label = "Descanso"
    private val handler = Handler(Looper.getMainLooper())
    override fun onCreate() {
        super.onCreate()
        audio = AudioRouter(this); vibration = VibrationHelper(this)
        alarms = getSystemService(AlarmManager::class.java)
        notifications = getSystemService(NotificationManager::class.java)
        notifications.createNotificationChannel(NotificationChannel(CHANNEL_ID,
            "Temporizador de entrenamiento", NotificationManager.IMPORTANCE_LOW).apply {
            setSound(null, null); enableVibration(false)
        })
        wake = getSystemService(PowerManager::class.java).newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK, "Upgrade:WorkoutTimer")
    }
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_TIMER -> {
                cleanUp()
                val seconds = intent.getLongExtra(EXTRA_DURATION_SECONDS, 60).coerceIn(1, 86400)
                label = intent.getStringExtra(EXTRA_LABEL)?.take(120) ?: "Descanso"
                isRunning = true; isRinging = false
                endEpochMs = System.currentTimeMillis() + seconds * 1000
                getSharedPreferences("native_timer", MODE_PRIVATE).edit().putLong("end", endEpochMs)
                    .putString("label", label).putInt("boot", android.provider.Settings.Global.getInt(contentResolver, "boot_count", -1)).apply()
                startForeground(NOTIFICATION_ID, notification(seconds))
                wake?.acquire((seconds + 310) * 1000)
                pending = PendingIntent.getBroadcast(this, 2002,
                    Intent(this, AlarmReceiver::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                if (Build.VERSION.SDK_INT < 31 || alarms.canScheduleExactAlarms()) {
                    try { alarms.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP,
                        SystemClock.elapsedRealtime() + seconds * 1000, pending!!) }
                    catch (_: SecurityException) { /* Foreground countdown remains active. */ }
                }
                ticker = object : CountDownTimer(seconds * 1000, 1000) {
                    override fun onTick(left: Long) { notifications.notify(NOTIFICATION_ID, notification((left+999)/1000)) }
                    override fun onFinish() { finishTimer() }
                }.start()
            }
            ACTION_ALARM_TRIGGERED -> {
                // Immediately promote if restarted by the exact-alarm receiver.
                startForeground(NOTIFICATION_ID, notification(0))
                isRunning = true
                label = getSharedPreferences("native_timer", MODE_PRIVATE).getString("label", "Descanso") ?: "Descanso"
                finishTimer()
            }
            ACTION_STOP_TIMER -> { cleanUp(); MainActivity.notifyTimerStopped(); stopForeground(STOP_FOREGROUND_REMOVE); stopSelf() }
        }
        return START_NOT_STICKY
    }
    private fun finishTimer() {
        if (isRinging) return
        ticker?.cancel(); pending?.let { alarms.cancel(it) }
        isRinging = true; endEpochMs = 0
        getSharedPreferences("native_timer", MODE_PRIVATE).edit().remove("end").apply()
        notifications.notify(NOTIFICATION_ID, notification(0))
        vibration.vibrateTimerFinished()
        audio.playAlarm()
        MainActivity.notifyTimerFinished()
        // Avoid an unattended alarm running indefinitely.
        handler.postDelayed({ cleanUp(); MainActivity.notifyTimerStopped(); stopForeground(STOP_FOREGROUND_REMOVE); stopSelf() }, 300000)
    }
    private fun notification(seconds: Long): Notification {
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val stop = PendingIntent.getService(this, 1,
            Intent(this, TimerForegroundService::class.java).setAction(ACTION_STOP_TIMER),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(if (seconds == 0L) "Tiempo terminado · $label" else "%02d:%02d · %s".format(seconds/60, seconds%60, label))
            .setContentText(if (seconds == 0L) "Pulsa Detener para silenciar" else "Descanso en curso")
            .setContentIntent(open).setOngoing(true).setOnlyAlertOnce(true).setSilent(true)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Detener", stop).build()
    }
    private fun cleanUp() {
        ticker?.cancel(); ticker = null
        val scheduled = pending ?: PendingIntent.getBroadcast(this, 2002, Intent(this, AlarmReceiver::class.java),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)
        scheduled?.let { alarms.cancel(it) }; pending = null
        getSharedPreferences("native_timer", MODE_PRIVATE).edit().clear().apply()
        handler.removeCallbacksAndMessages(null)
        audio.stopAlarm(); vibration.cancel()
        if (wake?.isHeld == true) wake?.release()
        isRunning = false; isRinging = false; endEpochMs = 0
    }
    override fun onDestroy() { cleanUp(); super.onDestroy() }
    override fun onBind(intent: Intent?): IBinder? = null
}
