package com.example.data.remote

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import android.telephony.TelephonyManager
import com.example.model.DataSaverMode
import com.example.model.NetworkQuality
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

interface ConnectivityChecker {
    val isOnline: StateFlow<Boolean>
    fun isCurrentlyOnline(): Boolean

    fun currentNetworkQuality(): NetworkQuality =
        if (isCurrentlyOnline()) NetworkQuality.FAST else NetworkQuality.OFFLINE

    fun isLowBandwidth(): Boolean =
        currentNetworkQuality().let { it == NetworkQuality.SLOW || it == NetworkQuality.METERED }

    fun shouldUseDataSaver(mode: DataSaverMode): Boolean = when (mode) {
        DataSaverMode.ALWAYS_ON -> true
        DataSaverMode.OFF -> false
        DataSaverMode.AUTO -> isLowBandwidth()
    }
}

class NetworkConnectivityMonitor(context: Context) : ConnectivityChecker {

    private val appContext = context.applicationContext

    private val connectivityManager =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    private val telephonyManager =
        appContext.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager

    private val _networkQuality = MutableStateFlow(readNetworkQuality())
    val networkQuality: StateFlow<NetworkQuality> = _networkQuality.asStateFlow()

    private val _isOnline = MutableStateFlow(_networkQuality.value != NetworkQuality.OFFLINE)
    override val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            val quality = readNetworkQuality(fallbackNetwork = network)
            val online = quality != NetworkQuality.OFFLINE
            _networkQuality.value = if (online) quality else NetworkQuality.FAST
            _isOnline.value = true
        }

        override fun onLost(network: Network) {
            refreshState()
        }

        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
            val cm = connectivityManager
            val quality = if (cm != null && hasInternetCapability(networkCapabilities)) {
                classifyNetworkQuality(cm, networkCapabilities)
            } else {
                readNetworkQuality()
            }
            _networkQuality.value = quality
            _isOnline.value = quality != NetworkQuality.OFFLINE
        }
    }

    init {
        runCatching {
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            connectivityManager?.registerNetworkCallback(request, callback)
        }
    }

    override fun isCurrentlyOnline(): Boolean =
        refreshState() != NetworkQuality.OFFLINE

    override fun currentNetworkQuality(): NetworkQuality =
        refreshState()

    override fun isLowBandwidth(): Boolean =
        currentNetworkQuality().let { it == NetworkQuality.SLOW || it == NetworkQuality.METERED }

    override fun shouldUseDataSaver(mode: DataSaverMode): Boolean = when (mode) {
        DataSaverMode.ALWAYS_ON -> true
        DataSaverMode.OFF -> false
        DataSaverMode.AUTO -> isLowBandwidth()
    }

    private fun refreshState(): NetworkQuality {
        val quality = readNetworkQuality()
        _networkQuality.value = quality
        _isOnline.value = quality != NetworkQuality.OFFLINE
        return quality
    }

    private fun readNetworkQuality(fallbackNetwork: Network? = null): NetworkQuality {
        val cm = connectivityManager ?: return NetworkQuality.OFFLINE
        return runCatching {
            val activeNetwork = cm.activeNetwork ?: fallbackNetwork ?: return NetworkQuality.OFFLINE
            val capabilities = cm.getNetworkCapabilities(activeNetwork)
                ?: fallbackNetwork?.let { cm.getNetworkCapabilities(it) }
                ?: return NetworkQuality.OFFLINE
            classifyNetworkQuality(cm, capabilities)
        }.getOrDefault(NetworkQuality.OFFLINE)
    }

    private fun classifyNetworkQuality(
        cm: ConnectivityManager,
        capabilities: NetworkCapabilities
    ): NetworkQuality {
        if (!hasInternetCapability(capabilities)) {
            return NetworkQuality.OFFLINE
        }

        val downstreamKbps = capabilities.linkDownstreamBandwidthKbps
        if (downstreamKbps in 1..SLOW_DOWNSTREAM_THRESHOLD_KBPS) {
            return NetworkQuality.SLOW
        }

        if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) {
            val isCongested = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
                !capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_CONGESTED)
            if (isCongested || isSlowCellularSubtype()) {
                return NetworkQuality.SLOW
            }
        }

        val backgroundRestricted =
            cm.restrictBackgroundStatus == ConnectivityManager.RESTRICT_BACKGROUND_STATUS_ENABLED
        if (cm.isActiveNetworkMetered || backgroundRestricted) {
            return NetworkQuality.METERED
        }

        return NetworkQuality.FAST
    }

    private fun hasInternetCapability(capabilities: NetworkCapabilities): Boolean {
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    @Suppress("MissingPermission", "DEPRECATION")
    private fun isSlowCellularSubtype(): Boolean {
        val tm = telephonyManager ?: return false
        val networkType = runCatching { tm.dataNetworkType }.getOrDefault(TelephonyManager.NETWORK_TYPE_UNKNOWN)
        return when (networkType) {
            TelephonyManager.NETWORK_TYPE_GPRS,
            TelephonyManager.NETWORK_TYPE_EDGE,
            TelephonyManager.NETWORK_TYPE_CDMA,
            TelephonyManager.NETWORK_TYPE_1xRTT,
            TelephonyManager.NETWORK_TYPE_IDEN,
            TelephonyManager.NETWORK_TYPE_GSM,
            TelephonyManager.NETWORK_TYPE_UMTS,
            TelephonyManager.NETWORK_TYPE_EVDO_0,
            TelephonyManager.NETWORK_TYPE_EVDO_A,
            TelephonyManager.NETWORK_TYPE_EVDO_B,
            TelephonyManager.NETWORK_TYPE_HSDPA,
            TelephonyManager.NETWORK_TYPE_HSUPA,
            TelephonyManager.NETWORK_TYPE_HSPA,
            TelephonyManager.NETWORK_TYPE_EHRPD,
            TelephonyManager.NETWORK_TYPE_HSPAP,
            TelephonyManager.NETWORK_TYPE_TD_SCDMA -> true
            else -> false
        }
    }

    companion object {
        private const val SLOW_DOWNSTREAM_THRESHOLD_KBPS = 1500
    }
}
