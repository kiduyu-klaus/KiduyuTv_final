package com.kiduyuk.klausk.kiduyutv.ui.player.directstream

import android.app.Activity
import android.app.AppOpsManager
import android.app.PictureInPictureParams
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import android.util.Rational
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.appcompat.app.AlertDialog as AppCompatAlertDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay30
import androidx.compose.material.icons.filled.Forward30
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.AlertDialog as ComposeAlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.common.Tracks
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.kiduyuk.klausk.kiduyutv.R
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.kiduyuk.klausk.kiduyutv.ui.player.cloudflareBypass.CloudflareBypassActivity
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.api.HttpCookieStore
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.api.OpenSubtitlesClient
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.api.ProvidersBackendUnavailableException
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.api.SubdlSubtitleClient
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.model.StreamItem
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.model.SubtitleItem
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.model.shouldHideFromStreamPicker
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.playback.PlayerEngine
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.playback.StreamCatalog
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.playback.StreamProviderChoice
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.playback.StreamResolver
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.playback.StreamValidator
import com.kiduyuk.klausk.kiduyutv.ui.theme.BackgroundDark
import com.kiduyuk.klausk.kiduyutv.ui.theme.CardDark
import com.kiduyuk.klausk.kiduyutv.ui.theme.KiduyuTvTheme
import com.kiduyuk.klausk.kiduyutv.ui.theme.PrimaryRed
import com.kiduyuk.klausk.kiduyutv.ui.theme.TextPrimary
import com.kiduyuk.klausk.kiduyutv.ui.theme.TextSecondary
import com.kiduyuk.klausk.kiduyutv.util.AdEligibility
import com.kiduyuk.klausk.kiduyutv.util.QuitDialog
import com.kiduyuk.klausk.kiduyutv.util.SettingsManager
import com.kiduyuk.klausk.kiduyutv.util.UnityAdManager
import android.webkit.CookieManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.util.concurrent.atomic.AtomicBoolean

private const val MOBILE_UNITY_AD_LOAD_TIMEOUT_MS = 5_000L
private const val MOBILE_UNITY_AD_LOAD_POLL_MS = 100L

/**
 * Phone-first native direct-stream player.
 *
 * TV keeps using [DirectStreamActivity]'s D-pad-oriented chrome. This activity
 * shares the resolver and Media3 engine but presents source, track and playback
 * controls through a compact Material 3 Compose surface suited to touch input.
 */
@OptIn(androidx.media3.common.util.UnstableApi::class)
class MobileDirectStreamActivity : ComponentActivity() {

    enum class ProviderStatus { PENDING, CHECKING, RETRYING, FOUND, EMPTY, FAILED }

    data class ProviderUiState(
        val name: String = "Provider",
        val status: ProviderStatus = ProviderStatus.PENDING,
        val streamCount: Int = 0
    )

    private lateinit var settingsManager: SettingsManager
    private lateinit var engine: PlayerEngine
    private val resolver = StreamResolver()

    private var endpoint = ""
    private var provider: StreamProviderChoice = StreamCatalog.default
    private var mediaType = DirectStreamActivity.TYPE_MOVIE
    private var tmdbId = 0
    private var season: Int? = null
    private var episode: Int? = null
    private var title = ""
    private var streams: List<StreamItem> = emptyList()
    private var activeStream: StreamItem? = null
    private var videoDecoderRecoveryAttempted = false
    private var wasPlayingBeforePause = false
    private var lastPlaybackHttpError: Int? = null
    private var pendingCloudflareStream: StreamItem? = null
    private var pendingCloudflareResumeMs = 0L
    private var isClearingCookiesForCloudflareBypass = false
    private var quitDialog: QuitDialog? = null
    private var streamAdPromptDialog: AppCompatAlertDialog? = null
    private var adLoadingDialog: AppCompatAlertDialog? = null
    private var adFailureDialog: AppCompatAlertDialog? = null
    private var adFailureRetryCount = 0
    private var backendDownDialog: AppCompatAlertDialog? = null
    private var noStreamsDialog: AppCompatAlertDialog? = null
    private var playbackErrorDialog: AppCompatAlertDialog? = null
    private var cloudflareDialog: AppCompatAlertDialog? = null
    private var subtitleDialog: AppCompatAlertDialog? = null
    private var pipBlockedDialog: AppCompatAlertDialog? = null
    private var subtitleJob: Job? = null
    private var supplementalSubtitles: List<SubtitleItem> = emptyList()
    private var providersWithoutStreams: List<String> = emptyList()
    private var screenState by mutableStateOf(MobilePlayerState())
    private var streamLoadJob: Job? = null
    private var pictureInPictureEnabled = true
    private var isPictureInPicture by mutableStateOf(false)
    private var isEnteringPictureInPicture = false
    private var isLaunchingInternalActivity = false
    private var resizeModeIndex by mutableStateOf(0)
    private val uiHandler = Handler(Looper.getMainLooper())

    private data class ResizeModeOption(
        val resizeMode: Int,
        val label: Int
    )

    private val resizeModes = listOf(
        ResizeModeOption(AspectRatioFrameLayout.RESIZE_MODE_FIT, R.string.player_fit),
        ResizeModeOption(AspectRatioFrameLayout.RESIZE_MODE_FILL, R.string.player_fill),
        ResizeModeOption(AspectRatioFrameLayout.RESIZE_MODE_ZOOM, R.string.player_zoom),
        ResizeModeOption(AspectRatioFrameLayout.RESIZE_MODE_FIXED_WIDTH, R.string.player_fixed_width),
        ResizeModeOption(AspectRatioFrameLayout.RESIZE_MODE_FIXED_HEIGHT, R.string.player_fixed_height)
    )

    private data class MobileSubtitleChoice(
        val label: String,
        val download: suspend () -> SubtitleItem
    )

    private val cloudflareBypassLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        isLaunchingInternalActivity = false
        val stream = pendingCloudflareStream
        val resumePositionMs = pendingCloudflareResumeMs
        pendingCloudflareStream = null
        pendingCloudflareResumeMs = 0L
        if (isFinishing || isDestroyed || stream == null) return@registerForActivityResult
        if (result.resultCode != Activity.RESULT_OK) {
            showPlaybackErrorDialog(getString(R.string.playback_failed_try_another_stream))
            return@registerForActivityResult
        }

