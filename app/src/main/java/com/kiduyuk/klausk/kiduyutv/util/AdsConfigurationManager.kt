package com.kiduyuk.klausk.kiduyutv.util

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Local, non-user-scoped ad network configuration.
 *
 * Ad enablement is intentionally kept in the application build instead of
 * being loaded from Firebase. This prevents a slow or unavailable Firebase
 * read from disabling every ad SDK for the session.
 */
object AdsConfigurationManager {
    private val localConfig = AdsNetworkConfig(
        admob = true,
        inmobi = true,
        startIo = true,
        unity = true,
        // Wortise was not part of the previous startup preload configuration.
        wortise = false
    )

    private val _configState = MutableStateFlow<AdsNetworkConfig?>(localConfig)
    val configState: StateFlow<AdsNetworkConfig?> = _configState.asStateFlow()

    @Volatile
    private var config = localConfig

    /** Returns the local configuration without waiting on a remote service. */
    suspend fun awaitLoaded(): AdsNetworkConfig = config

    fun isEnabled(network: Network): Boolean = when (network) {
        Network.ADMOB -> config.admob
        Network.INMOBI -> config.inmobi
        Network.START_IO -> config.startIo
        Network.UNITY_ADS -> config.unity
        Network.WORTISE -> config.wortise
    }

    enum class Network { ADMOB, INMOBI, START_IO, UNITY_ADS, WORTISE }

    data class AdsNetworkConfig(
        val admob: Boolean = false,
        val inmobi: Boolean = false,
        val startIo: Boolean = false,
        val unity: Boolean = false,
        val wortise: Boolean = false
    )
}
