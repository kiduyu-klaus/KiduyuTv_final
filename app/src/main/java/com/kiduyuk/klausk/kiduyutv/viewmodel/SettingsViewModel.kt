package com.kiduyuk.klausk.kiduyutv.viewmodel

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.buildAnnotatedString
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kiduyuk.klausk.kiduyutv.BuildConfig
import com.kiduyuk.klausk.kiduyutv.R
import com.kiduyuk.klausk.kiduyutv.data.local.database.DatabaseManager
import com.kiduyuk.klausk.kiduyutv.data.local.entity.SavedMediaEntity
import com.kiduyuk.klausk.kiduyutv.data.repository.ChannelScraper
import com.kiduyuk.klausk.kiduyutv.data.repository.MyListManager
import com.kiduyuk.klausk.kiduyutv.util.AuthManager
import com.kiduyuk.klausk.kiduyutv.util.FirebaseManager
import com.kiduyuk.klausk.kiduyutv.util.FirebaseSyncManager
import com.kiduyuk.klausk.kiduyutv.util.GitHubReleaseMetadata
import com.kiduyuk.klausk.kiduyutv.util.LiveTvCacheManager
import com.kiduyuk.klausk.kiduyutv.util.QuitDialog
import com.kiduyuk.klausk.kiduyutv.util.ScrapedChannelsCache
import com.kiduyuk.klausk.kiduyutv.util.SettingsManager
import com.kiduyuk.klausk.kiduyutv.util.UpdateUtil
import java.io.File
import java.text.DecimalFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SettingsViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState

    init {
        observeFirebaseSyncState()
    }

    private fun observeFirebaseSyncState() {
        viewModelScope.launch {
            FirebaseSyncManager.syncProgress.collect { progress ->
                _uiState.update { it.copy(firebaseSyncProgress = progress) }
            }
        }

        viewModelScope.launch {
            FirebaseSyncManager.syncMessage.collect { message ->
                _uiState.update { it.copy(firebaseSyncMessage = message) }
            }
        }

        viewModelScope.launch {
            FirebaseSyncManager.syncState.collect { state ->
                when (state) {
                    is FirebaseSyncManager.SyncState.Idle -> {
                        _uiState.update {
                            it.copy(
                                isFirebaseSyncing = false
                            )
                        }
                    }
                    is FirebaseSyncManager.SyncState.Syncing -> {
                        _uiState.update {
                            it.copy(
                                isFirebaseSyncing = true,
                                firebaseSyncSuccess = false,
                                firebaseSyncError = null,
                                firebaseItemsSynced = null
                            )
                        }
                    }
                    is FirebaseSyncManager.SyncState.Success -> {
                        _uiState.update {
                            it.copy(
                                isFirebaseSyncing = false,
                                firebaseSyncSuccess = true,
                                firebaseSyncError = null,
                                firebaseItemsSynced = state.itemsSynced
                            )
                        }
                    }
                    is FirebaseSyncManager.SyncState.Error -> {
                        _uiState.update {
                            it.copy(
                                isFirebaseSyncing = false,
                                firebaseSyncSuccess = false,
                                firebaseSyncError = state.message,
                                firebaseItemsSynced = null
                            )
                        }
                    }
                }
            }
        }
    }

    /**
     * Load settings data including cache size and latest release title.
     */
    fun loadSettingsData(context: Context) {
        viewModelScope.launch {
            // Load default provider preference
            val settingsManager = SettingsManager(context)
            _uiState.update {
                it.copy(
                    defaultProvider = settingsManager.getDefaultProvider(),
                    defaultDirectStreamProvider = settingsManager.getDefaultDirectStreamProvider(),
                    directStreamPlayer = settingsManager.getDirectStreamPlayer(),
                    directStreamEndpoint = settingsManager.getDirectStreamEndpoint(),
                    updateChannel = settingsManager.getUpdateChannel()
                )
            }

            // Fetch cache size
            val size = withContext(Dispatchers.IO) {
                getFolderSize(context.cacheDir)
            }
            _uiState.update { it.copy(cacheSize = formatSize(size)) }

            loadLatestRelease()
        }
    }

    /**
     * Fetches the newest release once and keeps the whole thing, because the
     * "What's new" dialog shows the tag, author, time and commits alongside the
     * notes that the settings cards preview.
     */
    private suspend fun loadLatestRelease() {
        _uiState.update { it.copy(isReleaseLoading = true) }
        val includePrereleases = _uiState.value.updateChannel == SettingsManager.CHANNEL_BETA
        val metadata = UpdateUtil.fetchLatestReleaseMetadata(includePrereleases)
        _uiState.update { state ->
            if (metadata == null) {
                state.copy(isReleaseLoading = false)
            } else {
                state.copy(
                    releaseMetadata = metadata,
                    releaseTitle = metadata.title.takeIf { it.isNotBlank() } ?: state.releaseTitle,
                    releaseNotes = releaseNotesFrom(metadata),
                    isReleaseLoading = false
                )
            }
        }
    }

    /**
     * The release workflow writes one bullet per commit, so the prose is often
     * empty; listing the commit subjects keeps the cards from showing a blank
     * body until the full dialog is opened.
     */
    private fun releaseNotesFrom(metadata: GitHubReleaseMetadata): AnnotatedString =
        if (metadata.notes.isNotBlank()) {
            UpdateUtil.buildReleaseAnnotatedString(metadata.notes)
        } else {
            buildAnnotatedString {
                metadata.commits.forEach { appendLine("• ${it.message}") }
            }
        }

    /**
     * Switches the release channel. The previous channel's verdict no longer
     * applies, so it is cleared and the release notes are fetched again.
     */
    fun setUpdateChannel(context: Context, channel: String) {
        if (channel != SettingsManager.CHANNEL_BETA && channel != SettingsManager.CHANNEL_STABLE) return
        SettingsManager(context).saveUpdateChannel(channel)
        _uiState.update {
            it.copy(
                updateChannel = channel,
                updateCheckResult = null,
                updateAvailable = false,
                latestVersion = null,
                releaseMetadata = null,
                releaseTitle = null,
                releaseNotes = null
            )
        }
        refreshWhatsNew()
    }

    /** Persist the provider used for direct-stream extraction. */
    fun setDefaultDirectStreamProvider(context: Context, provider: String) {
        SettingsManager(context).saveDefaultDirectStreamProvider(provider)
        _uiState.update { it.copy(defaultDirectStreamProvider = provider) }
    }

    /** Persist and update the native direct-stream playback engine preference. */
    fun setDirectStreamPlayer(context: Context, player: String) {
        val settings = SettingsManager(context)
        settings.saveDirectStreamPlayer(player)
        _uiState.update { it.copy(directStreamPlayer = settings.getDirectStreamPlayer()) }
    }

    /** Persist the provider backend used by the native direct-stream player. */
    fun setDirectStreamEndpoint(context: Context, endpoint: String) {
        val settings = SettingsManager(context)
        settings.saveDirectStreamEndpoint(endpoint)
        _uiState.update { it.copy(directStreamEndpoint = settings.getDirectStreamEndpoint()) }
    }

    /**
     * Persist and update the default WebView stream provider preference.
     */
    fun setDefaultProvider(context: Context, provider: String) {
        // Save to SharedPreferences first
        SettingsManager(context).saveDefaultProvider(provider)

        // Ensure FirebaseManager is initialized with correct user before saving
        if (AuthManager.isSignedIn.value) {
            val userId = AuthManager.currentUser?.uid ?: AuthManager.currentUid
            if (userId != null) {
                FirebaseManager.init(userId)
            }
        }

        // Sync default provider to Firebase for cross-device sync
        // This ensures the setting is saved in the cloud and synced to other devices
        FirebaseManager.saveDefaultProvider(provider)

        _uiState.update { it.copy(defaultProvider = provider) }
    }

    /**
     * Push all local data to Firebase and then run a full Firebase -> local sync.
     * This is intended for manually reconciling data across devices.
     */
    fun syncDataWithFirebase(context: Context) {
        if (_uiState.value.isFirebaseSyncing) return

        if (!AuthManager.isSignedIn.value) {
            _uiState.update {
                it.copy(
                    firebaseSyncSuccess = false,
                    firebaseSyncError = "Sign in required before syncing."
                )
            }
            return
        }

        viewModelScope.launch {
            try {
                _uiState.update {
                    it.copy(
                        isFirebaseSyncing = true,
                        firebaseSyncSuccess = false,
                        firebaseSyncError = null,
                        firebaseItemsSynced = null,
                        firebaseSyncMessage = "Pushing local data to Firebase...",
                        firebaseSyncProgress = 0
                    )
                }

                FirebaseSyncManager.init(context)
                pushLocalDataToFirebase(context)

                _uiState.update {
                    it.copy(firebaseSyncMessage = "Running full Firebase sync...")
                }

                FirebaseSyncManager.startSync(forceRefresh = true)

                // Refresh UI with synced provider from SharedPreferences
                val syncedProvider = SettingsManager(context).getDefaultProvider()
                _uiState.update { it.copy(defaultProvider = syncedProvider) }

                _uiState.update { it.copy(isFirebaseSyncing = false) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isFirebaseSyncing = false,
                        firebaseSyncSuccess = false,
                        firebaseSyncError = e.message ?: "Failed to sync with Firebase."
                    )
                }
            }
        }
    }

    private suspend fun pushLocalDataToFirebase(context: Context) = withContext(Dispatchers.IO) {
        DatabaseManager.init(context)

        val savedItems = DatabaseManager.getMyList().first()
        savedItems.forEach { item ->
            pushSavedMediaItemToFirebase(item)
        }

        val watchHistoryItems = DatabaseManager.getAllWatchHistoryItems()
        watchHistoryItems.forEach { item ->
            FirebaseManager.syncWatchHistory(
                tmdbId = item.id,
                isTv = item.mediaType == "tv",
                seasonNumber = item.seasonNumber,
                episodeNumber = item.episodeNumber,
                playbackPosition = item.playbackPosition,
                duration = 0L,
                title = item.title,
                overview = item.overview,
                posterPath = item.posterPath,
                backdropPath = item.backdropPath,
                voteAverage = item.voteAverage,
                releaseDate = item.releaseDate,
                updatedAt = item.lastWatchedTimestamp
            )
        }

        FirebaseManager.saveDefaultProvider(SettingsManager(context).getDefaultProvider())
    }

    private fun pushSavedMediaItemToFirebase(item: SavedMediaEntity) {
        when (item.mediaType) {
            "movie", "tv" -> FirebaseManager.syncMyListItem(
                tmdbId = item.id,
                isTv = item.mediaType == "tv",
                title = item.title ?: "",
                posterPath = item.posterPath,
                backdropPath = null,
                voteAverage = item.voteAverage,
                addedAt = item.savedTimestamp
            )
            "company" -> FirebaseManager.saveCompany(
                companyId = item.id,
                name = item.title ?: "",
                logoPath = item.posterPath,
                originCountry = null
            )
            "network" -> FirebaseManager.saveNetwork(
                networkId = item.id,
                name = item.title ?: "",
                logoPath = item.posterPath
            )
            "cast" -> FirebaseManager.saveCast(
                castId = item.id,
                name = item.title ?: "",
                profilePath = item.posterPath,
                character = item.character,
                knownForDepartment = item.knownForDepartment
            )
            else -> FirebaseManager.syncMyListItem(
                tmdbId = item.id,
                isTv = false,
                title = item.title ?: "",
                posterPath = item.posterPath,
                backdropPath = null,
                voteAverage = item.voteAverage,
                addedAt = item.savedTimestamp
            )
        }
    }

    /**
     * Refresh latest release title and notes used by "What's new?".
     */
    fun refreshWhatsNew() {
        if (_uiState.value.isReleaseLoading) return
        viewModelScope.launch { loadLatestRelease() }
    }

    /**
     * Clear all application cache including database and internal files.
     */
    fun clearCache(context: Context) {
        if (_uiState.value.isClearingCache) return

        _uiState.value = _uiState.value.copy(isClearingCache = true, cacheClearSuccess = false)

        viewModelScope.launch {
            // 1. Clear Database Cache
            DatabaseManager.clearAllCache()

            // 2. Clear File Cache (Coil, OkHttp, etc.)
            withContext(Dispatchers.IO) {
                try {
                    deleteDir(context.cacheDir)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }

            // Artificial delay for better UX feedback
            delay(1000)

            _uiState.value = _uiState.value.copy(
                isClearingCache = false,
                cacheClearSuccess = true,
                cacheSize = "0 B"
            )

            // Show restart dialog to recommend app restart
            val restartDialog = QuitDialog(
                context = context,
                title = context.getString(R.string.cache_cleared_title),
                message = context.getString(R.string.cache_cleared_message),
                positiveButtonText = context.getString(R.string.restart),
                negativeButtonText = context.getString(R.string.mobilesettings_screen_later),
                lottieAnimRes = com.kiduyuk.klausk.kiduyutv.R.raw.exit,
                onYes = {
                    // Restart the app
                    val packageManager = context.packageManager
                    val intent = packageManager.getLaunchIntentForPackage(context.packageName)
                    if (intent != null) {
                        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(intent)
                        // Kill the current activity
                        if (context is android.app.Activity) {
                            context.finishAffinity()
                        }
                    }
                },
                onNo = {
                    // Reset success message after user dismisses dialog
                    viewModelScope.launch {
                        delay(500)
                        _uiState.value = _uiState.value.copy(cacheClearSuccess = false)
                    }
                }
            )
            restartDialog.show()
        }
    }

    private fun getFolderSize(file: File): Long {
        var size: Long = 0
        if (file.exists()) {
            val files = file.listFiles()
            if (files != null) {
                for (f in files) {
                    size += if (f.isDirectory) {
                        getFolderSize(f)
                    } else {
                        f.length()
                    }
                }
            }
        }
        return size
    }

    private fun formatSize(size: Long): String {
        if (size <= 0) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        val digitGroups = (Math.log10(size.toDouble()) / Math.log10(1024.0)).toInt()
        return DecimalFormat("#,##0.#").format(size / Math.pow(1024.0, digitGroups.toDouble())) + " " + units[digitGroups]
    }

    private fun deleteDir(dir: File?): Boolean {
        return if (dir != null && dir.isDirectory) {
            val children = dir.list()
            if (children != null) {
                for (i in children.indices) {
                    val success = deleteDir(File(dir, children[i]))
                    if (!success) {
                        return false
                    }
                }
            }
            dir.delete()
        } else if (dir != null && dir.isFile) {
            dir.delete()
        } else {
            false
        }
    }

    fun clearMyList() {
        viewModelScope.launch {
            _uiState.update { it.copy(isClearingMyList = true, myListClearSuccess = false) }
            DatabaseManager.clearMyList()
            delay(600)
            _uiState.update { it.copy(isClearingMyList = false, myListClearSuccess = true) }
            delay(3000)
            _uiState.update { it.copy(myListClearSuccess = false) }
        }
    }

    fun clearCompanies() {
        viewModelScope.launch {
            _uiState.update { it.copy(isClearingCompanies = true, companiesClearSuccess = false) }
            MyListManager.clearByType("company")
            delay(600)
            _uiState.update { it.copy(isClearingCompanies = false, companiesClearSuccess = true) }
            delay(3000)
            _uiState.update { it.copy(companiesClearSuccess = false) }
        }
    }

    fun clearNetworks() {
        viewModelScope.launch {
            _uiState.update { it.copy(isClearingNetworks = true, networksClearSuccess = false) }
            MyListManager.clearByType("network")
            delay(600)
            _uiState.update { it.copy(isClearingNetworks = false, networksClearSuccess = true) }
            delay(3000)
            _uiState.update { it.copy(networksClearSuccess = false) }
        }
    }

    fun clearCasts() {
        viewModelScope.launch {
            _uiState.update { it.copy(isClearingCasts = true, castsClearSuccess = false) }
            MyListManager.clearByType("cast")
            delay(600)
            _uiState.update { it.copy(isClearingCasts = false, castsClearSuccess = true) }
            delay(3000)
            _uiState.update { it.copy(castsClearSuccess = false) }
        }
    }

    fun clearWatchHistory() {
        viewModelScope.launch {
            _uiState.update { it.copy(isClearingWatchHistory = true, watchHistoryClearSuccess = false) }
            DatabaseManager.clearWatchHistory()
            delay(600)
            _uiState.update { it.copy(isClearingWatchHistory = false, watchHistoryClearSuccess = true) }
            delay(3000)
            _uiState.update { it.copy(watchHistoryClearSuccess = false) }
        }
    }

    // ── Live TV Functions ────────────────────────────────────────────────────────
    fun updatePlaylistUrl(url: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(playlistUrl = url) }
        }
    }

    fun updateLiveTvData(context: Context) {
        if (_uiState.value.isUpdatingLiveTv) return

        val playlistUrl = _uiState.value.playlistUrl
        if (playlistUrl.isBlank()) {
            _uiState.update {
                it.copy(liveTvUpdateError = "Please enter a playlist URL")
            }
            return
        }


        _uiState.update {
            it.copy(
                isUpdatingLiveTv = true,
                liveTvUpdateSuccess = false,
                liveTvUpdateError = null
            )
        }
        viewModelScope.launch {
            try {
                LiveTvCacheManager.updateLiveTvData(context, playlistUrl)
                _uiState.update {
                    it.copy(
                        isUpdatingLiveTv = false,
                        liveTvUpdateSuccess = true,
                        liveTvUpdateError = null
                    )
                }
                delay(3000)
                _uiState.update { it.copy(liveTvUpdateSuccess = false) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isUpdatingLiveTv = false,
                        liveTvUpdateSuccess = false,
                        liveTvUpdateError = e.message ?: "Failed to update Live TV data"
                    )
                }
            }
        }
    }

    fun clearLiveTvCache(context: Context) {
        viewModelScope.launch {
            _uiState.update { it.copy(isClearingLiveTvCache = true, liveTvClearSuccess = false) }
            try {
                LiveTvCacheManager.clearLiveTvCache(context)
                ScrapedChannelsCache.clearCache(context)
                delay(600)
                _uiState.update { it.copy(isClearingLiveTvCache = false, liveTvClearSuccess = true) }
                delay(3000)
                _uiState.update { it.copy(liveTvClearSuccess = false) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isClearingLiveTvCache = false) }
            }
        }
    }

    // ── Scrape Channels Functions ────────────────────────────────────────────────

    /**
     * Scrape channels from dlhd.pk
     * Downloads channel list and fetches stream URLs
     */
    fun scrapeChannels(context: Context) {
        if (_uiState.value.isScrapingChannels) return

        _uiState.update {
            it.copy(
                isScrapingChannels = true,
                scrapeChannelsSuccess = false,
                scrapeChannelsError = null
            )
        }

        viewModelScope.launch {
            try {
                val result = ChannelScraper.fetchChannels(fetchStreamUrls = true)

                result.fold(
                    onSuccess = { channels ->
                        // Save channels to cache
                        ScrapedChannelsCache.saveChannels(context, channels)
                        _uiState.update {
                            it.copy(
                                isScrapingChannels = false,
                                scrapeChannelsSuccess = true,
                                scrapeChannelsError = null,
                                scrapedChannelsCount = channels.size
                            )
                        }
                        delay(3000)
                        _uiState.update { it.copy(scrapeChannelsSuccess = false) }
                    },
                    onFailure = { error ->
                        _uiState.update {
                            it.copy(
                                isScrapingChannels = false,
                                scrapeChannelsSuccess = false,
                                scrapeChannelsError = error.message ?: "Failed to scrape channels"
                            )
                        }
                    }
                )
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isScrapingChannels = false,
                        scrapeChannelsSuccess = false,
                        scrapeChannelsError = e.message ?: "Failed to scrape channels"
                    )
                }
            }
        }
    }

    /**
     * Refresh scraped channels from cache (doesn't re-scrape)
     */
    fun refreshScrapedChannels(context: Context) {
        viewModelScope.launch {
            val channels = ScrapedChannelsCache.loadChannels(context)
            _uiState.update {
                it.copy(
                    scrapedChannelsCount = channels.size
                )
            }
        }
    }
    // ── Update Check Functions ──────────────────────────────────────────────────

    /**
     * Check for app updates.
     * Uses the same approach as SplashActivity for consistency.
     */
    fun checkForUpdates(context: Context) {
        if (_uiState.value.isCheckingForUpdates) return

        _uiState.update {
            it.copy(
                isCheckingForUpdates = true,
                updateCheckResult = null,
                updateAvailable = false
            )
        }

        viewModelScope.launch {
            try {
                // Read the published GitHub latest-release tag directly.
                // Do not use Firebase or the legacy VERSION file for update checks.
                val includePrereleases =
                    _uiState.value.updateChannel == SettingsManager.CHANNEL_BETA
                val remoteVersion = UpdateUtil.fetchLatestGitHubReleaseVersion(includePrereleases)

                val localVersionName = BuildConfig.VERSION_NAME
                Log.i("SettingsViewModel", "Remote version: $remoteVersion, Local version: $localVersionName")

                if (remoteVersion != null) {
                    val isNewer = UpdateUtil.isNewerVersion(remoteVersion, localVersionName)
                    _uiState.update {
                        it.copy(
                            isCheckingForUpdates = false,
                            updateCheckResult = if (isNewer) {
                                "Update available: v$remoteVersion (current: v$localVersionName)"
                            } else {
                                "You're on the latest version (v$localVersionName)"
                            },
                            updateAvailable = isNewer,
                            latestVersion = remoteVersion
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isCheckingForUpdates = false,
                            updateCheckResult = "Unable to check for updates. Please try again later."
                        )
                    }
                }
            } catch (e: Exception) {
                Log.e("SettingsViewModel", "Error checking for updates", e)
                _uiState.update {
                    it.copy(
                        isCheckingForUpdates = false,
                        updateCheckResult = "Error checking for updates: ${e.message}"
                    )
                }
            }
        }
    }

    /**
     * Download and install the latest update.
     * Uses the same approach as SplashActivity for consistency.
     */
    fun downloadAndInstallUpdate(context: Context) {
        if (_uiState.value.isDownloadingUpdate) return

        _uiState.update { it.copy(isDownloadingUpdate = true, downloadProgress = 0) }

        viewModelScope.launch {
            try {
                // Get device-specific APK info (same as SplashActivity)
                val includePrereleases =
                    _uiState.value.updateChannel == SettingsManager.CHANNEL_BETA
                val apkInfo = UpdateUtil.fetchBestApkInfo(context, includePrereleases)
                    ?: UpdateUtil.fetchLatestReleaseApkInfoFallback(context, includePrereleases)
                    ?: UpdateUtil.fetchLatestTransportApkInfo(context)
                if (apkInfo != null) {
                    // Check for existing cached APK before downloading (same as SplashActivity)
                    val localFile = UpdateUtil.getLocalApkFile(context)
                    when {
                        UpdateUtil.isLocalApkValid(context, apkInfo) -> {
                            // Cached file is valid - skip download
                            Log.i("SettingsViewModel", "Valid cached APK found, skipping download")
                            _uiState.update { it.copy(isDownloadingUpdate = false, downloadProgress = 0) }
                            UpdateUtil.checkPermissionAndInstall(context, localFile) {
                                showPermissionDialog(context, localFile)
                            }
                            return@launch
                        }
                        localFile.exists() -> {
                            // Delete stale cached APK
                            localFile.delete()
                            Log.i("SettingsViewModel", "Deleted stale cached APK")
                        }
                    }

                    // Download APK with progress
                    val apkFile = UpdateUtil.downloadApk(context, apkInfo) { progress, _ ->
                        _uiState.update { it.copy(downloadProgress = progress) }
                    }

                    _uiState.update { it.copy(isDownloadingUpdate = false, downloadProgress = 0) }

                    if (apkFile != null) {
                        // Save APK metadata for future cache validation
                        UpdateUtil.saveDownloadedApkMeta(context, apkInfo)

                        // Use basic install. Successful installation will trigger
                        // UpdateReceiver (via ACTION_MY_PACKAGE_REPLACED) to restart the app.
                        UpdateUtil.checkPermissionAndInstall(context, apkFile) {
                            showPermissionDialog(context, apkFile)
                        }
                    } else {
                        _uiState.update { it.copy(updateCheckResult = "Download failed. Please try again.") }
                    }
                } else {
                    // Fallback: open the releases list, which also shows the
                    // pre-releases that releases/latest hides
                    Log.w("SettingsViewModel", "No APK found for device, opening releases page")
                    _uiState.update { it.copy(isDownloadingUpdate = false) }
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/kiduyu-klaus/KiduyuTv_final/releases"))
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                }
            } catch (e: Exception) {
                Log.e("SettingsViewModel", "Error downloading update", e)
                _uiState.update {
                    it.copy(
                        isDownloadingUpdate = false,
                        updateCheckResult = "Download failed: ${e.message}"
                    )
                }
            }
        }
    }

    private fun showPermissionDialog(context: Context, apkFile: File) {
        val dialog = QuitDialog(
            context = context,
            title = context.getString(R.string.splash_activity_permission_required),
            message = context.getString(R.string.install_permission_message),
            positiveButtonText = context.getString(R.string.settings),
            negativeButtonText = context.getString(R.string.medialistfilters_cancel),
            lottieAnimRes = com.kiduyuk.klausk.kiduyutv.R.raw.exit,
            onYes = {
                UpdateUtil.openInstallPermissionSettings(context)
            },
            onNo = { }
        )
        dialog.show()
    }

    /**
     * Reset update check result to allow re-checking.
     */
    fun resetUpdateCheckResult() {
        _uiState.update { it.copy(updateCheckResult = null) }
    }
}