        val updatedHeaders = LinkedHashMap(stream.headers)
        result.data?.getStringExtra(CloudflareBypassActivity.EXTRA_HEADERS)
            ?.takeIf { it.isNotBlank() }
            ?.let { rawHeaders ->
                runCatching {
                    val json = JSONObject(rawHeaders)
                    json.keys().forEach { key ->
                        json.optString(key).takeIf { it.isNotBlank() }?.let { updatedHeaders[key] = it }
                    }
                }.onFailure { error ->
                    Log.w("MobileDirectStream", "Could not parse Cloudflare response headers", error)
                }
            }
        result.data?.getStringExtra(CloudflareBypassActivity.EXTRA_COOKIES)
            ?.takeIf { it.isNotBlank() }
            ?.let { updatedHeaders["Cookie"] = it }
        val resolvedUrl = result.data?.getStringExtra(CloudflareBypassActivity.EXTRA_URL)
            ?.takeIf { it.startsWith("http://", true) || it.startsWith("https://", true) }
            ?: stream.url
        val updatedStream = stream.copy(url = resolvedUrl, headers = updatedHeaders)
        streams = streams.map { candidate ->
            if (candidate.streamId == updatedStream.streamId) updatedStream else candidate
        }
        activeStream = updatedStream
        screenState = screenState.copy(
            activeStreamName = updatedStream.name.ifBlank { updatedStream.title },
            isBuffering = true
        )
        lastPlaybackHttpError = null
        engine.play(
            updatedStream,
            resumePositionMs,
            (supplementalSubtitles + updatedStream.subtitles).distinctBy { it.url }
        )
    }

    private fun providerStarted(index: Int, name: String) {
        val position = index - 1
        if (position !in screenState.providers.indices) return
        val providers = screenState.providers.toMutableList()
        providers[position] = providers[position].copy(
            name = name,
            status = ProviderStatus.CHECKING
        )
        screenState = screenState.copy(
            providers = providers,
            activeProviderIndex = position,
            providerProgress = "Checking $name…"
        )
    }

    private fun providerRetrying(index: Int, name: String) {
        val position = index - 1
        if (position !in screenState.providers.indices) return
        val providers = screenState.providers.toMutableList()
        providers[position] = providers[position].copy(
            name = name,
            status = ProviderStatus.RETRYING
        )
        screenState = screenState.copy(
            providers = providers,
            activeProviderIndex = position,
            providerProgress = "Retrying $name…"
        )
    }

    private fun providerFinished(index: Int, name: String, streamCount: Int, failed: Boolean) {
        val position = index - 1
        if (position !in screenState.providers.indices) return
        val providers = screenState.providers.toMutableList()
        providers[position] = providers[position].copy(
            name = name,
            status = when {
                failed -> ProviderStatus.FAILED
                streamCount > 0 -> ProviderStatus.FOUND
                else -> ProviderStatus.EMPTY
            },
            streamCount = streamCount
        )
        val next = providers.indices.firstOrNull { candidate ->
            providers[candidate].status == ProviderStatus.CHECKING ||
                providers[candidate].status == ProviderStatus.RETRYING ||
                providers[candidate].status == ProviderStatus.PENDING
        } ?: position
        screenState = screenState.copy(
            providers = providers,
            activeProviderIndex = next,
            providerProgress = "${index}/${providers.size} providers checked"
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
        enterImmersiveFullscreen()
        settingsManager = SettingsManager(this)
        pictureInPictureEnabled = settingsManager.isPictureInPictureEnabled()
        endpoint = settingsManager.getDirectStreamEndpoint()
        mediaType = intent.getStringExtra(DirectStreamActivity.EXTRA_TYPE)
            ?: if (intent.getBooleanExtra(DirectStreamActivity.EXTRA_IS_TV, false)) {
                DirectStreamActivity.TYPE_SERIES
            } else {
                DirectStreamActivity.TYPE_MOVIE
            }
        tmdbId = intent.getIntExtra(DirectStreamActivity.EXTRA_TMDB_ID, 0)
        season = intent.getIntExtra(DirectStreamActivity.EXTRA_SEASON, 0).takeIf { it > 0 }
        episode = intent.getIntExtra(DirectStreamActivity.EXTRA_EPISODE, 0).takeIf { it > 0 }
        title = intent.getStringExtra(DirectStreamActivity.EXTRA_TITLE).orEmpty()
        val requestedProvider = intent.getStringExtra(DirectStreamActivity.EXTRA_PROVIDER)
        val configuredProvider = settingsManager.getDefaultDirectStreamProvider()
        val providerSelection = if (!DirectStreamProviderWarning.isAllProviders(configuredProvider)) {
            configuredProvider
        } else {
            requestedProvider
        }
        provider = StreamCatalog.resolve(providerSelection)

        engine = PlayerEngine(this).apply {
            onError = { error ->
                if (!tryRecoverFromUnsupportedVideo(error)) {
                    handlePlaybackError(error)
                }
            }
            onHttpError = { statusCode -> lastPlaybackHttpError = statusCode }
            onPlaybackStateChanged = { state ->
                screenState = screenState.copy(
                    isBuffering = state == Player.STATE_BUFFERING,
                    isPlaying = state == Player.STATE_READY && engine.player.isPlaying
                )
            }
            onIsPlayingChanged = { isPlaying ->
                screenState = screenState.copy(isPlaying = isPlaying, isBuffering = false)
            }
            onTracksChanged = { tracks ->
                screenState = screenState.copy(
                    hasTracks = tracks.groups.any {
                        it.type == C.TRACK_TYPE_VIDEO ||
                            it.type == C.TRACK_TYPE_AUDIO ||
                            it.type == C.TRACK_TYPE_TEXT
                    }
                )
            }
        }

        setContent {
            KiduyuTvTheme {
                MobileDirectStreamPlayer(
                    state = screenState,
                    engine = engine,
                    title = title.ifBlank { getString(R.string.app_name) },
                    isEpisode = mediaType == DirectStreamActivity.TYPE_SERIES,
                    onBack = ::handleBackPressed,
                    onTogglePlayback = {
                        if (engine.player.isPlaying) engine.pause() else engine.resume()
                    },
                    onSeekBack = { engine.seekBy(-30_000L) },
                    onSeekForward = { engine.seekBy(30_000L) },
                    streams = streams,
                    activeStream = activeStream,
                    tracks = engine.currentTracks(),
                    trackParameters = engine.currentTrackSelectionParameters(),
                    onSelectStream = ::showStreamSelection,
                    onStreamSelected = ::play,
                    onTracks = ::showTrackSelection,
                    onApplyTracks = engine::applyTrackSelectionParameters,
                    onDismissStreamDialog = {
                        screenState = screenState.copy(isStreamDialogVisible = false)
                    },
                    onDismissTrackDialog = {
                        screenState = screenState.copy(isTrackDialogVisible = false)
                    },
                    onSearchSubtitles = ::searchExternalSubtitles,
                    onRetry = ::loadStreams,
                    isPictureInPictureMode = isPictureInPicture,
                    onRotate = ::rotatePlayer,
                    resizeMode = resizeModes[resizeModeIndex].resizeMode,
                    onCycleResizeMode = ::cycleResizeMode
                )
            }
        }

        if (tmdbId <= 0) {
            showPlaybackErrorDialog(getString(R.string.playback_link_unavailable))
        } else {
            startInitialPlayback()
        }
    }

    /** Gate initial playback with the same rewarded/interstitial prompt as the TV player. */
    private fun startInitialPlayback() {
        if (settingsManager.shouldShowDirectStreamAdPrompt()) {
            showStreamAdPrompt(::continueInitialPlayback)
        } else {
            continueInitialPlayback()
        }
    }

    private fun continueInitialPlayback() {
        parseSniffedStream()?.let { stream ->
            streams = listOf(stream)
            play(stream)
        } ?: startInitialStreamLoad()
    }

    private fun showStreamAdPrompt(onContinue: () -> Unit, resetRetryCount: Boolean = true) {
        if (isFinishing || isDestroyed || streamAdPromptDialog?.isShowing == true) return
        if (resetRetryCount) adFailureRetryCount = 0

        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle("Watch an ad to continue")
            .setMessage("Watch a short fullscreen ad to support KiduyuTV and continue to your stream.")
            .setCancelable(false)
            .setPositiveButton(android.R.string.ok) { currentDialog, _ ->
                currentDialog.dismiss()
                if (streamAdPromptDialog === currentDialog) streamAdPromptDialog = null
                startUnityAdGate(onContinue)
            }
            .create()
        streamAdPromptDialog = dialog
        dialog.setOnShowListener {
            dialog.getButton(AppCompatAlertDialog.BUTTON_POSITIVE)?.requestFocus()
        }
        dialog.show()
    }

    private fun startUnityAdGate(onContinue: () -> Unit) {
        if (isFinishing || isDestroyed) return
        adFailureDialog?.takeIf { it.isShowing }?.dismiss()
        adFailureDialog = null
        adLoadingDialog = MaterialAlertDialogBuilder(this)
            .setTitle("Ad loading")
            .setMessage("Loading a Unity rewarded ad. If unavailable, we’ll try a Unity interstitial.")
            .setCancelable(false)
            .create()
            .also { it.show() }

        val terminal = AtomicBoolean(false)
        fun finish(success: Boolean) {
            if (!terminal.compareAndSet(false, true)) return
            runOnUiThread {
                adLoadingDialog?.takeIf { it.isShowing }?.dismiss()
                adLoadingDialog = null
                if (isFinishing || isDestroyed) return@runOnUiThread
                if (success) {
                    settingsManager.recordDirectStreamAdShownSuccessfully()
                    onContinue()
                } else {
                    settingsManager.resetDirectStreamAdPromptAfterFailure()
                    showUnityAdFailureDialog(onContinue)
                }
            }
        }

        if (!AdEligibility.canRequestSecondaryAds(this)) {
            finish(false)
            return
        }

        fun waitForInventory(isReady: () -> Boolean, onReady: () -> Unit, onTimeout: () -> Unit) {
            val deadline = SystemClock.uptimeMillis() + MOBILE_UNITY_AD_LOAD_TIMEOUT_MS
            val poll = object : Runnable {
                override fun run() {
                    if (terminal.get()) return
                    if (isFinishing || isDestroyed ||
                        !AdEligibility.canRequestSecondaryAds(this@MobileDirectStreamActivity)
                    ) {
                        finish(false)
                        return
                    }
                    if (isReady()) {
                        onReady()
                    } else if (SystemClock.uptimeMillis() >= deadline) {
                        onTimeout()
                    } else {
                        uiHandler.postDelayed(this, MOBILE_UNITY_AD_LOAD_POLL_MS)
                    }
                }
            }
            uiHandler.post(poll)
        }

        fun tryUnityInterstitial() {
            if (terminal.get()) return
            if (isFinishing || isDestroyed || !AdEligibility.canRequestSecondaryAds(this)) {
                finish(false)
                return
            }
            adLoadingDialog?.setMessage("Unity rewarded ad unavailable. Loading a Unity interstitial…")
            UnityAdManager.preloadAds(this)
            waitForInventory(
                isReady = { UnityAdManager.isInterstitialReady },
                onReady = {
                    Toast.makeText(this, "interstitial ad loaded", Toast.LENGTH_LONG).show()
                    UnityAdManager.showInterstitial(
                        activity = this,
                        onDismissed = { finish(true) },
                        onUnavailable = { finish(false) },
                        ignoreCooldown = true
                    )
                },
                onTimeout = { finish(false) }
            )
        }

        adLoadingDialog?.setMessage("Loading a Unity rewarded ad…")
        UnityAdManager.preloadAds(this)
        waitForInventory(
            isReady = { UnityAdManager.isRewardedReady },
            onReady = {
                Toast.makeText(this, "rewarded ad loaded", Toast.LENGTH_LONG).show()
                UnityAdManager.showRewarded(
                    activity = this,
                    onRewarded = {},
                    onDismissed = { finish(true) },
                    onUnavailable = { runOnUiThread { tryUnityInterstitial() } },
                    ignoreCooldown = true
                )
            },
            onTimeout = { tryUnityInterstitial() }
        )
    }

    private fun showUnityAdFailureDialog(onContinue: () -> Unit) {
        if (isFinishing || isDestroyed) return
        adFailureDialog?.takeIf { it.isShowing }?.dismiss()
        val canRetry = adFailureRetryCount < 2
        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle("Ad failed")
            .setMessage("The Unity rewarded and interstitial ads could not be loaded or shown. Please try again.")
            .setCancelable(false)
            .setPositiveButton(if (canRetry) "Try again" else "Continue") { currentDialog, _ ->
                if (adFailureDialog === currentDialog) adFailureDialog = null
                currentDialog.dismiss()
                if (canRetry) {
                    adFailureRetryCount++
                    showStreamAdPrompt(onContinue, resetRetryCount = false)
                } else {
                    onContinue()
                }
            }
            .create()
        adFailureDialog = dialog
        dialog.setOnDismissListener {
            if (adFailureDialog === dialog) adFailureDialog = null
        }
        dialog.show()
    }

    /**
     * Confirm the legacy all-provider mode before the phone player starts
     * resolving providers. A sniffed stream bypasses this because it does not
     * fetch the provider catalog.
     */
    private fun startInitialStreamLoad() {
        if (DirectStreamProviderWarning.showIfNeeded(
                activity = this,
                intent = intent,
                onContinue = ::loadStreams
            )
        ) {
            return
        }
        loadStreams()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) enterImmersiveFullscreen()
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (!isLaunchingInternalActivity) {
            enterPictureInPictureIfPossible(showFallbackDialog = false)
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isPictureInPicture = isInPictureInPictureMode
        isEnteringPictureInPicture = false
        if (!isInPictureInPictureMode) enterImmersiveFullscreen()
    }

    private fun handleBackPressed() {
        if (isPictureInPicture) {
            finish()
        } else if (engine.player.isPlaying) {
            enterPictureInPictureIfPossible(showFallbackDialog = true)
        } else {
            showExitConfirmation()
        }
    }

    private fun enterPictureInPictureIfPossible(showFallbackDialog: Boolean) {
        if (isFinishing || isDestroyed || !::engine.isInitialized || !engine.player.isPlaying) {
            if (showFallbackDialog && !isPictureInPicture && ::engine.isInitialized && !engine.player.isPlaying) {
                showExitConfirmation()
            }
            return
        }
        if (!pictureInPictureEnabled) {
            if (showFallbackDialog) showExitConfirmation()
            return
        }
        if (!isPictureInPictureSupported()) {
            if (showFallbackDialog) showExitConfirmation()
            return
        }
        // Picture-in-picture is a special app access, so a blocked system switch
        // can only be changed in settings; there is nothing to prompt for here.
        if (isPictureInPictureBlockedBySystem()) {
            if (showFallbackDialog) showPictureInPictureBlockedDialog()
            return
        }
        isEnteringPictureInPicture = true
        val entering = runCatching {
            enterPictureInPictureMode(
                PictureInPictureParams.Builder()
                    .setAspectRatio(Rational(16, 9))
                    .build()
            )
        }.getOrElse { error ->
            Log.w("MobileDirectStream", "Could not enter picture-in-picture", error)
            false
        }
        if (!entering) {
            // Only the mode-changed callback clears this flag, and it never runs
            // when the request is rejected, which would otherwise leave playback
            // running with no window to control it.
            isEnteringPictureInPicture = false
            if (showFallbackDialog) showExitConfirmation()
        }
    }

    private fun isPictureInPictureSupported(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)

    /**
     * Picture-in-picture is a special app access rather than a runtime permission,
     * so the app-op behind the settings switch is the only signal available. Only
     * an explicit ignore counts as blocked; the default mode means the user has
     * never touched the switch.
     */
    private fun isPictureInPictureBlockedBySystem(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        val appOps = getSystemService(AppOpsManager::class.java) ?: return false
        @Suppress("DEPRECATION")
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_PICTURE_IN_PICTURE,
                Process.myUid(),
                packageName
            )
        } else {
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_PICTURE_IN_PICTURE,
                Process.myUid(),
                packageName
            )
        }
        return mode == AppOpsManager.MODE_IGNORED
    }

    private fun openPictureInPictureSettings() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val packageUri = Uri.parse("package:$packageName")
        // Settings#ACTION_PICTURE_IN_PICTURE_SETTINGS is @hide, so the action is
        // written out; the package scheme lands on this app's own toggle.
        val opened = runCatching {
            startActivity(Intent("android.settings.PICTURE_IN_PICTURE_SETTINGS", packageUri))
        }.isSuccess
        if (opened) return
        // Some OEM builds do not expose the per-app picture-in-picture screen.
        runCatching {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri))
        }.onFailure { error ->
            Log.w("MobileDirectStream", "Could not open picture-in-picture settings", error)
        }
    }

    private fun showPictureInPictureBlockedDialog() {
        if (isFinishing || isDestroyed || pipBlockedDialog?.isShowing == true) return
        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle(R.string.pip_blocked_title)
            .setMessage(R.string.pip_blocked_message)
            .setPositiveButton(R.string.pip_blocked_open_settings) { currentDialog, _ ->
                currentDialog.dismiss()
                openPictureInPictureSettings()
            }
            .setNegativeButton(R.string.pip_blocked_not_now) { currentDialog, _ ->
                currentDialog.dismiss()
            }
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AppCompatAlertDialog.BUTTON_POSITIVE)?.requestFocus()
        }
        dialog.setOnDismissListener {
            if (pipBlockedDialog === dialog) pipBlockedDialog = null
        }
        pipBlockedDialog = dialog
        dialog.show()
    }

    private fun rotatePlayer() {
        requestedOrientation = if (
            resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        ) {
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        } else {
            ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        }
    }

    private fun cycleResizeMode() {
        resizeModeIndex = (resizeModeIndex + 1) % resizeModes.size
        val mode = resizeModes[resizeModeIndex]
        Toast.makeText(this, getString(mode.label), Toast.LENGTH_SHORT).show()
    }

    override fun onPause() {
        if (::engine.isInitialized) {
            wasPlayingBeforePause = engine.player.isPlaying
            if (wasPlayingBeforePause && !isPictureInPicture && !isEnteringPictureInPicture) {
                engine.pause()
            }
        }

        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        // A rejected transition never delivers the mode-changed callback, and a
        // resumed player that is not in PiP cannot still be entering it.
        if (!isPictureInPicture) isEnteringPictureInPicture = false
        if (::engine.isInitialized && wasPlayingBeforePause) {
            wasPlayingBeforePause = false
            engine.resume()
        }
    }

    override fun onStop() {
        super.onStop()
        // Entering PiP also moves the activity through a stopped state. Keep
        // playback alive for that transition, but stop it when PiP is closed
        // or the activity is otherwise no longer visible.
        if (::engine.isInitialized && !isPictureInPicture && !isEnteringPictureInPicture) {
            wasPlayingBeforePause = false
            engine.pause()
        }
    }

    private fun enterImmersiveFullscreen() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    private fun loadStreams() {
        if (tmdbId <= 0) return
        streamLoadJob?.cancel()
        streamLoadJob = lifecycleScope.launch {
            screenState = screenState.copy(
                isLoading = true,
                providerProgress = "Finding streams…",
                providers = emptyList(),
                activeProviderIndex = 0
            )
            val loaded = try {
                resolver.load(
                    type = mediaType,
                    tmdbId = tmdbId,
                    season = season,
                    episode = episode,
                    provider = provider,
                    endpoint = endpoint,
                    onProviderStreamsStart = { total ->
                        screenState = screenState.copy(
                            providers = List(total) { ProviderUiState() },
                            activeProviderIndex = 0
                        )
                    },
                    onProviderStarted = { index, _, name -> providerStarted(index, name) },
                    onProviderFinished = { index, _, name, streamCount, failed ->
                        providerFinished(index, name, streamCount, failed)
                    },
                    onProviderProgress = { index, total, name ->
                        screenState = screenState.copy(providerProgress = "$index/$total · $name")
                    },
                    onProviderRetry = { index, total, name ->
                        providerRetrying(index, name)
                        screenState = screenState.copy(providerProgress = "Retrying $index/$total · $name")
                    }
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                if (isFinishing || isDestroyed) return@launch
                providersWithoutStreams = screenState.providers
                    .filter {
                        it.status == ProviderStatus.EMPTY || it.status == ProviderStatus.FAILED
                    }
                    .map { it.name }
                screenState = screenState.copy(
                    isLoading = false,
                    providerProgress = "",
                    providers = emptyList()
                )
                if (error is ProvidersBackendUnavailableException) {
                    showBackendDownDialog()
                } else {
                    showNoStreamsDialog()
                }
                return@launch
            }

            if (isFinishing || isDestroyed) return@launch
            streams = loaded
            val first = loaded.firstOrNull()
            providersWithoutStreams = screenState.providers
                .filter {
                    it.status == ProviderStatus.EMPTY || it.status == ProviderStatus.FAILED
                }
                .map { it.name }
            screenState = screenState.copy(
                isLoading = false,
                providerProgress = "",
                providers = emptyList(),
                availableStreamCount = loaded.count { !it.shouldHideFromStreamPicker() }
            )
            if (first == null) showNoStreamsDialog() else play(first)
        }
    }

    private fun play(stream: StreamItem) {
        // A manually selected stream starts a new recovery cycle. Automatic
        // recovery below deliberately bypasses this method so it cannot retry
        // the same failing source indefinitely.
        videoDecoderRecoveryAttempted = false
        startPlayback(stream)
    }

    private fun startPlayback(stream: StreamItem) {
        val resumePosition = if (activeStream == null) 0L else engine.player.currentPosition.coerceAtLeast(0L)
        activeStream = stream
        lastPlaybackHttpError = null
        screenState = screenState.copy(
            activeStreamName = stream.name.ifBlank { stream.title },
            isBuffering = true
        )
        engine.play(
            stream,
            resumePosition,
            (supplementalSubtitles + stream.subtitles).distinctBy { it.url }
        )
    }

    /**
     * The bundled FFmpeg extension supplies audio decoding, but this build does
     * not contain an FFmpeg video renderer. When MediaCodec rejects Dolby
     * Vision/HEVC, retry with another or lower-quality source before showing an
     * error. This follows the alternate-stream recovery used by the TV player.
     */
    private fun tryRecoverFromUnsupportedVideo(error: String): Boolean {
        val details = error.lowercase()
        val unsupportedVideo = details.contains("video/dolby-vision") ||
            details.contains("dolby vision") ||
            details.contains("c2.mtk.hevc.decoder") ||
            details.contains("mediacodecvideorenderer") ||
            details.contains("hevc")
        if (!unsupportedVideo || videoDecoderRecoveryAttempted) return false

        val failedUrl = activeStream?.url
        val fallback = streams
            .asSequence()
            .filter { it.url != failedUrl && it.httpStatusCode != 404 && !it.isFailed }
            .sortedWith(
                compareBy<StreamItem> { mobileQualityRank(it.quality) }
                    .thenBy { it.provider }
            )
            .firstOrNull()
            ?: return false

        videoDecoderRecoveryAttempted = true
        val resumePosition = engine.player.currentPosition.coerceAtLeast(0L)
        activeStream = fallback
        screenState = screenState.copy(
            activeStreamName = fallback.name.ifBlank { fallback.title },
            isBuffering = true
        )
        Toast.makeText(
            this,
            "Video format unavailable; trying a compatible stream",
            Toast.LENGTH_LONG
        ).show()
        Log.w(
            "MobileDirectStream",
            "Unsupported video decoder; retrying provider=${fallback.provider} " +
                "quality=${fallback.quality} positionMs=$resumePosition"
        )
        engine.play(
            fallback,
            resumePosition,
            (supplementalSubtitles + fallback.subtitles).distinctBy { it.url }
        )
        return true
    }

    private fun mobileQualityRank(quality: String): Int {
        val normalized = quality.lowercase()
        if (normalized.contains("auto") || normalized.contains("adaptive")) return 720
        return Regex("(\\d{3,4})")
            .find(normalized)
            ?.groupValues
            ?.getOrNull(1)
            ?.toIntOrNull()
            ?: 0
    }

    private fun showStreamSelection() {
        if (streams.isEmpty()) return
        screenState = screenState.copy(isStreamDialogVisible = true)
    }

    private fun showTrackSelection() {
        if (engine.currentTracks().groups.none {
                it.type == C.TRACK_TYPE_VIDEO ||
                    it.type == C.TRACK_TYPE_AUDIO ||
                    it.type == C.TRACK_TYPE_TEXT
            }) {
            Toast.makeText(this, "Tracks are not available yet", Toast.LENGTH_SHORT).show()
            return
        }
        screenState = screenState.copy(isTrackDialogVisible = true)
    }

    private fun showExitConfirmation() {
        if (quitDialog?.isShowing == true) return
        quitDialog = QuitDialog(
            context = this,
            title = "Stop Playback?",
            message = "Are you sure you want to stop playback and exit?",
            positiveButtonText = "Stop",
            negativeButtonText = "Continue",
            lottieAnimRes = R.raw.exit,
            onNo = { quitDialog = null },
            onYes = {
                quitDialog = null
                finish()
            }
        ).also { dialog ->
            dialog.setOnDismissListener { quitDialog = null }
            dialog.show()
        }
    }

    private fun showBackendDownDialog() {
        if (isFinishing || isDestroyed || backendDownDialog?.isShowing == true) return
        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle(R.string.providers_backend_down_title)
            .setMessage(
                getString(
                    R.string.providers_backend_down_message,
                    settingsManager.getDirectStreamEndpoint()
                )
            )
            .setCancelable(false)
            .setPositiveButton(R.string.disable_direct_stream) { currentDialog, _ ->
                currentDialog.dismiss()
                settingsManager.setDirectStreamEnabled(false)
                setResult(DirectStreamActivity.RESULT_SHOW_STREAM_LINKS)
                finish()
            }
            .setNegativeButton(R.string.exit_player) { currentDialog, _ ->
                currentDialog.dismiss()
                finish()
            }
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AppCompatAlertDialog.BUTTON_POSITIVE)?.requestFocus()
        }
        dialog.setOnDismissListener {
            if (backendDownDialog === dialog) backendDownDialog = null
        }
        backendDownDialog = dialog
        dialog.show()
    }

    private fun showNoStreamsDialog() {
        if (isFinishing || isDestroyed || noStreamsDialog?.isShowing == true) return
        val tryAllProviders = provider.key.isNotBlank()
        val providerMessage = providersWithoutStreams
            .takeIf { it.isNotEmpty() }
            ?.joinToString(", ")
            ?.let { getString(R.string.no_streams_provider_list, it) }
        val message = listOfNotNull(
            getString(R.string.no_streams_dialog_message),
            providerMessage
        ).joinToString("\n\n")
        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle(R.string.no_streams_dialog_title)
            .setMessage(message)
            .setCancelable(false)
            .setPositiveButton(
                if (tryAllProviders) {
                    R.string.no_streams_try_all_providers
                } else {
                    R.string.no_streams_retry
                }
            ) { currentDialog, _ ->
                currentDialog.dismiss()
                if (tryAllProviders) provider = StreamCatalog.default
                loadStreams()
            }
            .setNegativeButton(R.string.no_streams_exit) { currentDialog, _ ->
                currentDialog.dismiss()
                finish()
            }
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AppCompatAlertDialog.BUTTON_POSITIVE)?.requestFocus()
        }
        dialog.setOnDismissListener {
            if (noStreamsDialog === dialog) noStreamsDialog = null
        }
        noStreamsDialog = dialog
        dialog.show()
    }

    private fun showPlaybackErrorDialog(errorMessage: String) {
        if (isFinishing || isDestroyed) return
        playbackErrorDialog?.takeIf { it.isShowing }?.dismiss()
        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle("Playback Error")
            .setMessage(errorMessage.ifBlank { "Unknown playback error" })
            .setPositiveButton("Close", null)
            .create()
        dialog.setOnDismissListener {
            if (playbackErrorDialog === dialog) playbackErrorDialog = null
        }
        playbackErrorDialog = dialog
        dialog.show()
        dialog.getButton(AppCompatAlertDialog.BUTTON_POSITIVE)?.requestFocus()
    }

    private fun handlePlaybackError(error: String) {
        val failedStream = activeStream
        screenState = screenState.copy(isBuffering = false)
        if (failedStream == null) {
            showPlaybackErrorDialog(error)
            return
        }

        lifecycleScope.launch {
            val statusCode = lastPlaybackHttpError ?: withContext(Dispatchers.IO) {
                StreamValidator.probeStatus(failedStream)
            }
            if (
                isFinishing ||
                isDestroyed ||
                activeStream?.streamId != failedStream.streamId
            ) {
                return@launch
            }
            if (statusCode == 403) {
                showCloudflareBypassDialog(
                    failedStream,
                    engine.player.currentPosition.coerceAtLeast(0L)
                )
            } else {
                showPlaybackErrorDialog(error)
            }
        }
    }

    private fun showCloudflareBypassDialog(stream: StreamItem, resumePositionMs: Long) {
        if (isFinishing || isDestroyed) return
        cloudflareDialog?.takeIf { it.isShowing }?.dismiss()
        pendingCloudflareStream = stream
        pendingCloudflareResumeMs = resumePositionMs
        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle(R.string.cloudflare_blocked_title)
            .setMessage(R.string.cloudflare_blocked_message)
            .setCancelable(true)
            .setPositiveButton(R.string.cloudflare_blocked_solve) { currentDialog, _ ->
                currentDialog.dismiss()
                solveCloudflareChallenge()
            }
            .setNegativeButton(R.string.cloudflare_blocked_skip) { currentDialog, _ ->
                currentDialog.dismiss()
                skipCloudflareStream()
            }
            .create()
        dialog.setOnDismissListener {
            if (cloudflareDialog === dialog) cloudflareDialog = null
        }
        dialog.setOnCancelListener { skipCloudflareStream() }
        cloudflareDialog = dialog
        dialog.show()
    }

    private fun skipCloudflareStream() {
        val blockedStream = pendingCloudflareStream ?: activeStream
        pendingCloudflareStream = null
        pendingCloudflareResumeMs = 0L
        val next = streams
            .filter { it.streamId != blockedStream?.streamId }
            .sortedByDescending { mobileQualityRank(it.quality) }
            .firstOrNull()
        if (next == null) {
            showPlaybackErrorDialog(getString(R.string.playback_failed_try_another_stream))
        } else {
            play(next)
        }
    }

    private fun solveCloudflareChallenge() {
        val stream = pendingCloudflareStream ?: activeStream ?: return
        val verificationUrl = stream.url.trim().takeIf {
            it.startsWith("http://", ignoreCase = true) ||
                it.startsWith("https://", ignoreCase = true)
        }
        val host = verificationUrl?.let {
            runCatching { Uri.parse(it).host }.getOrNull()
        }?.takeIf { it.isNotBlank() }
        if (verificationUrl == null || host == null) {
            pendingCloudflareStream = null
            showPlaybackErrorDialog(getString(R.string.cloudflare_bypass_invalid_url))
            return
        }

        val bypassIntent = Intent(this, CloudflareBypassActivity::class.java).apply {
            putExtra(CloudflareBypassActivity.EXTRA_HOST, host)
            putExtra(CloudflareBypassActivity.EXTRA_URL, verificationUrl)
            putExtra(CloudflareBypassActivity.EXTRA_REQUEST_HEADERS, JSONObject(stream.headers).toString())
            putExtra(
                CloudflareBypassActivity.EXTRA_TITLE,
                "Verifying ${stream.provider.ifBlank { "stream" }}"
            )
        }
        if (isClearingCookiesForCloudflareBypass) return
        isClearingCookiesForCloudflareBypass = true
        CloudflareBypassActivity.clearAllCookies(applicationContext)
        HttpCookieStore.clearAll()
        val cookieManager = CookieManager.getInstance()
        cookieManager.removeAllCookies {
            cookieManager.flush()
            isClearingCookiesForCloudflareBypass = false
            if (isFinishing || isDestroyed) return@removeAllCookies
            isLaunchingInternalActivity = true
            runCatching {
                cloudflareBypassLauncher.launch(bypassIntent)
            }.onFailure { error ->
                isLaunchingInternalActivity = false
                pendingCloudflareStream = null
                pendingCloudflareResumeMs = 0L
                Log.e("MobileDirectStream", "Failed to launch Cloudflare verification", error)
                showPlaybackErrorDialog(getString(R.string.cloudflare_bypass_open_failed))
            }
        }
    }

    private fun searchExternalSubtitles() {
        if (subtitleJob?.isActive == true || subtitleDialog?.isShowing == true) return
        val subdlClient = SubdlSubtitleClient(applicationContext)
        val openSubtitlesClient = OpenSubtitlesClient(applicationContext)
        if (!subdlClient.isConfigured && !openSubtitlesClient.isConfigured) {
            Toast.makeText(this, R.string.subtitle_provider_key_missing, Toast.LENGTH_LONG).show()
            return
        }

        Toast.makeText(this, R.string.subtitle_searching, Toast.LENGTH_SHORT).show()
        subtitleJob = lifecycleScope.launch {
            val choices = mutableListOf<MobileSubtitleChoice>()
            val failures = mutableListOf<Throwable>()
            if (subdlClient.isConfigured) {
                try {
                    val results = subdlClient.search(
                        tmdbId = tmdbId,
                        isTv = mediaType == DirectStreamActivity.TYPE_SERIES,
                        season = season,
                        episode = episode
                    )
                    choices += results.map { result ->
                        MobileSubtitleChoice(
                            label = "SubDL • ${result.displayName}",
                            download = { subdlClient.download(result) }
                        )
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    failures += error
                    Log.e("MobileDirectStream", "SubDL subtitle search failed", error)
                }
            }
            if (openSubtitlesClient.isConfigured) {
                try {
                    val results = openSubtitlesClient.search(
                        tmdbId = tmdbId,
                        isTv = mediaType == DirectStreamActivity.TYPE_SERIES,
                        season = season,
                        episode = episode
                    )
                    choices += results.map { result ->
                        MobileSubtitleChoice(
                            label = "OpenSubtitles • ${result.displayName}",
                            download = { openSubtitlesClient.download(result) }
                        )
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    failures += error
                    Log.e("MobileDirectStream", "OpenSubtitles search failed", error)
                }
            }
            if (choices.isEmpty()) {
                val message = if (failures.isEmpty()) {
                    getString(R.string.subtitle_no_results)
                } else {
                    getString(
                        R.string.subtitle_search_failed,
                        failures.first().message ?: failures.first().javaClass.simpleName
                    )
                }
                Toast.makeText(this@MobileDirectStreamActivity, message, Toast.LENGTH_LONG).show()
            } else {
                showSubtitleResults(choices)
            }
        }
    }

    private fun showSubtitleResults(choices: List<MobileSubtitleChoice>) {
        if (isFinishing || isDestroyed) return
        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle(R.string.subtitle_choose)
            .setSingleChoiceItems(choices.map { it.label }.toTypedArray(), -1) { chooser, index ->
                chooser.dismiss()
                downloadAndLoadSubtitle(choices[index])
            }
            .setNegativeButton(android.R.string.cancel, null)
            .create()
        subtitleDialog = dialog
        dialog.setOnDismissListener {
            if (subtitleDialog === dialog) subtitleDialog = null
        }
        dialog.show()
    }

    private fun downloadAndLoadSubtitle(choice: MobileSubtitleChoice) {
        subtitleJob?.cancel()
        Toast.makeText(this, R.string.subtitle_downloading, Toast.LENGTH_SHORT).show()
        subtitleJob = lifecycleScope.launch {
            try {
                val subtitle = choice.download()
                loadExternalSubtitle(subtitle)
                Toast.makeText(
                    this@MobileDirectStreamActivity,
                    getString(R.string.subtitle_loaded, subtitle.language ?: "subtitle"),
                    Toast.LENGTH_SHORT
                ).show()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Log.e("MobileDirectStream", "External subtitle download failed", error)
                Toast.makeText(
                    this@MobileDirectStreamActivity,
                    getString(
                        R.string.subtitle_download_failed,
                        error.message ?: error.javaClass.simpleName
                    ),
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun loadExternalSubtitle(subtitle: SubtitleItem) {
        val stream = activeStream
        if (stream == null) {
            Toast.makeText(this, R.string.playback_link_unavailable, Toast.LENGTH_SHORT).show()
            return
        }
        supplementalSubtitles = listOf(subtitle) + supplementalSubtitles.filterNot {
            it.label?.startsWith("SubDL", ignoreCase = true) == true ||
                it.label?.startsWith("OpenSubtitles", ignoreCase = true) == true
        }
        val updatedStream = stream.copy(
            subtitles = (stream.subtitles + subtitle).distinctBy { it.url }
        )
        val positionMs = engine.player.currentPosition.coerceAtLeast(0L)
        streams = streams.map { candidate ->
            if (candidate.streamId == stream.streamId) {
                candidate.copy(subtitles = (candidate.subtitles + subtitle).distinctBy { it.url })
            } else {
                candidate
            }
        }
        activeStream = updatedStream
        screenState = screenState.copy(
            activeStreamName = updatedStream.name.ifBlank { updatedStream.title },
            isBuffering = true
        )
        lastPlaybackHttpError = null
        engine.play(
            updatedStream,
            positionMs,
            (supplementalSubtitles + updatedStream.subtitles).distinctBy { it.url }
        )
    }

    private fun parseSniffedStream(): StreamItem? {
        val url = intent.getStringExtra(DirectStreamActivity.EXTRA_SNIFFED_URL)
            ?.takeIf { it.isNotBlank() } ?: return null
        val headers = linkedMapOf<String, String>()
        intent.getStringExtra(DirectStreamActivity.EXTRA_SNIFFED_HEADERS)
            ?.let { raw -> runCatching { JSONObject(raw) }.getOrNull() }
            ?.let { json -> json.keys().forEach { key -> headers[key] = json.optString(key) } }
        intent.getStringExtra(DirectStreamActivity.EXTRA_SNIFFED_COOKIE)
            ?.takeIf { it.isNotBlank() }
            ?.let { headers.putIfAbsent("Cookie", it) }
        return StreamItem(
            title = "Captured stream",
            name = "Captured stream",
            url = url,
            quality = "Auto",
            provider = "Web Sniffer",
            type = intent.getStringExtra(DirectStreamActivity.EXTRA_SNIFFED_TYPE).orEmpty(),
            mimeType = intent.getStringExtra(DirectStreamActivity.EXTRA_SNIFFED_MIME_TYPE).orEmpty(),
            headers = headers
        )
    }

    override fun onDestroy() {
        streamLoadJob?.cancel()
        subtitleJob?.cancel()
        backendDownDialog?.dismiss()
        noStreamsDialog?.dismiss()
        playbackErrorDialog?.dismiss()
        cloudflareDialog?.dismiss()
        subtitleDialog?.dismiss()
        quitDialog?.dismiss()
        streamAdPromptDialog?.dismiss()
        adLoadingDialog?.dismiss()
        adFailureDialog?.dismiss()
        uiHandler.removeCallbacksAndMessages(null)
        if (::engine.isInitialized) engine.release()
        super.onDestroy()
    }

    data class MobilePlayerState(
        val isLoading: Boolean = false,
        val isBuffering: Boolean = false,
        val isPlaying: Boolean = false,
        val hasTracks: Boolean = false,
        val availableStreamCount: Int = 0,
        val activeStreamName: String = "",
        val providerProgress: String = "",
        val providers: List<ProviderUiState> = emptyList(),
        val activeProviderIndex: Int = 0,
        val isStreamDialogVisible: Boolean = false,
        val isTrackDialogVisible: Boolean = false
    )
}

@Composable
private fun ProviderWheel(
    providers: List<MobileDirectStreamActivity.ProviderUiState>,
    activeIndex: Int,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val centeredIndex = activeIndex.coerceIn(0, (providers.size - 1).coerceAtLeast(0))

    LaunchedEffect(providers.size, centeredIndex) {
        if (providers.isNotEmpty()) listState.animateScrollToItem(centeredIndex)
    }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxWidth()
            .height(132.dp),
        contentPadding = PaddingValues(vertical = 48.dp),
        userScrollEnabled = false
    ) {
        itemsIndexed(providers) { index, provider ->
            val distance = kotlin.math.abs(index - centeredIndex)
            val rowAlpha = when (distance) {
                0 -> 1f
                1 -> 0.58f
                2 -> 0.28f
                else -> 0.12f
            }
            val isActive = distance == 0
            val isFailure = provider.status == MobileDirectStreamActivity.ProviderStatus.EMPTY ||
                provider.status == MobileDirectStreamActivity.ProviderStatus.FAILED
            val labelColor = when {
                isFailure -> Color(0xFFE53935)
                isActive -> TextPrimary
                else -> TextSecondary
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(rowAlpha)
                    .padding(horizontal = 24.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (isActive && (provider.status == MobileDirectStreamActivity.ProviderStatus.CHECKING ||
                        provider.status == MobileDirectStreamActivity.ProviderStatus.RETRYING)) {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .padding(end = 5.dp)
                            .width(10.dp),
                        color = PrimaryRed,
                        strokeWidth = 1.5.dp
                    )
                }
                Text(
                    text = provider.name,
                    color = labelColor,
                    fontSize = if (isActive) 11.sp else 9.sp,
                    maxLines = 1
                )
                if (isActive && isFailure) {
                    Text(
                        text = if (provider.status == MobileDirectStreamActivity.ProviderStatus.EMPTY) {
                            "  No streams"
                        } else {
                            "  Failed"
                        },
                        color = labelColor,
                        fontSize = 9.sp,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, androidx.media3.common.util.UnstableApi::class)
@Composable
private fun MobileDirectStreamPlayer(
    state: MobileDirectStreamActivity.MobilePlayerState,
    engine: PlayerEngine,
    title: String,
    isEpisode: Boolean,
    streams: List<StreamItem>,
    activeStream: StreamItem?,
    tracks: Tracks,
    trackParameters: TrackSelectionParameters,
    onBack: () -> Unit,
    onTogglePlayback: () -> Unit,
    onSeekBack: () -> Unit,
    onSeekForward: () -> Unit,
    onSelectStream: () -> Unit,
    onStreamSelected: (StreamItem) -> Unit,
    onTracks: () -> Unit,
    onApplyTracks: (TrackSelectionParameters) -> Unit,
    onDismissStreamDialog: () -> Unit,
    onDismissTrackDialog: () -> Unit,
    onSearchSubtitles: () -> Unit,
    onRetry: () -> Unit,
    isPictureInPictureMode: Boolean,
    onRotate: () -> Unit,
    resizeMode: Int,
    onCycleResizeMode: () -> Unit
) {
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    BackHandler(enabled = !isPictureInPictureMode, onBack = onBack)
    if (isPictureInPictureMode) {
        AndroidView(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
            factory = { viewContext ->
                PlayerView(viewContext).apply {
                    useController = false
                    this.resizeMode = resizeMode
                    player = engine.player
                }
            },
            update = {
                it.resizeMode = resizeMode
                it.player = engine.player
            }
        )
    } else if (isLandscape) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { viewContext ->
                    PlayerView(viewContext).apply {
                        useController = true
                        this.resizeMode = resizeMode
                        player = engine.player
                    }
                },
                update = {
                    it.resizeMode = resizeMode
                    it.player = engine.player
                }
            )
            Column(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledIconButton(
                    onClick = onSelectStream,
                    enabled = streams.isNotEmpty(),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = Color.Black.copy(alpha = .72f),
                        contentColor = TextPrimary
                    )
                ) {
                    Icon(Icons.Default.Dns, "Choose server")
                }
                FilledIconButton(
                    onClick = onRotate,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = Color.Black.copy(alpha = .72f),
                        contentColor = TextPrimary
                    )
                ) {
                    Icon(Icons.Default.ScreenRotation, "Return to portrait")
                }
            }
        }
    } else {
    Scaffold(
        containerColor = BackgroundDark,
        topBar = {
            if (!isLandscape) {
                TopAppBar(
                    title = {
                        Column {
                            Text(title, maxLines = 1, fontSize = 18.sp)
                            if (isEpisode) Text("Direct stream", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = onCycleResizeMode,
                            colors = IconButtonDefaults.iconButtonColors(contentColor = TextPrimary)
                        ) {
                            Icon(Icons.Default.AspectRatio, "Change resize mode")
                        }
                        IconButton(
                            onClick = onRotate,
                            colors = IconButtonDefaults.iconButtonColors(contentColor = TextPrimary)
                        ) {
                            Icon(Icons.Default.ScreenRotation, "Rotate to landscape")
                        }
                        IconButton(
                            onClick = onRetry,
                            enabled = !state.isLoading,
                            colors = IconButtonDefaults.iconButtonColors(contentColor = TextPrimary)
                        ) {
                            Icon(Icons.Default.Refresh, "Reload streams")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = BackgroundDark)
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(BackgroundDark)
                .padding(padding)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp))
                    .background(Color.Black),
                contentAlignment = Alignment.Center
            ) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { viewContext ->
                        PlayerView(viewContext).apply {
                            useController = true
                            this.resizeMode = resizeMode
                            player = engine.player
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                        }
                    },
                    update = {
                        it.resizeMode = resizeMode
                        it.player = engine.player
                    }
                )
                if (state.isBuffering && !state.isLoading) {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = Color.Black.copy(alpha = .72f),
                        tonalElevation = 4.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.width(22.dp),
                                color = PrimaryRed,
                                strokeWidth = 2.5.dp
                            )
                            Text("Buffering…", color = TextPrimary, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
                if (state.isLoading && state.providers.isNotEmpty()) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(16.dp),
                        shape = MaterialTheme.shapes.large,
                        color = Color.Black.copy(alpha = .78f),
                        tonalElevation = 6.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Finding the best stream", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                            ProviderWheel(
                                providers = state.providers,
                                activeIndex = state.activeProviderIndex
                            )
                        }
                    }
                }
            }

            if (state.isLoading) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = PrimaryRed,
                    trackColor = CardDark
                )
            }
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (state.activeStreamName.isBlank()) "Ready to play" else state.activeStreamName,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            maxLines = 1
                        )
                        if (state.providerProgress.isNotBlank()) {
                            Text(
                                state.providerProgress,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 1
                            )
                        }
                    }
                    if (state.isBuffering) {
                        CircularProgressIndicator(
                            modifier = Modifier.width(18.dp),
                            color = PrimaryRed,
                            strokeWidth = 2.dp
                        )
                    }
                }
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(end = 4.dp)
                ) {
                    item {
                    AssistChip(
                        onClick = onSelectStream,
                        enabled = state.availableStreamCount > 0,
                        label = { Text("${state.availableStreamCount} sources") },
                        leadingIcon = { Icon(Icons.Default.MoreHoriz, null) },
                        colors = AssistChipDefaults.assistChipColors(containerColor = CardDark)
                    )
                    }
                    item {
                    AssistChip(
                        onClick = onTracks,
                        enabled = state.hasTracks,
                        label = { Text("Tracks") },
                        leadingIcon = { Icon(Icons.Default.GraphicEq, null) },
                        colors = AssistChipDefaults.assistChipColors(containerColor = CardDark)
                    )
                    }
                    item {
                        AssistChip(
                            onClick = onSearchSubtitles,
                            enabled = state.activeStreamName.isNotBlank(),
                            label = { Text("Subtitles") },
                            colors = AssistChipDefaults.assistChipColors(containerColor = CardDark)
                        )
                    }
                }
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    shape = MaterialTheme.shapes.extraLarge,
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onSeekBack,
                            colors = IconButtonDefaults.iconButtonColors(contentColor = TextPrimary)
                        ) { Icon(Icons.Default.Replay30, "Back 30 seconds") }
                        FilledIconButton(
                            onClick = onTogglePlayback,
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = PrimaryRed,
                                contentColor = TextPrimary
                            )
                        ) {
                            Icon(
                                if (state.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                if (state.isPlaying) "Pause" else "Play"
                            )
                        }
                        IconButton(
                            onClick = onSeekForward,
                            colors = IconButtonDefaults.iconButtonColors(contentColor = TextPrimary)
                        ) { Icon(Icons.Default.Forward30, "Forward 30 seconds") }
                    }
                }
                HorizontalDivider(color = CardDark.copy(alpha = .7f))
                Text(
                    text = "Tap the video to open the full player controls.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }
    }
    }

    if (!isPictureInPictureMode && state.isStreamDialogVisible) {
        MobileStreamSelectionDialog(
            streams = streams.filterNot { it.shouldHideFromStreamPicker() },
            activeStream = activeStream,
            onSelect = onStreamSelected,
            onDismiss = onDismissStreamDialog
        )
    }
    if (!isPictureInPictureMode && state.isTrackDialogVisible) {
        MobileTrackSelectionDialog(
            tracks = tracks,
            initialParameters = trackParameters,
            onApply = onApplyTracks,
            onDismiss = onDismissTrackDialog
        )
    }

}

