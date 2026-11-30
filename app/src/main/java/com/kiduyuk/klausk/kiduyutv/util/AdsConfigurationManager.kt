package com.kiduyuk.klausk.kiduyutv.util

import android.util.Log
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Public, non-user-scoped ad configuration loaded from Realtime Database.
 *
 * Network enablement deliberately comes from app_config/ads_networks. The
 * database rules allow this node to be read before Google authentication.
 */
object AdsConfigurationManager {
    private const val TAG = "AdsConfigurationManager"
    private const val NETWORKS_PATH = "app_config/ads_networks"
    private const val LOAD_TIMEOUT_MS = 5_000L

    private val loaded = CompletableDeferred<Unit>()
    private val _configState = MutableStateFlow<AdsNetworkConfig?>(null)
    val configState: StateFlow<AdsNetworkConfig?> = _configState.asStateFlow()
    @Volatile private var started = false
    @Volatile private var config = AdsNetworkConfig()
    @Volatile private var listener: ValueEventListener? = null

    fun startFirebaseSync() {
        if (started) return
        synchronized(this) {
            if (started) return
            started = true
            val ref = FirebaseDatabase.getInstance().getReference(NETWORKS_PATH)
            val valueListener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    config = AdsNetworkConfig(
                        admob = snapshot.boolean("admob"),
                        inmobi = snapshot.boolean("inmobi"),
                        startIo = snapshot.boolean("start_io"),
                        unity = snapshot.boolean("unity_ads"),
                        wortise = snapshot.boolean("wortise")
                    )
                    _configState.value = config
                    Log.i(TAG, "Loaded enabled ad networks: $config")
                    if (!loaded.isCompleted) loaded.complete(Unit)
                }

                override fun onCancelled(error: DatabaseError) {
                    Log.w(TAG, "Unable to read $NETWORKS_PATH: ${error.message}")
                    _configState.value = AdsNetworkConfig()
                    if (!loaded.isCompleted) loaded.complete(Unit)
                }
            }
            listener = valueListener
            ref.addValueEventListener(valueListener)
        }
    }

    /** Waits for the public configuration, without blocking app startup forever. */
    suspend fun awaitLoaded(): AdsNetworkConfig {
        withTimeoutOrNull(LOAD_TIMEOUT_MS) { loaded.await() }
        return config
    }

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

    private fun DataSnapshot.boolean(key: String): Boolean = when (val value = child(key).value) {
        is Boolean -> value
        is String -> value.equals("true", ignoreCase = true)
        is Number -> value.toInt() != 0
        else -> false
    }
}
