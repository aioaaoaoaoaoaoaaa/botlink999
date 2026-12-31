package com.example.botalert

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class BotMessagingService : FirebaseMessagingService() {

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)

        val data = message.data
        val rawText = data["message"] ?: message.notification?.body ?: return
        val updatedAt = data["updated_at"] ?: ""
        val title = data["title"] ?: message.notification?.title ?: "BotAlert"

        // Lưu dữ liệu mới nhất để MainActivity hiển thị & dùng cho setting sau này
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val isSingleLine = prefs.getBoolean(KEY_APP_WIN_SINGLE_LINE, false)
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

        // Hiển thị thông báo (sau này bạn sẽ thêm điều kiện đổ chuông ở đây)
        showNotification(title, formatMessageForDisplay(rawText, isSingleLine))
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        // Đã subscribe topic "botalert" ở MainActivity nên không cần lưu token riêng
    }

    private fun showNotification(title: String, body: String) {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "BotAlert Notifications",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Nhận dữ liệu từ kiemgao.py"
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

        val defaultSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setSound(defaultSound)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        manager.notify(NOTIFICATION_ID, notification)
    }

    companion object {
        const val PREFS_NAME = "botalert_prefs"
        const val ACTION_DATA_UPDATED = "com.example.botalert.DATA_UPDATED"
        const val CHANNEL_ID = "botalert_channel"
        const val NOTIFICATION_ID = 1001

        const val KEY_LAST_MESSAGE = "last_message"
        const val KEY_UPDATED_AT = "updated_at"
        const val KEY_APP_WIN_SINGLE_LINE = "app_win_single_line"

        fun formatMessageForDisplay(rawText: String, singleLine: Boolean): String {
            if (!singleLine || rawText.isBlank()) return rawText
            val lines = rawText.lines()
            val appIdx = lines.indexOfFirst { it.trimStart().startsWith("App:", ignoreCase = true) }
            val winIdx = lines.indexOfFirst { it.trimStart().startsWith("Win:", ignoreCase = true) }
            if (appIdx == -1 || winIdx == -1 || appIdx == winIdx) return rawText

            val appLine = lines[appIdx].trim()
            val winLine = lines[winIdx].trim()
            val combined = "$appLine | $winLine"

            val result = mutableListOf<String>()
            for (i in lines.indices) {
                when (i) {
                    appIdx -> result.add(combined)
                    winIdx -> Unit // đã gộp vào dòng App
                    else -> result.add(lines[i])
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