@Composable
private fun MobileStreamSelectionDialog(
    streams: List<StreamItem>,
    activeStream: StreamItem?,
    onSelect: (StreamItem) -> Unit,
    onDismiss: () -> Unit
) {
    ComposeAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Choose a stream", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "${streams.size} available sources",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        },
        text = {
            if (streams.isEmpty()) {
                Text("No playable sources are available.", color = TextSecondary)
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(streams, key = { it.streamId }) { stream ->
                        val selected = stream.streamId == activeStream?.streamId
                        val isVidsrc = stream.provider.equals("vidsrc", ignoreCase = true)
                        val title = stream.name.ifBlank { stream.title.ifBlank { "Stream" } }
                        val details = listOfNotNull(
                            stream.quality.takeIf { it.isNotBlank() && !it.equals("Auto", true) },
                            stream.provider.takeIf { it.isNotBlank() },
                            stream.mimeType.takeIf { it.isNotBlank() }
                        ).joinToString(" · ")
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(stream); onDismiss() },
                            shape = MaterialTheme.shapes.large,
                            color = if (selected) PrimaryRed.copy(alpha = .18f) else CardDark,
                            tonalElevation = if (selected) 4.dp else 0.dp
                        ) {
                            ListItem(
                                headlineContent = {
                                    Text(title, color = TextPrimary, maxLines = 1)
                                },
                                supportingContent = {
                                    Column {
                                        if (details.isNotBlank()) {
                                            Text(details, color = TextSecondary, maxLines = 1)
                                        }
                                        Text(
                                            text = when {
                                                isVidsrc -> "Stream OK"
                                                stream.isChecking -> "Checking source…"
                                                stream.isValid -> "Ready to play"
                                                stream.isFailed -> "Source unavailable"
                                                else -> "Tap to play"
                                            },
                                            color = if (stream.isFailed) MaterialTheme.colorScheme.error else TextSecondary,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                },
                                leadingContent = {
                                    RadioButton(selected = selected, onClick = null)
                                },
                                colors = androidx.compose.material3.ListItemDefaults.colors(
                                    containerColor = Color.Transparent
                                )
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

private data class MobileTrackChoice(
    val group: Tracks.Group,
    val trackIndex: Int
)

private data class MobileTrackOption(
    val type: Int,
    val label: String,
    val detail: String,
    val group: Tracks.Group? = null,
    val trackIndex: Int = -1,
    val isAuto: Boolean = false
)

@Composable
private fun MobileTrackSelectionDialog(
    tracks: Tracks,
    initialParameters: TrackSelectionParameters,
    onApply: (TrackSelectionParameters) -> Unit,
    onDismiss: () -> Unit
) {
    val availableTypes = listOf(C.TRACK_TYPE_VIDEO, C.TRACK_TYPE_AUDIO, C.TRACK_TYPE_TEXT)
    val initialChoices = tracks.groups.mapNotNull { group ->
        if (group.type !in availableTypes) return@mapNotNull null
        val selectedIndex = (0 until group.length).firstOrNull { group.isTrackSelected(it) }
            ?: return@mapNotNull null
        group.type to MobileTrackChoice(group, selectedIndex)
    }.toMap()
    var selectedTab by remember(tracks) {
        mutableStateOf(
            availableTypes.firstOrNull { type -> tracks.groups.any { it.type == type } }
                ?: C.TRACK_TYPE_VIDEO
        )
    }
    var choices by remember(tracks, initialParameters) { mutableStateOf(initialChoices) }
    var disabledTypes by remember(tracks, initialParameters) {
        mutableStateOf(initialParameters.disabledTrackTypes.toSet())
    }
    val tabs = availableTypes.filter { type -> tracks.groups.any { it.type == type } }
    val options = mobileTrackOptions(tracks, selectedTab)

    fun applyOption(option: MobileTrackOption) {
        val nextChoices = if (option.isAuto) {
            choices - option.type
        } else if (option.group != null) {
            choices + (option.type to MobileTrackChoice(option.group, option.trackIndex))
        } else {
            choices
        }
        val nextDisabled = if (option.isAuto && option.type == C.TRACK_TYPE_TEXT) {
            disabledTypes + option.type
        } else if (option.isAuto) {
            disabledTypes - option.type
        } else {
            disabledTypes - option.type
        }
        val builder = initialParameters.buildUpon().clearOverrides()
        availableTypes.forEach { type ->
            builder.setTrackTypeDisabled(type, nextDisabled.contains(type))
        }
        nextChoices.values.forEach { choice ->
            builder.setOverrideForType(TrackSelectionOverride(choice.group.mediaTrackGroup, choice.trackIndex))
        }
        val nextParameters = builder.build()
        choices = nextChoices
        disabledTypes = nextDisabled
        onApply(nextParameters)
    }

    ComposeAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Playback tracks", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                TabRow(selectedTabIndex = tabs.indexOf(selectedTab).coerceAtLeast(0)) {
                    tabs.forEach { type ->
                        Tab(
                            selected = selectedTab == type,
                            onClick = { selectedTab = type },
                            text = { Text(mobileTrackTypeLabel(type)) }
                        )
                    }
                }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(options, key = { "${it.type}:${it.trackIndex}:${it.label}" }) { option ->
                        val selected = when {
                            option.isAuto -> choices[option.type] == null &&
                                (option.type != C.TRACK_TYPE_TEXT || disabledTypes.contains(option.type))
                            else -> choices[option.type]?.trackIndex == option.trackIndex &&
                                choices[option.type]?.group == option.group
                            }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { applyOption(option) },
                            shape = MaterialTheme.shapes.medium,
                            color = if (selected) PrimaryRed.copy(alpha = .14f) else Color.Transparent
                        ) {
                            ListItem(
                                headlineContent = { Text(option.label, color = TextPrimary) },
                                supportingContent = option.detail.takeIf { it.isNotBlank() }?.let { detail ->
                                    { Text(detail, color = TextSecondary, style = MaterialTheme.typography.bodySmall) }
                                },
                                leadingContent = { RadioButton(selected = selected, onClick = null) },
                                colors = androidx.compose.material3.ListItemDefaults.colors(
                                    containerColor = Color.Transparent
                                )
                            )
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } }
    )
}

private fun mobileTrackOptions(tracks: Tracks, type: Int): List<MobileTrackOption> {
    val options = mutableListOf(
        MobileTrackOption(
            type = type,
            label = if (type == C.TRACK_TYPE_TEXT) "Off" else "Auto",
            detail = if (type == C.TRACK_TYPE_TEXT) "Disable subtitles" else "Let the player choose",
            isAuto = true
        )
    )
    tracks.groups.filter { it.type == type }.forEach { group ->
        for (index in 0 until group.length) {
            val format = group.getTrackFormat(index)
            options += MobileTrackOption(
                type = type,
                label = mobileTrackTitle(format, type),
                detail = mobileTrackDetail(format),
                group = group,
                trackIndex = index
            )
        }
    }
    return options
}

private fun mobileTrackTypeLabel(type: Int): String = when (type) {
    C.TRACK_TYPE_VIDEO -> "Video"
    C.TRACK_TYPE_AUDIO -> "Audio"
    C.TRACK_TYPE_TEXT -> "Subtitles"
    else -> "Tracks"
}

private fun mobileTrackTitle(format: Format, type: Int): String {
    val label = format.label?.trim().orEmpty()
    val language = format.language?.takeIf { it.isNotBlank() && !it.equals("und", true) }
    return when {
        label.isNotBlank() -> label
        language != null -> language.uppercase()
        type == C.TRACK_TYPE_VIDEO -> "Video track"
        type == C.TRACK_TYPE_AUDIO -> "Audio track"
        else -> "Subtitle track"
    }
}

private fun mobileTrackDetail(format: Format): String = listOfNotNull(
    format.language?.takeIf { it.isNotBlank() && !it.equals("und", true) },
    format.height.takeIf { it > 0 }?.let { height -> "${height}p" },
    format.sampleMimeType,
    format.channelCount.takeIf { it > 0 }?.let { channels -> "${channels}ch" }
).joinToString(" · ")
