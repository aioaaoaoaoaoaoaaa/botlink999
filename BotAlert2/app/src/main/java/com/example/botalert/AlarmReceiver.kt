package com.example.botalert

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

data class AlarmItem(
    val id: Int,
    val hour: Int,
    val minute: Int,
    val day: Int,
    val month: Int,
    val year: Int,
    val enabled: Boolean
) {
    fun formatDateTime(): String =
        String.format("%02d:%02d  %02d/%02d/%04d", hour, minute, day, month, year)

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("hour", hour)
        put("minute", minute)
        put("day", day)
        put("month", month)
        put("year", year)
        put("enabled", enabled)
    }

    companion object {
        fun fromJson(obj: JSONObject): AlarmItem = AlarmItem(
            id = obj.getInt("id"),
            hour = obj.getInt("hour"),
            minute = obj.getInt("minute"),
            day = obj.getInt("day"),
            month = obj.getInt("month"),
            year = obj.getInt("year"),
            enabled = obj.getBoolean("enabled")
        )
    }
}

class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val alarmId = intent.getIntExtra(EXTRA_ALARM_ID, -1)
        when (intent.action) {
            ACTION_ALARM_STOP -> stopAlarm(context)
            ACTION_ALARM_SNOOZE -> {
                stopAlarm(context)
                scheduleSnooze(context, if (alarmId != -1) alarmId else 9999, 5)
            }
            Intent.ACTION_BOOT_COMPLETED -> {
                val alarms = loadAlarms(context)
                val now = System.currentTimeMillis()
                alarms.filter { it.enabled }.forEach { item ->
                    if (toMillis(item) > now) {
                        scheduleAlarm(context, item)
                    }
                }
            }
            ACTION_ALARM_TRIGGER -> {
                startAlarm(context, alarmId)
                // Tắt báo thức đã kêu (vì đặt theo ngày/tháng/năm cụ thể)
                if (alarmId in 1..9998) {
                    val updated = loadAlarms(context).map {
                        if (it.id == alarmId) it.copy(enabled = false) else it
                    }
                    saveAlarms(context, updated)
                }
            }
        }
    }

    private fun startAlarm(context: Context, alarmId: Int) {
        val prefs = context.getSharedPreferences(BotMessagingService.PREFS_NAME, Context.MODE_PRIVATE)
        val useSound = prefs.getBoolean(BotMessagingService.KEY_NOTIFY_SOUND, true)
        val useVibrate = prefs.getBoolean(BotMessagingService.KEY_NOTIFY_VIBRATE, true)
        val soundSec = prefs.getString(BotMessagingService.KEY_SOUND_DURATION_SEC, "3")?.toIntOrNull()?.coerceIn(1, 60) ?: 3
        val vibrateSec = prefs.getString(BotMessagingService.KEY_VIBRATE_DURATION_SEC, "3")?.toIntOrNull()?.coerceIn(1, 30) ?: 3

        stopPlayerAndVibrator()

        if (useSound && soundSec > 0) {
            try {
                val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                val player = MediaPlayer().apply {
                    setDataSource(context, uri)
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    isLooping = true
                    prepare()
                    start()
                }
                mediaPlayer = player
                Handler(Looper.getMainLooper()).postDelayed({
                    try {
                        if (mediaPlayer === player) {
                            if (player.isPlaying) player.stop()
                            player.release()
                            mediaPlayer = null
                        }
                    } catch (_: Exception) { }
                }, soundSec * 1000L)
            } catch (_: Exception) { }
        }

        if (useVibrate && vibrateSec > 0) {
            try {
                val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                    vm.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                }
                activeVibrator = vibrator
                val pattern = longArrayOf(0, 700, 300)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(
                        VibrationEffect.createWaveform(pattern, 0),
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(pattern, 0)
                }
                Handler(Looper.getMainLooper()).postDelayed({
                    try {
                        if (activeVibrator === vibrator) {
                            vibrator.cancel()
                            activeVibrator = null
                        }
                    } catch (_: Exception) { }
                }, vibrateSec * 1000L)
            } catch (_: Exception) { }
        }

        if (prefs.getBoolean(BotMessagingService.KEY_NOTIFY_TTS, false)) {
            val ttsRepeat = prefs.getString(BotMessagingService.KEY_TTS_REPEAT_COUNT, "1")?.toIntOrNull()?.coerceIn(1, 10) ?: 1
            BotMessagingService.speakVietnamese(context, "Đã tới giờ hẹn báo thức", ttsRepeat)
        }

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                ALARM_CHANNEL_ID,
                "Link999 Báo thức",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Chuông báo thức hẹn giờ"
                setSound(null, null)
                enableVibration(false)
            }
            manager.createNotificationChannel(channel)
        }

        val openPending = PendingIntent.getActivity(
            context, 2001,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopPending = PendingIntent.getBroadcast(
            context, 2002,
            Intent(context, AlarmReceiver::class.java).apply {
                action = ACTION_ALARM_STOP
                putExtra(EXTRA_ALARM_ID, alarmId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozePending = PendingIntent.getBroadcast(
            context, 2003,
            Intent(context, AlarmReceiver::class.java).apply {
                action = ACTION_ALARM_SNOOZE
                putExtra(EXTRA_ALARM_ID, alarmId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, ALARM_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("⏰ Báo thức")
            .setContentText("Đã tới giờ hẹn!")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(openPending)
            .addAction(0, "Tắt báo thức", stopPending)
            .addAction(0, "Báo lại 5p", snoozePending)
            .build()

        manager.notify(ALARM_NOTIFICATION_ID, notification)
    }

    private fun stopAlarm(context: Context) {
        stopPlayerAndVibrator()
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.cancel(ALARM_NOTIFICATION_ID)
    }

    companion object {
        const val KEY_ALARMS_JSON = "alarms_json"
        const val KEY_ALARM_NEXT_ID = "alarm_next_id"
        const val EXTRA_ALARM_ID = "alarm_id"

        const val ACTION_ALARM_TRIGGER = "com.example.botalert.ALARM_TRIGGER"
        const val ACTION_ALARM_STOP = "com.example.botalert.ALARM_STOP"
        const val ACTION_ALARM_SNOOZE = "com.example.botalert.ALARM_SNOOZE"

        private const val ALARM_CHANNEL_ID = "link999_alarm_channel"
        private const val ALARM_NOTIFICATION_ID = 2001

        private var mediaPlayer: MediaPlayer? = null
        private var activeVibrator: Vibrator? = null

        private fun stopPlayerAndVibrator() {
            try {
                mediaPlayer?.let {
                    if (it.isPlaying) it.stop()
                    it.release()
                }
            } catch (_: Exception) { }
            mediaPlayer = null
            try {
                activeVibrator?.cancel()
            } catch (_: Exception) { }
            activeVibrator = null
        }

        fun loadAlarms(context: Context): List<AlarmItem> {
            val prefs = context.getSharedPreferences(BotMessagingService.PREFS_NAME, Context.MODE_PRIVATE)
            val raw = prefs.getString(KEY_ALARMS_JSON, null) ?: return emptyList()
            return try {
                val arr = JSONArray(raw)
                (0 until arr.length()).map { AlarmItem.fromJson(arr.getJSONObject(it)) }
            } catch (_: Exception) {
                emptyList()
            }
        }

        fun saveAlarms(context: Context, list: List<AlarmItem>) {
            val arr = JSONArray()
            list.forEach { arr.put(it.toJson()) }
            context.getSharedPreferences(BotMessagingService.PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_ALARMS_JSON, arr.toString())
                .apply()
        }

        fun nextAlarmId(context: Context): Int {
            val prefs = context.getSharedPreferences(BotMessagingService.PREFS_NAME, Context.MODE_PRIVATE)
            val next = prefs.getInt(KEY_ALARM_NEXT_ID, 1)
            prefs.edit().putInt(KEY_ALARM_NEXT_ID, next + 1).apply()
            return next
        }

        fun toMillis(item: AlarmItem): Long {
            val cal = Calendar.getInstance().apply {
                set(Calendar.YEAR, item.year)
                set(Calendar.MONTH, (item.month - 1).coerceIn(0, 11))
                set(Calendar.DAY_OF_MONTH, item.day.coerceIn(1, 31))
                set(Calendar.HOUR_OF_DAY, item.hour.coerceIn(0, 23))
                set(Calendar.MINUTE, item.minute.coerceIn(0, 59))
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            return cal.timeInMillis
        }

        fun scheduleAlarm(context: Context, item: AlarmItem) {
            val triggerAt = toMillis(item)
            if (triggerAt <= System.currentTimeMillis()) return

            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, AlarmReceiver::class.java).apply {
                action = ACTION_ALARM_TRIGGER
                putExtra(EXTRA_ALARM_ID, item.id)
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                3000 + item.id,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            try {
                val showIntent = PendingIntent.getActivity(
                    context,
                    4000 + item.id,
                    Intent(context, MainActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                alarmManager.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAt, showIntent), pendingIntent)
            } catch (_: SecurityException) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            }
        }

        fun scheduleSnooze(context: Context, alarmId: Int, minutes: Int) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, AlarmReceiver::class.java).apply {
                action = ACTION_ALARM_TRIGGER
                putExtra(EXTRA_ALARM_ID, alarmId)
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                3000 + alarmId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val triggerAt = System.currentTimeMillis() + minutes * 60_000L
            try {
                val showIntent = PendingIntent.getActivity(
                    context,
                    4000 + alarmId,
                    Intent(context, MainActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                alarmManager.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAt, showIntent), pendingIntent)
            } catch (_: SecurityException) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            }
        }

        fun cancelAlarm(context: Context, alarmId: Int) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, AlarmReceiver::class.java).apply {
                action = ACTION_ALARM_TRIGGER
                putExtra(EXTRA_ALARM_ID, alarmId)
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                3000 + alarmId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.cancel(pendingIntent)
        }
    }
}
