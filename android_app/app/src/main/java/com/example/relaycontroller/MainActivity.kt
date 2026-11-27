package com.example.relaycontroller

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Outlet
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private val DarkBg = Color(0xFF090D16)
private val DarkSurface = Color(0xFF111827)
private val DarkSurfaceAlt = Color(0xFF1E293B)
private val AccentSky = Color(0xFF38BDF8)
private val AccentBlue = Color(0xFF0284C7)
private val AccentEmerald = Color(0xFF10B981)
private val AccentAmber = Color(0xFFF59E0B)
private val AccentRose = Color(0xFFF43F5E)

private val RelayDarkColorScheme = darkColorScheme(
    primary = AccentSky,
    onPrimary = Color(0xFF031926),
    primaryContainer = Color(0xFF0C4A6E),
    onPrimaryContainer = Color(0xFFE0F2FE),
    secondary = AccentEmerald,
    background = DarkBg,
    onBackground = Color(0xFFF1F5F9),
    surface = DarkBg,
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = DarkSurface,
    onSurfaceVariant = Color(0xFF94A3B8),
    error = AccentRose,
    errorContainer = Color(0xFF4C0519),
    onErrorContainer = Color(0xFFFFE4E6)
)

enum class ConnectionStatus {
    SYNCING,
    CONNECTED,
    OFFLINE
}

data class RelayUiState(
    val config: RelayConfig = RelayConfig(),
    val relays: List<Boolean> = listOf(false, false, false, false),
    val relayNames: List<String> = listOf("Relay 1", "Relay 2", "Relay 3", "Relay 4"),
    val channelIcons: List<ChannelIcon> = List(4) { ChannelIcon.POWER },
    val lockedChannels: List<Boolean> = listOf(false, false, false, false),
    val timerRemainingSec: List<Int> = listOf(0, 0, 0, 0),
    val customScenes: List<CustomScene> = emptyList(),
    val schedules: List<RelaySchedule> = emptyList(),
    val activityLog: List<ActivityLogEntry> = emptyList(),
    val notificationEnabled: Boolean = true,
    val connectionStatus: ConnectionStatus = ConnectionStatus.SYNCING,
    val activeTransport: ActiveTransport = ActiveTransport.NONE,
    val mqttBrokerConnected: Boolean = false,
    val lastLatencyMs: Long? = null,
    val errorMessage: String? = null,
    val isBusy: Boolean = false
)

class RelayViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val timerJobs = arrayOfNulls<Job>(4)

    private val _uiState = MutableStateFlow(
        RelayUiState(
            config = RelayRepository.getConfig(appContext),
            relays = RelayRepository.getCachedRelays(appContext),
            relayNames = RelayRepository.getRelayNames(appContext),
            channelIcons = RelayRepository.getChannelIcons(appContext),
            lockedChannels = RelayRepository.getLockedChannels(appContext),
            customScenes = RelayRepository.getCustomScenes(appContext),
            schedules = RelayRepository.getSchedules(appContext),
            notificationEnabled = RelayRepository.isNotificationEnabled(appContext)
        )
    )
    val uiState: StateFlow<RelayUiState> = _uiState.asStateFlow()

    init {
        RelayRepository.registerNetworkMonitor(appContext)

        viewModelScope.launch {
            RelayRepository.snapshot.collect { snap ->
                _uiState.update { current ->
                    current.copy(
                        relays = snap.relays,
                        activeTransport = snap.activeTransport,
                        mqttBrokerConnected = snap.mqttBrokerConnected,
                        lastLatencyMs = snap.lastLatencyMs,
                        connectionStatus = if (current.isBusy) {
                            ConnectionStatus.SYNCING
                        } else if (snap.connected) {
                            ConnectionStatus.CONNECTED
                        } else {
                            ConnectionStatus.OFFLINE
                        },
                        errorMessage = snap.lastError
                    )
                }
            }
        }
        viewModelScope.launch {
            RelayRepository.activityLog.collect { logs ->
                _uiState.update { it.copy(activityLog = logs) }
            }
        }
        if (_uiState.value.config.mode != TransportMode.FORCE_LOCAL) {
            viewModelScope.launch(Dispatchers.IO) {
                RelayRepository.ensureMqttConnected(appContext)
            }
        }
        syncStatus()
        startLivePingLoop()
    }

    private fun startLivePingLoop() {
        viewModelScope.launch {
            while (true) {
                delay(4000)
                if (!_uiState.value.isBusy) {
                    RelayRepository.fetchStatus(appContext, silent = true)
                }
            }
        }
    }

    fun saveAndSync(newConfig: RelayConfig) {
        val cleanedIp = newConfig.localIp.trim()
            .removePrefix("http://")
            .removePrefix("https://")
            .trimEnd('/')
        val cleanedHost = newConfig.mqttHost.trim()
        val cleanedDeviceId = newConfig.deviceId.trim()

        if (newConfig.mode != TransportMode.FORCE_MQTT && cleanedIp.isEmpty()) {
            _uiState.update {
                it.copy(
                    connectionStatus = ConnectionStatus.OFFLINE,
                    errorMessage = "Enter a valid local IP address (e.g., 192.168.1.199)."
                )
            }
            return
        }

        if (newConfig.mode != TransportMode.FORCE_LOCAL && (cleanedHost.isEmpty() || cleanedDeviceId.isEmpty())) {
            _uiState.update {
                it.copy(
                    connectionStatus = ConnectionStatus.OFFLINE,
                    errorMessage = "Enter a valid EMQX Host and Device ID."
                )
            }
            return
        }

        val sanitized = newConfig.copy(
            localIp = cleanedIp.ifEmpty { RelayRepository.DEFAULT_IP },
            localTimeoutMs = newConfig.localTimeoutMs.coerceIn(300, 10000),
            apiKey = newConfig.apiKey.trim(),
            mqttHost = cleanedHost,
            mqttPort = newConfig.mqttPort.coerceIn(1, 65535),
            mqttUsername = newConfig.mqttUsername.trim(),
            mqttPassword = newConfig.mqttPassword,
            deviceId = cleanedDeviceId.ifEmpty { RelayRepository.DEFAULT_DEVICE_ID }
        )

        RelayRepository.saveConfig(appContext, sanitized)
        _uiState.update { it.copy(config = sanitized, errorMessage = null) }

        viewModelScope.launch(Dispatchers.IO) {
            if (sanitized.mode == TransportMode.FORCE_LOCAL) {
                RelayRepository.disconnectMqtt()
            } else {
                RelayRepository.ensureMqttConnected(appContext)
            }
        }
        syncStatus()
    }

    override fun onCleared() {
        super.onCleared()
        timerJobs.forEach { it?.cancel() }
        RelayRepository.unregisterNetworkMonitor(appContext)
        CoroutineScope(Dispatchers.IO).launch {
            RelayRepository.disconnectMqtt()
        }
    }

    fun renameRelay(index: Int, newName: String, newIcon: ChannelIcon) {
        RelayRepository.setRelayName(appContext, index, newName)
        RelayRepository.setChannelIcon(appContext, index, newIcon)
        _uiState.update {
            it.copy(
                relayNames = RelayRepository.getRelayNames(appContext),
                channelIcons = RelayRepository.getChannelIcons(appContext)
            )
        }
        syncSurfaces(_uiState.value.relays, _uiState.value.connectionStatus == ConnectionStatus.CONNECTED)
    }

    fun addCustomScene(name: String) {
        val updated = RelayRepository.addCustomScene(appContext, name, _uiState.value.relays)
        _uiState.update { it.copy(customScenes = updated) }
    }

    fun deleteCustomScene(sceneId: String) {
        val updated = RelayRepository.deleteCustomScene(appContext, sceneId)
        _uiState.update { it.copy(customScenes = updated) }
    }

    fun addSchedule(label: String, hour: Int, minute: Int, channel: Int, turnOn: Boolean) {
        val schedule = RelaySchedule(
            id = java.util.UUID.randomUUID().toString(),
            label = label.trim().ifEmpty {
                if (channel == 0) "All ${if (turnOn) "ON" else "OFF"}"
                else "${_uiState.value.relayNames[channel - 1]} ${if (turnOn) "ON" else "OFF"}"
            },
            hour = hour.coerceIn(0, 23),
            minute = minute.coerceIn(0, 59),
            channel = channel.coerceIn(0, 4),
            turnOn = turnOn,
            enabled = true
        )
        _uiState.update { it.copy(schedules = RelayRepository.addSchedule(appContext, schedule)) }
    }

    fun toggleSchedule(scheduleId: String) {
        _uiState.update { it.copy(schedules = RelayRepository.toggleSchedule(appContext, scheduleId)) }
    }

    fun deleteSchedule(scheduleId: String) {
        _uiState.update { it.copy(schedules = RelayRepository.deleteSchedule(appContext, scheduleId)) }
    }

    fun clearActivityLog() {
        RelayRepository.clearActivityLog()
    }

    fun toggleChannelLock(index: Int) {
        if (index !in 0..3) return
        val next = !_uiState.value.lockedChannels[index]
        RelayRepository.setChannelLocked(appContext, index, next)
        _uiState.update {
            it.copy(lockedChannels = RelayRepository.getLockedChannels(appContext))
        }
    }

    fun startAutoOffTimer(index: Int, seconds: Int) {
        if (index !in 0..3) return
        timerJobs[index]?.cancel()
        if (seconds <= 0) {
            updateTimerSeconds(index, 0)
            return
        }

        if (!_uiState.value.relays[index]) {
            toggleRelay(index + 1, true)
        }

        updateTimerSeconds(index, seconds)
        timerJobs[index] = viewModelScope.launch {
            var remaining = seconds
            while (remaining > 0) {
                delay(1000)
                remaining--
                updateTimerSeconds(index, remaining)
            }
            if (!_uiState.value.lockedChannels[index]) {
                toggleRelay(index + 1, false)
            }
        }
    }

    fun pulseRelay(index: Int, durationMs: Long = 1500L) {
        if (index !in 0..3 || _uiState.value.lockedChannels[index]) return
        viewModelScope.launch {
            toggleRelay(index + 1, true)
            delay(durationMs)
            toggleRelay(index + 1, false)
        }
    }

    fun applyScene(targetStates: List<Boolean>) {
        val locked = _uiState.value.lockedChannels
        val optimistic = _uiState.value.relays.mapIndexed { i, cur ->
            if (locked[i]) cur else targetStates.getOrElse(i) { false }
        }
        _uiState.update { it.copy(relays = optimistic) }
        runAction { RelayRepository.applyPattern(appContext, targetStates) }
    }

    private fun updateTimerSeconds(index: Int, sec: Int) {
        _uiState.update { current ->
            val updated = current.timerRemainingSec.toMutableList()
            updated[index] = sec
            current.copy(timerRemainingSec = updated)
        }
    }

    fun setNotificationEnabled(enabled: Boolean) {
        RelayRepository.setNotificationEnabled(appContext, enabled)
        _uiState.update { it.copy(notificationEnabled = enabled) }
        if (enabled) {
            RelayNotificationHelper.showOrUpdate(
                appContext,
                _uiState.value.relays,
                _uiState.value.connectionStatus == ConnectionStatus.CONNECTED
            )
        } else {
            RelayNotificationHelper.cancel(appContext)
        }
    }

    fun syncStatus() {
        runAction { RelayRepository.fetchStatus(appContext) }
    }

    fun toggleRelay(channel: Int, turnOn: Boolean) {
        val idx = channel - 1
        if (idx in 0..3 && _uiState.value.lockedChannels[idx]) {
            _uiState.update { it.copy(errorMessage = "${it.relayNames[idx]} is locked. Unlock it first.") }
            return
        }

        if (idx in 0..3) {
            val optimistic = _uiState.value.relays.toMutableList()
            optimistic[idx] = turnOn
            _uiState.update { it.copy(relays = optimistic) }
        }
        runAction { RelayRepository.toggleRelay(appContext, channel, turnOn) }
    }

    fun setAllRelays(turnOn: Boolean) {
        val locked = _uiState.value.lockedChannels
        if (locked.any { it }) {

            val target = List(4) { turnOn }
            applyScene(target)
        } else {
            _uiState.update { it.copy(relays = List(4) { turnOn }) }
            runAction { RelayRepository.setAllRelays(appContext, turnOn) }
        }
    }

    private fun runAction(block: suspend () -> Result<List<Boolean>>) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    connectionStatus = ConnectionStatus.SYNCING,
                    isBusy = true,
                    errorMessage = null
                )
            }
            val result = block()
            val relays = result.getOrElse { _uiState.value.relays }
            val connected = result.isSuccess
            _uiState.update {
                it.copy(
                    relays = relays,
                    connectionStatus = if (connected) ConnectionStatus.CONNECTED else ConnectionStatus.OFFLINE,
                    isBusy = false,
                    errorMessage = result.exceptionOrNull()?.message
                )
            }
            syncSurfaces(relays, connected)
        }
    }

    private fun syncSurfaces(relays: List<Boolean>, connected: Boolean) {
        RelayNotificationHelper.showOrUpdate(appContext, relays, connected)
        RelayAppWidgetProvider.updateAllWidgets(appContext, relays, connected)
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            MaterialTheme(colorScheme = RelayDarkColorScheme) {
                RelayControllerScreen()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RelayControllerScreen(viewModel: RelayViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    var ipInput by remember(uiState.config.localIp) { mutableStateOf(uiState.config.localIp) }
    var timeoutInput by remember(uiState.config.localTimeoutMs) {
        mutableStateOf(uiState.config.localTimeoutMs.toString())
    }
    var apiKeyInput by remember(uiState.config.apiKey) { mutableStateOf(uiState.config.apiKey) }
    var mqttHostInput by remember(uiState.config.mqttHost) { mutableStateOf(uiState.config.mqttHost) }
    var mqttPortInput by remember(uiState.config.mqttPort) {
        mutableStateOf(uiState.config.mqttPort.toString())
    }
    var mqttUserInput by remember(uiState.config.mqttUsername) {
        mutableStateOf(uiState.config.mqttUsername)
    }
    var mqttPassInput by remember(uiState.config.mqttPassword) {
        mutableStateOf(uiState.config.mqttPassword)
    }
    var deviceIdInput by remember(uiState.config.deviceId) { mutableStateOf(uiState.config.deviceId) }
    var selectedMode by remember(uiState.config.mode) { mutableStateOf(uiState.config.mode) }
    var showApiKey by remember { mutableStateOf(false) }
    var showMqttPass by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showSchedules by remember { mutableStateOf(false) }
    var showActivityLog by remember { mutableStateOf(false) }
    var showCreateScene by remember { mutableStateOf(false) }
    var renameIndex by remember { mutableStateOf<Int?>(null) }
    var timerIndex by remember { mutableStateOf<Int?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.setNotificationEnabled(granted)
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && uiState.notificationEnabled) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    Scaffold(
        containerColor = DarkBg,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "NodeMCU Hub",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = when (uiState.activeTransport) {
                                ActiveTransport.LOCAL_WIFI -> "ESP8266 • ${uiState.config.localIp}"
                                ActiveTransport.INTERNET_MQTT -> "EMQX • ${uiState.config.deviceId}"
                                ActiveTransport.NONE -> "ESP8266 • ${uiState.config.mode.label}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    FilledTonalIconButton(
                        onClick = { showSchedules = true },
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = DarkSurfaceAlt,
                            contentColor = AccentSky
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = "Schedules"
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    FilledTonalIconButton(
                        onClick = { showActivityLog = true },
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = DarkSurfaceAlt,
                            contentColor = AccentSky
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = "Activity Log"
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    FilledTonalIconButton(
                        onClick = { showSettings = !showSettings },
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = if (showSettings) AccentBlue else DarkSurfaceAlt,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Settings"
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    SmoothRefreshButton(
                        isSyncing = uiState.connectionStatus == ConnectionStatus.SYNCING,
                        enabled = !uiState.isBusy,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.syncStatus()
                        }
                    )
                    Spacer(Modifier.width(8.dp))
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DarkBg,
                    titleContentColor = Color.White
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            HeroStatusCard(
                status = uiState.connectionStatus,
                activeTransport = uiState.activeTransport,
                mqttBrokerConnected = uiState.mqttBrokerConnected,
                activeCount = uiState.relays.count { it },
                lastLatencyMs = uiState.lastLatencyMs,
                errorMessage = uiState.errorMessage
            )

            AnimatedVisibility(
                visible = showSettings,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                SettingsPanelCard(
                    selectedMode = selectedMode,
                    onModeChange = { selectedMode = it },
                    ipInput = ipInput,
                    onIpChange = { ipInput = it },
                    timeoutInput = timeoutInput,
                    onTimeoutChange = { timeoutInput = it },
                    apiKeyInput = apiKeyInput,
                    onApiKeyChange = { apiKeyInput = it },
                    showApiKey = showApiKey,
                    onToggleShowApiKey = { showApiKey = !showApiKey },
                    mqttHostInput = mqttHostInput,
                    onMqttHostChange = { mqttHostInput = it },
                    mqttPortInput = mqttPortInput,
                    onMqttPortChange = { mqttPortInput = it },
                    mqttUserInput = mqttUserInput,
                    onMqttUserChange = { mqttUserInput = it },
                    mqttPassInput = mqttPassInput,
                    onMqttPassChange = { mqttPassInput = it },
                    showMqttPass = showMqttPass,
                    onToggleShowMqttPass = { showMqttPass = !showMqttPass },
                    deviceIdInput = deviceIdInput,
                    onDeviceIdChange = { deviceIdInput = it },
                    notificationEnabled = uiState.notificationEnabled,
                    onToggleNotification = { enabled ->
                        if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS
                            ) == PackageManager.PERMISSION_GRANTED
                            if (!granted) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                return@SettingsPanelCard
                            }
                        }
                        viewModel.setNotificationEnabled(enabled)
                    },
                    isBusy = uiState.isBusy,
                    onSaveAndSync = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        val parsedTimeout = timeoutInput.trim().toIntOrNull()
                            ?: RelayRepository.DEFAULT_TIMEOUT_MS
                        val parsedPort = mqttPortInput.trim().toIntOrNull()
                            ?: RelayRepository.DEFAULT_MQTT_PORT
                        viewModel.saveAndSync(
                            RelayConfig(
                                localIp = ipInput,
                                localTimeoutMs = parsedTimeout,
                                apiKey = apiKeyInput,
                                mqttHost = mqttHostInput,
                                mqttPort = parsedPort,
                                mqttUsername = mqttUserInput,
                                mqttPassword = mqttPassInput,
                                deviceId = deviceIdInput,
                                mode = selectedMode
                            )
                        )
                    }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        viewModel.setAllRelays(true)
                    },
                    enabled = !uiState.isBusy,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AccentBlue,
                        contentColor = Color.White
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("All ON", fontWeight = FontWeight.SemiBold)
                }

                OutlinedButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        viewModel.setAllRelays(false)
                    },
                    enabled = !uiState.isBusy,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, AccentRose.copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = AccentRose
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PowerSettingsNew,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("All OFF", fontWeight = FontWeight.SemiBold)
                }
            }

            QuickScenesRow(
                scenes = uiState.customScenes,
                onApplyScene = { pattern ->
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    viewModel.applyScene(pattern)
                },
                onDeleteScene = { sceneId -> viewModel.deleteCustomScene(sceneId) },
                onAddScene = { showCreateScene = true }
            )

            val pinLabels = listOf("D1 • GPIO5", "D2 • GPIO4", "D5 • GPIO14", "D6 • GPIO12")
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                for (row in 0..1) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        for (col in 0..1) {
                            val idx = row * 2 + col
                            RelayGridCard(
                                modifier = Modifier.weight(1f),
                                name = uiState.relayNames[idx],
                                channelIcon = uiState.channelIcons[idx],
                                pinLabel = pinLabels[idx],
                                isOn = uiState.relays[idx],
                                isLocked = uiState.lockedChannels[idx],
                                timerRemainingSec = uiState.timerRemainingSec[idx],
                                onToggle = { nextState ->
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.toggleRelay(idx + 1, nextState)
                                },
                                onEditName = { renameIndex = idx },
                                onToggleLock = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.toggleChannelLock(idx)
                                },
                                onOpenTimer = { timerIndex = idx }
                            )
                        }
                    }
                }
            }

            Surface(
                color = DarkSurface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, DarkSurfaceAlt),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = AccentSky,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = "Tip: Add the Home Screen Widget or pull down Quick Settings to add the \"NodeMCU Relays\" tile.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }

    renameIndex?.let { index ->
        RenameRelayDialog(
            currentName = uiState.relayNames[index],
            currentIcon = uiState.channelIcons[index],
            channelNumber = index + 1,
            onDismiss = { renameIndex = null },
            onConfirm = { newName, newIcon ->
                viewModel.renameRelay(index, newName, newIcon)
                renameIndex = null
            }
        )
    }

    if (showCreateScene) {
        CreateSceneDialog(
            currentPattern = uiState.relays,
            onDismiss = { showCreateScene = false },
            onConfirm = { name ->
                viewModel.addCustomScene(name)
                showCreateScene = false
            }
        )
    }

    if (showSchedules) {
        SchedulesDialog(
            schedules = uiState.schedules,
            relayNames = uiState.relayNames,
            onDismiss = { showSchedules = false },
            onAddSchedule = { label, hour, minute, ch, turnOn ->
                viewModel.addSchedule(label, hour, minute, ch, turnOn)
            },
            onToggleSchedule = { viewModel.toggleSchedule(it) },
            onDeleteSchedule = { viewModel.deleteSchedule(it) }
        )
    }

    if (showActivityLog) {
        ActivityLogDialog(
            logs = uiState.activityLog,
            onClear = { viewModel.clearActivityLog() },
            onDismiss = { showActivityLog = false }
        )
    }

    timerIndex?.let { index ->
        TimerAndPulseDialog(
            relayName = uiState.relayNames[index],
            remainingSec = uiState.timerRemainingSec[index],
            isLocked = uiState.lockedChannels[index],
            onDismiss = { timerIndex = null },
            onSetTimer = { sec ->
                viewModel.startAutoOffTimer(index, sec)
                timerIndex = null
            },
            onPulse = {
                viewModel.pulseRelay(index)
                timerIndex = null
            }
        )
    }
}

