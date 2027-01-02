package com.example.botalert

import android.Manifest
import android.content.BroadcastReceiver
import java.util.Calendar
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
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
    private val showSettingsDialogState = mutableStateOf(false)
    private val darkModeState = mutableStateOf(false)
    private val alertCardExpandedState = mutableStateOf(true)
    private val freqCardExpandedState = mutableStateOf(true)
    private val alarmCardExpandedState = mutableStateOf(true)
    private val alarmsState = mutableStateOf<List<AlarmItem>>(emptyList())

    private val notifySoundState = mutableStateOf(true)
    private val notifyVibrateState = mutableStateOf(true)
    private val notifyTtsState = mutableStateOf(false)
    private val ttsRepeatCountState = mutableStateOf("1")
    private val soundDurationSecState = mutableStateOf("3")
    private val vibrateDurationSecState = mutableStateOf("3")

    private val sellAlertEnabledState = mutableStateOf(false)
    private val sellAlertModeState = mutableStateOf(BotMessagingService.MODE_GT)
    private val sellAlertVal1State = mutableStateOf("")
    private val sellAlertVal2State = mutableStateOf("")

    private val buyAlertEnabledState = mutableStateOf(false)
    private val buyAlertModeState = mutableStateOf(BotMessagingService.MODE_LT)
    private val buyAlertVal1State = mutableStateOf("")
    private val buyAlertVal2State = mutableStateOf("")

    private val appG4sAlertEnabledState = mutableStateOf(true)
    private val appSocialAlertEnabledState = mutableStateOf(true)
    private val winG4sAlertEnabledState = mutableStateOf(true)
    private val winSocialAlertEnabledState = mutableStateOf(true)

    private val freqModeState = mutableStateOf(BotMessagingService.FREQ_ALWAYS)
    private val freqSkipCountState = mutableStateOf("3")
    private val autoDismissSecState = mutableStateOf("5")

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
                        alarmCardExpanded = alarmCardExpandedState.value,
                        onToggleAlarmCardExpanded = {
                            val next = !alarmCardExpandedState.value
                            alarmCardExpandedState.value = next
                            saveBoolPref("alarm_card_expanded", next)
                        },
                        alarms = alarmsState.value,
                        onAddAlarm = {
                            val cal = Calendar.getInstance()
                            cal.add(Calendar.MINUTE, 5)
                            val newItem = AlarmItem(
                                id = AlarmReceiver.nextAlarmId(this),
                                hour = cal.get(Calendar.HOUR_OF_DAY),
                                minute = cal.get(Calendar.MINUTE),
                                day = cal.get(Calendar.DAY_OF_MONTH),
                                month = cal.get(Calendar.MONTH) + 1,
                                year = cal.get(Calendar.YEAR),
                                enabled = true
                            )
                            val newList = alarmsState.value + newItem
                            alarmsState.value = newList
                            AlarmReceiver.saveAlarms(this, newList)
                            AlarmReceiver.scheduleAlarm(this, newItem)
                        },
                        onUpdateAlarm = { updatedItem ->
                            var finalItem = updatedItem
                            if (AlarmReceiver.toMillis(finalItem) <= System.currentTimeMillis()) {
                                val nextCal = Calendar.getInstance().apply {
                                    set(Calendar.HOUR_OF_DAY, finalItem.hour)
                                    set(Calendar.MINUTE, finalItem.minute)
                                    set(Calendar.SECOND, 0)
                                    set(Calendar.MILLISECOND, 0)
                                    if (timeInMillis <= System.currentTimeMillis()) {
                                        add(Calendar.DAY_OF_YEAR, 1)
                                    }
                                }
                                finalItem = finalItem.copy(
                                    day = nextCal.get(Calendar.DAY_OF_MONTH),
                                    month = nextCal.get(Calendar.MONTH) + 1,
                                    year = nextCal.get(Calendar.YEAR)
                                )
                            }
                            val newList = alarmsState.value.map { if (it.id == finalItem.id) finalItem else it }
                            alarmsState.value = newList
                            AlarmReceiver.saveAlarms(this, newList)
                            if (finalItem.enabled) {
                                AlarmReceiver.scheduleAlarm(this, finalItem)
                            } else {
                                AlarmReceiver.cancelAlarm(this, finalItem.id)
                            }
                        },
                        onToggleAlarmItem = { item ->
                            val updatedItem = item.copy(enabled = !item.enabled)
                            val newList = alarmsState.value.map { if (it.id == item.id) updatedItem else it }
                            alarmsState.value = newList
                            AlarmReceiver.saveAlarms(this, newList)
                            if (updatedItem.enabled) {
                                AlarmReceiver.scheduleAlarm(this, updatedItem)
                            } else {
                                AlarmReceiver.cancelAlarm(this, updatedItem.id)
                            }
                        },
                        onDeleteAlarm = { item ->
                            AlarmReceiver.cancelAlarm(this, item.id)
                            val newList = alarmsState.value.filter { it.id != item.id }
                            alarmsState.value = newList
                            AlarmReceiver.saveAlarms(this, newList)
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
                        vibrateDurationSec = vibrateDurationSecState.value,
                        onVibrateDurationChange = {
                            val filtered = it.filter { ch -> ch.isDigit() }
                            vibrateDurationSecState.value = filtered
                            saveStringPref(BotMessagingService.KEY_VIBRATE_DURATION_SEC, filtered)
                        },
                        sellEnabled = sellAlertEnabledState.value,
                        onToggleSell = {
                            sellAlertEnabledState.value = it
                            saveBoolPref(BotMessagingService.KEY_SELL_ALERT_ENABLED, it)
                        },
                        sellMode = sellAlertModeState.value,
                        onSellModeChange = {
                            sellAlertModeState.value = it
                            saveStringPref(BotMessagingService.KEY_SELL_ALERT_MODE, it)
                        },
                        sellVal1 = sellAlertVal1State.value,
                        onSellVal1Change = {
                            sellAlertVal1State.value = it
                            saveStringPref(BotMessagingService.KEY_SELL_ALERT_VAL1, it)
                        },
                        sellVal2 = sellAlertVal2State.value,
                        onSellVal2Change = {
                            sellAlertVal2State.value = it
                            saveStringPref(BotMessagingService.KEY_SELL_ALERT_VAL2, it)
                        },
                        buyEnabled = buyAlertEnabledState.value,
                        onToggleBuy = {
                            buyAlertEnabledState.value = it
                            saveBoolPref(BotMessagingService.KEY_BUY_ALERT_ENABLED, it)
                        },
                        buyMode = buyAlertModeState.value,
                        onBuyModeChange = {
                            buyAlertModeState.value = it
                            saveStringPref(BotMessagingService.KEY_BUY_ALERT_MODE, it)
                        },
                        buyVal1 = buyAlertVal1State.value,
                        onBuyVal1Change = {
                            buyAlertVal1State.value = it
                            saveStringPref(BotMessagingService.KEY_BUY_ALERT_VAL1, it)
                        },
                        buyVal2 = buyAlertVal2State.value,
                        onBuyVal2Change = {
                            buyAlertVal2State.value = it
                            saveStringPref(BotMessagingService.KEY_BUY_ALERT_VAL2, it)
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
                            getSharedPreferences(BotMessagingService.PREFS_NAME, Context.MODE_PRIVATE)
                                .edit().putInt(BotMessagingService.KEY_FREQ_SKIPPED_SO_FAR, 0).apply()
                        },
                        freqSkipCount = freqSkipCountState.value,
                        onFreqSkipCountChange = {
                            val filtered = it.filter { ch -> ch.isDigit() }
                            freqSkipCountState.value = filtered
                            saveStringPref(BotMessagingService.KEY_FREQ_SKIP_COUNT, filtered)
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
                        onOpenSettings = { showSettingsDialogState.value = true },
                        modifier = Modifier.padding(innerPadding)
                    )

                    if (showSettingsDialogState.value) {
                        SettingsDialog(
                            isSingleLine = appWinSingleLineState.value,
                            onSelectSingleLine = { singleLine ->
                                appWinSingleLineState.value = singleLine
                                saveBoolPref(BotMessagingService.KEY_APP_WIN_SINGLE_LINE, singleLine)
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
        alarmCardExpandedState.value = prefs.getBoolean("alarm_card_expanded", true)
        alarmsState.value = AlarmReceiver.loadAlarms(this)

        notifySoundState.value = prefs.getBoolean(BotMessagingService.KEY_NOTIFY_SOUND, true)
        notifyVibrateState.value = prefs.getBoolean(BotMessagingService.KEY_NOTIFY_VIBRATE, true)
        notifyTtsState.value = prefs.getBoolean(BotMessagingService.KEY_NOTIFY_TTS, false)
        ttsRepeatCountState.value = prefs.getString(BotMessagingService.KEY_TTS_REPEAT_COUNT, "1") ?: "1"
        soundDurationSecState.value = prefs.getString(BotMessagingService.KEY_SOUND_DURATION_SEC, "3") ?: "3"
        vibrateDurationSecState.value = prefs.getString(BotMessagingService.KEY_VIBRATE_DURATION_SEC, "3") ?: "3"

        sellAlertEnabledState.value = prefs.getBoolean(BotMessagingService.KEY_SELL_ALERT_ENABLED, false)
        sellAlertModeState.value = prefs.getString(BotMessagingService.KEY_SELL_ALERT_MODE, BotMessagingService.MODE_GT)
            ?: BotMessagingService.MODE_GT
        sellAlertVal1State.value = prefs.getString(BotMessagingService.KEY_SELL_ALERT_VAL1, "") ?: ""
        sellAlertVal2State.value = prefs.getString(BotMessagingService.KEY_SELL_ALERT_VAL2, "") ?: ""

        buyAlertEnabledState.value = prefs.getBoolean(BotMessagingService.KEY_BUY_ALERT_ENABLED, false)
        buyAlertModeState.value = prefs.getString(BotMessagingService.KEY_BUY_ALERT_MODE, BotMessagingService.MODE_LT)
            ?: BotMessagingService.MODE_LT
        buyAlertVal1State.value = prefs.getString(BotMessagingService.KEY_BUY_ALERT_VAL1, "") ?: ""
        buyAlertVal2State.value = prefs.getString(BotMessagingService.KEY_BUY_ALERT_VAL2, "") ?: ""

        appG4sAlertEnabledState.value = prefs.getBoolean(BotMessagingService.KEY_APP_G4S_ALERT_ENABLED, true)
        appSocialAlertEnabledState.value = prefs.getBoolean(BotMessagingService.KEY_APP_SOCIAL_ALERT_ENABLED, true)
        winG4sAlertEnabledState.value = prefs.getBoolean(BotMessagingService.KEY_WIN_G4S_ALERT_ENABLED, true)
        winSocialAlertEnabledState.value = prefs.getBoolean(BotMessagingService.KEY_WIN_SOCIAL_ALERT_ENABLED, true)

        freqModeState.value = prefs.getString(BotMessagingService.KEY_FREQ_MODE, BotMessagingService.FREQ_ALWAYS)
            ?: BotMessagingService.FREQ_ALWAYS
        freqSkipCountState.value = prefs.getString(BotMessagingService.KEY_FREQ_SKIP_COUNT, "3") ?: "3"
        autoDismissSecState.value = prefs.getString(BotMessagingService.KEY_AUTO_DISMISS_SEC, "5") ?: "5"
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
    alarmCardExpanded: Boolean,
    onToggleAlarmCardExpanded: () -> Unit,
    alarms: List<AlarmItem>,
    onAddAlarm: () -> Unit,
    onUpdateAlarm: (AlarmItem) -> Unit,
    onToggleAlarmItem: (AlarmItem) -> Unit,
    onDeleteAlarm: (AlarmItem) -> Unit,
    notifySound: Boolean,
    onToggleSound: (Boolean) -> Unit,
    soundDurationSec: String,
    onSoundDurationChange: (String) -> Unit,
    notifyVibrate: Boolean,
    onToggleVibrate: (Boolean) -> Unit,
    notifyTts: Boolean,
    onToggleTts: (Boolean) -> Unit,
    ttsRepeatCount: String,
    onTtsRepeatCountChange: (String) -> Unit,
    vibrateDurationSec: String,
    onVibrateDurationChange: (String) -> Unit,
    sellEnabled: Boolean,
    onToggleSell: (Boolean) -> Unit,
    sellMode: String,
    onSellModeChange: (String) -> Unit,
    sellVal1: String,
    onSellVal1Change: (String) -> Unit,
    sellVal2: String,
    onSellVal2Change: (String) -> Unit,
    buyEnabled: Boolean,
    onToggleBuy: (Boolean) -> Unit,
    buyMode: String,
    onBuyModeChange: (String) -> Unit,
    buyVal1: String,
    onBuyVal1Change: (String) -> Unit,
    buyVal2: String,
    onBuyVal2Change: (String) -> Unit,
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
    freqSkipCount: String,
    onFreqSkipCountChange: (String) -> Unit,
    autoDismissSec: String,
    onAutoDismissSecChange: (String) -> Unit,
    onToggleDarkMode: () -> Unit,
    onOpenSettings: () -> Unit,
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
        // Signature watermark centered in background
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
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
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
        // Main data card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            border = BorderStroke(1.dp, Color.Black),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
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
                val blueLabelColor = MaterialTheme.colorScheme.secondary
                val redLabelColor = if (isDarkMode) Color(0xFFF87171) else Color(0xFFDC2626)
                val yellowPriceColor = if (isDarkMode) Color(0xFFFACC15) else Color(0xFFD97706)
                val coloredMessage = buildAnnotatedString {
                    append(messageText)
                    Regex("""\b(Sell|Buy)\s*:""").findAll(messageText).forEach { match ->
                        addStyle(
                            style = SpanStyle(color = blueLabelColor, fontWeight = FontWeight.Bold),
                            start = match.range.first,
                            end = match.range.last + 1
                        )
                    }
                    Regex("""\b(?:Sell|Buy)\s*:\s*([\d.,]+)""").findAll(messageText).forEach { match ->
                        val priceGroup = match.groups[1]
                        if (priceGroup != null) {
                            addStyle(
                                style = SpanStyle(color = yellowPriceColor, fontWeight = FontWeight.Bold),
                                start = priceGroup.range.first,
                                end = priceGroup.range.last + 1
                            )
                        }
                    }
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

        // Alert & notification settings card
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
                    if (alertCardExpanded) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Voice",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (notifyTts) Color(0xFF2E7D32) else Color(0xFFC62828),
                                modifier = Modifier
                                    .noRippleClickable { onToggleTts(!notifyTts) }
                                    .padding(vertical = 4.dp)
                            )
                            CompactNumberBox(
                                value = ttsRepeatCount,
                                onValueChange = onTtsRepeatCountChange,
                                enabled = notifyTts
                            )
                        }
                    }
                }
                if (alertCardExpanded) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Âm thanh",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (notifySound) Color(0xFF2E7D32) else Color(0xFFC62828),
                            modifier = Modifier
                                .noRippleClickable { onToggleSound(!notifySound) }
                                .padding(vertical = 4.dp)
                        )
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
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Rung",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (notifyVibrate) Color(0xFF2E7D32) else Color(0xFFC62828),
                            modifier = Modifier
                                .noRippleClickable { onToggleVibrate(!notifyVibrate) }
                                .padding(vertical = 4.dp)
                        )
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
                }
                HorizontalDivider()

                PriceAlertSection(
                    title = "Cảnh báo giá bán",
                    enabled = sellEnabled,
                    onToggle = onToggleSell,
                    mode = sellMode,
                    onModeChange = onSellModeChange,
                    val1 = sellVal1,
                    onVal1Change = onSellVal1Change,
                    val2 = sellVal2,
                    onVal2Change = onSellVal2Change
                )

                PriceAlertSection(
                    title = "Cảnh báo giá mua",
                    enabled = buyEnabled,
                    onToggle = onToggleBuy,
                    mode = buyMode,
                    onModeChange = onBuyModeChange,
                    val1 = buyVal1,
                    onVal1Change = onBuyVal1Change,
                    val2 = buyVal2,
                    onVal2Change = onBuyVal2Change
                )

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "APP:",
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
                                    color = if (appG4sAlertEnabled) Color(0xFF2E7D32) else Color(0xFFC62828),
                                    fontWeight = FontWeight.SemiBold
                                ),
                                0, 10
                            )
                            append(" ≠ 0")
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .noRippleClickable { onToggleAppG4s(!appG4sAlertEnabled) }
                            .padding(vertical = 4.dp)
                    )
                    Text(
                        text = buildAnnotatedString {
                            append("Social")
                            addStyle(
                                SpanStyle(
                                    color = if (appSocialAlertEnabled) Color(0xFF2E7D32) else Color(0xFFC62828),
                                    fontWeight = FontWeight.SemiBold
                                ),
                                0, 6
                            )
                            append(" ≠ 0")
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .noRippleClickable { onToggleAppSocial(!appSocialAlertEnabled) }
                            .padding(vertical = 4.dp)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "WIN:",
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
                                    color = if (winG4sAlertEnabled) Color(0xFF2E7D32) else Color(0xFFC62828),
                                    fontWeight = FontWeight.SemiBold
                                ),
                                0, 10
                            )
                            append(" ≠ 0")
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .noRippleClickable { onToggleWinG4s(!winG4sAlertEnabled) }
                            .padding(vertical = 4.dp)
                    )
                    Text(
                        text = buildAnnotatedString {
                            append("Social")
                            addStyle(
                                SpanStyle(
                                    color = if (winSocialAlertEnabled) Color(0xFF2E7D32) else Color(0xFFC62828),
                                    fontWeight = FontWeight.SemiBold
                                ),
                                0, 6
                            )
                            append(" ≠ 0")
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .noRippleClickable { onToggleWinSocial(!winSocialAlertEnabled) }
                            .padding(vertical = 4.dp)
                    )
                }
                }
            }
        }

        // Notification frequency card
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
                val anyAlertConditionOn = sellEnabled || buyEnabled ||
                    appG4sAlertEnabled || appSocialAlertEnabled ||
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Bỏ qua x tbao rồi tbao lại",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (freqMode == BotMessagingService.FREQ_CUSTOM) Color(0xFF2E7D32) else Color(0xFFC62828),
                        modifier = Modifier
                            .noRippleClickable {
                                onFreqModeChange(
                                    if (freqMode == BotMessagingService.FREQ_CUSTOM) BotMessagingService.FREQ_ALWAYS
                                    else BotMessagingService.FREQ_CUSTOM
                                )
                            }
                            .padding(vertical = 4.dp)
                    )
                    if (freqMode == BotMessagingService.FREQ_CUSTOM) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            CompactNumberBox(
                                value = freqSkipCount,
                                onValueChange = onFreqSkipCountChange
                            )
                            Text(
                                text = "tin",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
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

        // Alarm clock card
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "BÁO THỨC",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (alarmCardExpanded) {
                            if (isDarkMode) Color(0xFF22D3EE) else Color(0xFF00ACC1)
                        } else {
                            Color(0xFFC62828)
                        },
                        letterSpacing = 0.8.sp,
                        modifier = Modifier
                            .noRippleClickable { onToggleAlarmCardExpanded() }
                            .padding(vertical = 4.dp)
                    )
                    if (alarmCardExpanded) {
                        ModeButton(
                            label = "+ Thêm",
                            selected = true,
                            onClick = onAddAlarm
                        )
                    }
                }
                if (alarmCardExpanded) {
                    if (alarms.isEmpty()) {
                        Text(
                            text = "Chưa có hẹn giờ nào",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        alarms.forEachIndexed { idx, item ->
                            if (idx > 0) HorizontalDivider()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    InlineAlarmField(
                                        initialValue = String.format("%02d", item.hour),
                                        maxLen = 2,
                                        widthDp = 32,
                                        itemId = item.id,
                                        onValidValue = { v ->
                                            val h = v.toIntOrNull()?.coerceIn(0, 23) ?: return@InlineAlarmField
                                            onUpdateAlarm(item.copy(hour = h))
                                        }
                                    )
                                    Text(":", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    InlineAlarmField(
                                        initialValue = String.format("%02d", item.minute),
                                        maxLen = 2,
                                        widthDp = 32,
                                        itemId = item.id,
                                        onValidValue = { v ->
                                            val m = v.toIntOrNull()?.coerceIn(0, 59) ?: return@InlineAlarmField
                                            onUpdateAlarm(item.copy(minute = m))
                                        }
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    InlineAlarmField(
                                        initialValue = String.format("%02d", item.day),
                                        maxLen = 2,
                                        widthDp = 32,
                                        itemId = item.id,
                                        onValidValue = { v ->
                                            val d = v.toIntOrNull()?.coerceIn(1, 31) ?: return@InlineAlarmField
                                            onUpdateAlarm(item.copy(day = d))
                                        }
                                    )
                                    Text("/", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    InlineAlarmField(
                                        initialValue = String.format("%02d", item.month),
                                        maxLen = 2,
                                        widthDp = 32,
                                        itemId = item.id,
                                        onValidValue = { v ->
                                            val mo = v.toIntOrNull()?.coerceIn(1, 12) ?: return@InlineAlarmField
                                            onUpdateAlarm(item.copy(month = mo))
                                        }
                                    )
                                    Text("/", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    InlineAlarmField(
                                        initialValue = item.year.toString(),
                                        maxLen = 4,
                                        widthDp = 46,
                                        itemId = item.id,
                                        onValidValue = { v ->
                                            if (v.length == 4) {
                                                val y = v.toIntOrNull()?.coerceIn(2024, 2100) ?: return@InlineAlarmField
                                                onUpdateAlarm(item.copy(year = y))
                                            }
                                        }
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = if (item.enabled) "BẬT" else "TẮT",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (item.enabled) Color(0xFF2E7D32) else Color(0xFFC62828),
                                        modifier = Modifier
                                            .noRippleClickable { onToggleAlarmItem(item) }
                                            .padding(vertical = 4.dp)
                                    )
                                    Text(
                                        text = "×",
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier
                                            .noRippleClickable { onDeleteAlarm(item) }
                                            .padding(horizontal = 2.dp)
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
    }
}

@Composable
private fun StatusChip(
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier
) {
    val bg = if (active) Color(0xFF10B981).copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant
    val fg = if (active) Color(0xFF059669) else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(10.dp)
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun InlineAlarmField(
    initialValue: String,
    maxLen: Int,
    widthDp: Int,
    itemId: Int,
    onValidValue: (String) -> Unit
) {
    val fieldState = remember(itemId) {
        mutableStateOf(TextFieldValue(text = initialValue, selection = TextRange(initialValue.length)))
    }
    val focusedState = remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(initialValue, focusedState.value) {
        if (!focusedState.value) {
            fieldState.value = TextFieldValue(text = initialValue, selection = TextRange(initialValue.length))
        } else {
            kotlinx.coroutines.delay(50)
            val t = fieldState.value.text
            fieldState.value = fieldState.value.copy(selection = TextRange(t.length))
        }
    }
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        modifier = Modifier
            .width(widthDp.dp)
            .height(26.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            BasicTextField(
                value = fieldState.value,
                onValueChange = { raw ->
                    val filtered = raw.text.filter { it.isDigit() }.take(maxLen)
                    val cursor = raw.selection.end.coerceIn(0, filtered.length)
                    fieldState.value = TextFieldValue(text = filtered, selection = TextRange(cursor))
                },
                singleLine = true,
                textStyle = TextStyle(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Monospace,
                    textAlign = TextAlign.Center
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { state ->
                        focusedState.value = state.isFocused
                        if (state.isFocused) {
                            val t = fieldState.value.text
                            fieldState.value = fieldState.value.copy(selection = TextRange(t.length))
                        } else {
                            val rawText = fieldState.value.text
                            if (rawText.isEmpty() && maxLen == 2) {
                                fieldState.value = TextFieldValue("00", TextRange(2))
                                onValidValue("00")
                            } else if (rawText.isNotEmpty() && rawText != initialValue) {
                                onValidValue(rawText)
                            } else {
                                fieldState.value = TextFieldValue(initialValue, TextRange(initialValue.length))
                            }
                        }
                    }
            )
        }
    }
}

@Composable
fun AlarmEditDialog(
    initial: AlarmItem,
    onSave: (hour: Int, minute: Int, day: Int, month: Int, year: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val hourState = remember { mutableStateOf(String.format("%02d", initial.hour)) }
    val minuteState = remember { mutableStateOf(String.format("%02d", initial.minute)) }
    val dayState = remember { mutableStateOf(String.format("%02d", initial.day)) }
    val monthState = remember { mutableStateOf(String.format("%02d", initial.month)) }
    val yearState = remember { mutableStateOf(initial.year.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = if (initial.id == -1) "Thêm hẹn giờ" else "Chỉnh sửa hẹn giờ") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(text = "Giờ : Phút (24h)", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CompactTextInput(
                        value = hourState.value,
                        onValueChange = { hourState.value = it.filter { c -> c.isDigit() }.take(2) },
                        placeholder = "Giờ",
                        modifier = Modifier.weight(1f)
                    )
                    CompactTextInput(
                        value = minuteState.value,
                        onValueChange = { minuteState.value = it.filter { c -> c.isDigit() }.take(2) },
                        placeholder = "Phút",
                        modifier = Modifier.weight(1f)
                    )
                }
                Text(text = "Ngày / Tháng / Năm", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CompactTextInput(
                        value = dayState.value,
                        onValueChange = { dayState.value = it.filter { c -> c.isDigit() }.take(2) },
                        placeholder = "Ngày",
                        modifier = Modifier.weight(1f)
                    )
                    CompactTextInput(
                        value = monthState.value,
                        onValueChange = { monthState.value = it.filter { c -> c.isDigit() }.take(2) },
                        placeholder = "Tháng",
                        modifier = Modifier.weight(1f)
                    )
                    CompactTextInput(
                        value = yearState.value,
                        onValueChange = { yearState.value = it.filter { c -> c.isDigit() }.take(4) },
                        placeholder = "Năm",
                        modifier = Modifier.weight(1.3f)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val h = (hourState.value.toIntOrNull() ?: initial.hour).coerceIn(0, 23)
                val m = (minuteState.value.toIntOrNull() ?: initial.minute).coerceIn(0, 59)
                val d = (dayState.value.toIntOrNull() ?: initial.day).coerceIn(1, 31)
                val mo = (monthState.value.toIntOrNull() ?: initial.month).coerceIn(1, 12)
                val y = (yearState.value.toIntOrNull() ?: initial.year).coerceIn(2024, 2100)
                onSave(h, m, d, mo, y)
            }) {
                Text(text = "Lưu", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Hủy")
            }
        }
    )
}

@Composable
fun SettingsDialog(
    isSingleLine: Boolean,
    onSelectSingleLine: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "Cài đặt hiển thị") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Hiển thị App và Win:",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.noRippleClickable { onSelectSingleLine(false) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = !isSingleLine,
                            onClick = { onSelectSingleLine(false) }
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "2 dòng")
                    }
                    Row(
                        modifier = Modifier.noRippleClickable { onSelectSingleLine(true) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = isSingleLine,
                            onClick = { onSelectSingleLine(true) }
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "1 dòng")
                    }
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

@Composable
private fun Modifier.noRippleClickable(enabled: Boolean = true, onClick: () -> Unit): Modifier =
    this.clickable(
        enabled = enabled,
        indication = null,
        interactionSource = remember { MutableInteractionSource() },
        onClick = onClick
    )

@Composable
private fun CompactTextInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        modifier = modifier.height(22.dp)
    ) {
        Box(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier.padding(horizontal = 12.dp)
        ) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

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
private fun ColorToggleTextRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Text(
        text = label,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.SemiBold,
        color = if (checked) Color(0xFF2E7D32) else Color(0xFFC62828),
        modifier = Modifier
            .fillMaxWidth()
            .noRippleClickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp)
    )
}

@Composable
private fun SwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun PriceAlertSection(
    title: String,
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    mode: String,
    onModeChange: (String) -> Unit,
    val1: String,
    onVal1Change: (String) -> Unit,
    val2: String,
    onVal2Change: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) Color(0xFF2E7D32) else Color(0xFFC62828),
                modifier = Modifier
                    .noRippleClickable { onToggle(!enabled) }
                    .padding(vertical = 4.dp)
            )
            if (enabled) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ModeButton(">", mode == BotMessagingService.MODE_GT) {
                        onModeChange(BotMessagingService.MODE_GT)
                    }
                    ModeButton("<", mode == BotMessagingService.MODE_LT) {
                        onModeChange(BotMessagingService.MODE_LT)
                    }
                    ModeButton("Khoảng", mode == BotMessagingService.MODE_BETWEEN) {
                        onModeChange(BotMessagingService.MODE_BETWEEN)
                    }
                }
            }
        }
        if (enabled) {
            if (mode == BotMessagingService.MODE_BETWEEN) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CompactTextInput(
                        value = val1,
                        onValueChange = onVal1Change,
                        placeholder = "Từ",
                        modifier = Modifier.weight(1f)
                    )
                    CompactTextInput(
                        value = val2,
                        onValueChange = onVal2Change,
                        placeholder = "Đến",
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                CompactTextInput(
                    value = val1,
                    onValueChange = onVal1Change,
                    placeholder = if (mode == BotMessagingService.MODE_GT) "Lớn hơn" else "Nhỏ hơn",
                    modifier = Modifier.fillMaxWidth()
                )
            }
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
