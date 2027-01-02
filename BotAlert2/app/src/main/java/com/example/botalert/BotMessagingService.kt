package com.example.botalert

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import androidx.core.app.NotificationCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import java.util.Locale

class BotMessagingService : FirebaseMessagingService() {

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)

        val data = message.data
        val rawText = data["message"] ?: message.notification?.body ?: return
        val updatedAt = data["updated_at"] ?: ""
        val title = "Link999"

        // Lưu dữ liệu mới nhất để MainActivity hiển thị & dùng cho setting sau này
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val isSingleLine = prefs.getBoolean(KEY_APP_WIN_SINGLE_LINE, true)
        prefs.edit()
            .putString(KEY_LAST_MESSAGE, rawText)
            .putString(KEY_UPDATED_AT, updatedAt)
            .putString(KEY_APP_G4S, data["app_g4s"] ?: "")
            .putString(KEY_APP_SOCIAL, data["app_social"] ?: "")
            .putString(KEY_WIN_G4S, data["win_g4s"] ?: "")
            .putString(KEY_WIN_SOCIAL, data["win_social"] ?: "")
            .putString(KEY_SELL_PRICE, data["sell_price"] ?: "")
            .putString(KEY_SELL_MIN, data["sell_min"] ?: "")
            .putString(KEY_SELL_MAX, data["sell_max"] ?: "")
            .putString(KEY_BUY_PRICE, data["buy_price"] ?: "")
            .putString(KEY_BUY_MIN, data["buy_min"] ?: "")
            .putString(KEY_BUY_MAX, data["buy_max"] ?: "")
            .apply()

        // Gửi broadcast để MainActivity cập nhật ngay nếu đang mở
        sendBroadcast(Intent(ACTION_DATA_UPDATED).setPackage(packageName))

        // 1. Kiểm tra chế độ Không thông báo trước tiên
        val freqMode = prefs.getString(KEY_FREQ_MODE, FREQ_ALWAYS) ?: FREQ_ALWAYS
        if (freqMode == FREQ_NONE) {
            return
        }

        // 2. Kiểm tra 4 điều kiện campaign (APP / WIN)
        val hasAnyRuleEnabled = prefs.getBoolean(KEY_APP_G4S_ALERT_ENABLED, true) ||
            prefs.getBoolean(KEY_APP_SOCIAL_ALERT_ENABLED, true) ||
            prefs.getBoolean(KEY_WIN_G4S_ALERT_ENABLED, true) ||
            prefs.getBoolean(KEY_WIN_SOCIAL_ALERT_ENABLED, true)

        val matchedLabels = evaluateCampaignAlerts(rawText, prefs)
        if (hasAnyRuleEnabled && matchedLabels.isEmpty()) {
            return
        }

        val notifyTitle: String? = if (matchedLabels.isNotEmpty()) {
            "🔔 ĐẠT ${matchedLabels.joinToString(" & ")}"
        } else {
            null
        }

        val useSound = prefs.getBoolean(KEY_NOTIFY_SOUND, true)
        val useVibrate = prefs.getBoolean(KEY_NOTIFY_VIBRATE, true)
        val soundSec = prefs.getString(KEY_SOUND_DURATION_SEC, "3")?.toIntOrNull()?.coerceIn(1, 60) ?: 3
        val vibrateSec = prefs.getString(KEY_VIBRATE_DURATION_SEC, "3")?.toIntOrNull()?.coerceIn(1, 30) ?: 3
        val autoDismissSec = prefs.getString(KEY_AUTO_DISMISS_SEC, "5")?.toIntOrNull()?.coerceAtLeast(0) ?: 5

        showNotification(
            title = notifyTitle,
            body = formatMessageForDisplay(rawText, isSingleLine),
            useSound = useSound,
            useVibrate = useVibrate,
            autoDismissSec = autoDismissSec
        )
        playCustomAlert(
            context = this,
            useSound = useSound,
            soundSec = soundSec,
            useVibrate = useVibrate,
            vibrateSec = vibrateSec
        )

        if (prefs.getBoolean(KEY_NOTIFY_TTS, false)) {
            val sellText = data["sell_price"]?.takeIf { it.isNotBlank() }
                ?: Regex("""Sell\s*:\s*([\d.,]+)""", RegexOption.IGNORE_CASE).find(rawText)?.groupValues?.get(1)
                ?: ""
            val buyText = data["buy_price"]?.takeIf { it.isNotBlank() }
                ?: Regex("""Buy\s*:\s*([\d.,]+)""", RegexOption.IGNORE_CASE).find(rawText)?.groupValues?.get(1)
                ?: ""
            val sellSpoken = parseNumericPrice(sellText)?.toLong()?.let { priceToVietnameseWords(it) } ?: ""
            val buySpoken = parseNumericPrice(buyText)?.toLong()?.let { priceToVietnameseWords(it) } ?: ""
            val phrases = matchedLabels.map { label ->
                when (label) {
                    "APP GG 4 STEPS" -> "link 999 4 step của áp có mã kìa bé iu"
                    "APP SOCIAL" -> "link 999 social của áp có mã kìa bé iu"
                    "WIN GG 4 STEPS" -> "link 999 4 step của uyn có mã kìa bé iu"
                    "WIN SOCIAL" -> "link 999 social của uyn có mã kìa bé iu"
                    "SELL" -> if (sellSpoken.isNotEmpty()) "giá bán hiện tại là $sellSpoken" else "đạt cảnh báo giá bán"
                    "BUY" -> if (buySpoken.isNotEmpty()) "giá mua hiện tại là $buySpoken" else "đạt cảnh báo giá mua"
                    else -> label
                }
            }
            val speechText = if (phrases.isNotEmpty()) {
                phrases.joinToString(". ")
            } else {
                "Có tin nhắn mới từ bốt tê lê gram"
            }
            val ttsRepeat = prefs.getString(KEY_TTS_REPEAT_COUNT, "1")?.toIntOrNull()?.coerceIn(1, 10) ?: 1
            speakVietnamese(this, speechText, ttsRepeat)
        }
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        // Đã subscribe topic "botalert" ở MainActivity nên không cần lưu token riêng
    }

    private fun showNotification(
        title: String?,
        body: String,
        useSound: Boolean,
        useVibrate: Boolean,
        autoDismissSec: Int = 0
    ) {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = when {
            useSound && useVibrate -> CHANNEL_SOUND_VIBRATE
            useSound -> CHANNEL_SOUND_ONLY
            useVibrate -> CHANNEL_VIBRATE_ONLY
            else -> CHANNEL_SILENT
        }
        val channelName = when {
            useSound && useVibrate -> "Link999 (Âm thanh & Rung)"
            useSound -> "Link999 (Chỉ âm thanh)"
            useVibrate -> "Link999 (Chỉ rung)"
            else -> "Link999 (Im lặng)"
        }
        val defaultSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val vibrationPattern = longArrayOf(0, 300, 150, 300)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                channelName,
                if (useSound || useVibrate) NotificationManager.IMPORTANCE_HIGH else NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Nhận dữ liệu từ kiemgao.py"
                enableVibration(useVibrate)
                if (useVibrate) {
                    this.vibrationPattern = vibrationPattern
                }
                if (useSound) {
                    val attrs = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                    setSound(defaultSound, attrs)
                } else {
                    setSound(null, null)
                }
            }
            manager.createNotificationChannel(channel)
        }

        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(if (useSound || useVibrate) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_LOW)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        if (!title.isNullOrBlank()) {
            builder.setContentTitle(title)
        }

        if (useSound) {
            builder.setSound(defaultSound)
        } else {
            builder.setSilent(true)
        }
        if (useVibrate) {
            builder.setVibrate(vibrationPattern)
        }
        if (autoDismissSec > 0) {
            builder.setTimeoutAfter(autoDismissSec * 1000L)
        }

        manager.notify(NOTIFICATION_ID, builder.build())
    }

    companion object {
        const val PREFS_NAME = "botalert_prefs"
        const val ACTION_DATA_UPDATED = "com.example.botalert.DATA_UPDATED"
        const val CHANNEL_SOUND_VIBRATE = "botalert_sound_vibrate"
        const val CHANNEL_SOUND_ONLY = "botalert_sound_only"
        const val CHANNEL_VIBRATE_ONLY = "botalert_vibrate_only"
        const val CHANNEL_SILENT = "botalert_silent"
        const val NOTIFICATION_ID = 1001

        const val KEY_LAST_MESSAGE = "last_message"
        const val KEY_UPDATED_AT = "updated_at"
        const val KEY_APP_WIN_SINGLE_LINE = "app_win_single_line"

        const val KEY_NOTIFY_SOUND = "notify_sound"
        const val KEY_NOTIFY_VIBRATE = "notify_vibrate"
        const val KEY_NOTIFY_TTS = "notify_tts"
        const val KEY_TTS_REPEAT_COUNT = "tts_repeat_count"
        const val KEY_SOUND_DURATION_SEC = "sound_duration_sec"
        const val KEY_VIBRATE_DURATION_SEC = "vibrate_duration_sec"

        @Volatile
        private var activeTts: TextToSpeech? = null

        fun priceToVietnameseWords(amount: Long): String {
            if (amount <= 0) return "không đồng"
            val digits = arrayOf("không", "một", "hai", "ba", "bốn", "năm", "sáu", "bảy", "tám", "chín")
            fun readTwo(n: Int): String {
                val t = n / 10
                val u = n % 10
                return when {
                    t == 0 -> digits[u]
                    t == 1 -> when (u) {
                        0 -> "mười"
                        5 -> "mười lăm"
                        else -> "mười ${digits[u]}"
                    }
                    else -> when (u) {
                        0 -> "${digits[t]} mươi"
                        1 -> "${digits[t]} mươi mốt"
                        5 -> "${digits[t]} mươi lăm"
                        else -> "${digits[t]} mươi ${digits[u]}"
                    }
                }
            }
            val parts = mutableListOf<String>()
            val millions = (amount / 1_000_000).toInt()
            val thousands = ((amount % 1_000_000) / 1000).toInt()
            val remainder = (amount % 1000).toInt()
            if (millions > 0) {
                parts.add("${readTwo(millions)} triệu")
            }
            if (thousands > 0) {
                parts.add("${readTwo(thousands)} nghìn")
            }
            if (remainder > 0) {
                val hundreds = remainder / 100
                val tensUnits = remainder % 100
                if (hundreds > 0) parts.add("${digits[hundreds]} trăm")
                if (tensUnits > 0) {
                    if (tensUnits < 10 && (hundreds > 0 || thousands > 0 || millions > 0)) {
                        parts.add("lẻ ${digits[tensUnits]}")
                    } else {
                        parts.add(readTwo(tensUnits))
                    }
                }
            }
            return parts.joinToString(", ") + " đồng"
        }

        fun speakVietnamese(context: Context, text: String, repeatCount: Int = 1) {
            try {
                val appCtx = context.applicationContext
                activeTts?.shutdown()
                var ttsRef: TextToSpeech? = null
                ttsRef = TextToSpeech(appCtx) { status ->
                    if (status == TextToSpeech.SUCCESS) {
                        val viLocale = Locale.forLanguageTag("vi-VN")
                        ttsRef?.language = viLocale
                        ttsRef?.setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_ALARM)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                                .build()
                        )
                        val times = repeatCount.coerceIn(1, 10)
                        for (i in 0 until times) {
                            val mode = if (i == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
                            ttsRef?.speak(text, mode, null, "link999_tts_$i")
                        }
                    }
                }
                activeTts = ttsRef
            } catch (_: Exception) { }
        }
        const val KEY_ALERT_ONLY_ON_MATCH = "alert_only_on_match"

        fun playCustomAlert(
            context: Context,
            useSound: Boolean,
            soundSec: Int,
            useVibrate: Boolean,
            vibrateSec: Int
        ) {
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
                    Handler(Looper.getMainLooper()).postDelayed({
                        try {
                            if (player.isPlaying) {
                                player.stop()
                            }
                            player.release()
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
                    val pattern = longArrayOf(0, 600, 200)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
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
                            vibrator.cancel()
                        } catch (_: Exception) { }
                    }, vibrateSec * 1000L)
                } catch (_: Exception) { }
            }
        }

        const val KEY_SELL_ALERT_ENABLED = "sell_alert_enabled"
        const val KEY_SELL_ALERT_MODE = "sell_alert_mode"
        const val KEY_SELL_ALERT_VAL1 = "sell_alert_val1"
        const val KEY_SELL_ALERT_VAL2 = "sell_alert_val2"

        const val KEY_BUY_ALERT_ENABLED = "buy_alert_enabled"
        const val KEY_BUY_ALERT_MODE = "buy_alert_mode"
        const val KEY_BUY_ALERT_VAL1 = "buy_alert_val1"
        const val KEY_BUY_ALERT_VAL2 = "buy_alert_val2"

        const val KEY_APP_G4S_ALERT_ENABLED = "app_g4s_alert_enabled"
        const val KEY_APP_SOCIAL_ALERT_ENABLED = "app_social_alert_enabled"
        const val KEY_WIN_G4S_ALERT_ENABLED = "win_g4s_alert_enabled"
        const val KEY_WIN_SOCIAL_ALERT_ENABLED = "win_social_alert_enabled"

        const val KEY_FREQ_MODE = "freq_mode"
        const val KEY_FREQ_SKIP_COUNT = "freq_skip_count"
        const val KEY_FREQ_SKIPPED_SO_FAR = "freq_skipped_so_far"
        const val KEY_AUTO_DISMISS_SEC = "auto_dismiss_sec"
        const val FREQ_ALWAYS = "ALWAYS"
        const val FREQ_CUSTOM = "CUSTOM"
        const val FREQ_NONE = "NONE"

        const val MODE_GT = "GT"
        const val MODE_LT = "LT"
        const val MODE_BETWEEN = "BETWEEN"

        fun parseNumericPrice(raw: String?): Double? {
            if (raw.isNullOrBlank()) return null
            val cleaned = raw.trim().replace(",", "").replace(".", "").replace(" ", "")
            return cleaned.toDoubleOrNull()
        }

        fun extractPriceFromMessage(rawText: String, label: String): Double? {
            val regex = Regex("""$label\s*:\s*([\d.,]+)""", RegexOption.IGNORE_CASE)
            val match = regex.find(rawText) ?: return null
            return parseNumericPrice(match.groupValues[1])
        }

        fun matchesRule(
            price: Double?,
            enabled: Boolean,
            mode: String,
            val1Str: String,
            val2Str: String
        ): Boolean {
            if (!enabled || price == null) return false
            val v1 = parseNumericPrice(val1Str) ?: return false
            return when (mode) {
                MODE_GT -> price > v1
                MODE_LT -> price < v1
                MODE_BETWEEN -> {
                    val v2 = parseNumericPrice(val2Str) ?: return false
                    val low = minOf(v1, v2)
                    val high = maxOf(v1, v2)
                    price in low..high
                }
                else -> false
            }
        }

        fun extractCampaignCounts(rawText: String, siteLabel: String): Pair<Int, Int>? {
            val regex = Regex("""$siteLabel\s*:\s*(\d+)\s*-\s*(\d+)""", RegexOption.IGNORE_CASE)
            val match = regex.find(rawText) ?: return null
            val g4s = match.groupValues[1].toIntOrNull() ?: 0
            val social = match.groupValues[2].toIntOrNull() ?: 0
            return Pair(g4s, social)
        }

        fun evaluatePriceAlerts(
            rawText: String,
            data: Map<String, String>,
            prefs: SharedPreferences
        ): List<String> {
            val matched = mutableListOf<String>()
            val sellPrice = parseNumericPrice(data["sell_price"])
                ?: extractPriceFromMessage(rawText, "Sell")
            val buyPrice = parseNumericPrice(data["buy_price"])
                ?: extractPriceFromMessage(rawText, "Buy")

            if (matchesRule(
                    sellPrice,
                    prefs.getBoolean(KEY_SELL_ALERT_ENABLED, false),
                    prefs.getString(KEY_SELL_ALERT_MODE, MODE_GT) ?: MODE_GT,
                    prefs.getString(KEY_SELL_ALERT_VAL1, "") ?: "",
                    prefs.getString(KEY_SELL_ALERT_VAL2, "") ?: ""
                )
            ) {
                matched.add("SELL")
            }

            if (matchesRule(
                    buyPrice,
                    prefs.getBoolean(KEY_BUY_ALERT_ENABLED, false),
                    prefs.getString(KEY_BUY_ALERT_MODE, MODE_LT) ?: MODE_LT,
                    prefs.getString(KEY_BUY_ALERT_VAL1, "") ?: "",
                    prefs.getString(KEY_BUY_ALERT_VAL2, "") ?: ""
                )
            ) {
                matched.add("BUY")
            }

            extractCampaignCounts(rawText, "App")?.let { (g4s, social) ->
                if (prefs.getBoolean(KEY_APP_G4S_ALERT_ENABLED, true) && g4s != 0) {
                    matched.add("APP GG 4 STEPS")
                }
                if (prefs.getBoolean(KEY_APP_SOCIAL_ALERT_ENABLED, true) && social != 0) {
                    matched.add("APP SOCIAL")
                }
            }

            extractCampaignCounts(rawText, "Win")?.let { (g4s, social) ->
                if (prefs.getBoolean(KEY_WIN_G4S_ALERT_ENABLED, true) && g4s != 0) {
                    matched.add("WIN GG 4 STEPS")
                }
                if (prefs.getBoolean(KEY_WIN_SOCIAL_ALERT_ENABLED, true) && social != 0) {
                    matched.add("WIN SOCIAL")
                }
            }
            return matched
        }

        fun evaluateCampaignAlerts(
            rawText: String,
            prefs: SharedPreferences
        ): List<String> {
            val matched = mutableListOf<String>()
            extractCampaignCounts(rawText, "App")?.let { (g4s, social) ->
                if (prefs.getBoolean(KEY_APP_G4S_ALERT_ENABLED, true) && g4s != 0) {
                    matched.add("APP GG 4 STEPS")
                }
                if (prefs.getBoolean(KEY_APP_SOCIAL_ALERT_ENABLED, true) && social != 0) {
                    matched.add("APP SOCIAL")
                }
            }
            extractCampaignCounts(rawText, "Win")?.let { (g4s, social) ->
                if (prefs.getBoolean(KEY_WIN_G4S_ALERT_ENABLED, true) && g4s != 0) {
                    matched.add("WIN GG 4 STEPS")
                }
                if (prefs.getBoolean(KEY_WIN_SOCIAL_ALERT_ENABLED, true) && social != 0) {
                    matched.add("WIN SOCIAL")
                }
            }
            return matched
        }

        fun formatMessageForDisplay(rawText: String, singleLine: Boolean): String {
            if (rawText.isBlank()) return rawText
            // Lọc bỏ 2 dòng Sell và Buy cho bản khách hàng
            val filtered = rawText.lines().filterNot { line ->
                val t = line.trimStart()
                t.startsWith("Sell:", ignoreCase = true) || t.startsWith("Buy", ignoreCase = true)
            }
            if (!singleLine) return filtered.joinToString("\n")
            val appIdx = filtered.indexOfFirst { it.trimStart().startsWith("App:", ignoreCase = true) }
            val winIdx = filtered.indexOfFirst { it.trimStart().startsWith("Win:", ignoreCase = true) }
            if (appIdx == -1 || winIdx == -1 || appIdx == winIdx) return filtered.joinToString("\n")

            val combined = "${filtered[appIdx].trim()} | ${filtered[winIdx].trim()}"
            val result = mutableListOf<String>()
            for (i in filtered.indices) {
                when (i) {
                    appIdx -> result.add(combined)
                    winIdx -> Unit
                    else -> result.add(filtered[i])
                }
            }
            return result.joinToString("\n")
        }
        const val KEY_APP_G4S = "app_g4s"
        const val KEY_APP_SOCIAL = "app_social"
        const val KEY_WIN_G4S = "win_g4s"
        const val KEY_WIN_SOCIAL = "win_social"
        const val KEY_SELL_PRICE = "sell_price"
        const val KEY_SELL_MIN = "sell_min"
        const val KEY_SELL_MAX = "sell_max"
        const val KEY_BUY_PRICE = "buy_price"
        const val KEY_BUY_MIN = "buy_min"
        const val KEY_BUY_MAX = "buy_max"
    }
}