@Composable
private fun SmoothRefreshButton(
    isSyncing: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val rotation = remember { Animatable(0f) }

    LaunchedEffect(isSyncing) {
        if (isSyncing) {
            while (true) {
                rotation.animateTo(
                    targetValue = rotation.value + 360f,
                    animationSpec = tween(durationMillis = 650, easing = LinearEasing)
                )
            }
        } else if (rotation.value % 360f != 0f) {
            val nextFullTurn = ((rotation.value / 360f).toInt() + 1) * 360f
            rotation.animateTo(
                targetValue = nextFullTurn,
                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
            )
            rotation.snapTo(0f)
        }
    }

    FilledTonalIconButton(
        onClick = onClick,
        enabled = enabled,
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = DarkSurfaceAlt,
            contentColor = AccentSky,
            disabledContainerColor = DarkSurfaceAlt,
            disabledContentColor = AccentSky
        )
    ) {
        Icon(
            imageVector = Icons.Rounded.Refresh,
            contentDescription = "Sync status",
            modifier = Modifier.rotate(rotation.value)
        )
    }
}

@Composable
private fun HeroStatusCard(
    status: ConnectionStatus,
    activeTransport: ActiveTransport,
    mqttBrokerConnected: Boolean,
    activeCount: Int,
    lastLatencyMs: Long?,
    errorMessage: String?
) {
    val (dotColor, statusText) = when (status) {
        ConnectionStatus.CONNECTED -> AccentEmerald to "Online"
        ConnectionStatus.SYNCING -> AccentAmber to "Syncing..."
        ConnectionStatus.OFFLINE -> AccentRose to "Offline"
    }

    val (modeBadgeText, modeBadgeColor, modeIcon) = when (activeTransport) {
        ActiveTransport.LOCAL_WIFI -> Triple("Active: Local Wi-Fi", AccentSky, Icons.Rounded.Wifi)
        ActiveTransport.INTERNET_MQTT -> Triple("Active: Internet MQTT", AccentEmerald, Icons.Rounded.Cloud)
        ActiveTransport.NONE -> Triple("Active: None", Color(0xFF94A3B8), Icons.Rounded.Cloud)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF0F172A), Color(0xFF1E293B))
                )
            )
            .padding(18.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "$activeCount of 4",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Channels Active",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF94A3B8)
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (mqttBrokerConnected) AccentEmerald else Color(0xFF64748B))
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (mqttBrokerConnected) "EMQX Broker: Ready" else "EMQX Broker: Standby",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (mqttBrokerConnected) AccentEmerald else Color(0xFF94A3B8)
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = dotColor.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, dotColor.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = dotColor
                            )
                        }
                    }

                    Surface(
                        color = modeBadgeColor.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, modeBadgeColor.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = modeIcon,
                                contentDescription = null,
                                tint = modeBadgeColor,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = if (lastLatencyMs != null && status == ConnectionStatus.CONNECTED) {
                                    "$modeBadgeText • ${lastLatencyMs}ms"
                                } else {
                                    modeBadgeText
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = modeBadgeColor
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = !errorMessage.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .padding(top = 12.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(AccentRose.copy(alpha = 0.14f))
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Warning,
                        contentDescription = null,
                        tint = AccentRose,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = errorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFFFE4E6)
                    )
                }
            }
        }
    }
}

