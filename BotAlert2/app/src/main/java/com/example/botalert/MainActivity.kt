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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.botalert.ui.theme.BotAlertTheme
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessaging

class MainActivity : ComponentActivity() {

    private val lastMessageState = mutableStateOf("Chưa nhận dữ liệu từ bot...")
    private val updatedAtState = mutableStateOf("")
    private val topicStatusState = mutableStateOf("Connecting...")
    private val appWinSingleLineState = mutableStateOf(true)
    private val darkModeState = mutableStateOf(false)
    private val alertCardExpandedState = mutableStateOf(true)
    private val freqCardExpandedState = mutableStateOf(true)

    private val notifySoundState = mutableStateOf(true)
    private val notifyVibrateState = mutableStateOf(true)
    private val notifyTtsState = mutableStateOf(false)
    private val ttsRepeatCountState = mutableStateOf("1")
    private val soundDurationSecState = mutableStateOf("3")
    private val vibrateDurationSecState = mutableStateOf("5")

    private val appG4sAlertEnabledState = mutableStateOf(true)
    private val appSocialAlertEnabledState = mutableStateOf(true)
    private val winG4sAlertEnabledState = mutableStateOf(true)
    private val winSocialAlertEnabledState = mutableStateOf(true)

    private val freqModeState = mutableStateOf(BotMessagingService.FREQ_ALWAYS)
    private val autoDismissSecState = mutableStateOf("10")

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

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
            BotAlertTheme(darkTheme = darkModeState.value) {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    val displayMessage = BotMessagingService.formatMessageForDisplay(
                        lastMessageState.value,
                        appWinSingleLineState.value
                    )
                    BotAlertScreen(
                        statusText = topicStatusState.value,
                        messageText = displayMessage,
                        updatedAt = updatedAtState.value,
                        isSingleLine = appWinSingleLineState.value,
                        onSelectSingleLine = { singleLine ->
                            appWinSingleLineState.value = singleLine
                            saveBoolPref(BotMessagingService.KEY_APP_WIN_SINGLE_LINE, singleLine)
                        },
                        isDarkMode = darkModeState.value,
                        alertCardExpanded = alertCardExpandedState.value,
                        onToggleAlertCardExpanded = {
                            val next = !alertCardExpandedState.value
                            alertCardExpandedState.value = next
                            saveBoolPref("alert_card_expanded", next)
                        },
                        freqCardExpanded = freqCardExpandedState.value,
                        onToggleFreqCardExpanded = {
                            val next = !freqCardExpandedState.value
                            freqCardExpandedState.value = next
                            saveBoolPref("freq_card_expanded", next)
                        },
                        notifySound = notifySoundState.value,
                        onToggleSound = {
                            notifySoundState.value = it
                            saveBoolPref(BotMessagingService.KEY_NOTIFY_SOUND, it)
                        },
                        soundDurationSec = soundDurationSecState.value,
                        onSoundDurationChange = {
                            val filtered = it.filter { ch -> ch.isDigit() }
                            soundDurationSecState.value = filtered
                            saveStringPref(BotMessagingService.KEY_SOUND_DURATION_SEC, filtered)
                        },
                        notifyVibrate = notifyVibrateState.value,
                        onToggleVibrate = {
                            notifyVibrateState.value = it
                            saveBoolPref(BotMessagingService.KEY_NOTIFY_VIBRATE, it)
                        },
                        vibrateDurationSec = vibrateDurationSecState.value,
                        onVibrateDurationChange = {
                            val filtered = it.filter { ch -> ch.isDigit() }
                            vibrateDurationSecState.value = filtered
                            saveStringPref(BotMessagingService.KEY_VIBRATE_DURATION_SEC, filtered)
                        },
                        notifyTts = notifyTtsState.value,
                        onToggleTts = {
                            notifyTtsState.value = it
                            saveBoolPref(BotMessagingService.KEY_NOTIFY_TTS, it)
                        },
                        ttsRepeatCount = ttsRepeatCountState.value,
                        onTtsRepeatCountChange = {
                            val filtered = it.filter { ch -> ch.isDigit() }
                            ttsRepeatCountState.value = filtered
                            saveStringPref(BotMessagingService.KEY_TTS_REPEAT_COUNT, filtered)
                        },
                        appG4sAlertEnabled = appG4sAlertEnabledState.value,
                        onToggleAppG4s = {
                            appG4sAlertEnabledState.value = it
                            saveBoolPref(BotMessagingService.KEY_APP_G4S_ALERT_ENABLED, it)
                        },
                        appSocialAlertEnabled = appSocialAlertEnabledState.value,
                        onToggleAppSocial = {
                            appSocialAlertEnabledState.value = it
                            saveBoolPref(BotMessagingService.KEY_APP_SOCIAL_ALERT_ENABLED, it)
                        },
                        winG4sAlertEnabled = winG4sAlertEnabledState.value,
                        onToggleWinG4s = {
                            winG4sAlertEnabledState.value = it
                            saveBoolPref(BotMessagingService.KEY_WIN_G4S_ALERT_ENABLED, it)
                        },
                        winSocialAlertEnabled = winSocialAlertEnabledState.value,
                        onToggleWinSocial = {
                            winSocialAlertEnabledState.value = it
                            saveBoolPref(BotMessagingService.KEY_WIN_SOCIAL_ALERT_ENABLED, it)
                        },
                        freqMode = freqModeState.value,
                        onFreqModeChange = {
                            freqModeState.value = it
                            saveStringPref(BotMessagingService.KEY_FREQ_MODE, it)
                        },
                        autoDismissSec = autoDismissSecState.value,
                        onAutoDismissSecChange = {
                            val filtered = it.filter { ch -> ch.isDigit() }
                            autoDismissSecState.value = filtered
                            saveStringPref(BotMessagingService.KEY_AUTO_DISMISS_SEC, filtered)
                        },
                        onToggleDarkMode = {
                            val next = !darkModeState.value
                            darkModeState.value = next
                            saveBoolPref("dark_mode", next)
                        },
                        modifier = Modifier.padding(innerPadding)
                    )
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
                topicStatusState.value = if (task.isSuccessful) "CONNECTED" else "DISCONNECTED"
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

    private fun saveBoolPref(key: String, value: Boolean) {
        getSharedPreferences(BotMessagingService.PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(key, value)
            .apply()
    }

    private fun saveStringPref(key: String, value: String) {
        getSharedPreferences(BotMessagingService.PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(key, value)
            .apply()
    }

    private fun loadSavedData() {
        val prefs = getSharedPreferences(BotMessagingService.PREFS_NAME, Context.MODE_PRIVATE)
        val savedMsg = prefs.getString(BotMessagingService.KEY_LAST_MESSAGE, null)
        if (!savedMsg.isNullOrBlank()) {
            lastMessageState.value = savedMsg
        }
        updatedAtState.value = prefs.getString(BotMessagingService.KEY_UPDATED_AT, "") ?: ""
        appWinSingleLineState.value = prefs.getBoolean(BotMessagingService.KEY_APP_WIN_SINGLE_LINE, true)
        darkModeState.value = prefs.getBoolean("dark_mode", false)
        alertCardExpandedState.value = prefs.getBoolean("alert_card_expanded", true)
        freqCardExpandedState.value = prefs.getBoolean("freq_card_expanded", true)

        notifySoundState.value = prefs.getBoolean(BotMessagingService.KEY_NOTIFY_SOUND, true)
        notifyVibrateState.value = prefs.getBoolean(BotMessagingService.KEY_NOTIFY_VIBRATE, true)
        notifyTtsState.value = prefs.getBoolean(BotMessagingService.KEY_NOTIFY_TTS, false)
        ttsRepeatCountState.value = prefs.getString(BotMessagingService.KEY_TTS_REPEAT_COUNT, "1") ?: "1"
        soundDurationSecState.value = prefs.getString(BotMessagingService.KEY_SOUND_DURATION_SEC, "3") ?: "3"
        vibrateDurationSecState.value = prefs.getString(BotMessagingService.KEY_VIBRATE_DURATION_SEC, "5") ?: "5"

        appG4sAlertEnabledState.value = prefs.getBoolean(BotMessagingService.KEY_APP_G4S_ALERT_ENABLED, true)
        appSocialAlertEnabledState.value = prefs.getBoolean(BotMessagingService.KEY_APP_SOCIAL_ALERT_ENABLED, true)
        winG4sAlertEnabledState.value = prefs.getBoolean(BotMessagingService.KEY_WIN_G4S_ALERT_ENABLED, true)
        winSocialAlertEnabledState.value = prefs.getBoolean(BotMessagingService.KEY_WIN_SOCIAL_ALERT_ENABLED, true)

        val savedFreq = prefs.getString(BotMessagingService.KEY_FREQ_MODE, BotMessagingService.FREQ_ALWAYS)
        freqModeState.value = if (savedFreq == BotMessagingService.FREQ_NONE) {
            BotMessagingService.FREQ_NONE
        } else {
            BotMessagingService.FREQ_ALWAYS
        }
        autoDismissSecState.value = prefs.getString(BotMessagingService.KEY_AUTO_DISMISS_SEC, "10") ?: "10"
    }
}

@Composable
fun BotAlertScreen(
    statusText: String,
    messageText: String,
    updatedAt: String,
    isSingleLine: Boolean,
    onSelectSingleLine: (Boolean) -> Unit,
    isDarkMode: Boolean,
    alertCardExpanded: Boolean,
    onToggleAlertCardExpanded: () -> Unit,
    freqCardExpanded: Boolean,
    onToggleFreqCardExpanded: () -> Unit,
    notifySound: Boolean,
    onToggleSound: (Boolean) -> Unit,
    soundDurationSec: String,
    onSoundDurationChange: (String) -> Unit,
    notifyVibrate: Boolean,
    onToggleVibrate: (Boolean) -> Unit,
    vibrateDurationSec: String,
    onVibrateDurationChange: (String) -> Unit,
    notifyTts: Boolean,
    onToggleTts: (Boolean) -> Unit,
    ttsRepeatCount: String,
    onTtsRepeatCountChange: (String) -> Unit,
    appG4sAlertEnabled: Boolean,
    onToggleAppG4s: (Boolean) -> Unit,
    appSocialAlertEnabled: Boolean,
    onToggleAppSocial: (Boolean) -> Unit,
    winG4sAlertEnabled: Boolean,
    onToggleWinG4s: (Boolean) -> Unit,
    winSocialAlertEnabled: Boolean,
    onToggleWinSocial: (Boolean) -> Unit,
    freqMode: String,
    onFreqModeChange: (String) -> Unit,
    autoDismissSec: String,
    onAutoDismissSecChange: (String) -> Unit,
    onToggleDarkMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isConnected = statusText == "CONNECTED"
    val isDisconnected = statusText == "DISCONNECTED"
    val statusColor = when {
        isConnected -> Color(0xFF10B981)
        isDisconnected -> Color(0xFFEF4444)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                }
            }
    ) {
        Text(
            text = "Hoài Nam",
            fontFamily = FontFamily.Cursive,
            fontSize = 90.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f),
            modifier = Modifier
                .align(Alignment.Center)
                .rotate(-18f)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .padding(horizontal = 16.dp)
        ) {
            // Fixed Header bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = buildAnnotatedString {
                            append("Link999")
                            addStyle(
                                SpanStyle(fontSize = 26.sp, fontWeight = FontWeight.ExtraBold),
                                0, 7
                            )
                            append(" v2")
                            addStyle(
                                SpanStyle(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                7, 10
                            )
                        },
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Surface(
                        color = statusColor.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(50)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(statusColor)
                            )
                            Text(
                                text = statusText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = statusColor
                            )
                        }
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    tonalElevation = 2.dp,
                    modifier = Modifier.noRippleClickable { onToggleDarkMode() }
                ) {
                    Text(
                        text = if (isDarkMode) "☀️" else "🌙",
                        fontSize = 18.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }

            // Scrollable cards area
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Card 1: BOT TELEGRAM (only App & Win)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                    border = BorderStroke(1.dp, Color.Black),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "BOT TELEGRAM",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    letterSpacing = 0.8.sp
                                )
                                ModeButton(
                                    label = if (isSingleLine) "1" else "2",
                                    selected = true,
                                    onClick = { onSelectSingleLine(!isSingleLine) }
                                )
                            }
                            if (updatedAt.isNotBlank()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = updatedAt,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                        val redLabelColor = if (isDarkMode) Color(0xFFF87171) else Color(0xFFDC2626)
                        val coloredMessage = buildAnnotatedString {
                            append(messageText)
                            Regex("""\b(App|Win)\s*:""").findAll(messageText).forEach { match ->
                                addStyle(
                                    style = SpanStyle(color = redLabelColor, fontWeight = FontWeight.Bold),
                                    start = match.range.first,
                                    end = match.range.last + 1
                                )
                            }
                        }
                        Text(
                            text = coloredMessage,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 14.sp,
                            lineHeight = 22.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Card 2: TRẠNG THÁI CẢNH BÁO
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                    border = BorderStroke(1.dp, Color.Black),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "TRẠNG THÁI CẢNH BÁO",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (alertCardExpanded) {
                                    if (isDarkMode) Color(0xFF22D3EE) else Color(0xFF00ACC1)
                                } else {
                                    Color(0xFFC62828)
                                },
                                letterSpacing = 0.8.sp,
                                modifier = Modifier
                                    .noRippleClickable { onToggleAlertCardExpanded() }
                                    .padding(vertical = 4.dp)
                            )
                        }
                        if (alertCardExpanded) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Giọng nói",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (notifyTts) Color(0xFF2E7D32) else Color(0xFFC62828),
                                        modifier = Modifier.noRippleClickable { onToggleTts(!notifyTts) }
                                    )
                                    Text(
                                        text = "Đọc thông báo thành tiếng",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    CompactNumberBox(
                                        value = ttsRepeatCount,
                                        onValueChange = onTtsRepeatCountChange,
                                        enabled = notifyTts
                                    )
                                    Text(
                                        text = "lần",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(
                                            alpha = if (notifyTts) 1f else 0.4f
                                        )
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Âm thanh",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (notifySound) Color(0xFF2E7D32) else Color(0xFFC62828),
                                        modifier = Modifier.noRippleClickable { onToggleSound(!notifySound) }
                                    )
                                    Text(
                                        text = "Kêu chuông khi có thông báo",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    CompactNumberBox(
                                        value = soundDurationSec,
                                        onValueChange = onSoundDurationChange,
                                        enabled = notifySound
                                    )
                                    Text(
                                        text = "s",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(
                                            alpha = if (notifySound) 1f else 0.4f
                                        )
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Rung",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (notifyVibrate) Color(0xFF2E7D32) else Color(0xFFC62828),
                                        modifier = Modifier.noRippleClickable { onToggleVibrate(!notifyVibrate) }
                                    )
                                    Text(
                                        text = "Rung máy khi có thông báo",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    CompactNumberBox(
                                        value = vibrateDurationSec,
                                        onValueChange = onVibrateDurationChange,
                                        enabled = notifyVibrate
                                    )
                                    Text(
                                        text = "s",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(
                                            alpha = if (notifyVibrate) 1f else 0.4f
                                        )
                                    )
                                }
                            }
                            HorizontalDivider()
                            Text(
                                text = "Thông báo khi chiến dịch có view (tức khác 0)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            CampaignToggleRow("APP:", appG4sAlertEnabled, onToggleAppG4s, appSocialAlertEnabled, onToggleAppSocial)
                            CampaignToggleRow("WIN:", winG4sAlertEnabled, onToggleWinG4s, winSocialAlertEnabled, onToggleWinSocial)
                        }
                    }
                }

                // Card 3: TẦN SUẤT THÔNG BÁO
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                    border = BorderStroke(1.dp, Color.Black),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "TẦN SUẤT THÔNG BÁO",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (freqCardExpanded) {
                                if (isDarkMode) Color(0xFF22D3EE) else Color(0xFF00ACC1)
                            } else {
                                Color(0xFFC62828)
                            },
                            letterSpacing = 0.8.sp,
                            modifier = Modifier
                                .noRippleClickable { onToggleFreqCardExpanded() }
                                .padding(vertical = 4.dp)
                        )
                        if (freqCardExpanded) {
                            val anyAlertConditionOn = appG4sAlertEnabled || appSocialAlertEnabled ||
                                winG4sAlertEnabled || winSocialAlertEnabled
                            Text(
                                text = "Luôn luôn thông báo",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = when {
                                    anyAlertConditionOn -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                    freqMode == BotMessagingService.FREQ_ALWAYS -> Color(0xFF2E7D32)
                                    else -> Color(0xFFC62828)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .noRippleClickable(enabled = !anyAlertConditionOn) {
                                        onFreqModeChange(BotMessagingService.FREQ_ALWAYS)
                                    }
                                    .padding(vertical = 4.dp)
                            )
                            Text(
                                text = "Không thông báo",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (freqMode == BotMessagingService.FREQ_NONE) Color(0xFF2E7D32) else Color(0xFFC62828),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .noRippleClickable {
                                        onFreqModeChange(
                                            if (freqMode == BotMessagingService.FREQ_NONE) BotMessagingService.FREQ_ALWAYS
                                            else BotMessagingService.FREQ_NONE
                                        )
                                    }
                                    .padding(vertical = 4.dp)
                            )
                            HorizontalDivider()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Tự ẩn thông báo sau",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    CompactNumberBox(
                                        value = autoDismissSec,
                                        onValueChange = onAutoDismissSecChange
                                    )
                                    Text(
                                        text = "s",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CampaignToggleRow(
    siteLabel: String,
    g4sEnabled: Boolean,
    onToggleG4s: (Boolean) -> Unit,
    socialEnabled: Boolean,
    onToggleSocial: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = siteLabel,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.width(42.dp)
        )
        Text(
            text = buildAnnotatedString {
                append("GG 4 STEPS")
                addStyle(
                    SpanStyle(
                        color = if (g4sEnabled) Color(0xFF2E7D32) else Color(0xFFC62828),
                        fontWeight = FontWeight.SemiBold
                    ),
                    0, 10
                )
                append(" ≠ 0")
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .noRippleClickable { onToggleG4s(!g4sEnabled) }
                .padding(vertical = 4.dp)
        )
        Text(
            text = buildAnnotatedString {
                append("Social")
                addStyle(
                    SpanStyle(
                        color = if (socialEnabled) Color(0xFF2E7D32) else Color(0xFFC62828),
                        fontWeight = FontWeight.SemiBold
                    ),
                    0, 6
                )
                append(" ≠ 0")
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .noRippleClickable { onToggleSocial(!socialEnabled) }
                .padding(vertical = 4.dp)
        )
    }
}

@Composable
private fun Modifier.noRippleClickable(enabled: Boolean = true, onClick: () -> Unit): Modifier =
    this.clickable(
        enabled = enabled,
        indication = null,
        interactionSource = remember { MutableInteractionSource() },
        onClick = onClick
    )

@Composable
private fun CompactNumberBox(
    value: String,
    onValueChange: (String) -> Unit,
    enabled: Boolean = true
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (enabled) 0.55f else 0.3f),
        modifier = Modifier
            .width(56.dp)
            .height(34.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 6.dp)
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                enabled = enabled,
                singleLine = true,
                textStyle = TextStyle(
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else 0.4f),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun ModeButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val activeColor = Color(0xFF2E7D32)
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = Color.Transparent,
        border = if (selected) BorderStroke(1.dp, activeColor) else null,
        modifier = Modifier
            .height(18.dp)
            .noRippleClickable { onClick() }
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            Text(
                text = label,
                fontSize = 12.sp,
                lineHeight = 14.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                color = if (selected) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
