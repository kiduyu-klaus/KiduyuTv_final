package com.kiduyuk.klausk.kiduyutv.ui.player.directstream

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.app.Activity
import android.app.AppOpsManager
import android.app.PictureInPictureParams
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.content.Context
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
import android.view.WindowManager
import android.view.animation.LinearInterpolator
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.addCallback
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.appcompat.app.AlertDialog as AppCompatAlertDialog
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.ui.AspectRatioFrameLayout
import com.kiduyuk.klausk.kiduyutv.util.AppLocale
import com.kiduyuk.klausk.kiduyutv.R
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.kiduyuk.klausk.kiduyutv.ui.player.cloudflareBypass.CloudflareBypassActivity
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.api.HttpCookieStore
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.api.OpenSubtitlesClient
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.api.ProvidersApi
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.api.ProvidersBackendUnavailableException
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.api.SubdlSubtitleClient
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.model.StreamItem
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.model.SubtitleItem
import com.kiduyuk.klausk.kiduyutv.util.UrlUtils
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.model.shouldHideFromStreamPicker
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.playback.PlayerEngine
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.playback.StreamCatalog
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.playback.StreamProviderChoice
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.playback.StreamResolver
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.playback.StreamValidator
import com.kiduyuk.klausk.kiduyutv.ui.theme.KiduyuTvTheme
import com.kiduyuk.klausk.kiduyutv.util.AdEligibility
import com.kiduyuk.klausk.kiduyutv.util.QuitDialog
import com.kiduyuk.klausk.kiduyutv.util.SettingsManager
import com.kiduyuk.klausk.kiduyutv.util.UnityAdManager
import android.webkit.CookieManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

private val PLAYBACK_SPEEDS = floatArrayOf(1f, 1.25f, 1.5f, 2f)

/** How long the lock icon must be held before the screen unlocks. */
private const val LOCK_HOLD_DURATION_MS = 1500L

/** Idle time before the player controls hide themselves while playing. */
private const val CHROME_AUTO_HIDE_MS = 4_000L

private const val STATE_LOCKED = "MOBILE_PLAYER_LOCKED"

private const val MOBILE_UNITY_AD_LOAD_TIMEOUT_MS = 5_000L
private const val MOBILE_UNITY_AD_LOAD_POLL_MS = 100L

/**
 * How far into a stream a failure still counts as "this file does not play".
 * Past it the fault is far more likely to be a network blip than a dead server,
 * and hopping away from a working source would be worse than telling the viewer.
 */
private const val EARLY_FAILURE_WINDOW_MS = 60_000L

/**
 * The provider the phone tries before any other. The backend serves it for both
 * movies and series, so it is present whenever the first fetch can use it.
 */
private const val PREFERRED_FIRST_PROVIDER = "showbox"

/**
 * Phone-first native direct-stream player.
 *
 * TV keeps using [DirectStreamActivity]'s D-pad-oriented chrome. This activity
 * shares the resolver and Media3 engine but presents source, track and playback
 * controls through a compact Material 3 Compose surface suited to touch input.
 */
