package com.example.data

import android.annotation.SuppressLint
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import android.telephony.TelephonyManager
import android.util.Log
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import javax.net.SocketFactory

enum class SimTransportType(val label: String) {
    SIM_CELLULAR("SIM Data"),
    WIFI("Wi-Fi"),
    ETHERNET("Ethernet"),
    VPN("VPN"),
    OFFLINE("Offline"),
}

data class SimNetworkState(
    val transport: SimTransportType = SimTransportType.OFFLINE,
    val isConnected: Boolean = false,
    val isValidated: Boolean = false,
    val isMetered: Boolean = true,
    val simPresent: Boolean = false,
    val carrierName: String = "No SIM",
    val networkTechLabel: String = "Checking...",
    val signalBars: Int = 0, // 0..4
    val downstreamKbps: Int = 0,
    val upstreamKbps: Int = 0,
    val preferSimInternet: Boolean = false,
    val simDataSaverEnabled: Boolean = false,
    val cellularRouteActive: Boolean = false,
    val lastLatencyMs: Int? = null,
    val isTestingLatency: Boolean = false,
)

class SimNetworkManager(context: Context) {
    private val appContext = context.applicationContext
    private val connectivityManager =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    private val telephonyManager =
        appContext.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
    private val prefs by lazy {
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    private val _state = MutableStateFlow(
        SimNetworkState(
            preferSimInternet = prefs.getBoolean(KEY_PREFER_SIM, false),
            simDataSaverEnabled = prefs.getBoolean(KEY_DATA_SAVER, false),
        )
    )
    val state: StateFlow<SimNetworkState> = _state.asStateFlow()

    private val _themeMode = MutableStateFlow(
        AppThemeMode.fromStored(prefs.getString(KEY_THEME_MODE, AppThemeMode.LIGHT.name))
    )
    val themeMode: StateFlow<AppThemeMode> = _themeMode.asStateFlow()

    @Volatile
    private var cellularNetwork: Network? = null
    private var defaultCallbackRegistered = false
    private var cellularCallbackRegistered = false

    private val defaultNetworkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            refreshNetworkState()
        }

        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
            refreshNetworkState()
        }

        override fun onLost(network: Network) {
            refreshNetworkState()
        }
    }

    private val cellularNetworkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            cellularNetwork = network
            refreshNetworkState()
        }

        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
            cellularNetwork = network
            refreshNetworkState()
        }

        override fun onLost(network: Network) {
            if (cellularNetwork == network) {
                cellularNetwork = null
            }
            refreshNetworkState()
        }

        override fun onUnavailable() {
            cellularNetwork = null
            refreshNetworkState()
        }
    }

    init {
        registerDefaultCallback()
        if (_state.value.preferSimInternet) {
            requestCellularRoute()
        }
        refreshNetworkState()
    }

    @SuppressLint("MissingPermission")
    private fun registerDefaultCallback() {
        val cm = connectivityManager ?: return
        if (defaultCallbackRegistered) return
        runCatching {
            cm.registerDefaultNetworkCallback(defaultNetworkCallback)
            defaultCallbackRegistered = true
        }.onFailure { err ->
            Log.w(TAG, "Unable to register default network callback", err)
        }
    }

    @SuppressLint("MissingPermission")
    private fun requestCellularRoute() {
        val cm = connectivityManager ?: return
        if (cellularCallbackRegistered) return
        runCatching {
            val request = NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_CELLULAR)
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            cm.requestNetwork(request, cellularNetworkCallback)
            cellularCallbackRegistered = true
        }.onFailure { err ->
            Log.w(TAG, "Cellular route request unavailable on this device", err)
        }
    }

    private fun releaseCellularRoute() {
        val cm = connectivityManager ?: return
        if (cellularCallbackRegistered) {
            runCatching { cm.unregisterNetworkCallback(cellularNetworkCallback) }
            cellularCallbackRegistered = false
        }
        cellularNetwork = null
    }

    fun setPreferSimInternet(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_PREFER_SIM, enabled).apply()
        _state.value = _state.value.copy(preferSimInternet = enabled)
        if (enabled) {
            requestCellularRoute()
        } else {
            releaseCellularRoute()
        }
        refreshNetworkState()
    }

    fun setSimDataSaver(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DATA_SAVER, enabled).apply()
        _state.value = _state.value.copy(simDataSaverEnabled = enabled)
    }

    fun setThemeMode(mode: AppThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
        _themeMode.value = mode
    }

    fun preferredSocketFactory(): SocketFactory? {
        return if (_state.value.preferSimInternet) cellularNetwork?.socketFactory else null
    }

    @SuppressLint("MissingPermission")
    fun refreshNetworkState() {
        val cm = connectivityManager
        val tm = telephonyManager

        val simState = runCatching { tm?.simState ?: TelephonyManager.SIM_STATE_UNKNOWN }.getOrDefault(
            TelephonyManager.SIM_STATE_UNKNOWN,
        )
        val simPresent = simState == TelephonyManager.SIM_STATE_READY
        val rawCarrier = runCatching {
            tm?.simOperatorName?.takeIf { it.isNotBlank() }
                ?: tm?.networkOperatorName?.takeIf { it.isNotBlank() }
        }.getOrNull().orEmpty()
        val carrierName = when {
            rawCarrier.isNotBlank() -> rawCarrier
            simPresent -> "SIM Carrier"
            else -> "No SIM Detected"
        }

        val activeNetwork = cm?.activeNetwork
        val caps = activeNetwork?.let { runCatching { cm.getNetworkCapabilities(it) }.getOrNull() }
        val cellularCaps = cellularNetwork?.let { runCatching { cm?.getNetworkCapabilities(it) }.getOrNull() }
        val effectiveCaps = if (_state.value.preferSimInternet && cellularCaps != null) cellularCaps else caps

        val transport = when {
            effectiveCaps == null -> SimTransportType.OFFLINE
            effectiveCaps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> SimTransportType.SIM_CELLULAR
            effectiveCaps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> SimTransportType.WIFI
            effectiveCaps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> SimTransportType.ETHERNET
            effectiveCaps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> SimTransportType.VPN
            else -> SimTransportType.OFFLINE
        }

        val isConnected = effectiveCaps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        val isValidated = effectiveCaps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
        val isMetered = effectiveCaps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED) != true

        val signalBars = resolveSignalBars(effectiveCaps, tm, isConnected)
        val techLabel = resolveTechLabel(transport, tm, isConnected)

        _state.value = _state.value.copy(
            transport = transport,
            isConnected = isConnected,
            isValidated = isValidated,
            isMetered = isMetered,
            simPresent = simPresent,
            carrierName = carrierName,
            networkTechLabel = techLabel,
            signalBars = signalBars,
            downstreamKbps = effectiveCaps?.linkDownstreamBandwidthKbps ?: 0,
            upstreamKbps = effectiveCaps?.linkUpstreamBandwidthKbps ?: 0,
            cellularRouteActive = cellularNetwork != null,
        )
    }

    suspend fun runLatencyProbe(): Result<Int> {
        _state.value = _state.value.copy(isTestingLatency = true)
        return withContext(Dispatchers.IO) {
            runCatching {
                refreshNetworkState()
                val factory = preferredSocketFactory() ?: SocketFactory.getDefault()
                val startNs = System.nanoTime()
                factory.createSocket().use { socket ->
                    socket.connect(InetSocketAddress("1.1.1.1", 443), 2500)
                }
                val rttMs = ((System.nanoTime() - startNs) / 1_000_000L).toInt().coerceAtLeast(1)
                _state.value = _state.value.copy(
                    lastLatencyMs = rttMs,
                    isTestingLatency = false,
                )
                rttMs
            }.onFailure {
                _state.value = _state.value.copy(isTestingLatency = false)
            }
        }
    }

    private fun resolveSignalBars(
        caps: NetworkCapabilities?,
        tm: TelephonyManager?,
        isConnected: Boolean,
    ): Int {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val tmLevel = runCatching { tm?.signalStrength?.level }.getOrNull()
            if (tmLevel != null && tmLevel in 0..4) {
                return tmLevel
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && caps != null) {
            val dbm = caps.signalStrength
            if (dbm != NetworkCapabilities.SIGNAL_STRENGTH_UNSPECIFIED) {
                return when {
                    dbm >= -65 -> 4
                    dbm >= -78 -> 3
                    dbm >= -92 -> 2
                    dbm >= -105 -> 1
                    else -> 0
                }
            }
        }
        return if (isConnected) 3 else 0
    }

    @SuppressLint("MissingPermission")
    private fun resolveTechLabel(
        transport: SimTransportType,
        tm: TelephonyManager?,
        isConnected: Boolean,
    ): String {
        if (!isConnected) return "Offline"
        if (transport != SimTransportType.SIM_CELLULAR) return transport.label
        val dataType = runCatching { tm?.dataNetworkType }.getOrNull() ?: TelephonyManager.NETWORK_TYPE_UNKNOWN
        return when (dataType) {
            TelephonyManager.NETWORK_TYPE_NR -> "SIM · 5G"
            TelephonyManager.NETWORK_TYPE_LTE -> "SIM · 4G LTE"
            TelephonyManager.NETWORK_TYPE_HSPAP,
            TelephonyManager.NETWORK_TYPE_HSPA,
            TelephonyManager.NETWORK_TYPE_UMTS -> "SIM · 3G"
            TelephonyManager.NETWORK_TYPE_EDGE,
            TelephonyManager.NETWORK_TYPE_GPRS -> "SIM · 2G"
            else -> "SIM · Cellular"
        }
    }

    fun release() {
        val cm = connectivityManager
        if (cm != null && defaultCallbackRegistered) {
            runCatching { cm.unregisterNetworkCallback(defaultNetworkCallback) }
            defaultCallbackRegistered = false
        }
        releaseCellularRoute()
    }

    companion object {
        private const val TAG = "SimNetworkMgr"
        private const val PREFS_NAME = "chatbot_sim_network_prefs"
        private const val KEY_PREFER_SIM = "prefer_sim_internet"
        private const val KEY_DATA_SAVER = "sim_data_saver"
        private const val KEY_THEME_MODE = "app_theme_mode"

        fun formatSpeed(kbps: Int): String = when {
            kbps <= 0 -> "Auto"
            kbps >= 1000 -> String.format("%.1f Mbps", kbps / 1000f)
            else -> "$kbps Kbps"
        }
    }
}