private fun channelIconVector(icon: ChannelIcon): ImageVector = when (icon) {
    ChannelIcon.POWER -> Icons.Rounded.PowerSettingsNew
    ChannelIcon.LIGHT -> Icons.Rounded.Lightbulb
    ChannelIcon.FAN -> Icons.Rounded.Air
    ChannelIcon.AC -> Icons.Rounded.AcUnit
    ChannelIcon.ROUTER -> Icons.Rounded.Router
    ChannelIcon.TV -> Icons.Rounded.Tv
    ChannelIcon.PUMP -> Icons.Rounded.WaterDrop
    ChannelIcon.SOCKET -> Icons.Rounded.Outlet
}

@Composable
private fun QuickScenesRow(
    scenes: List<CustomScene>,
    onApplyScene: (List<Boolean>) -> Unit,
    onDeleteScene: (String) -> Unit,
    onAddScene: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        scenes.forEach { scene ->
            Surface(
                onClick = { onApplyScene(scene.pattern) },
                shape = RoundedCornerShape(50),
                color = DarkSurface,
                border = BorderStroke(1.dp, DarkSurfaceAlt)
            ) {
                Row(
                    modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 7.dp, bottom = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = AccentSky,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = scene.name,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(Modifier.width(4.dp))
                    IconButton(
                        onClick = { onDeleteScene(scene.id) },
                        modifier = Modifier.size(20.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Remove scene",
                            tint = Color(0xFF64748B),
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }

        Surface(
            onClick = onAddScene,
            shape = RoundedCornerShape(50),
            color = AccentBlue.copy(alpha = 0.2f),
            border = BorderStroke(1.dp, AccentSky.copy(alpha = 0.45f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = AccentSky,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "Save Scene",
                    style = MaterialTheme.typography.labelMedium,
                    color = AccentSky,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun SmoothToggleSwitch(
    checked: Boolean,
    locked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val trackColor by animateColorAsState(
        targetValue = when {
            locked && checked -> AccentAmber.copy(alpha = 0.75f)
            locked -> DarkSurfaceAlt.copy(alpha = 0.7f)
            checked -> AccentSky
            else -> DarkSurfaceAlt
        },
        animationSpec = tween(durationMillis = 220),
        label = "switchTrack"
    )
    val thumbOffset by animateFloatAsState(
        targetValue = if (checked) 20f else 2f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "switchThumb"
    )

    Box(
        modifier = Modifier
            .width(48.dp)
            .height(28.dp)
            .clip(RoundedCornerShape(50))
            .background(trackColor)
            .clickable(enabled = !locked) { onCheckedChange(!checked) }
            .padding(vertical = 3.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset.dp)
                .size(22.dp)
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}

@Composable
private fun RelayGridCard(
    modifier: Modifier = Modifier,
    name: String,
    channelIcon: ChannelIcon,
    pinLabel: String,
    isOn: Boolean,
    isLocked: Boolean,
    timerRemainingSec: Int,
    onToggle: (Boolean) -> Unit,
    onEditName: () -> Unit,
    onToggleLock: () -> Unit,
    onOpenTimer: () -> Unit
) {
    val containerColor by animateColorAsState(
        targetValue = if (isOn) Color(0xFF0C4A6E) else DarkSurface,
        animationSpec = tween(durationMillis = 240),
        label = "cardBg"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isLocked -> AccentAmber.copy(alpha = 0.65f)
            isOn -> AccentSky.copy(alpha = 0.75f)
            else -> DarkSurfaceAlt
        },
        animationSpec = tween(durationMillis = 240),
        label = "cardBorder"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (isOn) 1.1f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "iconScale"
    )

    Card(
        modifier = modifier
            .height(176.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable { onToggle(!isOn) },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.2.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .scale(iconScale)
                        .clip(CircleShape)
                        .background(
                            if (isOn) AccentSky.copy(alpha = 0.22f) else DarkSurfaceAlt
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = channelIconVector(channelIcon),
                        contentDescription = null,
                        tint = if (isOn) AccentSky else Color(0xFF64748B),
                        modifier = Modifier.size(20.dp)
                    )
                }

                SmoothToggleSwitch(
                    checked = isOn,
                    locked = isLocked,
                    onCheckedChange = onToggle
                )
            }

            if (timerRemainingSec > 0) {
                val mins = timerRemainingSec / 60
                val secs = timerRemainingSec % 60
                Surface(
                    color = AccentAmber.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, AccentAmber.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = null,
                            tint = AccentAmber,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = String.format("%02d:%02d", mins, secs),
                            style = MaterialTheme.typography.labelSmall,
                            color = AccentAmber,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onOpenTimer,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = "Timer & Pulse",
                            tint = if (timerRemainingSec > 0) AccentAmber else Color(0xFF94A3B8),
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    IconButton(
                        onClick = onToggleLock,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = if (isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                            contentDescription = if (isLocked) "Unlock" else "Lock",
                            tint = if (isLocked) AccentAmber else Color(0xFF94A3B8),
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    IconButton(
                        onClick = onEditName,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Rename",
                            tint = Color(0xFF94A3B8),
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = buildString {
                        append(pinLabel)
                        append(" • ")
                        append(if (isOn) "ON" else "OFF")
                        if (isLocked) append(" • LOCKED")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = when {
                        isLocked -> AccentAmber
                        isOn -> AccentSky
                        else -> Color(0xFF64748B)
                    }
                )
            }
        }
    }
}

@Composable
private fun SettingsPanelCard(
    selectedMode: TransportMode,
    onModeChange: (TransportMode) -> Unit,
    ipInput: String,
    onIpChange: (String) -> Unit,
    timeoutInput: String,
    onTimeoutChange: (String) -> Unit,
    apiKeyInput: String,
    onApiKeyChange: (String) -> Unit,
    showApiKey: Boolean,
    onToggleShowApiKey: () -> Unit,
    mqttHostInput: String,
    onMqttHostChange: (String) -> Unit,
    mqttPortInput: String,
    onMqttPortChange: (String) -> Unit,
    mqttUserInput: String,
    onMqttUserChange: (String) -> Unit,
    mqttPassInput: String,
    onMqttPassChange: (String) -> Unit,
    showMqttPass: Boolean,
    onToggleShowMqttPass: () -> Unit,
    deviceIdInput: String,
    onDeviceIdChange: (String) -> Unit,
    notificationEnabled: Boolean,
    onToggleNotification: (Boolean) -> Unit,
    isBusy: Boolean,
    onSaveAndSync: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        border = BorderStroke(1.dp, DarkSurfaceAlt),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Transport Mode",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                TransportMode.entries.forEach { mode ->
                    FilterChip(
                        selected = selectedMode == mode,
                        onClick = { onModeChange(mode) },
                        label = { Text(mode.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AccentBlue.copy(alpha = 0.25f),
                            selectedLabelColor = AccentSky
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Text(
                text = "Local Wi-Fi HTTP",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = ipInput,
                    onValueChange = onIpChange,
                    label = { Text("Local IP") },
                    placeholder = { Text("192.168.1.199") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AccentSky,
                        unfocusedBorderColor = DarkSurfaceAlt
                    ),
                    modifier = Modifier.weight(1.7f)
                )

                OutlinedTextField(
                    value = timeoutInput,
                    onValueChange = onTimeoutChange,
                    label = { Text("Timeout (ms)") },
                    placeholder = { Text("1200") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AccentSky,
                        unfocusedBorderColor = DarkSurfaceAlt
                    ),
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = apiKeyInput,
                onValueChange = onApiKeyChange,
                label = { Text("API Key (X-API-Key)") },
                singleLine = true,
                visualTransformation = if (showApiKey) {
                    VisualTransformation.None
                } else {
                    PasswordVisualTransformation()
                },
                trailingIcon = {
                    FilledTonalButton(
                        onClick = onToggleShowApiKey,
                        modifier = Modifier.padding(end = 6.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            if (showApiKey) "Hide" else "Show",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AccentSky,
                    unfocusedBorderColor = DarkSurfaceAlt
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = "EMQX Cloud MQTT (TLS)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = mqttHostInput,
                    onValueChange = onMqttHostChange,
                    label = { Text("EMQX Host") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AccentSky,
                        unfocusedBorderColor = DarkSurfaceAlt
                    ),
                    modifier = Modifier.weight(2.2f)
                )

                OutlinedTextField(
                    value = mqttPortInput,
                    onValueChange = onMqttPortChange,
                    label = { Text("Port") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AccentSky,
                        unfocusedBorderColor = DarkSurfaceAlt
                    ),
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = deviceIdInput,
                onValueChange = onDeviceIdChange,
                label = { Text("Device ID") },
                placeholder = { Text("nodemcu-relay-01") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AccentSky,
                    unfocusedBorderColor = DarkSurfaceAlt
                ),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = mqttUserInput,
                onValueChange = onMqttUserChange,
                label = { Text("MQTT Username") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AccentSky,
                    unfocusedBorderColor = DarkSurfaceAlt
                ),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = mqttPassInput,
                onValueChange = onMqttPassChange,
                label = { Text("MQTT Password") },
                singleLine = true,
                visualTransformation = if (showMqttPass) {
                    VisualTransformation.None
                } else {
                    PasswordVisualTransformation()
                },
                trailingIcon = {
                    FilledTonalButton(
                        onClick = onToggleShowMqttPass,
                        modifier = Modifier.padding(end = 6.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            if (showMqttPass) "Hide" else "Show",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AccentSky,
                    unfocusedBorderColor = DarkSurfaceAlt
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Control Notification (Swipe to Dismiss)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White
                    )
                    Text(
                        text = "Individual R1–R4 switches + All ON/OFF in notification shade",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = notificationEnabled,
                    onCheckedChange = onToggleNotification,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = AccentSky
                    )
                )
            }

            Button(
                onClick = onSaveAndSync,
                enabled = !isBusy,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AccentBlue,
                    contentColor = Color.White
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.Save,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("Save & Sync")
            }
        }
    }
}

@Composable
private fun RenameRelayDialog(
    currentName: String,
    currentIcon: ChannelIcon,
    channelNumber: Int,
    onDismiss: () -> Unit,
    onConfirm: (String, ChannelIcon) -> Unit
) {
    var text by remember { mutableStateOf(currentName) }
    var selectedIcon by remember { mutableStateOf(currentIcon) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkSurface,
        title = { Text("Customize Relay $channelNumber", color = Color.White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    label = { Text("Channel Label") }
                )
                Text(
                    text = "Channel Icon",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ChannelIcon.entries.forEach { icon ->
                        FilterChip(
                            selected = selectedIcon == icon,
                            onClick = { selectedIcon = icon },
                            leadingIcon = {
                                Icon(
                                    imageVector = channelIconVector(icon),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(icon.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AccentBlue.copy(alpha = 0.25f),
                                selectedLabelColor = AccentSky,
                                selectedLeadingIconColor = AccentSky
                            )
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(text, selectedIcon) }) {
                Text("Save", color = AccentSky)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun TimerAndPulseDialog(
    relayName: String,
    remainingSec: Int,
    isLocked: Boolean,
    onDismiss: () -> Unit,
    onSetTimer: (Int) -> Unit,
    onPulse: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkSurface,
        title = { Text("$relayName • Timer & Pulse", color = Color.White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (isLocked) {
                    Text(
                        text = "Channel is currently locked. Unlock it to use timer or pulse.",
                        style = MaterialTheme.typography.bodySmall,
                        color = AccentAmber
                    )
                } else {
                    Text(
                        text = "Auto-Off Countdown (turns ON now, then OFF):",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val presets = listOf(
                        "1m" to 60,
                        "5m" to 300,
                        "15m" to 900,
                        "30m" to 1800,
                        "1h" to 3600
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        presets.forEach { (label, sec) ->
                            FilledTonalButton(onClick = { onSetTimer(sec) }) {
                                Text(label)
                            }
                        }
                    }

                    if (remainingSec > 0) {
                        OutlinedButton(
                            onClick = { onSetTimer(0) },
                            modifier = Modifier.fillMaxWidth(),
                            border = BorderStroke(1.dp, AccentRose.copy(alpha = 0.5f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentRose)
                        ) {
                            Text("Cancel Active Timer")
                        }
                    }

                    Button(
                        onClick = onPulse,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = AccentBlue)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FlashOn,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Momentary Pulse (1.5s ON -> OFF)")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = AccentSky)
            }
        }
    )
}

@Composable
private fun CreateSceneDialog(
    currentPattern: List<Boolean>,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var sceneName by remember { mutableStateOf("") }
    val summary = currentPattern.mapIndexed { idx, on ->
        "R${idx + 1}:${if (on) "ON" else "OFF"}"
    }.joinToString(" • ")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkSurface,
        title = { Text("Save Current Scene", color = Color.White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = summary,
                    style = MaterialTheme.typography.labelSmall,
                    color = AccentSky
                )
                OutlinedTextField(
                    value = sceneName,
                    onValueChange = { sceneName = it },
                    singleLine = true,
                    label = { Text("Scene Name") },
                    placeholder = { Text("e.g., Movie Night") }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(sceneName) }) {
                Text("Save", color = AccentSky)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun SchedulesDialog(
    schedules: List<RelaySchedule>,
    relayNames: List<String>,
    onDismiss: () -> Unit,
    onAddSchedule: (String, Int, Int, Int, Boolean) -> Unit,
    onToggleSchedule: (String) -> Unit,
    onDeleteSchedule: (String) -> Unit
) {
    var labelInput by remember { mutableStateOf("") }
    var hourInput by remember { mutableStateOf("18") }
    var minuteInput by remember { mutableStateOf("30") }
    var selectedChannel by remember { mutableStateOf(0) }
    var turnOn by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkSurface,
        title = { Text("Daily Schedules", color = Color.White) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = labelInput,
                    onValueChange = { labelInput = it },
                    label = { Text("Label (optional)") },
                    placeholder = { Text("Evening Lights") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = hourInput,
                        onValueChange = { hourInput = it.filter(Char::isDigit).take(2) },
                        label = { Text("Hour (0-23)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = minuteInput,
                        onValueChange = { minuteInput = it.filter(Char::isDigit).take(2) },
                        label = { Text("Min (0-59)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selectedChannel == 0,
                        onClick = { selectedChannel = 0 },
                        label = { Text("All") }
                    )
                    for (ch in 1..4) {
                        FilterChip(
                            selected = selectedChannel == ch,
                            onClick = { selectedChannel = ch },
                            label = { Text("R$ch") }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = turnOn,
                        onClick = { turnOn = true },
                        label = { Text("Turn ON") }
                    )
                    FilterChip(
                        selected = !turnOn,
                        onClick = { turnOn = false },
                        label = { Text("Turn OFF") }
                    )
                }

                Button(
                    onClick = {
                        val h = hourInput.toIntOrNull() ?: 18
                        val m = minuteInput.toIntOrNull() ?: 0
                        onAddSchedule(labelInput, h, m, selectedChannel, turnOn)
                        labelInput = ""
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentBlue)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add Daily Schedule")
                }

                if (schedules.isEmpty()) {
                    Text(
                        text = "No schedules yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    schedules.forEach { s ->
                        val targetName = if (s.channel == 0) "All Relays" else relayNames.getOrElse(s.channel - 1) { "Relay ${s.channel}" }
                        Surface(
                            color = DarkBg,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, DarkSurfaceAlt),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = String.format("%02d:%02d • %s", s.hour, s.minute, s.label),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "$targetName -> ${if (s.turnOn) "ON" else "OFF"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AccentSky
                                    )
                                }
                                Switch(
                                    checked = s.enabled,
                                    onCheckedChange = { onToggleSchedule(s.id) }
                                )
                                IconButton(onClick = { onDeleteSchedule(s.id) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = "Delete schedule",
                                        tint = AccentRose
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = AccentSky)
            }
        }
    )
}

@Composable
private fun ActivityLogDialog(
    logs: List<ActivityLogEntry>,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkSurface,
        title = { Text("Activity Log", color = Color.White) },
        text = {
            if (logs.isEmpty()) {
                Text(
                    text = "No activity recorded yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    logs.forEach { entry ->
                        val badgeColor = when (entry.transport) {
                            ActiveTransport.LOCAL_WIFI -> AccentSky
                            ActiveTransport.INTERNET_MQTT -> AccentEmerald
                            ActiveTransport.NONE -> AccentRose
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(badgeColor)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "${entry.time}  ${entry.message}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        },
        dismissButton = {
            if (logs.isNotEmpty()) {
                TextButton(onClick = onClear) {
                    Text("Clear", color = AccentRose)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = AccentSky)
            }
        }
    )
}