@OptIn(androidx.media3.common.util.UnstableApi::class)
class MobileDirectStreamActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocale.wrap(newBase))
    }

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

    /** Sources playback already proved unusable, keyed by streamId. */
    private val failedStreamIds = mutableSetOf<String>()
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
    private var pipBlockedDialog: AppCompatAlertDialog? = null
    private var subtitleJob: Job? = null
    private var supplementalSubtitles: List<SubtitleItem> = emptyList()
    private var providersWithoutStreams: List<String> = emptyList()

    /** Providers that returned streams but none of them played this session. */
    private val failedProviders = mutableSetOf<String>()
    private var providerNames: List<String> = emptyList()
    private var providerRoute: ProvidersApi.ProviderRoute? = null
    private var providerIndex = 0
    private var playbackSpeedIndex = 0
    private var lockHoldProgress by mutableStateOf(0f)
    private var lockHoldAnimator: ValueAnimator? = null
    private var chromeHideJob: Job? = null
    private var screenState by mutableStateOf(MobilePlayerState())
    private var streamLoadJob: Job? = null
    private var fastloadJob: Job? = null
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

    data class MobileSubtitleChoice(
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
                // Clear the buffering flag only when playback actually starts.
                // Unconditionally clearing it on every change let a stalled
                // source look paused: the spinner never replaced the play
                // button and tapping play was a no-op while playWhenReady was
                // already true.
                screenState = screenState.copy(
                    isPlaying = isPlaying,
                    isBuffering = if (isPlaying) false else screenState.isBuffering
                )
                if (isPlaying) restartChromeHideTimer() else chromeHideJob?.cancel()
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

        if (savedInstanceState?.getBoolean(STATE_LOCKED) == true) {
            screenState = screenState.copy(isLocked = true, isChromeVisible = false)
        }

        setContent {
            KiduyuTvTheme {
                MobilePlayerScreen(
                    state = screenState,
                    engine = engine,
                    title = title,
                    resizeMode = resizeModes[resizeModeIndex].resizeMode,
                    streams = streams,
                    activeStream = activeStream,
                    serverOptions = serverOptions(),
                    isPictureInPictureMode = isPictureInPicture,
                    lockHoldProgress = { lockHoldProgress },
                    actions = MobilePlayerActions(
                        onBack = ::handleBackPressed,
                        onTogglePlayback = {
                            restartChromeHideTimer()
                            if (engine.player.isPlaying) engine.pause() else engine.resume()
                        },
                        onSeekBack10 = {
                            restartChromeHideTimer()
                            engine.seekBy(-10_000L)
                        },
                        onSeekForward10 = {
                            restartChromeHideTimer()
                            engine.seekBy(10_000L)
                        },
                        onSeekTo = ::seekTo,
                        onToggleChrome = ::toggleChrome,
                        onLock = ::lockScreen,
                        onUnlock = ::unlockScreen,
                        onLockHoldStart = ::startLockHold,
                        onLockHoldCancel = ::cancelLockHold,
                        onChooseServer = ::openServerDialog,
                        onSelectServer = { option -> playFromProvider(option.name) },
                        onShowStreams = ::openStreamsDialog,
                        onRotate = ::rotatePlayer,
                        onResize = ::cycleResizeMode,
                        onPictureInPicture = {
                            enterPictureInPictureIfPossible(showFallbackDialog = false)
                        },
                        onCast = {
                            restartChromeHideTimer()
                            screenState = screenState.copy(isCastDialogVisible = true)
                        },
                        onAudio = {
                            restartChromeHideTimer()
                            screenState = screenState.copy(isAudioDialogVisible = true)
                        },
                        onSubtitles = {
                            restartChromeHideTimer()
                            screenState = screenState.copy(isSubtitleDialogVisible = true)
                        },
                        onQuality = {
                            restartChromeHideTimer()
                            screenState = screenState.copy(isQualityDialogVisible = true)
                        },
                        onBrightness = {
                            restartChromeHideTimer()
                            screenState = screenState.copy(isBrightnessDialogVisible = true)
                        },
                        onSpeed = ::cyclePlaybackSpeed,
                        onRetryServer = ::tryDifferentServer,
                        onDismissDialog = ::dismissPlayerDialogs,
                        onSelectStream = ::play,
                        onSearchOnlineSubtitles = ::searchExternalSubtitles,
                        onSelectSubtitleChoice = ::downloadAndLoadSubtitle,
                        onBrightnessChange = ::setScreenBrightness,
                        onUseSystemBrightness = ::useSystemBrightness
                    )
                )
            }
        }

        // Without a registered callback the system back press finishes the
        // activity directly, so the player would close without ever asking.
        onBackPressedDispatcher.addCallback(this) { handleBackPressed() }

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
            .setTitle(getString(R.string.directstream_activity_watch_an_ad_to_continue))
            .setMessage(getString(R.string.directstream_activity_watch_a_short_fullscreen_ad_to_support))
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
            .setTitle(getString(R.string.directstream_activity_ad_loading))
            .setMessage(getString(R.string.directstream_activity_loading_a_unity_rewarded_ad_if_unavailable))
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
            adLoadingDialog?.setMessage(getString(R.string.directstream_activity_unity_rewarded_ad_unavailable_loading_a))
            UnityAdManager.preloadAds(this)
            waitForInventory(
                isReady = { UnityAdManager.isInterstitialReady },
                onReady = {
                    Toast.makeText(this, getString(R.string.directstream_activity_interstitial_ad_loaded), Toast.LENGTH_LONG).show()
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

        adLoadingDialog?.setMessage(getString(R.string.directstream_activity_loading_a_unity_rewarded_ad))
        UnityAdManager.preloadAds(this)
        waitForInventory(
            isReady = { UnityAdManager.isRewardedReady },
            onReady = {
                Toast.makeText(this, getString(R.string.directstream_activity_rewarded_ad_loaded), Toast.LENGTH_LONG).show()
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
            .setTitle(getString(R.string.directstream_activity_ad_failed))
            .setMessage(getString(R.string.mobiledirectstream_activity_the_unity_rewarded_and_interstitial_ads))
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

    /**
     * Back closes the sheet on top of the picture, then asks before leaving.
     * Picture-in-picture keeps its own chrome button and the home gesture, so
     * back is reserved for the quit prompt.
     */
    private fun handleBackPressed() {
        when {
            anyPlayerDialogVisible() -> dismissPlayerDialogs()
            screenState.isLocked -> Unit
            isPictureInPicture -> finish()
            else -> showExitConfirmation()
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
        // A hold that spans a pause would finish against an invisible overlay.
        cancelLockHold()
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

    /** Stops the player so a stream fetch never plays over the previous source. */
    private fun stopActivePlayback() {
        if (!::engine.isInitialized) return
        runCatching { engine.stop() }
        screenState = screenState.copy(isPlaying = false, isBuffering = false)
    }

    /**
     * Walks the compatible providers one at a time and stops at the first one
     * that returns streams, so a working first provider never costs a request
     * for the rest. Exactly one provider request is in flight on a phone; the
     * TV player is the side that fans out, through [StreamResolver.load].
     * [startIndex] lets the loading screen's "Try different server" button and
     * the server pill skip ahead.
     */
    private fun loadStreams(startIndex: Int = 0) {
        if (tmdbId <= 0) return
        streamLoadJob?.cancel()
        stopActivePlayback()
        streamLoadJob = lifecycleScope.launch {
            screenState = screenState.copy(
                isLoading = true,
                isBuffering = false,
                serverName = "",
                loadingMessage = "Finding a server…"
            )
            val route = try {
                providerRoute ?: resolver.providersFor(mediaType, tmdbId, provider, endpoint)
                    .also { providerRoute = it }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                if (isFinishing || isDestroyed) return@launch
                providersWithoutStreams = emptyList()
                screenState = screenState.copy(isLoading = false, loadingMessage = "")
                if (error is ProvidersBackendUnavailableException) {
                    showBackendDownDialog()
                } else {
                    showNoStreamsDialog()
                }
                return@launch
            }

            providerNames = prioritizeFirstProvider(route.providerNames)
            if (providerNames.isEmpty()) {
                screenState = screenState.copy(isLoading = false, loadingMessage = "")
                showNoStreamsDialog()
                return@launch
            }

            val emptyProviders = mutableListOf<String>()
            for (index in startIndex until providerNames.size) {
                if (isFinishing || isDestroyed) return@launch
                providerIndex = index
                val providerName = providerNames[index]
                if (isProviderRuledOut(providerName)) {
                    Log.i(
                        "MobileDirectStream",
                        "Skipping ${displayServerName(providerName)}: ruled out earlier in this session"
                    )
                    continue
                }
                val serverLabel = displayServerName(providerName)
                screenState = screenState.copy(
                    isLoading = true,
                    isBuffering = false,
                    serverName = serverLabel,
                    loadingMessage = "Giving $serverLabel a shot…"
                )
                Log.i(
                    "MobileDirectStream",
                    "Provider ${index + 1}/${providerNames.size} requested one at a time: $providerName"
                )
                val found = fetchStreamsFor(route, providerName)

                if (isFinishing || isDestroyed) return@launch
                if (found.isNotEmpty()) {
                    // Keep what earlier walks learned: a provider that came back
                    // empty once must not be paid for again.
                    providersWithoutStreams =
                        (providersWithoutStreams + emptyProviders).distinct()
                    streams = found
                    screenState = screenState.copy(
                        isLoading = false,
                        loadingMessage = "",
                        serverName = serverLabel,
                        availableStreamCount = found.count { !it.shouldHideFromStreamPicker() }
                    )
                    selectBestStream(found)?.let(::play)
                    return@launch
                }
                emptyProviders += providerName
            }

            providersWithoutStreams = (providersWithoutStreams + emptyProviders).distinct()
            screenState = screenState.copy(isLoading = false, loadingMessage = "")
            showNoStreamsDialog()
        }
    }

    /** One provider's streams; a failed provider counts as empty so the walk continues. */
    private suspend fun fetchStreamsFor(
        route: ProvidersApi.ProviderRoute,
        providerName: String
    ): List<StreamItem> = try {
        resolver.streamsFrom(
            route = route,
            providerName = providerName,
            tmdbId = tmdbId,
            season = season,
            episode = episode,
            endpoint = endpoint
        )
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        Log.w("MobileDirectStream", "Provider $providerName failed", error)
        emptyList()
    }

    /** Opens the server sheet with every enabled provider for this media category. */
    private fun openServerDialog() {
        restartChromeHideTimer()
        if (providerNames.isNotEmpty()) {
            loadServerLoadTimes()
            screenState = screenState.copy(isServerDialogVisible = true)
            return
        }
        streamLoadJob?.cancel()
        streamLoadJob = lifecycleScope.launch {
            val route = try {
                providerRoute ?: resolver.providersFor(mediaType, tmdbId, provider, endpoint)
                    .also { providerRoute = it }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                if (isFinishing || isDestroyed) return@launch
                screenState = screenState.copy(isLoading = false, loadingMessage = "")
                if (error is ProvidersBackendUnavailableException) {
                    showBackendDownDialog()
                } else {
                    showNoStreamsDialog()
                }
                return@launch
            }
            if (isFinishing || isDestroyed) return@launch
            providerNames = prioritizeFirstProvider(route.providerNames)
            loadServerLoadTimes()
            screenState = screenState.copy(isServerDialogVisible = providerNames.isNotEmpty())
        }
    }

    /**
     * Fetches the backend's fastload averages once per session so the server
     * sheet can rank providers and show how long each one takes to answer.
     * Runs beside the sheet, never before it: an empty or failed result just
     * leaves the list in the order the catalog advertised.
     */
    private fun loadServerLoadTimes() {
        if (screenState.serverLoadTimes.isNotEmpty() || fastloadJob?.isActive == true) return
        val category = fastloadCategory()
        fastloadJob = lifecycleScope.launch {
            val timings = withContext(Dispatchers.IO) {
                runCatching { ProvidersApi.fastloadTimings(category, endpoint) }
                    .getOrDefault(emptyMap<String, ProvidersApi.FastloadTiming>())
            }
            if (isFinishing || isDestroyed || timings.isEmpty()) return@launch
            screenState = screenState.copy(serverLoadTimes = timings)
        }
    }

    /** The fastload bucket for this title: anime wins, then series, then films. */
    private fun fastloadCategory(): String = when {
        providerRoute?.streamType == "anime" -> "anime"
        mediaType == DirectStreamActivity.TYPE_SERIES -> "tv"
        else -> "movies"
    }

    /** `"721 ms"`, `"1.9 s"`, `"16.2 s"`: fastload averages are milliseconds. */
    private fun formatLoadTime(milliseconds: Long): String =
        if (milliseconds < 1_000) {
            "$milliseconds ms"
        } else {
            String.format(Locale.ROOT, "%.1f s", milliseconds / 1000.0)
        }

    /**
     * Providers in the order the sheet shows them: fastest fastload average
     * first, catalog order behind the ones with no timing. The "next server"
     * button walks this same list, so it always means the row below the current
     * one rather than an invisible catalog position.
     */
    private fun orderedProviderNames(): List<String> {
        val loadTimes = screenState.serverLoadTimes
        return providerNames.sortedBy {
            loadTimes[it.lowercase(Locale.ROOT)]?.averageMs ?: Long.MAX_VALUE
        }
    }

    /**
     * The small grey line under a server, written the way the sheet mock does it:
     * what the sampler measured, then what the row is about to do.
     * `"Fast & reliable • ready in 721 ms"`.
     */
    private fun serverDescription(name: String, isCurrent: Boolean): String {
        val timing = screenState.serverLoadTimes[name.lowercase(Locale.ROOT)]
        val speed = when {
            timing == null -> null
            timing.averageMs < 1_000 -> getString(R.string.server_sheet_speed_fast)
            timing.averageMs < 3_000 -> getString(R.string.server_sheet_speed_quick)
            timing.averageMs < 8_000 -> getString(R.string.server_sheet_speed_steady)
            else -> getString(R.string.server_sheet_speed_slow)
        }
        val reliability = when {
            timing == null || timing.checksTotal < 2 -> null
            timing.isConsistent -> getString(R.string.server_sheet_reliability_reliable)
            else -> getString(R.string.server_sheet_reliability_flaky)
        }
        val readiness = when {
            isCurrent -> getString(R.string.server_sheet_state_playing)
            failedProviders.any { it.equals(name, ignoreCase = true) } ->
                getString(R.string.server_sheet_state_failed)
            providersWithoutStreams.any { it.equals(name, ignoreCase = true) } ->
                getString(R.string.server_sheet_state_no_streams)
            timing != null ->
                getString(R.string.server_sheet_state_ready_in, formatLoadTime(timing.averageMs))
            else -> getString(R.string.server_sheet_state_ready)
        }
        return listOfNotNull(
            listOfNotNull(speed, reliability).takeIf { it.isNotEmpty() }?.joinToString(" & "),
            readiness
        ).joinToString(" • ")
    }

    /** Rows for the server sheet: name, and the measured description line. */
    private fun serverOptions(): List<PlayerServerOption> {
        val currentName = providerNames.getOrNull(providerIndex)
        return orderedProviderNames().map { name ->
            val isCurrent = activeStream != null &&
                currentName != null &&
                name.equals(currentName, ignoreCase = true)
            PlayerServerOption(
                name = name,
                label = displayServerName(name),
                detail = serverDescription(name, isCurrent),
                isCurrent = isCurrent
            )
        }
    }

    /**
     * Plays the provider the viewer picked in the server sheet and asks no other
     * provider, so the loading page shows exactly the server being tried.
     */
    private fun playFromProvider(providerName: String) {
        if (tmdbId <= 0) return
        val route = providerRoute ?: return
        streamLoadJob?.cancel()
        stopActivePlayback()
        streamLoadJob = lifecycleScope.launch {
            val label = displayServerName(providerName)
            screenState = screenState.copy(
                isLoading = true,
                isBuffering = false,
                isServerDialogVisible = false,
                serverName = label,
                loadingMessage = "Giving $label a shot\u2026"
            )
            val found = fetchStreamsFor(route, providerName)
            if (isFinishing || isDestroyed) return@launch
            if (found.isEmpty()) {
                providersWithoutStreams =
                    (providersWithoutStreams + providerName).distinct()
                screenState = screenState.copy(isLoading = false, loadingMessage = "")
                showNoStreamsDialog()
                return@launch
            }
            providerNames.indexOfFirst { it.equals(providerName, ignoreCase = true) }
                .takeIf { it >= 0 }
                ?.let { providerIndex = it }
            providersWithoutStreams =
                providersWithoutStreams.filterNot { it.equals(providerName, ignoreCase = true) }
            failedProviders.removeAll { it.equals(providerName, ignoreCase = true) }
            streams = found
            screenState = screenState.copy(
                isLoading = false,
                loadingMessage = "",
                serverName = label,
                availableStreamCount = found.count { !it.shouldHideFromStreamPicker() }
            )
            // The viewer asked for this server by name, so prefer a file this
            // session has not already written off.
            selectBestStream(found)?.let(::play)
        }
    }

    /** "vidfast" becomes "Vidfast" for the loading message and the server pill. */
    private fun displayServerName(providerName: String): String =
        providerName.split('-', '_')
            .filter { it.isNotBlank() }
            .joinToString(" ") { part -> part.replaceFirstChar { it.uppercase() } }

    /**
     * Skips to the next server that has not failed yet. The walk only moves
     * forward, so a viewer on server 3 who hits a dead file lands on the next
     * untried one instead of being sent back to server 1.
     */
    private fun tryDifferentServer() {
        if (providerNames.isEmpty()) {
            providerRoute = null
            loadStreams(0)
            return
        }
        val next = nextUntriedProviderIndex(providerIndex)
        if (next == null) {
            Log.w("MobileDirectStream", "No untried server left after #${providerIndex + 1}")
            Toast.makeText(this, getString(R.string.mobiledirectstream_activity_every_other_server_has_failed_too), Toast.LENGTH_LONG).show()
            showNoStreamsDialog()
            return
        }
        loadStreams(next)
    }

    /**
     * Puts [PREFERRED_FIRST_PROVIDER] at the head of the walk. Provider
     * positions, the server sheet numbers and the forward-only failure hop all
     * read the same list, so moving it here keeps them consistent. A route that
     * does not carry the provider (anime, say) is returned untouched.
     */
    private fun prioritizeFirstProvider(names: List<String>): List<String> {
        val first = names.firstOrNull {
            it.equals(PREFERRED_FIRST_PROVIDER, ignoreCase = true)
        } ?: return names
        Log.i(
            "MobileDirectStream",
            "Starting the walk at $first, ahead of ${names.firstOrNull() ?: "none"}"
        )
        return listOf(first) + names.filterNot { it.equals(first, ignoreCase = true) }
    }

    /** A provider this session already ruled out: no streams, or none that played. */
    private fun isProviderRuledOut(name: String): Boolean =
        failedProviders.any { it.equals(name, ignoreCase = true) } ||
            providersWithoutStreams.any { it.equals(name, ignoreCase = true) }

    /** First provider after [from] that this session has not ruled out yet. */
    private fun nextUntriedProviderIndex(from: Int): Int? =
        (from + 1 until providerNames.size)
            .firstOrNull { !isProviderRuledOut(providerNames[it]) }

    private fun markProviderFailed(name: String) {
        if (name.isBlank()) return
        if (failedProviders.none { it.equals(name, ignoreCase = true) }) {
            failedProviders += name
        }
        providersWithoutStreams =
            providersWithoutStreams.filterNot { it.equals(name, ignoreCase = true) }
    }

    /**
     * Writes off the provider behind a failure and moves to the next server this
     * session has not tried. Returns false when nothing is left, so the caller
     * can show its own dialog instead of looping through the same servers.
     */
    private fun advanceToNextServer(failedStream: StreamItem?, reason: String): Boolean {
        val currentName = providerNames.getOrNull(providerIndex)?.takeIf { it.isNotBlank() }
            ?: failedStream?.provider?.takeIf { it.isNotBlank() }
            ?: return false
        markProviderFailed(currentName)
        failedStream?.provider
            ?.takeIf { it.isNotBlank() && !it.equals(currentName, ignoreCase = true) }
            ?.let { markProviderFailed(it) }
        val next = nextUntriedProviderIndex(providerIndex)
        if (next == null) {
            Log.w("MobileDirectStream", "No untried server left after $currentName")
            return false
        }
        Log.w(
            "MobileDirectStream",
            "$reason; leaving #${providerIndex + 1} $currentName for #${next + 1} ${providerNames[next]}"
        )
        Toast.makeText(
            this,
            "Trying ${displayServerName(providerNames[next])}",
            Toast.LENGTH_LONG
        ).show()
        loadStreams(next)
        return true
    }

    private fun seekTo(positionMs: Long) {
        restartChromeHideTimer()
        if (!::engine.isInitialized) return
        runCatching { engine.player.seekTo(positionMs.coerceAtLeast(0L)) }
    }

    private fun cyclePlaybackSpeed() {
        restartChromeHideTimer()
        if (!::engine.isInitialized) return
        playbackSpeedIndex = (playbackSpeedIndex + 1) % PLAYBACK_SPEEDS.size
        val speed = PLAYBACK_SPEEDS[playbackSpeedIndex]
        engine.setPlaybackSpeed(speed)
        screenState = screenState.copy(playbackSpeed = speed)
    }

    /** Mirrors the mock's night-brightness slider; -1 keeps the system level. */
    private fun setScreenBrightness(fraction: Float) {
        val clamped = fraction.coerceIn(0.01f, 1f)
        window.attributes = window.attributes.apply {
            screenBrightness = clamped
        }
        screenState = screenState.copy(brightness = clamped)
    }

    private fun useSystemBrightness() {
        window.attributes = window.attributes.apply {
            screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        }
        screenState = screenState.copy(brightness = -1f)
    }

    private fun anyPlayerDialogVisible(): Boolean = with(screenState) {
        isAudioDialogVisible ||
            isSubtitleDialogVisible ||
            isSubtitleResultsVisible ||
            isQualityDialogVisible ||
            isStreamsDialogVisible ||
            isBrightnessDialogVisible ||
            isCastDialogVisible ||
            isServerDialogVisible
    }

    /**
     * Hides every control and blocks the player from touch input until the
     * viewer holds the lock icon. Dialogs close because the overlay covers
     * them and playback keeps running underneath.
     */
    private fun lockScreen() {
        if (screenState.isLocked) return
        dismissPlayerDialogs()
        cancelLockHold()
        chromeHideJob?.cancel()
        screenState = screenState.copy(isLocked = true, isChromeVisible = false)
    }

    private fun unlockScreen() {
        if (!screenState.isLocked) return
        cancelLockHold()
        screenState = screenState.copy(isLocked = false, isChromeVisible = true)
        restartChromeHideTimer()
    }

    private fun toggleChrome() {
        if (screenState.isLocked || screenState.isLoading) return
        if (screenState.isChromeVisible) {
            chromeHideJob?.cancel()
            screenState = screenState.copy(isChromeVisible = false)
        } else {
            screenState = screenState.copy(isChromeVisible = true)
            restartChromeHideTimer()
        }
    }

    /** Hides the controls after a few idle seconds, but never while locked or in a dialog. */
    private fun restartChromeHideTimer() {
        chromeHideJob?.cancel()
        if (!::engine.isInitialized) return
        chromeHideJob = lifecycleScope.launch {
            delay(CHROME_AUTO_HIDE_MS)
            if (screenState.isChromeVisible &&
                !screenState.isLocked &&
                !screenState.isLoading &&
                !anyPlayerDialogVisible() &&
                engine.player.isPlaying
            ) {
                screenState = screenState.copy(isChromeVisible = false)
            }
        }
    }

    private fun startLockHold() {
        if (!screenState.isLocked) return
        cancelLockHold()
        val animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = LOCK_HOLD_DURATION_MS
            interpolator = LinearInterpolator()
            addUpdateListener { lockHoldProgress = it.animatedValue as Float }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    if (lockHoldAnimator === animation) {
                        lockHoldAnimator = null
                        lockHoldProgress = 0f
                        unlockScreen()
                    }
                }
            })
        }
        lockHoldAnimator = animator
        animator.start()
    }

    /** Drops the ring back to zero; called on release, drag-off, cancel and pause. */
    private fun cancelLockHold() {
        val animator = lockHoldAnimator ?: return
        lockHoldAnimator = null
        animator.removeAllListeners()
        animator.removeAllUpdateListeners()
        animator.cancel()
        lockHoldProgress = 0f
    }

    private fun dismissPlayerDialogs() {
        screenState = screenState.copy(
            isAudioDialogVisible = false,
            isSubtitleDialogVisible = false,
            isSubtitleResultsVisible = false,
            isQualityDialogVisible = false,
            isStreamsDialogVisible = false,
            isBrightnessDialogVisible = false,
            isCastDialogVisible = false,
            isServerDialogVisible = false
        )
        restartChromeHideTimer()
    }

    private fun play(stream: StreamItem) {
        // A manually selected stream starts a new recovery cycle. Automatic
        // recovery below deliberately bypasses this method so it cannot retry
        // the same failing source indefinitely.
        videoDecoderRecoveryAttempted = false
        // Picking the source by hand is also a request to try it again.
        failedStreamIds.remove(stream.streamId)
        startPlayback(stream)
    }

    /** Opens the source list for the provider that is playing right now. */
    private fun openStreamsDialog() {
        restartChromeHideTimer()
        if (streams.isEmpty()) return
        screenState = screenState.copy(isStreamsDialogVisible = true)
    }

    private fun startPlayback(stream: StreamItem, resumePositionMs: Long? = null) {
        val resumePosition = resumePositionMs
            ?: if (activeStream == null) 0L else engine.player.currentPosition.coerceAtLeast(0L)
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
            .filter {
                it.url != failedUrl &&
                    it.httpStatusCode != 404 &&
                    !it.isFailed &&
                    it.streamId !in failedStreamIds
            }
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
        if (normalized.contains("4k")) return 2160
        if (normalized.contains("2k")) return 1440
        if (normalized.contains("auto") || normalized.contains("adaptive")) return 720
        return Regex("(\\d{3,4})")
            .find(normalized)
            ?.groupValues
            ?.getOrNull(1)
            ?.toIntOrNull()
            ?: 0
    }

    /**
     * Chooses the stream to auto-play, mirroring the TV player: never start on
     * a 4K/1440p+ source (phones frequently cannot decode 2160p HEVC/HDR) and
     * prefer the highest remaining resolution. Providers list their sources
     * download-first, so the first entry can be a multi-gigabyte MKV "ORG"
     * file instead of the playable HLS ladder.
     */
    private fun selectBestStream(candidates: List<StreamItem>): StreamItem? {
        if (candidates.isEmpty()) return null
        val untried = candidates.filter { it.streamId !in failedStreamIds }
        val pool = untried.ifEmpty { candidates }
        val automatic = pool.filterNot { mobileQualityRank(it.quality) >= 1440 }
        val ranked = automatic.ifEmpty { pool }
        return ranked.maxByOrNull { mobileQualityRank(it.quality) } ?: pool.first()
    }

    private fun showExitConfirmation() {
        if (quitDialog?.isShowing == true) return
        // The prompt is a question about a playing video, so hold the picture
        // and sound while it is open and hand them back on "Continue".
        val wasPlaying = ::engine.isInitialized && engine.player.isPlaying
        if (wasPlaying) engine.pause()
        quitDialog = QuitDialog(
            context = this,
            title = getString(R.string.player_activity_stop_playback),
            message = getString(R.string.player_activity_are_you_sure_you_want_to_stop_playback_and),
            positiveButtonText = getString(R.string.player_activity_stop),
            negativeButtonText = getString(R.string.player_activity_continue),
            lottieAnimRes = R.raw.exit,
            onNo = {
                quitDialog = null
                if (wasPlaying) engine.resume()
            },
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
        val providerMessage = providersWithoutStreams
            .takeIf { it.isNotEmpty() }
            ?.joinToString(", ")
            ?.let { getString(R.string.no_streams_provider_list, it) }
        val message = listOfNotNull(
            getString(R.string.no_streams_dialog_message_next_server),
            providerMessage
        ).joinToString("\n\n")
        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle(R.string.no_streams_dialog_title)
            .setMessage(message)
            .setCancelable(false)
            .setPositiveButton(R.string.no_streams_next_server) { currentDialog, _ ->
                currentDialog.dismiss()
                tryNextServer()
            }
            .setNegativeButton(R.string.close) { currentDialog, _ ->
                currentDialog.dismiss()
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

    /**
     * "Next server" in the no-streams dialog: try the row below the current one
     * in the server sheet. Rows this session already ruled out are skipped, and
     * the search wraps to the top once the bottom is exhausted, so a walk that
     * began halfway down still offers the servers above it.
     */
    private fun tryNextServer() {
        val next = nextServerInSheetOrder()
        val index = next?.let { name ->
            providerNames.indexOfFirst { it.equals(name, ignoreCase = true) }.takeIf { it >= 0 }
        }
        if (next == null || index == null) {
            Log.w("MobileDirectStream", "No untried server left after #${providerIndex + 1}")
            Toast.makeText(
                this,
                getString(R.string.mobiledirectstream_activity_every_other_server_has_failed_too),
                Toast.LENGTH_LONG
            ).show()
            return
        }
        Log.i("MobileDirectStream", "Next server from the no-streams dialog: $next")
        loadStreams(index)
    }

    /** First server this session has not ruled out, starting below the current one. */
    private fun nextServerInSheetOrder(): String? {
        val ordered = orderedProviderNames()
        if (ordered.isEmpty()) return null
        val current = providerNames.getOrNull(providerIndex)
        val start = ordered.indexOfFirst { it.equals(current, ignoreCase = true) }
        val below = if (start >= 0) ordered.drop(start + 1) else ordered
        val above = if (start >= 0) ordered.take(start) else emptyList()
        return (below + above).firstOrNull { !isProviderRuledOut(it) }
    }

    private fun showPlaybackErrorDialog(errorMessage: String) {
        if (isFinishing || isDestroyed) return
        playbackErrorDialog?.takeIf { it.isShowing }?.dismiss()
        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle(getString(R.string.iptvplayer_activity_playback_error))
            .setMessage(errorMessage.ifBlank { "Unknown playback error" })
            .setPositiveButton(getString(R.string.track_close), null)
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
            val failure = classifySourceFailure(failedStream)
            val statusCode = failure.statusCode
            if (
                isFinishing ||
                isDestroyed ||
                activeStream?.streamId != failedStream.streamId
            ) {
                return@launch
            }
            markStreamFailed(failedStream, statusCode)
            val resumeMs = engine.player.currentPosition.coerceAtLeast(0L)
            if (failure.dead) {
                // Remote providers ship several files per title and the first
                // (usually the largest) is the one most likely to be over its
                // Drive quota. Move on instead of dead-ending the viewer in a
                // challenge dialog that cannot help.
                val next = nextPlayableStream(failedStream)
                if (next != null) {
                    Log.w(
                        "MobileDirectStream",
                        "Source unusable (http=$statusCode); retrying provider=${next.provider} " +
                            "quality=${next.quality} headers=${next.headers.size}"
                    )
                    Toast.makeText(
                        this@MobileDirectStreamActivity,
                        if (failure.quotaExceeded) {
                            "That file is over its download quota; trying another stream"
                        } else {
                            "That server cannot serve this file; trying another stream"
                        },
                        Toast.LENGTH_LONG
                    ).show()
                    startPlayback(next, resumeMs)
                    return@launch
                }
                if (advanceToNextServer(failedStream, "Every stream on this server failed")) {
                    return@launch
                }
                showPlaybackErrorDialog(error)
                return@launch
            }
            // A bare 403 that is not a quota or locked-download page is the
            // Cloudflare challenge this app already knows how to solve.
            if (statusCode == 403) {
                showCloudflareBypassDialog(failedStream, resumeMs)
                return@launch
            }
            // Any other failure still means this file is unplayable: use the rest
            // of this provider, then the next untried server, and only then give
            // up with the error dialog. A stream that already ran for a while is
            // left to the dialog, because its server is plainly not broken.
            if (resumeMs > EARLY_FAILURE_WINDOW_MS) {
                showPlaybackErrorDialog(error)
                return@launch
            }
            val next = nextPlayableStream(failedStream)
            if (next != null) {
                Toast.makeText(
                    this@MobileDirectStreamActivity,
                    "That stream failed; trying another",
                    Toast.LENGTH_LONG
                ).show()
                startPlayback(next, resumeMs)
                return@launch
            }
            if (advanceToNextServer(failedStream, "No playable stream on this server")) {
                return@launch
            }
            showPlaybackErrorDialog(error)
        }
    }

    /**
     * Explains why playback died. A HEAD probe is not enough: Drive-backed
     * CDNs answer 200 to HEAD and 403 to GET, so the first bytes are read
     * with the provider's own headers to spot quota and locked-download
     * pages before the viewer is asked to solve a challenge.
     */
    private suspend fun classifySourceFailure(stream: StreamItem): SourceFailure =
        withContext(Dispatchers.IO) {
            val (bodyStatus, quotaPage) =
                StreamValidator.responseBodyContains(stream, "downloadQuotaExceeded")
            val locked = quotaPage ||
                StreamValidator.responseBodyContains(stream, "Download Locked").second
            val status = lastPlaybackHttpError
                ?: bodyStatus
                ?: StreamValidator.probeStatus(stream)
            val unrecoverable = status != null && status != 403 &&
                (status == 404 || status == 410 || status == 429 || status >= 500)
            SourceFailure(
                statusCode = status,
                dead = locked || quotaPage || unrecoverable,
                quotaExceeded = quotaPage
            )
        }

    private data class SourceFailure(
        val statusCode: Int?,
        val dead: Boolean,
        val quotaExceeded: Boolean
    )

    private fun markStreamFailed(stream: StreamItem, statusCode: Int?) {
        failedStreamIds += stream.streamId
        stream.isFailed = true
        if (statusCode != null) stream.httpStatusCode = statusCode
        streams = streams.toList()
        screenState = screenState.copy(
            availableStreamCount = streams.count { !it.shouldHideFromStreamPicker() }
        )
    }

    /** Highest quality source in the current provider that has not failed yet. */
    private fun nextPlayableStream(after: StreamItem?): StreamItem? {
        val untried = streams.filter {
            it.streamId != after?.streamId && it.streamId !in failedStreamIds
        }
        val automatic = untried.filterNot { mobileQualityRank(it.quality) >= 1440 }
        val pool = automatic.ifEmpty { untried }
        return pool.maxByOrNull { mobileQualityRank(it.quality) }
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
        val next = nextPlayableStream(blockedStream)
        if (next != null) {
            play(next)
            return
        }
        if (advanceToNextServer(blockedStream, "Cloudflare blocked every stream on this server")) {
            return
        }
        showPlaybackErrorDialog(getString(R.string.playback_failed_try_another_stream))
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
        if (subtitleJob?.isActive == true) return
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
        screenState = screenState.copy(
            isSubtitleDialogVisible = false,
            subtitleChoices = choices,
            isSubtitleResultsVisible = true
        )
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

    /**
     * A stream the WebView player captured. The request headers and cookie the
     * page needed travel with it, and the URL wins over the sniffed MIME so a
     * misreported content type cannot send a manifest to the wrong source.
     */
    private fun parseSniffedStream(): StreamItem? {
        val rawUrl = intent.getStringExtra(DirectStreamActivity.EXTRA_SNIFFED_URL)
            ?.takeIf { it.isNotBlank() } ?: return null
        val headers = linkedMapOf<String, String>()
        intent.getStringExtra(DirectStreamActivity.EXTRA_SNIFFED_HEADERS)
            ?.let { raw -> runCatching { JSONObject(raw) }.getOrNull() }
            ?.let { json ->
                json.keys().forEach { key ->
                    json.optString(key).takeIf { it.isNotBlank() }?.let { headers[key] = it }
                }
            }
        intent.getStringExtra(DirectStreamActivity.EXTRA_SNIFFED_COOKIE)
            ?.takeIf { it.isNotBlank() && headers.keys.none { it.equals("Cookie", true) } }
            ?.let { headers["Cookie"] = it }

        val url = UrlUtils.normalize(rawUrl)
        val isHlsUrl = url.lowercase().let {
            it.contains(".m3u8") ||
                it.contains("/m3u8-proxy") ||
                it.contains("/m3u8_proxy")
        }
        val captions = parseSniffedSubtitles()
        return StreamItem(
            title = getString(R.string.mobiledirectstream_activity_captured_stream),
            name = "Captured stream",
            url = url,
            quality = "Auto",
            provider = "Web Sniffer",
            type = if (isHlsUrl) "hls" else
                intent.getStringExtra(DirectStreamActivity.EXTRA_SNIFFED_TYPE).orEmpty(),
            mimeType = when {
                isHlsUrl -> "application/vnd.apple.mpegurl"
                url.contains("video-downloads.googleusercontent.com") -> "video/x-matroska"
                else -> intent.getStringExtra(DirectStreamActivity.EXTRA_SNIFFED_MIME_TYPE).orEmpty()
            },
            headers = headers,
            subtitles = captions
        )
    }

    private fun parseSniffedSubtitles(): List<SubtitleItem> {
        val encoded = intent.getStringExtra(DirectStreamActivity.EXTRA_SNIFFED_SUBTITLES)
            ?: return emptyList()
        return runCatching {
            val array = JSONArray(encoded)
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    val url = item.optString("url")
                    val mimeType = item.optString("mimeType")
                    if (url.isBlank() || mimeType.isBlank()) continue
                    val headers = linkedMapOf<String, String>()
                    item.optJSONObject("headers")?.let { json ->
                        json.keys().forEach { key ->
                            json.optString(key).takeIf { it.isNotBlank() }?.let { headers[key] = it }
                        }
                    }
                    item.optString("cookie")
                        .takeIf {
                            it.isNotBlank() &&
                                headers.keys.none { key -> key.equals("Cookie", ignoreCase = true) }
                        }
                        ?.let { headers["Cookie"] = it }
                    add(
                        SubtitleItem(
                            url = url,
                            mimeType = mimeType,
                            language = item.optString("language").ifBlank { null },
                            label = item.optString("label").ifBlank { null },
                            headers = headers
                        )
                    )
                }
            }
        }.getOrElse {
            Log.w("MobileDirectStream", "Could not parse sniffed subtitles", it)
            emptyList()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean(STATE_LOCKED, screenState.isLocked)
        super.onSaveInstanceState(outState)
    }

    override fun onDestroy() {
        chromeHideJob?.cancel()
        cancelLockHold()
        streamLoadJob?.cancel()
        subtitleJob?.cancel()
        backendDownDialog?.dismiss()
        noStreamsDialog?.dismiss()
        playbackErrorDialog?.dismiss()
        cloudflareDialog?.dismiss()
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
        val serverName: String = "",
        val loadingMessage: String = "",
        val playbackSpeed: Float = 1f,
        val brightness: Float = -1f,
        val isLocked: Boolean = false,
        val isChromeVisible: Boolean = true,
        val isAudioDialogVisible: Boolean = false,
        val isSubtitleDialogVisible: Boolean = false,
        val isSubtitleResultsVisible: Boolean = false,
        val subtitleChoices: List<MobileSubtitleChoice> = emptyList(),
        val isQualityDialogVisible: Boolean = false,
        val isStreamsDialogVisible: Boolean = false,
        val isBrightnessDialogVisible: Boolean = false,
        val isCastDialogVisible: Boolean = false,
        val isServerDialogVisible: Boolean = false,
        /** Fastload timing per lowercased provider name. */
        val serverLoadTimes: Map<String, ProvidersApi.FastloadTiming> = emptyMap()
    )
}