data class SettingsUiState(
    val isClearingCache: Boolean = false,
    val cacheClearSuccess: Boolean = false,
    val cacheSize: String = "Calculating...",
    val isClearingMyList: Boolean = false,
    val myListClearSuccess: Boolean = false,
    val isClearingCompanies: Boolean = false,
    val companiesClearSuccess: Boolean = false,
    val isClearingNetworks: Boolean = false,
    val networksClearSuccess: Boolean = false,
    val isClearingCasts: Boolean = false,
    val castsClearSuccess: Boolean = false,
    val isClearingWatchHistory: Boolean = false,
    val watchHistoryClearSuccess: Boolean = false,
    // WebView default provider preference
    val defaultProvider: String = com.kiduyuk.klausk.kiduyutv.util.SettingsManager.AUTO,
    // Direct-stream default provider preference
    val defaultDirectStreamProvider: String =
        com.kiduyuk.klausk.kiduyutv.util.SettingsManager.DEFAULT_DIRECT_STREAM_PROVIDER,
    // Native direct-stream playback engine preference
    val directStreamPlayer: String = com.kiduyuk.klausk.kiduyutv.util.SettingsManager.PLAYER_EXOPLAYER,
    // Direct-stream backend preference
    val directStreamEndpoint: String = "",
    // Update channel and check states
    val updateChannel: String = com.kiduyuk.klausk.kiduyutv.util.SettingsManager.CHANNEL_STABLE,
    val isCheckingForUpdates: Boolean = false,
    val updateCheckResult: String? = null,
    val updateAvailable: Boolean = false,
    val latestVersion: String? = null,
    val isDownloadingUpdate: Boolean = false,
    val downloadProgress: Int = 0,
    val releaseTitle: String? = null,
    val releaseNotes: AnnotatedString? = null,
    val releaseMetadata: GitHubReleaseMetadata? = null,
    val isReleaseLoading: Boolean = false,
    // Firebase manual sync states
    val isFirebaseSyncing: Boolean = false,
    val firebaseSyncProgress: Int = 0,
    val firebaseSyncMessage: String = "",
    val firebaseSyncSuccess: Boolean = false,
    val firebaseSyncError: String? = null,
    val firebaseItemsSynced: Int? = null,
    // Live TV settings
    val playlistUrl: String = "",
    val isUpdatingLiveTv: Boolean = false,
    val liveTvUpdateSuccess: Boolean = false,
    val liveTvUpdateError: String? = null,
    val isClearingLiveTvCache: Boolean = false,
    val liveTvClearSuccess: Boolean = false,
    // Scrape Channels settings
    val isScrapingChannels: Boolean = false,
    val scrapeChannelsSuccess: Boolean = false,
    val scrapeChannelsError: String? = null,
    val scrapedChannelsCount: Int = 0
)
