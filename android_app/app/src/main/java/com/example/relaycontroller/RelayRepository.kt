package com.example.relaycontroller

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken
import org.eclipse.paho.client.mqttv3.MqttCallbackExtended
import org.eclipse.paho.client.mqttv3.MqttClient
import org.eclipse.paho.client.mqttv3.MqttConnectOptions
import org.eclipse.paho.client.mqttv3.MqttMessage
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import javax.net.ssl.SSLSocketFactory

enum class TransportMode(val label: String) {
    AUTO("Auto (Wi-Fi -> Internet)"),
    FORCE_LOCAL("Force Local Wi-Fi"),
    FORCE_MQTT("Force Internet (MQTT)")
}

enum class ActiveTransport {
    NONE,
    LOCAL_WIFI,
    INTERNET_MQTT
}

enum class ChannelIcon(val label: String) {
    POWER("Power"),
    LIGHT("Light"),
    FAN("Fan"),
    AC("AC"),
    ROUTER("Router"),
    TV("TV"),
    PUMP("Pump"),
    SOCKET("Socket")
}

data class CustomScene(
    val id: String,
    val name: String,
    val pattern: List<Boolean>
)

data class RelaySchedule(
    val id: String,
    val label: String,
    val hour: Int,
    val minute: Int,
    val channel: Int,
    val turnOn: Boolean,
    val enabled: Boolean = true
)

data class ActivityLogEntry(
    val time: String,
    val message: String,
    val transport: ActiveTransport
)

data class RelayConfig(
    val localIp: String = RelayRepository.DEFAULT_IP,
    val localTimeoutMs: Int = RelayRepository.DEFAULT_TIMEOUT_MS,
    val apiKey: String = RelayRepository.DEFAULT_API_KEY,
    val mqttHost: String = RelayRepository.DEFAULT_MQTT_HOST,
    val mqttPort: Int = RelayRepository.DEFAULT_MQTT_PORT,
    val mqttUsername: String = RelayRepository.DEFAULT_MQTT_USER,
    val mqttPassword: String = RelayRepository.DEFAULT_MQTT_PASS,
    val deviceId: String = RelayRepository.DEFAULT_DEVICE_ID,
    val mode: TransportMode = TransportMode.AUTO
)

data class RelaySnapshot(
    val relays: List<Boolean> = listOf(false, false, false, false),
    val connected: Boolean = false,
    val activeTransport: ActiveTransport = ActiveTransport.NONE,
    val mqttBrokerConnected: Boolean = false,
    val deviceOnline: Boolean? = null,
    val lastLatencyMs: Long? = null,
    val lastError: String? = null
)

object RelayRepository {
    private const val PREFS_NAME = "nodemcu_relay_prefs"
    private const val KEY_IP = "ip_address"
    private const val KEY_TIMEOUT_MS = "local_timeout_ms"
    private const val KEY_API_KEY = "api_key"
    private const val KEY_MQTT_HOST = "mqtt_host"
    private const val KEY_MQTT_PORT = "mqtt_port"
    private const val KEY_MQTT_USER = "mqtt_user"
    private const val KEY_MQTT_PASS = "mqtt_pass"
    private const val KEY_DEVICE_ID = "device_id"
    private const val KEY_MODE = "transport_mode"
    private const val KEY_NOTIFICATION_ENABLED = "notification_enabled"
    private const val KEY_RELAY_PREFIX = "relay_state_"
    private const val KEY_NAME_PREFIX = "relay_name_"
    private const val KEY_ICON_PREFIX = "relay_icon_"
    private const val KEY_LOCK_PREFIX = "relay_lock_"
    private const val KEY_SCENES_JSON = "custom_scenes_json"
    private const val KEY_SCHEDULES_JSON = "relay_schedules_json"

