package com.kiduyuk.klausk.kiduyutv.util

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

/**
 * Publishes the signed-in user's app presence and, when permitted, a single
 * foreground location fix to Firebase Realtime Database.
 *
 * Location is never requested while the app is in the background. This class
 * uses only ACCESS_COARSE_LOCATION and does not add background tracking.
 *
 * Every presence write carries the most recent fix, so the record keeps its
 * location alongside the status and profile fields instead of losing it on the
 * next status update. A record that still has no coordinates triggers a fresh
 * fix request rather than being left without them.
 */
class OnlinePresenceManager private constructor(context: Context) :
    DefaultLifecycleObserver,
    Application.ActivityLifecycleCallbacks {

    companion object {
        private const val TAG = "OnlinePresence"
        private const val LEGACY_LOCATION_TIMEOUT_MS = 20_000L
        private const val LOCATION_REQUEST_THROTTLE_MS = 30_000L
        private const val MAX_CACHED_LOCATION_AGE_MS = 15 * 60 * 1000L

        @Volatile
        private var instance: OnlinePresenceManager? = null

        @Synchronized
        fun install(context: Context) {
            if (instance == null) {
                instance = OnlinePresenceManager(context.applicationContext)
            }
        }

        /** Retry after the SplashActivity permission result or a return from Settings. */
        fun refreshCurrentLocationIfAllowed() {
            instance?.requestCurrentLocationIfAllowed()
        }

        /** Mark the user's record offline before Firebase Auth credentials are cleared. */
        fun markUserOffline(uid: String?) {
            uid?.takeIf { it.isNotBlank() }?.let { instance?.markOffline(it) }
        }
    }

    private val appContext = context.applicationContext
    private val database = FirebaseDatabase.getInstance()
    private val onlineUsersRef = database.getReference("online_users")
    // Legacy export data contains this separate root key with two trailing spaces.
    private val legacyOnlineUsersRef = database.getReference("online_users  ")
    private val connectedRef = database.getReference(".info/connected")
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mainHandler = Handler(Looper.getMainLooper())

    private var activeUid: String? = null
    private var isForeground = false
    private var startedActivityCount = 0
    private var connectionListener: ValueEventListener? = null
    private var lastLocationRequestElapsedMs = 0L
    private var lastKnownLocation: Location? = null
    private var pendingLegacyLocationListener: LocationListener? = null
    private var pendingLegacyTimeout: Runnable? = null
    private var presenceSuccessShownForUid: String? = null

    init {
        ProcessLifecycleOwner.get().lifecycle.addObserver(this)
        (appContext as? Application)?.registerActivityLifecycleCallbacks(this)
        scope.launch {
            AuthManager.userUid.collect { uid -> onUserUidChanged(uid) }
        }
    }

    override fun onStart(owner: LifecycleOwner) {
        isForeground = true
        activeUid?.let { writeCurrentStatus(it) }
        requestCurrentLocationIfAllowed()
    }

    override fun onStop(owner: LifecycleOwner) {
        isForeground = false
        activeUid?.let { writeCurrentStatus(it) }
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit

    override fun onActivityStarted(activity: Activity) {
        startedActivityCount++
    }

    override fun onActivityResumed(activity: Activity) = Unit

    override fun onActivityPaused(activity: Activity) = Unit

    override fun onActivityStopped(activity: Activity) {
        startedActivityCount = (startedActivityCount - 1).coerceAtLeast(0)
    }

    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit

    override fun onActivityDestroyed(activity: Activity) {
        if (!activity.isFinishing || activity.isChangingConfigurations) return

        // A short delay lets any replacement Activity start before deciding
        // that the user finished the app instead of just navigating screens.
        mainHandler.postDelayed({
            // Closing the app is not a sign-out, so the record keeps its location.
            if (startedActivityCount == 0) {
                activeUid?.let { markOffline(it, clearLocation = false) }
            }
        }, 750L)
    }

    private fun onUserUidChanged(uid: String?) {
        val newUid = uid?.takeIf { it.isNotBlank() }
        if (newUid == activeUid) return

        activeUid?.let(::markOffline)
        removeConnectionListener()
        stopLegacyLocationRequest()
        activeUid = newUid
        lastLocationRequestElapsedMs = 0L
        presenceSuccessShownForUid = null

        if (newUid == null) {
            val persistedUid = appContext
                .getSharedPreferences("auth_prefs", Context.MODE_PRIVATE)
                .getString("uid", null)
                ?.trim()
            if (persistedUid.isNullOrBlank()) {
                showLongToast("Unable to save online status: saved user UID is missing.")
            }
        } else {
            startPresenceForUid(newUid)
        }
    }

    private fun startPresenceForUid(uid: String, showMissingUidToast: Boolean = true) {
        val persistedUid = appContext
            .getSharedPreferences("auth_prefs", Context.MODE_PRIVATE)
            .getString("uid", null)
            ?.trim()

        when {
            persistedUid.isNullOrBlank() -> {
                if (showMissingUidToast) {
                    showLongToast("Unable to save online status: saved user UID is missing.")
                    mainHandler.postDelayed({
                        if (activeUid == uid) startPresenceForUid(uid, showMissingUidToast = false)
                    }, 500L)
                }
                return
            }
            persistedUid != uid -> {
                showLongToast("Unable to save online status: saved UID does not match the signed-in user.")
                return
            }
            else -> {
                listenForConnection(uid)
                requestCurrentLocationIfAllowed()
            }
        }
    }

    private fun listenForConnection(uid: String) {
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (activeUid != uid || snapshot.getValue(Boolean::class.java) != true) return
                armDisconnectCleanupThenPublish(uid)
            }

            override fun onCancelled(error: DatabaseError) {
                Log.w(TAG, "Firebase connection-state listener was cancelled", error.toException())
            }
        }
        connectionListener = listener
        connectedRef.addValueEventListener(listener)
    }

    private fun armDisconnectCleanupThenPublish(uid: String) {
        // Only the status is cleared here. Dropping the location on disconnect
        // emptied the field on every flaky connection, and the replacement fix
        // is throttled, so the record stayed without it long after reconnecting.
        val offlineUpdates = hashMapOf<String, Any?>(
            "status/online_status" to false
        )
        onlineUsersRef.child(uid).onDisconnect().updateChildren(offlineUpdates)
            .addOnCompleteListener { task ->
                if (activeUid != uid) return@addOnCompleteListener
                if (task.isSuccessful) {
                    migrateLegacyPresence(uid) {
                        if (activeUid == uid) writeCurrentStatus(uid)
                    }
                } else {
                    // Do not advertise online presence if the server could not
                    // guarantee stale-presence cleanup on disconnect.
                    Log.w(TAG, "Could not register Firebase disconnect cleanup", task.exception)
                    showLongToast(
                        "Unable to save online status: ${task.exception?.message ?: "Firebase write failed"}"
                    )
                }
            }
    }

    /**
     * Move only this authenticated user's legacy record into the canonical node.
     * The old export used padded "online_users  " and "status " keys; new writes
     * always use the canonical, unpadded path above.
     */
    private fun migrateLegacyPresence(uid: String, onComplete: () -> Unit) {
        val legacyUserRef = legacyOnlineUsersRef.child(uid)
        legacyUserRef.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (activeUid != uid || !snapshot.exists()) {
                    onComplete()
                    return
                }

                val locationSnapshot = snapshot.children.firstOrNull {
                    it.key?.trim() == "location"
                }
                val locationUpdates = hashMapOf<String, Any>()
                locationSnapshot?.children?.forEach { coordinate ->
                    val coordinateName = coordinate.key?.trim()
                    val value = coordinate.value
                    if ((coordinateName == "lat" || coordinateName == "long") &&
                        (value is Number || value is String)
                    ) {
                        locationUpdates["location/$coordinateName"] = value
                    }
                }

                val removeLegacyRecord = {
                    legacyUserRef.removeValue().addOnCompleteListener { removeTask ->
                        if (!removeTask.isSuccessful) {
                            Log.w(TAG, "Could not remove migrated legacy presence", removeTask.exception)
                        }
                        onComplete()
                    }
                }

                if (locationUpdates.isEmpty()) {
                    removeLegacyRecord()
                    return
                }

                onlineUsersRef.child(uid).updateChildren(locationUpdates)
                    .addOnCompleteListener { updateTask ->
                        if (updateTask.isSuccessful) {
                            removeLegacyRecord()
                        } else {
                            Log.w(TAG, "Could not migrate legacy presence location", updateTask.exception)
                            onComplete()
                        }
                    }
            }

            override fun onCancelled(error: DatabaseError) {
                Log.w(TAG, "Could not read legacy presence; continuing with canonical path", error.toException())
                onComplete()
            }
        })
    }

    private fun writeCurrentStatus(uid: String) {
        if (activeUid != uid) return
        val value: Any = if (isForeground) true else "background"
        val updates = mutableMapOf<String, Any>(
            "uid" to uid,
            "status/online_status" to value
        )
        val userInfo = AuthManager.getUserInfo()
        userInfo["displayName"]?.toString()?.takeIf { it.isNotBlank() }?.let {
            updates["displayName"] = it
        }
        userInfo["email"]?.toString()?.takeIf { it.isNotBlank() }?.let {
            updates["email"] = it
        }
        userInfo["photoUrl"]?.toString()?.takeIf { it.isNotBlank() }?.let {
            updates["photoUrl"] = it
        }
        val presenceLocation = currentLocationForPresence()
        presenceLocation?.let { location ->
            updates["location/lat"] = location.latitude
            updates["location/long"] = location.longitude
        }

        onlineUsersRef.child(uid).updateChildren(updates)
            .addOnSuccessListener {
                if (presenceSuccessShownForUid != uid && isForeground) {
                    presenceSuccessShownForUid = uid
                    showLongToast("Online user details saved to Firebase.")
                }
                ensureLocationOnRecord(uid)
            }
            .addOnFailureListener { error ->
                Log.w(TAG, "Could not update Firebase online status and user details", error)
                showLongToast(
                    "Unable to save online user details: ${error.message ?: "Firebase write failed"}"
                )
            }
    }

    private fun markOffline(uid: String, clearLocation: Boolean = true) {
        val offlineUpdates = hashMapOf<String, Any?>(
            "status/online_status" to false
        )
        if (clearLocation) offlineUpdates["location"] = null
        onlineUsersRef.child(uid).updateChildren(offlineUpdates)
            .addOnFailureListener { error ->
                Log.w(TAG, "Could not clear Firebase presence on sign-out", error)
                showLongToast("Unable to clear online status: ${error.message ?: "Firebase write failed"}")
            }
        legacyOnlineUsersRef.child(uid).removeValue()
            .addOnFailureListener { error ->
                Log.w(TAG, "Could not remove legacy Firebase presence on sign-out", error)
            }
    }

    private fun removeConnectionListener() {
        connectionListener?.let(connectedRef::removeEventListener)
        connectionListener = null
    }

    private fun hasCoarseLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

    /**
     * The fix that presence writes carry. Returns null when no fix is recent
     * enough to publish; presence writes then leave the stored coordinates
     * untouched instead of clearing them.
     */
    private fun currentLocationForPresence(): Location? {
        if (!hasCoarseLocationPermission()) return null
        val location = lastKnownLocation ?: return null
        if (!location.latitude.isFinite() || !location.longitude.isFinite()) return null
        if (System.currentTimeMillis() - location.time > MAX_CACHED_LOCATION_AGE_MS) return null
        return location
    }

    /**
     * Reads the record back and fills in the coordinates when they are absent.
     *
     * Presence writes can only carry what this manager holds, so a record first
     * written before a fix existed, by an older build, or edited by hand would
     * otherwise keep its status and profile fields and stay without a location.
     */
    private fun ensureLocationOnRecord(uid: String) {
        onlineUsersRef.child(uid).child("location")
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    if (activeUid != uid) return
                    // exists() rather than a value check: 0.0 is a real coordinate.
                    val hasCoordinates =
                        snapshot.child("lat").exists() && snapshot.child("long").exists()
                    if (!hasCoordinates) fillMissingLocation(uid)
                }

                override fun onCancelled(error: DatabaseError) {
                    Log.w(TAG, "Could not read the presence location", error.toException())
                    // Rules can deny the read while still allowing the write, so
                    // fall back to repairing on what this manager holds.
                    if (currentLocationForPresence() == null) fillMissingLocation(uid)
                }
            })
    }

    /**
     * Fills in a record whose write carried no coordinates: publishes any recent
     * cached fix straight away and, failing that, asks the provider for a new one
     * without waiting out [LOCATION_REQUEST_THROTTLE_MS]. Without the permission
     * there is nothing honest to write, and the permission result triggers the
     * same request.
     */
    private fun fillMissingLocation(uid: String) {
        if (activeUid != uid || !isForeground || !hasCoarseLocationPermission()) return
        val locationManager = appContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return

        publishRecentLocationIfAvailable(uid, locationManager)
        if (currentLocationForPresence() != null) return

        lastLocationRequestElapsedMs = SystemClock.elapsedRealtime() - LOCATION_REQUEST_THROTTLE_MS - 1
        requestCurrentLocationIfAllowed()
    }

    private fun requestCurrentLocationIfAllowed() {
        val uid = activeUid ?: return
        if (!isForeground || !hasCoarseLocationPermission()) return

        val now = SystemClock.elapsedRealtime()
        if (now - lastLocationRequestElapsedMs < LOCATION_REQUEST_THROTTLE_MS) return
        lastLocationRequestElapsedMs = now

        val locationManager = appContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        if (locationManager == null) return

        val enabledProviders = try {
            locationManager.getProviders(true)
        } catch (error: SecurityException) {
            Log.w(TAG, "Location providers are unavailable", error)
            return
        }
        val provider = when {
            LocationManager.NETWORK_PROVIDER in enabledProviders -> LocationManager.NETWORK_PROVIDER
            else -> enabledProviders.firstOrNull {
                it != LocationManager.GPS_PROVIDER && it != LocationManager.PASSIVE_PROVIDER
            }
        }

        if (provider == null) {
            publishRecentLocationIfAvailable(uid, locationManager)
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            requestCurrentLocationApi30(uid, locationManager, provider)
        } else {
            requestSingleLegacyLocation(uid, locationManager, provider)
        }
    }

    @SuppressLint("MissingPermission")
    private fun requestCurrentLocationApi30(
        uid: String,
        locationManager: LocationManager,
        provider: String
    ) {
        try {
            locationManager.getCurrentLocation(provider, null, appContext.mainExecutor) { location ->
                if (location != null) {
                    publishLocationIfCurrent(uid, location)
                } else {
                    publishRecentLocationIfAvailable(uid, locationManager)
                }
            }
        } catch (error: SecurityException) {
            Log.w(TAG, "Could not request a foreground location", error)
        } catch (error: IllegalArgumentException) {
            Log.w(TAG, "Selected location provider is unavailable", error)
            publishRecentLocationIfAvailable(uid, locationManager)
        }
    }

    @Suppress("DEPRECATION")
    @SuppressLint("MissingPermission")
    private fun requestSingleLegacyLocation(
        uid: String,
        locationManager: LocationManager,
        provider: String
    ) {
        stopLegacyLocationRequest()
        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                stopLegacyLocationRequest()
                publishLocationIfCurrent(uid, location)
            }

            override fun onProviderEnabled(providerName: String) = Unit
            override fun onProviderDisabled(providerName: String) = Unit
            override fun onStatusChanged(providerName: String?, status: Int, extras: Bundle?) = Unit
        }
        pendingLegacyLocationListener = listener
        try {
            locationManager.requestSingleUpdate(provider, listener, Looper.getMainLooper())
            val timeout = Runnable {
                if (pendingLegacyLocationListener === listener) {
                    stopLegacyLocationRequest()
                    publishRecentLocationIfAvailable(uid, locationManager)
                }
            }
            pendingLegacyTimeout = timeout
            mainHandler.postDelayed(timeout, LEGACY_LOCATION_TIMEOUT_MS)
        } catch (error: SecurityException) {
            stopLegacyLocationRequest()
            Log.w(TAG, "Could not request a foreground location", error)
        } catch (error: IllegalArgumentException) {
            stopLegacyLocationRequest()
            Log.w(TAG, "Selected location provider is unavailable", error)
            publishRecentLocationIfAvailable(uid, locationManager)
        }
    }

    @SuppressLint("MissingPermission")
    private fun publishRecentLocationIfAvailable(uid: String, locationManager: LocationManager) {
        if (!hasCoarseLocationPermission()) return
        val now = System.currentTimeMillis()
        val recentLocation = try {
            locationManager.getProviders(true)
                .asSequence()
                .filter { it != LocationManager.GPS_PROVIDER }
                .mapNotNull { provider ->
                    try {
                        locationManager.getLastKnownLocation(provider)
                    } catch (_: SecurityException) {
                        null
                    }
                }
                .filter { now - it.time in 0..MAX_CACHED_LOCATION_AGE_MS }
                .maxByOrNull { it.time }
        } catch (error: SecurityException) {
            Log.w(TAG, "Could not read a recent coarse location", error)
            null
        }
        recentLocation?.let { publishLocationIfCurrent(uid, it) }
    }

    private fun publishLocationIfCurrent(uid: String, location: Location) {
        if (activeUid != uid || !isForeground || !hasCoarseLocationPermission()) return
        if (!location.latitude.isFinite() || !location.longitude.isFinite()) return

        lastKnownLocation = location
        onlineUsersRef.child(uid).updateChildren(
            mapOf(
                "location/lat" to location.latitude,
                "location/long" to location.longitude
            )
        ).addOnFailureListener { error ->
            Log.w(TAG, "Could not publish foreground location", error)
            showLongToast("Unable to save location: ${error.message ?: "Firebase write failed"}")
        }
    }

    private fun showLongToast(message: String) {
        mainHandler.post {
            Toast.makeText(appContext, message, Toast.LENGTH_LONG).show()
        }
    }

    @SuppressLint("MissingPermission")
    private fun stopLegacyLocationRequest() {
        pendingLegacyLocationListener?.let { listener ->
            val locationManager = appContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            try {
                locationManager?.removeUpdates(listener)
            } catch (_: SecurityException) {
                // Permission may have been revoked while a fix was pending.
            }
        }
        pendingLegacyLocationListener = null
        pendingLegacyTimeout?.let(mainHandler::removeCallbacks)
        pendingLegacyTimeout = null
    }
}
