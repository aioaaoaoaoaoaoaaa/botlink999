package com.example.botalert

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.botalert.ui.theme.BotAlertTheme
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessaging

class MainActivity : ComponentActivity() {

    private val lastMessageState = mutableStateOf("Chưa nhận dữ liệu từ bot...")
    private val updatedAtState = mutableStateOf("")
    private val topicStatusState = mutableStateOf("Đang kết nối Firebase...")
    private val appWinSingleLineState = mutableStateOf(false)
    private val showSettingsDialogState = mutableStateOf(false)

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Kết quả cấp quyền thông báo */ }

    private val dataUpdatedReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            loadSavedData()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        requestNotificationPermissionIfNeeded()
        loadSavedData()
        subscribeToBotTopic()

        setContent {
            BotAlertTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    val displayMessage = BotMessagingService.formatMessageForDisplay(
                        lastMessageState.value,
                        appWinSingleLineState.value
                    )
                    BotAlertScreen(
                        statusText = topicStatusState.value,
                        messageText = displayMessage,
                        updatedAt = updatedAtState.value,
                        onOpenSettings = { showSettingsDialogState.value = true },
                        modifier = Modifier.padding(innerPadding)
                    )

                    if (showSettingsDialogState.value) {
                        SettingsDialog(
                            isSingleLine = appWinSingleLineState.value,
                            onSelectSingleLine = { singleLine ->
                                appWinSingleLineState.value = singleLine
                                getSharedPreferences(BotMessagingService.PREFS_NAME, Context.MODE_PRIVATE)
                                    .edit()
                                    .putBoolean(BotMessagingService.KEY_APP_WIN_SINGLE_LINE, singleLine)
                                    .apply()
                            },
                            onDismiss = { showSettingsDialogState.value = false }
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        loadSavedData()
        fetchLatestFromFirestore()
        val filter = IntentFilter(BotMessagingService.ACTION_DATA_UPDATED)
        ContextCompat.registerReceiver(
            this,
            dataUpdatedReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
    }

    override fun onPause() {
        super.onPause()
        unregisterReceiver(dataUpdatedReceiver)
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun subscribeToBotTopic() {
        FirebaseMessaging.getInstance().subscribeToTopic("botalert")
            .addOnCompleteListener { task ->
                topicStatusState.value = if (task.isSuccessful) {
                    "CONNECTED"
                } else {
                    "DISCONNECTED"
                }
            }
    }

    private fun fetchLatestFromFirestore() {
        FirebaseFirestore.getInstance()
            .collection("botalert")
            .document("latest")
            .get()
            .addOnSuccessListener { doc ->
                val message = doc.getString("message")
                val updatedAt = doc.getString("updated_at") ?: ""
                if (!message.isNullOrBlank()) {
                    val prefs = getSharedPreferences(BotMessagingService.PREFS_NAME, Context.MODE_PRIVATE)
                    prefs.edit()
                        .putString(BotMessagingService.KEY_LAST_MESSAGE, message)
                        .putString(BotMessagingService.KEY_UPDATED_AT, updatedAt)
                        .apply()
                    lastMessageState.value = message
                    updatedAtState.value = updatedAt
                }
            }
    }

    private fun loadSavedData() {
        val prefs = getSharedPreferences(BotMessagingService.PREFS_NAME, Context.MODE_PRIVATE)
        val savedMsg = prefs.getString(BotMessagingService.KEY_LAST_MESSAGE, null)
        if (!savedMsg.isNullOrBlank()) {
            lastMessageState.value = savedMsg
        }
        updatedAtState.value = prefs.getString(BotMessagingService.KEY_UPDATED_AT, "") ?: ""
        appWinSingleLineState.value = prefs.getBoolean(BotMessagingService.KEY_APP_WIN_SINGLE_LINE, false)
    }
}

@Composable
fun BotAlertScreen(
    statusText: String,
    messageText: String,
    updatedAt: String,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "BotAlert",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = when (statusText) {
                        "CONNECTED" -> Color(0xFF2E7D32)
                        "DISCONNECTED" -> Color(0xFFC62828)
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }
            TextButton(onClick = onOpenSettings) {
                Text(text = "⚙ Setting", fontSize = 15.sp, fontWeight = FontWeight.Medium)
            }
        }
        Card(
            modifier = Modifier.fillMaxWidth(),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Dữ liệu mới nhất từ bot",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = messageText,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 15.sp
                )
                if (updatedAt.isNotBlank()) {
                    Text(
                        text = "Cập nhật: $updatedAt",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun SettingsDialog(
    isSingleLine: Boolean,
    onSelectSingleLine: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "Cài đặt hiển thị & thông báo") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Cách hiển thị App và Win:",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectSingleLine(false) }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = !isSingleLine,
                        onClick = { onSelectSingleLine(false) }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "2 dòng như hiện tại")
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectSingleLine(true) }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = isSingleLine,
                        onClick = { onSelectSingleLine(true) }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "App và Win cùng dòng")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Đóng")
            }
        }
    )
}