    const val DEFAULT_IP = Secrets.DEFAULT_IP
    const val DEFAULT_TIMEOUT_MS = 1200
    const val DEFAULT_API_KEY = Secrets.DEFAULT_API_KEY
    const val DEFAULT_MQTT_HOST = Secrets.DEFAULT_MQTT_HOST
    const val DEFAULT_MQTT_PORT = Secrets.DEFAULT_MQTT_PORT
    const val DEFAULT_MQTT_USER = Secrets.DEFAULT_MQTT_USER
    const val DEFAULT_MQTT_PASS = Secrets.DEFAULT_MQTT_PASS
    const val DEFAULT_DEVICE_ID = Secrets.DEFAULT_DEVICE_ID

    private val repoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mqttMutex = Mutex()
    private var mqttClient: MqttClient? = null
    private var activeMqttConfigKey: String? = null
    private var appContextRef: Context? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null
    private var networkProbeJob: Job? = null
    @Volatile
    private var lastMqttPingSentAtMs: Long = 0L
    @Volatile
    private var lastMqttStateReceivedAtMs: Long = 0L

    private val _snapshot = MutableStateFlow(RelaySnapshot())
    val snapshot: StateFlow<RelaySnapshot> = _snapshot.asStateFlow()

    private val _activityLog = MutableStateFlow<List<ActivityLogEntry>>(emptyList())
    val activityLog: StateFlow<List<ActivityLogEntry>> = _activityLog.asStateFlow()

    private val timeFormatter = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    fun getConfig(context: Context): RelayConfig {
        val p = prefs(context)
        val modeName = p.getString(KEY_MODE, TransportMode.AUTO.name)
        val mode = runCatching { TransportMode.valueOf(modeName ?: TransportMode.AUTO.name) }
            .getOrDefault(TransportMode.AUTO)

        return RelayConfig(
            localIp = p.getString(KEY_IP, DEFAULT_IP) ?: DEFAULT_IP,
            localTimeoutMs = p.getInt(KEY_TIMEOUT_MS, DEFAULT_TIMEOUT_MS).coerceIn(300, 10000),
            apiKey = p.getString(KEY_API_KEY, DEFAULT_API_KEY) ?: DEFAULT_API_KEY,
            mqttHost = p.getString(KEY_MQTT_HOST, DEFAULT_MQTT_HOST) ?: DEFAULT_MQTT_HOST,
            mqttPort = p.getInt(KEY_MQTT_PORT, DEFAULT_MQTT_PORT).coerceIn(1, 65535),
            mqttUsername = p.getString(KEY_MQTT_USER, DEFAULT_MQTT_USER) ?: DEFAULT_MQTT_USER,
            mqttPassword = p.getString(KEY_MQTT_PASS, DEFAULT_MQTT_PASS) ?: DEFAULT_MQTT_PASS,
            deviceId = p.getString(KEY_DEVICE_ID, DEFAULT_DEVICE_ID) ?: DEFAULT_DEVICE_ID,
            mode = mode
        )
    }

    fun saveConfig(context: Context, config: RelayConfig) {
        prefs(context).edit()
            .putString(KEY_IP, config.localIp)
            .putInt(KEY_TIMEOUT_MS, config.localTimeoutMs)
            .putString(KEY_API_KEY, config.apiKey)
            .putString(KEY_MQTT_HOST, config.mqttHost)
            .putInt(KEY_MQTT_PORT, config.mqttPort)
            .putString(KEY_MQTT_USER, config.mqttUsername)
            .putString(KEY_MQTT_PASS, config.mqttPassword)
            .putString(KEY_DEVICE_ID, config.deviceId)
            .putString(KEY_MODE, config.mode.name)
            .apply()
    }

    fun getIp(context: Context): String = getConfig(context).localIp

    fun isNotificationEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_NOTIFICATION_ENABLED, true)

    fun setNotificationEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_NOTIFICATION_ENABLED, enabled).apply()
    }

    fun getRelayNames(context: Context): List<String> {
        val p = prefs(context)
        return List(4) { i ->
            p.getString("$KEY_NAME_PREFIX$i", "Relay ${i + 1}") ?: "Relay ${i + 1}"
        }
    }

    fun setRelayName(context: Context, index: Int, name: String) {
        if (index !in 0..3) return
        val clean = name.trim().ifEmpty { "Relay ${index + 1}" }
        prefs(context).edit().putString("$KEY_NAME_PREFIX$index", clean).apply()
    }

    fun getChannelIcons(context: Context): List<ChannelIcon> {
        val p = prefs(context)
        return List(4) { i ->
            val iconName = p.getString("$KEY_ICON_PREFIX$i", ChannelIcon.POWER.name)
            runCatching { ChannelIcon.valueOf(iconName ?: ChannelIcon.POWER.name) }
                .getOrDefault(ChannelIcon.POWER)
        }
    }

    fun setChannelIcon(context: Context, index: Int, icon: ChannelIcon) {
        if (index !in 0..3) return
        prefs(context).edit().putString("$KEY_ICON_PREFIX$index", icon.name).apply()
    }

    fun getLockedChannels(context: Context): List<Boolean> {
        val p = prefs(context)
        return List(4) { i -> p.getBoolean("$KEY_LOCK_PREFIX$i", false) }
    }

    fun setChannelLocked(context: Context, index: Int, locked: Boolean) {
        if (index !in 0..3) return
        prefs(context).edit().putBoolean("$KEY_LOCK_PREFIX$index", locked).apply()
    }

    fun getCachedRelays(context: Context): List<Boolean> {
        val p = prefs(context)
        return List(4) { i -> p.getBoolean("$KEY_RELAY_PREFIX$i", false) }
    }

    private fun saveCachedRelays(context: Context, relays: List<Boolean>) {
        val editor = prefs(context).edit()
        relays.forEachIndexed { i, state ->
            editor.putBoolean("$KEY_RELAY_PREFIX$i", state)
        }
        editor.apply()
    }

    fun getCustomScenes(context: Context): List<CustomScene> {
        val raw = prefs(context).getString(KEY_SCENES_JSON, null)
        if (raw.isNullOrBlank()) {
            val defaults = listOf(
                CustomScene("night", "Night Light", listOf(true, false, false, false)),
                CustomScene("desk", "Work Desk", listOf(true, true, false, false)),
                CustomScene("sleep", "Sleep", listOf(false, false, false, false)),
                CustomScene("full", "Full Power", listOf(true, true, true, true))
            )
            saveCustomScenes(context, defaults)
            return defaults
        }
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { idx ->
                val obj = arr.getJSONObject(idx)
                val pArr = obj.getJSONArray("pattern")
                CustomScene(
                    id = obj.getString("id"),
                    name = obj.getString("name"),
                    pattern = List(4) { i -> if (i < pArr.length()) pArr.getBoolean(i) else false }
                )
            }
        }.getOrDefault(emptyList())
    }

    fun addCustomScene(context: Context, name: String, pattern: List<Boolean>): List<CustomScene> {
        val clean = name.trim().ifEmpty { "My Scene" }
        val current = getCustomScenes(context).toMutableList()
        current.add(CustomScene(UUID.randomUUID().toString(), clean, pattern.take(4)))
        saveCustomScenes(context, current)
        return current
    }

    fun deleteCustomScene(context: Context, sceneId: String): List<CustomScene> {
        val updated = getCustomScenes(context).filterNot { it.id == sceneId }
        saveCustomScenes(context, updated)
        return updated
    }

    private fun saveCustomScenes(context: Context, scenes: List<CustomScene>) {
        val arr = JSONArray()
        scenes.forEach { scene ->
            val pArr = JSONArray()
            scene.pattern.forEach { pArr.put(it) }
            arr.put(
                JSONObject()
                    .put("id", scene.id)
                    .put("name", scene.name)
                    .put("pattern", pArr)
            )
        }
        prefs(context).edit().putString(KEY_SCENES_JSON, arr.toString()).apply()
    }

    fun getSchedules(context: Context): List<RelaySchedule> {
        val raw = prefs(context).getString(KEY_SCHEDULES_JSON, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { idx ->
                val obj = arr.getJSONObject(idx)
                RelaySchedule(
                    id = obj.getString("id"),
                    label = obj.getString("label"),
                    hour = obj.getInt("hour"),
                    minute = obj.getInt("minute"),
                    channel = obj.getInt("channel"),
                    turnOn = obj.getBoolean("turnOn"),
                    enabled = obj.optBoolean("enabled", true)
                )
            }
        }.getOrDefault(emptyList())
    }

    fun addSchedule(context: Context, schedule: RelaySchedule): List<RelaySchedule> {
        val updated = getSchedules(context).toMutableList()
        updated.add(schedule)
        saveSchedules(context, updated)
        if (schedule.enabled) scheduleAlarm(context, schedule)
        return updated
    }

    fun toggleSchedule(context: Context, scheduleId: String): List<RelaySchedule> {
        val updated = getSchedules(context).map { s ->
            if (s.id == scheduleId) {
                val toggled = s.copy(enabled = !s.enabled)
                if (toggled.enabled) scheduleAlarm(context, toggled) else cancelAlarm(context, toggled)
                toggled
            } else s
        }
        saveSchedules(context, updated)
        return updated
    }

    fun deleteSchedule(context: Context, scheduleId: String): List<RelaySchedule> {
        val current = getSchedules(context)
        current.find { it.id == scheduleId }?.let { cancelAlarm(context, it) }
        val updated = current.filterNot { it.id == scheduleId }
        saveSchedules(context, updated)
        return updated
    }

    private fun saveSchedules(context: Context, schedules: List<RelaySchedule>) {
        val arr = JSONArray()
        schedules.forEach { s ->
            arr.put(
                JSONObject()
                    .put("id", s.id)
                    .put("label", s.label)
                    .put("hour", s.hour)
                    .put("minute", s.minute)
                    .put("channel", s.channel)
                    .put("turnOn", s.turnOn)
                    .put("enabled", s.enabled)
            )
        }
        prefs(context).edit().putString(KEY_SCHEDULES_JSON, arr.toString()).apply()
    }

    private fun scheduleAlarm(context: Context, schedule: RelaySchedule) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pi = schedulePendingIntent(context, schedule)
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, schedule.hour)
            set(Calendar.MINUTE, schedule.minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        am.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            cal.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            pi
        )
    }

    private fun cancelAlarm(context: Context, schedule: RelaySchedule) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        am.cancel(schedulePendingIntent(context, schedule))
    }

    private fun schedulePendingIntent(context: Context, schedule: RelaySchedule): PendingIntent {
        val intent = Intent(context, RelayScheduleReceiver::class.java).apply {
            action = RelayScheduleReceiver.ACTION_RUN_SCHEDULE
            putExtra(RelayScheduleReceiver.EXTRA_CHANNEL, schedule.channel)
            putExtra(RelayScheduleReceiver.EXTRA_TURN_ON, schedule.turnOn)
            putExtra(RelayScheduleReceiver.EXTRA_LABEL, schedule.label)
        }
        return PendingIntent.getBroadcast(
            context,
            schedule.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun appendLog(message: String, transport: ActiveTransport = _snapshot.value.activeTransport) {
        val entry = ActivityLogEntry(
            time = timeFormatter.format(Date()),
            message = message,
            transport = transport
        )
        _activityLog.value = (listOf(entry) + _activityLog.value).take(30)
    }

    fun clearActivityLog() {
        _activityLog.value = emptyList()
    }

    fun registerNetworkMonitor(context: Context) {
        val appCtx = context.applicationContext
        appContextRef = appCtx
        if (networkCallback != null) return

        val cm = appCtx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) = scheduleAutoReprobe(appCtx)
            override fun onLost(network: Network) = scheduleAutoReprobe(appCtx)
            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                scheduleAutoReprobe(appCtx)
            }
        }

        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()

        runCatching {
            cm.registerNetworkCallback(request, callback)
            networkCallback = callback
        }
    }

    fun unregisterNetworkMonitor(context: Context) {
        val cm = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE)
            as? ConnectivityManager ?: return
        networkProbeJob?.cancel()
        networkCallback?.let { cb ->
            runCatching { cm.unregisterNetworkCallback(cb) }
        }
        networkCallback = null
    }

    private fun scheduleAutoReprobe(context: Context) {
        if (getConfig(context).mode != TransportMode.AUTO) return
        networkProbeJob?.cancel()
        networkProbeJob = repoScope.launch {
            delay(450)
            fetchStatus(context)
        }
    }

    suspend fun fetchStatus(context: Context, silent: Boolean = false): Result<List<Boolean>> =
        executeDualTransport(
            context = context,
            httpEndpoint = "/status",
            mqttPayload = JSONObject().put("action", "status").toString(),
            actionLabel = "Synced status",
            silent = silent
        )

    suspend fun toggleRelay(context: Context, channel: Int, turnOn: Boolean): Result<List<Boolean>> =
        executeDualTransport(
            context = context,
            httpEndpoint = "/relay?ch=$channel&state=${if (turnOn) 1 else 0}",
            mqttPayload = JSONObject()
                .put("ch", channel)
                .put("state", if (turnOn) 1 else 0)
                .toString(),
            actionLabel = "Relay $channel ${if (turnOn) "ON" else "OFF"}"
        )

    suspend fun setAllRelays(context: Context, turnOn: Boolean): Result<List<Boolean>> =
        executeDualTransport(
            context = context,
            httpEndpoint = "/all?state=${if (turnOn) 1 else 0}",
            mqttPayload = JSONObject()
                .put("all", if (turnOn) 1 else 0)
                .toString(),
            actionLabel = "All Relays ${if (turnOn) "ON" else "OFF"}"
        )

    suspend fun applyPattern(context: Context, targetStates: List<Boolean>): Result<List<Boolean>> {
        val locked = getLockedChannels(context)
        val current = _snapshot.value.relays
        var lastResult: Result<List<Boolean>> = Result.success(current)
        for (i in 0 until 4) {
            if (locked[i]) continue
            val desired = targetStates.getOrElse(i) { false }
            if (desired != current.getOrElse(i) { false }) {
                lastResult = toggleRelay(context, i + 1, desired)
            }
        }
        return lastResult
    }

    suspend fun ensureMqttConnected(context: Context): Result<Unit> = withContext(Dispatchers.IO) {
        appContextRef = context.applicationContext
        val config = getConfig(context)
        ensureMqttConnectedInternal(config)
    }

    suspend fun disconnectMqtt() = withContext(Dispatchers.IO) {
        mqttMutex.withLock {
            closeMqttClientLocked()
            _snapshot.value = _snapshot.value.copy(
                mqttBrokerConnected = false,
                activeTransport = if (_snapshot.value.activeTransport == ActiveTransport.INTERNET_MQTT) {
                    ActiveTransport.NONE
                } else {
                    _snapshot.value.activeTransport
                }
            )
        }
    }

    private suspend fun executeDualTransport(
        context: Context,
        httpEndpoint: String,
        mqttPayload: String,
        actionLabel: String,
        silent: Boolean = false
    ): Result<List<Boolean>> {
        appContextRef = context.applicationContext
        val config = getConfig(context)

        return when (config.mode) {
            TransportMode.FORCE_LOCAL -> {
                val startMs = System.currentTimeMillis()
                val httpResult = withContext(Dispatchers.IO) {
                    performHttpGet(
                        urlString = "http://${config.localIp}$httpEndpoint",
                        apiKey = config.apiKey,
                        timeoutMs = config.localTimeoutMs
                    )
                }
                val latency = System.currentTimeMillis() - startMs
                applyTransportResult(context, httpResult, ActiveTransport.LOCAL_WIFI, latency, actionLabel, silent)
                httpResult
            }

            TransportMode.FORCE_MQTT -> {
                executeViaMqtt(context, config, mqttPayload, actionLabel, silent)
            }

            TransportMode.AUTO -> {
                if (isWifiConnected(context)) {
                    val startMs = System.currentTimeMillis()
                    val httpResult = withContext(Dispatchers.IO) {
                        performHttpGet(
                            urlString = "http://${config.localIp}$httpEndpoint",
                            apiKey = config.apiKey,
                            timeoutMs = config.localTimeoutMs
                        )
                    }
                    val latency = System.currentTimeMillis() - startMs
                    if (httpResult.isSuccess) {
                        applyTransportResult(context, httpResult, ActiveTransport.LOCAL_WIFI, latency, actionLabel, silent)
                        return httpResult
                    }
                }
                executeViaMqtt(context, config, mqttPayload, actionLabel, silent)
            }
        }
    }

    private suspend fun executeViaMqtt(
        context: Context,
        config: RelayConfig,
        mqttPayload: String,
        actionLabel: String,
        silent: Boolean = false
    ): Result<List<Boolean>> {
        val startMs = System.currentTimeMillis()
        val result = withContext(Dispatchers.IO) {
            val connectRes = ensureMqttConnectedInternal(config)
            if (connectRes.isFailure) {
                return@withContext Result.failure<List<Boolean>>(
                    connectRes.exceptionOrNull() ?: Exception("MQTT connection failed")
                )
            }

            mqttMutex.withLock {
                val client = mqttClient
                if (client == null || !client.isConnected) {
                    return@withLock Result.failure<List<Boolean>>(Exception("MQTT client disconnected"))
                }
                return@withLock try {
                    val msg = MqttMessage(mqttPayload.toByteArray(Charsets.UTF_8)).apply {
                        qos = 1
                        isRetained = false
                    }
                    lastMqttPingSentAtMs = System.currentTimeMillis()
                    client.publish("${config.deviceId}/cmd", msg)
                    val relays = _snapshot.value.relays.ifEmpty { getCachedRelays(context) }
                    Result.success(relays)
                } catch (e: Exception) {
                    Result.failure(Exception("MQTT publish failed: ${e.localizedMessage ?: "Unknown error"}"))
                }
            }
        }
        val latency = System.currentTimeMillis() - startMs

        result.fold(
            onSuccess = { relays ->
                val prevTransport = _snapshot.value.activeTransport
                val now = System.currentTimeMillis()
                val heartbeatFresh = lastMqttStateReceivedAtMs > 0L && (now - lastMqttStateReceivedAtMs) <= 10_000L
                val online = (_snapshot.value.deviceOnline ?: false) || heartbeatFresh
                _snapshot.value = _snapshot.value.copy(
                    relays = relays,
                    connected = online,
                    activeTransport = ActiveTransport.INTERNET_MQTT,
                    mqttBrokerConnected = true,
                    lastLatencyMs = if (silent) _snapshot.value.lastLatencyMs else latency,
                    lastError = if (online) null else "Waiting for NodeMCU heartbeat on EMQX..."
                )
                if (prevTransport != ActiveTransport.INTERNET_MQTT) {
                    appendLog("Switched to Internet MQTT", ActiveTransport.INTERNET_MQTT)
                }
                if (!silent) {
                    appendLog("$actionLabel (${latency}ms)", ActiveTransport.INTERNET_MQTT)
                }
            },
            onFailure = { err ->
                _snapshot.value = _snapshot.value.copy(
                    relays = getCachedRelays(context),
                    connected = false,
                    activeTransport = ActiveTransport.NONE,
                    mqttBrokerConnected = false,
                    lastError = err.message ?: "Unable to reach device via Wi-Fi or MQTT"
                )
                if (!silent) {
                    appendLog("Failed: $actionLabel", ActiveTransport.NONE)
                }
            }
        )
        return result
    }

    private fun applyTransportResult(
        context: Context,
        result: Result<List<Boolean>>,
        transport: ActiveTransport,
        latencyMs: Long,
        actionLabel: String,
        silent: Boolean = false
    ) {
        result.fold(
            onSuccess = { relays ->
                val prevTransport = _snapshot.value.activeTransport
                saveCachedRelays(context, relays)
                _snapshot.value = _snapshot.value.copy(
                    relays = relays,
                    connected = true,
                    activeTransport = transport,
                    deviceOnline = true,
                    lastLatencyMs = latencyMs,
                    lastError = null
                )
                if (prevTransport != transport) {
                    appendLog("Switched to Local Wi-Fi", transport)
                }
                if (!silent) {
                    appendLog("$actionLabel (${latencyMs}ms)", transport)
                }
            },
            onFailure = { err ->
                _snapshot.value = _snapshot.value.copy(
                    relays = getCachedRelays(context),
                    connected = false,
                    activeTransport = ActiveTransport.NONE,
                    lastError = err.message ?: "Unable to reach device"
                )
                if (!silent) {
                    appendLog("Failed: $actionLabel", ActiveTransport.NONE)
                }
            }
        )
    }

    private fun isWifiConnected(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }

    private fun performHttpGet(
        urlString: String,
        apiKey: String,
        timeoutMs: Int
    ): Result<List<Boolean>> {
        var connection: HttpURLConnection? = null
        return try {
            val url = URL(urlString)
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                setRequestProperty("Accept", "application/json")
                if (apiKey.isNotEmpty()) {
                    setRequestProperty("X-API-Key", apiKey)
                }
            }

            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.let {
                BufferedReader(InputStreamReader(it)).use { r -> r.readText() }
            }.orEmpty()

            if (code !in 200..299) {
                val apiError = runCatching { JSONObject(body).optString("error") }
                    .getOrNull()
                    ?.takeIf { it.isNotBlank() }
                return Result.failure(Exception(apiError ?: "HTTP $code from device"))
            }

            val json = JSONObject(body)
            val arr = json.optJSONArray("relays")
                ?: return Result.failure(Exception("Invalid response: missing 'relays'"))

            val relays = List(4) { i -> if (i < arr.length()) arr.getBoolean(i) else false }
            Result.success(relays)
        } catch (e: IOException) {
            Result.failure(
                Exception("Local Wi-Fi unreachable (${e.javaClass.simpleName}): ${e.localizedMessage ?: "Timeout"}")
            )
        } catch (e: Exception) {
            Result.failure(
                Exception("HTTP error (${e.javaClass.simpleName}): ${e.localizedMessage ?: "Failed"}")
            )
        } finally {
            connection?.disconnect()
        }
    }

    private suspend fun ensureMqttConnectedInternal(config: RelayConfig): Result<Unit> =
        mqttMutex.withLock {
            if (config.mqttHost.isBlank() || config.deviceId.isBlank()) {
                return@withLock Result.failure(Exception("EMQX Host and Device ID are required"))
            }

            val configKey = "${config.mqttHost}:${config.mqttPort}:${config.mqttUsername}:${config.mqttPassword}:${config.deviceId}"
            val existing = mqttClient
            if (existing != null && existing.isConnected && activeMqttConfigKey == configKey) {
                return@withLock Result.success(Unit)
            }

            closeMqttClientLocked()

            return@withLock try {
                val serverUri = "ssl://${config.mqttHost}:${config.mqttPort}"
                val clientId = "android-${config.deviceId}-${UUID.randomUUID().toString().take(8)}"
                val client = MqttClient(serverUri, clientId, MemoryPersistence())

                client.setCallback(object : MqttCallbackExtended {
                    override fun connectComplete(reconnect: Boolean, serverURI: String?) {
                        repoScope.launch {
                            runCatching {
                                client.subscribe("${config.deviceId}/state", 1)
                                client.subscribe("${config.deviceId}/availability", 1)
                                val statusMsg = MqttMessage(
                                    JSONObject().put("action", "status").toString().toByteArray(Charsets.UTF_8)
                                ).apply { qos = 1 }
                                client.publish("${config.deviceId}/cmd", statusMsg)
                            }
                            _snapshot.value = _snapshot.value.copy(mqttBrokerConnected = true)
                        }
                    }

                    override fun connectionLost(cause: Throwable?) {
                        _snapshot.value = _snapshot.value.copy(
                            mqttBrokerConnected = false,
                            connected = if (_snapshot.value.activeTransport == ActiveTransport.INTERNET_MQTT) {
                                false
                            } else {
                                _snapshot.value.connected
                            },
                            lastError = cause?.localizedMessage
                        )
                    }

                    override fun messageArrived(topic: String?, message: MqttMessage?) {
                        val payload = message?.payload?.toString(Charsets.UTF_8) ?: return
                        handleMqttMessage(config.deviceId, topic.orEmpty(), payload)
                    }

                    override fun deliveryComplete(token: IMqttDeliveryToken?) = Unit
                })

                val options = MqttConnectOptions().apply {
                    isCleanSession = true
                    isAutomaticReconnect = true
                    connectionTimeout = 8
                    keepAliveInterval = 30
                    socketFactory = SSLSocketFactory.getDefault()
                    if (config.mqttUsername.isNotEmpty()) {
                        userName = config.mqttUsername
                        password = config.mqttPassword.toCharArray()
                    }
                }

                client.connect(options)
                client.subscribe("${config.deviceId}/state", 1)
                client.subscribe("${config.deviceId}/availability", 1)

                mqttClient = client
                activeMqttConfigKey = configKey
                _snapshot.value = _snapshot.value.copy(mqttBrokerConnected = true)
                Result.success(Unit)
            } catch (e: Exception) {
                closeMqttClientLocked()
                Result.failure(
                    Exception("MQTT TLS failed (${e.javaClass.simpleName}): ${e.localizedMessage ?: "Check host/credentials"}")
                )
            }
        }

    private fun handleMqttMessage(deviceId: String, topic: String, payload: String) {
        val ctx = appContextRef
        when (topic) {
            "$deviceId/state" -> {
                val arr = runCatching { JSONObject(payload).optJSONArray("relays") }.getOrNull()
                    ?: return
                val relays = List(4) { i -> if (i < arr.length()) arr.getBoolean(i) else false }
                val now = System.currentTimeMillis()
                lastMqttStateReceivedAtMs = now
                val rtt = if (lastMqttPingSentAtMs > 0L && (now - lastMqttPingSentAtMs) in 1..10_000) {
                    now - lastMqttPingSentAtMs
                } else {
                    _snapshot.value.lastLatencyMs
                }
                if (ctx != null) {
                    saveCachedRelays(ctx, relays)
                    RelayAppWidgetProvider.updateAllWidgets(ctx, relays, true)
                    RelayNotificationHelper.showOrUpdate(ctx, relays, true)
                }
                _snapshot.value = _snapshot.value.copy(
                    relays = relays,
                    connected = true,
                    deviceOnline = true,
                    mqttBrokerConnected = true,
                    lastLatencyMs = rtt,
                    activeTransport = if (_snapshot.value.activeTransport == ActiveTransport.LOCAL_WIFI) {
                        ActiveTransport.LOCAL_WIFI
                    } else {
                        ActiveTransport.INTERNET_MQTT
                    },
                    lastError = null
                )
            }

            "$deviceId/availability" -> {
                val online = payload.trim().equals("online", ignoreCase = true)
                val usingMqtt = _snapshot.value.activeTransport == ActiveTransport.INTERNET_MQTT
                _snapshot.value = _snapshot.value.copy(
                    deviceOnline = online,
                    connected = if (usingMqtt) online else _snapshot.value.connected,
                    lastError = if (usingMqtt && !online) "Device is offline (MQTT LWT)" else null
                )
            }
        }
    }

    private fun closeMqttClientLocked() {
        runCatching {
            mqttClient?.let { client ->
                if (client.isConnected) {
                    client.disconnectForcibly(500, 500)
                }
                client.close()
            }
        }
        mqttClient = null
        activeMqttConfigKey = null
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
}
