package com.kiduyuk.klausk.kiduyutv.ui.player.directstream

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ObjectAnimator
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.view.animation.AccelerateDecelerateInterpolator
import android.webkit.CookieManager
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.recyclerview.widget.LinearLayoutManager
import com.bumptech.glide.Glide
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.kiduyuk.klausk.kiduyutv.util.AppLocale
import com.kiduyuk.klausk.kiduyutv.R
import com.kiduyuk.klausk.kiduyutv.activity.mainactivity.MainActivity
import com.kiduyuk.klausk.kiduyutv.data.local.database.DatabaseManager
import com.kiduyuk.klausk.kiduyutv.data.model.Episode
import com.kiduyuk.klausk.kiduyutv.data.model.SeasonDetail
import com.kiduyuk.klausk.kiduyutv.data.model.SkipSegment
import com.kiduyuk.klausk.kiduyutv.data.model.SkipSegmentQuality
import com.kiduyuk.klausk.kiduyutv.data.model.SkipSegmentType
import com.kiduyuk.klausk.kiduyutv.data.model.SkipSegments
import com.kiduyuk.klausk.kiduyutv.data.model.SkipSegmentsResponse
import com.kiduyuk.klausk.kiduyutv.data.repository.TmdbRepository
import com.kiduyuk.klausk.kiduyutv.databinding.ActivityDirectStreamBinding
import com.kiduyuk.klausk.kiduyutv.ui.player.cloudflareBypass.CloudflareBypassActivity
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.api.HttpCookieStore
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.api.OpenSubtitlesClient
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.api.ProvidersApi
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.api.ProvidersBackendUnavailableException
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.api.SubdlSubtitleClient
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.model.StreamItem
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.model.StreamSegment
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.model.SubtitleItem
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.model.shouldHideFromStreamPicker
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.playback.MegaPlaybackToken
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.playback.PlayerEngine
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.playback.StreamCatalog
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.playback.StreamProviderChoice
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.playback.StreamResolver
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.playback.StreamSelectionDialog
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.playback.StreamValidator
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.playback.TrackSelectionDialog
import com.kiduyuk.klausk.kiduyutv.ui.player.webviewsniffer.SniffedSubtitle
import com.kiduyuk.klausk.kiduyutv.util.AdEligibility
import com.kiduyuk.klausk.kiduyutv.util.AuthManager
import com.kiduyuk.klausk.kiduyutv.util.FirebaseManager
import com.kiduyuk.klausk.kiduyutv.util.QuitDialog
import com.kiduyuk.klausk.kiduyutv.util.SettingsManager
import com.kiduyuk.klausk.kiduyutv.util.UnityAdManager
import com.kiduyuk.klausk.kiduyutv.util.UrlUtils
import com.skydoves.balloon.ArrowPositionRules
import com.skydoves.balloon.Balloon
import com.skydoves.balloon.BalloonAnimation
import com.skydoves.balloon.BalloonSizeSpec
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject

/**
 * TV-first native player for streams returned by the kiduyuTv_providers
 * (TMDB-Embed-API) server. Replaces the previous WebView-based
 * implementation: no JS injection, no ad blocker, no provider host
 * allowlist.
 *
 * Flow:
 *   1. Read the title metadata from Intent extras (type, tmdbId,
 *      season/episode, provider).
 *   2. Call [ProvidersApi.streams] via [StreamResolver] to fetch every
 *      available stream.
 *   3. Pick the highest-ranked stream (or fall back to the first) and
 *      hand it to [PlayerEngine.play].
 *   4. Map D-pad keys to native player actions: left/right ramp-seek,
 *      center play/pause, back to finish.
 */
@UnstableApi
class DirectStreamActivity : AppCompatActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocale.wrap(newBase))
    }

    private lateinit var binding: ActivityDirectStreamBinding
    private lateinit var engine: PlayerEngine
    private lateinit var resolver: StreamResolver

    private var streamJob: Job? = null
    private val providerFetchControlVisibility = LinkedHashMap<View, Int>()
    private var trackDialog: TrackSelectionDialog? = null
    private var streamDialog: StreamSelectionDialog? = null
    private var subtitleDialog: AlertDialog? = null
    private var noStreamsDialog: AlertDialog? = null
    private var backendDownDialog: AlertDialog? = null
    private var quitDialog: QuitDialog? = null
    private var cloudflareDialog: AlertDialog? = null
    private var playbackErrorDialog: AlertDialog? = null
    private var streamAdPromptDialog: AlertDialog? = null
    private var adLoadingDialog: AlertDialog? = null
    private var adFailureDialog: AlertDialog? = null
    private val playerTooltips = mutableMapOf<View, Balloon>()
    private var activePlayerTooltip: Balloon? = null
    private var cloudflareProbeJob: Job? = null
    private var subtitleJob: Job? = null
    private var availableStreams: List<StreamItem> = emptyList()
    private var activeStream: StreamItem? = null
    /** Providers that completed without returning a playable stream. */
    private val providersWithoutStreams = linkedSetOf<String>()
    /** Tracks supplied by the currently selected provider stream. */
    private var providerSubtitles: List<SubtitleItem> = emptyList()
    /** Tracks explicitly added by the viewer, such as a downloaded SubDL file. */
    private var supplementalSubtitles: List<SubtitleItem> = emptyList()
    private val activeSubtitles: List<SubtitleItem>
        get() = (supplementalSubtitles + providerSubtitles).distinctBy { it.url }
    private data class SubtitleChoice(
        val label: String,
        val download: suspend () -> SubtitleItem
    )
    private val uiHandler = Handler(Looper.getMainLooper())
    private var controlsLockedVisible = false
    private var userSeeking = false
    private var remoteSeekInProgress = false
    private var resizeModeIndex = 0
    private var muted = false
    private var currentMediaType = TYPE_MOVIE
    private var currentTmdbId = 0
    private var currentSeason: Int? = null
    private var currentEpisode: Int? = null
    private var currentTitle: String = ""
    private var currentOverview: String? = null
    private var currentPosterPath: String? = null
    private var currentBackdropPath: String? = null
    private var currentVoteAverage: Double = 0.0
    private var currentReleaseDate: String? = null
    private var currentProvider: StreamProviderChoice = StreamCatalog.default
    private var configuredDirectProviderIsSet = false
    private var currentImdbId: String? = null
    private var skipData: SkipSegmentsResponse? = null
    /** Opening/ending intervals embedded in the active anime provider stream. */
    private var providerSkipSegments: SkipSegments? = null
    private var shownSkipType: SkipSegmentType? = null
    // Track which content the skipData corresponds to so we don't clear
    // the UI when a transient fetch failure happens while switching
    // streams for the same title.
    private var skipLoadedForImdbId: String? = null
    private var skipLoadedForTmdbId: Int? = null
    // Remember which segment we've already auto-skipped to avoid repeats
    private var autoSkippedSegmentStartMs: Long? = null
    private lateinit var settingsManager: com.kiduyuk.klausk.kiduyutv.util.SettingsManager
    private lateinit var directStreamEndpoint: String
    private val repository = TmdbRepository()
    private var pendingStartPositionMs = 0L
    private var pendingReadySeekPositionMs = 0L
    private var handlingPlaybackError = false
    private var lastPlaybackHttpError: Int? = null
    private var isPlaybackBuffering = false
    private var restartingForReload = false
    private var watchHistoryReady = false
    private val controlsClock = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
    private val controlsTime = SimpleDateFormat("h:mm a", Locale.getDefault())

    /**
     * Stream that the most recent 403 dialog was offered for. Held so the
     * [cloudflareBypassLauncher] callback knows which stream to retry after
     * the CloudflareBypassActivity reports success.
     */
    private var pendingCloudflareStream: StreamItem? = null

    /**
     * Position (in ms) the user was at when the 403 was detected. The retry
     * after a successful Cloudflare bypass resumes from the same point.
     */
    private var pendingCloudflareResumeMs: Long = 0L
    private var isClearingCookiesForCloudflareBypass = false
    /** DahmerMovies URLs already resolved to a final download URL this session. */
    private val resolvedDahmerMoviesUrls = mutableSetOf<String>()
    private var lastLoadSignature: String? = null
    private var lastStreamPlaybackKey: String? = null
    private var lastFocusChainSignature: String? = null
    // Cached runtime (in milliseconds) for the currently loaded TV episode,
    // populated from TMDB's `tv/{tv_id}/season/{season}/episode/{episode}`
    // endpoint. Used only to keep the seek-bar UI informative while the
    // underlying player is still preparing; SkipDB requests use player.duration.
    private var cachedEpisodeDurationMs: Long? = null
    private var episodeDurationFetchJob: Job? = null
    private var skipSegmentsFetchJob: Job? = null
    private var autoSkipCountdownJob: Job? = null
    private var currentAutoSkipSegment: SkipSegment? = null
    private var nextEpisodeCountdownJob: Job? = null
    private var nextEpisodeCountdownKey: String? = null
    private var nextEpisodeCountdownTriggeredKey: String? = null
    private var nextEpisodePreloadJob: Job? = null
    private var preloadedNextEpisode: PreloadedEpisode? = null

    // --- Episodes side panel ------------------------------------------
    private lateinit var episodeAdapter: EpisodeAdapter
    private var isEpisodesPanelOpen = false
    private var episodeFetchJob: Job? = null
    private var autoAdvanceJob: Job? = null

    private data class PreloadedEpisode(
        val season: Int,
        val episode: Int,
        val streams: List<StreamItem>
    )
    private var cachedSeasonDetail: SeasonDetail? = null
    private var cachedSeasonFor: Int? = null   // which season is in the cache

    /**
     * Receives the result from [CloudflareBypassActivity]. When the user
     * returns with `RESULT_OK` we re-issue playback of the stream that was
     * blocked; the new `cf_clearance` cookie is automatically picked up by
     * [PlayerEngine] via [CloudflareBypassActivity.loadCookies].
     */
    private val cloudflareBypassLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (isFinishing || isDestroyed) return@registerForActivityResult
        val stream = pendingCloudflareStream
        pendingCloudflareStream = null
        val resumeMs = pendingCloudflareResumeMs
        pendingCloudflareResumeMs = 0L
        if (stream == null) {
            Log.w(TAG, "CloudflareBypass returned but no pending stream to retry")
            return@registerForActivityResult
        }
        if (result.resultCode != RESULT_OK) {
            Log.i(
                TAG,
                "CloudflareBypass cancelled by user; keeping stream selection open"
            )
            showStatus(
                getString(R.string.playback_failed_try_another_stream),
                retry = true
            )
            return@registerForActivityResult
        }
        val domain = result.data?.getStringExtra(CloudflareBypassActivity.EXTRA_DOMAIN)
        val captureHeadersOnly = isGoogleusercontentHost(stream.url)
        Log.i(
            TAG,
            "CloudflareBypass solved; domain=$domain stream=${stream.provider} ${stream.quality} " +
                "url=${stream.url} captureHeadersOnly=$captureHeadersOnly"
        )
        Toast.makeText(
            this,
            R.string.cloudflare_bypass_retried,
            Toast.LENGTH_SHORT
        ).show()
        // Keep the current activity alive so availableStreams, the selected
        // stream, subtitles, and playback state are all retained. Use the
        // final URL reached by the WebView (for DahmerMovies this is the
        // cfok-122.workers.dev download URL), and carry the solved cookie on
        // this exact retry instead of recreating and fetching streams again.
        val finalUrl = if (captureHeadersOnly) {
            // Googleusercontent URLs are already signed media URLs. The
            // WebView is used only to collect the headers needed by Media3;
            // never replace the original URL with a WebView navigation URL.
            stream.url
        } else {
            result.data?.getStringExtra(CloudflareBypassActivity.EXTRA_URL)
                ?.takeIf { it.startsWith("http://", ignoreCase = true) || it.startsWith("https://", ignoreCase = true) }
                ?: stream.url
        }
        val capturedHeaders = linkedMapOf<String, String>()
        result.data?.getStringExtra(CloudflareBypassActivity.EXTRA_HEADERS)
            ?.takeIf { it.isNotBlank() }
            ?.let { rawHeaders ->
                runCatching {
                    val json = JSONObject(rawHeaders)
                    json.keys().forEach { key ->
                        json.optString(key)
                            .takeIf { it.isNotBlank() }
                            ?.let { value -> capturedHeaders[key] = value }
                    }
                }.onFailure { error ->
                    Log.w(TAG, "Could not parse captured Cloudflare download headers", error)
                }
            }
        val retryHeaders = if (capturedHeaders.isNotEmpty()) {
            capturedHeaders
        } else {
            stream.headers.toMutableMap()
        }.apply {
            if (captureHeadersOnly) {
                keys.removeAll { headerName ->
                    headerName.equals("Connection", ignoreCase = true) ||
                        headerName.equals("Host", ignoreCase = true) ||
                        headerName.equals("Content-Length", ignoreCase = true) ||
                        headerName.equals("Range", ignoreCase = true)
                }
            }
        }
        val retryStream = stream.copy(
            url = finalUrl,
            headers = retryHeaders
        )
        if (stream.provider.equals("DahmerMovies", ignoreCase = true)) {
            resolvedDahmerMoviesUrls += finalUrl
            Log.i(TAG, "Marked DahmerMovies URL as resolved for this session")
        }
        Log.i(TAG, "Retrying playback with final Cloudflare URL=$finalUrl")
        // Replace the gated entry as well as the active stream so opening the
        // stream selector later reuses the resolved worker download URL.
        availableStreams = availableStreams.map { candidate ->
            if (candidate.streamId == stream.streamId) retryStream else candidate
        }
        streamDialog?.updateStreams(
            availableStreams,
            activeIndex = streamSelectionIndex(retryStream)
        )
        activeStream = retryStream
        lastStreamPlaybackKey = null
        engine.player.stop()
        handlingPlaybackError = false
        startStreamPlayback(
            retryStream,
            resumeMs,
            skipDahmerMoviesBypass = true,
            skipGoogleusercontentHeaderCapture = captureHeadersOnly
        )
    }

    private val watchProgressTick = object : Runnable {
        override fun run() {
            persistWatchProgress()
            uiHandler.postDelayed(this, WATCH_PROGRESS_INTERVAL_MS)
        }
    }

    private val skipOverlayTick = object : Runnable {
        override fun run() {
            updateSkipButton()
            uiHandler.postDelayed(this, 250L)
        }
    }

    private val progressTick = object : Runnable {
        override fun run() {
            if (::engine.isInitialized) {
                val duration = engine.player.duration.takeIf { it > 0 } ?: 0L
                val currentPosition = engine.player.currentPosition.coerceAtLeast(0L)
                binding.seekBar.setDurationMs(duration)
                if (!userSeeking) {
                    binding.seekBar.setPositionMs(currentPosition)
                    binding.tvCurrentTime.text = formatPlaybackTime(currentPosition)
                }
                binding.tvTotalTime.text = formatPlaybackTime(duration)
                binding.seekBar.secondaryProgress =
                    if (duration > 0) {
                        ((engine.player.bufferedPosition.coerceAtMost(duration) * 1000L) / duration).toInt()
                    } else {
                        0
                    }
                maybePreloadNextEpisode(duration, currentPosition)
                maybeStartNextEpisodeCountdown(duration, currentPosition)
                binding.btnPlayPause.setIconResource(
                    if (engine.player.isPlaying) R.drawable.ic_pause else R.drawable.ic_play
                )
            }
            val now = Date()
            binding.tvDate.text = controlsClock.format(now)
            binding.tvTime.text = controlsTime.format(now)
            uiHandler.postDelayed(this, 1_000)
        }
    }

    /**
     * Starts fetching the next episode's provider streams once the current
     * episode enters its final five minutes. The player is not touched while
     * this runs; only the provider response is cached for the end transition.
     */
    private fun maybePreloadNextEpisode(durationMs: Long, positionMs: Long) {
        if (currentMediaType != TYPE_SERIES || currentTmdbId <= 0) return
        val season = currentSeason ?: return
        val episode = currentEpisode ?: return
        val effectiveDuration = durationMs.takeIf { it > 0L } ?: cachedEpisodeDurationMs ?: return
        val remainingMs = effectiveDuration - positionMs
        if (remainingMs !in 1L..NEXT_EPISODE_PRELOAD_WINDOW_MS) return

        val nextEpisode = episode + 1
        val cached = preloadedNextEpisode
        if (cached?.season == season && cached.episode == nextEpisode) return
        if (nextEpisodePreloadJob?.isActive == true) return

        Log.i(
            PROVIDER_TAG,
            "Preloading next episode streams for S${season}E$nextEpisode " +
                "remainingMs=$remainingMs"
        )
        nextEpisodePreloadJob = lifecycleScope.launch {
            val result = runCatching {
                resolver.load(
                    type = TYPE_SERIES,
                    tmdbId = currentTmdbId,
                    season = season,
                    episode = nextEpisode,
                    provider = currentProvider,
                    endpoint = directStreamEndpoint
                )
            }
            if (season != currentSeason || episode != currentEpisode) return@launch
            result.onSuccess { streams ->
                if (streams.isNotEmpty()) {
                    preloadedNextEpisode = PreloadedEpisode(season, nextEpisode, streams)
                    Log.i(
                        PROVIDER_TAG,
                        "Preloaded ${streams.size} streams for S${season}E$nextEpisode"
                    )
                } else {
                    Log.w(PROVIDER_TAG, "Next episode S${season}E$nextEpisode returned no streams")
                }
            }.onFailure { error ->
                Log.w(
                    PROVIDER_TAG,
                    "Could not preload next episode S${season}E$nextEpisode: ${error.message}"
                )
            }
        }
    }

    /**
     * Starts the automatic next-episode countdown during the final 90 seconds
     * of a TV episode. It uses the existing countdown TextView, but keeps a
     * separate Job and episode key so it cannot continue after an episode
     * switch or a seek away from the end of the episode.
     */
    private fun maybeStartNextEpisodeCountdown(durationMs: Long, positionMs: Long) {
        if (currentMediaType != TYPE_SERIES || currentTmdbId <= 0) {
            cancelNextEpisodeCountdown()
            return
        }
        val effectiveDuration = durationMs.takeIf { it > 0L }
            ?: cachedEpisodeDurationMs
            ?: run {
                cancelNextEpisodeCountdown()
                return
            }
        val remainingMs = effectiveDuration - positionMs
        val episodeKey = "$currentTmdbId|${currentSeason ?: 0}|${currentEpisode ?: 0}"
        if (
            !engine.player.isPlaying ||
            remainingMs !in 1L..NEXT_EPISODE_COUNTDOWN_TRIGGER_MS ||
            nextEpisodeCountdownTriggeredKey == episodeKey
        ) {
            cancelNextEpisodeCountdown()
            return
        }
        if (
            nextEpisodeCountdownJob?.isActive == true &&
            nextEpisodeCountdownKey == episodeKey
        ) {
            return
        }

        cancelNextEpisodeCountdown()
        // The episode transition prompt takes priority over an intro/outro
        // prompt because it is tied to an imminent source replacement.
        cancelAutoSkipCountdown()
        nextEpisodeCountdownKey = episodeKey
        nextEpisodeCountdownJob = lifecycleScope.launch {
            try {
                binding.tvAutoSkipCountdown.visibility = View.VISIBLE
                for (seconds in NEXT_EPISODE_COUNTDOWN_SECONDS downTo 1) {
                    if (
                        nextEpisodeCountdownKey != episodeKey ||
                        !engine.player.isPlaying ||
                        isFinishing ||
                        isDestroyed
                    ) {
                        return@launch
                    }
                    binding.tvAutoSkipCountdown.text =
                        "Starting next episode in $seconds..."
                    delay(1_000L)
                }
                if (
                    nextEpisodeCountdownKey == episodeKey &&
                    engine.player.isPlaying &&
                    currentMediaType == TYPE_SERIES
                ) {
                    Log.i(
                        PROVIDER_TAG,
                        "Next-episode countdown finished for $episodeKey; loading next episode"
                    )
                    nextEpisodeCountdownTriggeredKey = episodeKey
                    nextEpisodeCountdownJob = null
                    nextEpisodeCountdownKey = null
                    binding.tvAutoSkipCountdown.visibility = View.GONE
                    loadNextEpisodeOrSeason()
                }
            } finally {
                if (nextEpisodeCountdownKey == episodeKey) {
                    nextEpisodeCountdownJob = null
                    nextEpisodeCountdownKey = null
                    if (autoSkipCountdownJob?.isActive != true) {
                        binding.tvAutoSkipCountdown.visibility = View.GONE
                    }
                }
            }
        }
    }

    private fun cancelNextEpisodeCountdown() {
        nextEpisodeCountdownJob?.cancel()
        nextEpisodeCountdownJob = null
        nextEpisodeCountdownKey = null
        if (autoSkipCountdownJob?.isActive != true) {
            binding.tvAutoSkipCountdown.visibility = View.GONE
        }
    }

    // D-pad left/right ramp seeking: 30s on press, repeating every 600ms
    // and ramping up to 60s after 5 seconds of holding.
    private var skipDirection = 0
    private var skipHoldStart = 0L
    private val skipRampTick = object : Runnable {
        override fun run() {
            if (skipDirection == 0) return
            val held = System.currentTimeMillis() - skipHoldStart
            val progress = (held.toFloat() / SKIP_RAMP_DURATION_MS).coerceIn(0f, 1f)
            val seconds = (SKIP_SEC_MIN +
                (SKIP_SEC_MAX - SKIP_SEC_MIN) * progress).toInt()
            val deltaMs = (if (skipDirection < 0) -seconds else seconds) * 1000L
            engine.seekBy(deltaMs)
            uiHandler.postDelayed(this, SKIP_REPEAT_MS)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        settingsManager = com.kiduyuk.klausk.kiduyutv.util.SettingsManager(this)
        directStreamEndpoint = settingsManager.getDirectStreamEndpoint()
        Log.i(TAG, "Player activity created")
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        binding = ActivityDirectStreamBinding.inflate(layoutInflater)
        setContentView(binding.root)
        Glide.with(this)
            .load(normalizeArtworkUrl(intent.getStringExtra(EXTRA_BACKDROP_URL)))
            .into(binding.loadingBackdrop)
        showLoadingArtwork()

        currentMediaType = intent.getStringExtra(EXTRA_TYPE)
            ?: if (intent.getBooleanExtra(EXTRA_IS_TV, false)) TYPE_SERIES else TYPE_MOVIE
        currentTmdbId = intent.getIntExtra(EXTRA_TMDB_ID, 0)
        currentSeason = intent.getIntExtra(EXTRA_SEASON, -1).takeIf { it > 0 }
        currentEpisode = intent.getIntExtra(EXTRA_EPISODE, -1).takeIf { it > 0 }
        currentTitle = intent.getStringExtra(EXTRA_TITLE).orEmpty()
        currentOverview = intent.getStringExtra(EXTRA_OVERVIEW)
        currentPosterPath = intent.getStringExtra(EXTRA_POSTER_PATH)
        currentBackdropPath = intent.getStringExtra(EXTRA_BACKDROP_URL)
        currentVoteAverage = intent.getDoubleExtra(EXTRA_VOTE_AVERAGE, 0.0)
        currentReleaseDate = intent.getStringExtra(EXTRA_RELEASE_DATE)
        val requestedProvider = intent.getStringExtra(EXTRA_PROVIDER)
        val configuredDirectProvider = settingsManager.getDefaultDirectStreamProvider()
        val configuredProviderIsSet = configuredDirectProvider.isNotBlank() &&
            !configuredDirectProvider.equals(SettingsManager.AUTO, ignoreCase = true) &&
            !configuredDirectProvider.equals("All Providers", ignoreCase = true)
        val requestedProviderValue = requestedProvider?.takeIf {
            it.isNotBlank() &&
                !it.equals(SettingsManager.AUTO, ignoreCase = true) &&
                !it.equals("All Providers", ignoreCase = true)
        }
        // A saved direct-stream provider is the user's explicit default and
        // must be used before fetching streams. The intent provider remains a
        // fallback for launches where no default has been configured.
        val providerForPlayback = if (configuredProviderIsSet) {
            configuredDirectProvider
        } else {
            requestedProviderValue
        }
        configuredDirectProviderIsSet = configuredProviderIsSet
        currentProvider = StreamCatalog.resolve(providerForPlayback)
        Log.i(
            PROVIDER_TAG,
            "Direct provider selection requested=${requestedProvider ?: "<none>"} " +
                "configured=${configuredDirectProvider} " +
                "selected=${currentProvider.key.ifEmpty { "<aggregate>" }}"
        )
        currentImdbId = intent.getStringExtra(EXTRA_IMDB_ID)?.takeIf { it.isNotBlank() }
        updatePlayerTitle()

        Log.i(
            PROVIDER_TAG,
            "Player opened type=$currentMediaType tmdbId=$currentTmdbId " +
                "season=${currentSeason ?: "-"} episode=${currentEpisode ?: "-"} " +
                "provider=${currentProvider.displayName} key=${currentProvider.key.ifEmpty { "<aggregate>" }}"
        )

        if (currentTmdbId <= 0) {
            Toast.makeText(this, R.string.playback_link_unavailable, Toast.LENGTH_LONG).show()
            finish()
            return
        }

        resolver = StreamResolver()
        engine = PlayerEngine(this).apply {
            onHttpError = { statusCode -> lastPlaybackHttpError = statusCode }
            onError = { code -> handlePlaybackError(code, lastPlaybackHttpError) }
            onPlaybackStateChanged = { state ->
                when (state) {
                    Player.STATE_BUFFERING -> {
                        isPlaybackBuffering = true
                        showLoadingArtwork()
                        showBufferingOverlay()
                        binding.playerStatus.visibility = View.GONE
                        binding.btnPlayPause.visibility = View.GONE
                    }
                    Player.STATE_READY -> {
                        isPlaybackBuffering = false
                        hideBufferingOverlay()
                        binding.btnPlayPause.visibility = View.VISIBLE
                        binding.playerStatus.visibility = View.GONE
                        loadSkipSegments()
                        applyPendingReadySeek()
                        startWatchProgressUpdates()
                    }
                    Player.STATE_ENDED -> {
                        cancelNextEpisodeCountdown()
                        isPlaybackBuffering = false
                        hideBufferingOverlay()
                        binding.btnPlayPause.visibility = View.VISIBLE
                        stopWatchProgressUpdates()
                        binding.playerStatus.visibility = View.GONE
                        if (currentMediaType == TYPE_SERIES && currentEpisode != null) {
                            Log.i(
                                TAG,
                                "Episode playback ended; loading the next episode automatically"
                            )
                            showLoadingArtwork()
                            showStatus(getString(R.string.directstream_activity_loading_next_episode), retry = false)
                            loadAdjacentEpisode(1)
                        } else {
                            persistWatchProgress()
                        }
                    }
                    // Preserve "Loading streams" and retry messages while
                    // Media3 is idle; IDLE does not mean the request failed.
                    Player.STATE_IDLE -> Unit
                }
            }
            onIsPlayingChanged = { isPlaying ->
                if (isPlaying) {
                    isPlaybackBuffering = false
                    hideBufferingOverlay()
                    binding.btnPlayPause.visibility = View.VISIBLE
                    binding.playerStatus.visibility = View.GONE
                    hideLoadingArtwork()
                    markActiveStreamPlayable()
                }
            }
            onTracksChanged = { tracks ->
                updateTracksButton(tracks)
                trackDialog?.updateCurrentTracks(tracks)
            }
        }
        binding.playerView.player = engine.player
        binding.playerView.subtitleView?.apply {
            visibility = View.VISIBLE
            setApplyEmbeddedStyles(true)
            setApplyEmbeddedFontSizes(true)
        }
        // The Media3 default settings cog is left in place: in Media3 1.4.1
        // the PlayerView has no public setShowSettingsButton (it was added
        // in a later release). Our custom Tracks button (btnPlayerTracks) is
        // in a different visual position — top-right of the activity
        // chrome vs top-right of the in-player control bar — so the two
        // don't overlap. The subtitle button is hidden via the layout's
        // app:show_subtitle_button="false" because we don't render
        // subtitle tracks via the Media3 overlay.
        binding.btnPlayerBack.setOnClickListener { showExitConfirmationDialog() }
        binding.btnPlayerSettings.setOnClickListener { openSettings() }
        binding.btnSkipSegment.setOnClickListener { onSkipClicked() }
        binding.btnPlayerTracks.setOnClickListener { showTrackDialog() }
        binding.btnPlayerStreams.setOnClickListener { showStreamDialog() }
        binding.btnReloadStreams.setOnClickListener { reloadCurrentMediaStreams() }
        binding.btnPlayerSubtitles.setOnClickListener { searchExternalSubtitles() }
        binding.playerView.setOnClickListener { showControls() }
        binding.overlayControls.setOnClickListener { showControls() }
        binding.btnRewind.setOnClickListener { engine.seekBy(-30_000L); showControls() }
        binding.btnForward.setOnClickListener { engine.seekBy(30_000L); showControls() }
        binding.btnPlayPause.setOnClickListener {
            if (engine.player.isPlaying) engine.pause() else engine.resume()
            showControls()
        }
        binding.btnFill.setOnClickListener {
            resizeModeIndex = (resizeModeIndex + 1) % resizeModes.size
            applyResizeMode()
            showControls()
        }
        binding.btnVolume.setOnClickListener {
            muted = !muted
            engine.player.volume = if (muted) 0f else 1f
            binding.btnVolume.setIconResource(if (muted) R.drawable.ic_vol_mute else R.drawable.ic_vol)
            showControls()
        }
        binding.btnPreviousEpisode.setOnClickListener { loadAdjacentEpisode(-1) }
        binding.btnNextEpisode.setOnClickListener { loadAdjacentEpisode(1) }
        updateEpisodeButtons()

        // ── Episodes side panel ────────────────────────────────────────────
        episodeAdapter = EpisodeAdapter { episode -> onEpisodeSelected(episode) }
        binding.rvEpisodes.layoutManager = LinearLayoutManager(this)
        binding.rvEpisodes.adapter = episodeAdapter
        episodeAdapter.setCurrentlyPlaying(currentEpisode)

        binding.btnEpisodes.setOnClickListener { toggleEpisodesPanel() }
        binding.btnCloseEpisodesPanel.setOnClickListener { closeEpisodesPanel() }
        binding.episodesPanelScrim.setOnClickListener { closeEpisodesPanel() }
        installPlayerControlTooltips()

        // Pre-position the panel off-screen; openEpisodesPanel() will animate it in.
        binding.episodesPanelContainer.translationX = -binding.episodesPanelContainer.width.toFloat()
        binding.episodesPanelContainer.visibility = View.GONE

        binding.seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (!fromUser) return
                val duration = engine.player.duration
                if (duration > 0L) {
                    binding.tvCurrentTime.text =
                        formatPlaybackTime((duration * progress) / 1000L)
                }
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {
                binding.seekBar.setDurationMs(engine.player.duration)
                userSeeking = true
                controlsLockedVisible = true
            }
            override fun onStopTrackingTouch(seekBar: SeekBar?) {
                val duration = engine.player.duration
                if (duration > 0L) {
                    engine.player.seekTo(binding.seekBar.getPositionMsFromProgress())
                }
                userSeeking = false
                controlsLockedVisible = false
                showControls()
            }
        })
        binding.seekBar.setOnKeyListener { _, keyCode, event ->
            when (keyCode) {
                KeyEvent.KEYCODE_DPAD_LEFT -> handleSeekBarRemoteKey(event, -1)
                KeyEvent.KEYCODE_DPAD_RIGHT -> handleSeekBarRemoteKey(event, 1)
                else -> false
            }
        }
        binding.seekBar.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) completeRemoteSeek()
        }
        updateBottomFocusChain()
        showControls()
        uiHandler.post(progressTick)
        uiHandler.post(skipOverlayTick)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (isEpisodesPanelOpen) {
                    closeEpisodesPanel()
                    return
                }
                showExitConfirmationDialog()
            }
        })

        // Start the TMDB episode-runtime lookup for series content so the
        // canonical duration is ready by the time `loadSkipSegments` runs
        // (or as soon as the player reports its first duration).
        fetchEpisodeDurationFromTmdb()

        startInitialPlayback()
    }

    /** Gates initial playback before showing any provider warning or starting stream resolution. */
    private fun startInitialPlayback() {
        if (settingsManager.shouldShowDirectStreamAdPrompt()) {
            showStreamAdPrompt(::continueInitialPlayback)
        } else {
            continueInitialPlayback()
        }
    }

    private fun showStreamAdPrompt(onContinue: () -> Unit) {
        if (isFinishing || isDestroyed || streamAdPromptDialog?.isShowing == true) return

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
            dialog.getButton(AlertDialog.BUTTON_POSITIVE)?.requestFocus()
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
            val deadline = SystemClock.uptimeMillis() + UNITY_AD_LOAD_TIMEOUT_MS
            val poll = object : Runnable {
                override fun run() {
                    if (terminal.get()) return
                    if (isFinishing || isDestroyed ||
                        !AdEligibility.canRequestSecondaryAds(this@DirectStreamActivity)
                    ) {
                        finish(false)
                        return
                    }
                    if (isReady()) {
                        onReady()
                    } else if (SystemClock.uptimeMillis() >= deadline) {
                        onTimeout()
                    } else {
                        uiHandler.postDelayed(this, UNITY_AD_LOAD_POLL_MS)
                    }
                }
            }
            uiHandler.post(poll)
        }

        fun tryUnityInterstitial() {
            if (terminal.get()) return
            if (isFinishing || isDestroyed ||
                !AdEligibility.canRequestSecondaryAds(this)
            ) {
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
        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle(getString(R.string.directstream_activity_ad_failed))
            .setMessage(getString(R.string.directstream_activity_the_unity_rewarded_and_interstitial_ads))
            .setCancelable(false)
            .setPositiveButton(getString(R.string.player_activity_continue)) { currentDialog, _ ->
                if (adFailureDialog === currentDialog) adFailureDialog = null
                currentDialog.dismiss()
                onContinue()
            }
            .create()
        adFailureDialog = dialog
        dialog.setOnDismissListener {
            if (adFailureDialog === dialog) adFailureDialog = null
        }
        dialog.show()
    }

    private fun continueInitialPlayback() {
        val sniffedUrl = intent.getStringExtra(EXTRA_SNIFFED_URL)
        if (sniffedUrl.isNullOrBlank() && DirectStreamProviderWarning.showIfNeeded(
                activity = this,
                intent = intent,
                onContinue = ::checkAndAddToWatchHistory
            )
        ) {
            return
        }
        checkAndAddToWatchHistory()
    }

    private fun playSniffedStream(url: String) {
        val headers = linkedMapOf<String, String>()
        intent.getStringExtra(EXTRA_SNIFFED_HEADERS)?.let { encoded ->
            runCatching {
                val json = JSONObject(encoded)
                json.keys().forEach { key ->
                    json.optString(key).takeIf { it.isNotBlank() }?.let { headers[key] = it }
                }
            }.onFailure { Log.w(TAG, "Could not parse sniffed request headers", it) }
        }
        intent.getStringExtra(EXTRA_SNIFFED_COOKIE)
            ?.takeIf { it.isNotBlank() && headers.keys.none { key -> key.equals("Cookie", true) } }
            ?.let { headers["Cookie"] = it }

        val normalizedUrl = UrlUtils.normalize(url)
        val isHlsUrl = normalizedUrl.lowercase().let {
            it.contains(".m3u8") ||
                it.contains("/m3u8-proxy") ||
                it.contains("/m3u8_proxy")
        }
        val isGoogleusercontentUrl = isGoogleusercontentHost(normalizedUrl)
        val stream = StreamItem(
            name = "Web Sniffer",
            title = intent.getStringExtra(EXTRA_TITLE).orEmpty().ifBlank { "Captured WebView stream" },
            url = normalizedUrl,
            quality = "Auto",
            provider = "WebSniffer",
            // The URL is authoritative for sniffed HLS captures. This prevents
            // a stale/misreported WebView MIME value such as text/vtt from
            // sending the manifest through the subtitle decoder.
            type = if (isHlsUrl) "hls" else intent.getStringExtra(EXTRA_SNIFFED_TYPE).orEmpty(),
            mimeType = when {
                isHlsUrl -> "application/vnd.apple.mpegurl"
                isGoogleusercontentUrl -> "video/x-matroska"
                else -> intent.getStringExtra(EXTRA_SNIFFED_MIME_TYPE).orEmpty()
            },
            headers = headers
        )
        availableStreams = listOf(stream)
        activeStream = stream
        providerSubtitles = parseSniffedSubtitles().filterNot { subtitle ->
            val subtitleUrl = subtitle.url.trim()
            subtitleUrl.equals(normalizedUrl, ignoreCase = true) ||
                subtitleUrl.lowercase().let {
                    it.contains(".m3u8") ||
                        it.contains("/m3u8-proxy") ||
                        it.contains("/m3u8_proxy")
                }
        }
        // A non-zero seek while Media3 is still resolving a sniffed video's
        // external subtitle timelines can trigger ERROR_CODE_FAILED_RUNTIME_CHECK.
        // Prepare the merged source first, then restore progress at STATE_READY.
        pendingReadySeekPositionMs = consumePendingStartPosition()
        engine.play(stream, 0L, activeSubtitles)
    }

    private fun parseSniffedSubtitles(): List<SubtitleItem> {
        val encoded = intent.getStringExtra(EXTRA_SNIFFED_SUBTITLES) ?: return emptyList()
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
                            url = UrlUtils.normalize(url),
                            mimeType = mimeType,
                            label = getString(R.string.subtitle_track_index, index + 1),
                            headers = headers
                        )
                    )
                }
            }
        }.onFailure {
            Log.w(TAG, "Could not parse sniffed subtitles", it)
        }.getOrDefault(emptyList())
    }

    @OptIn(androidx.media3.common.util.UnstableApi::class)
    @UnstableApi
    private fun applyResizeMode() {
        val mode = resizeModes[resizeModeIndex]
        binding.playerView.resizeMode = mode.resizeMode
        // Some decoders update the SurfaceView dimensions independently
        // after reporting a new video size. Explicitly relayout both levels
        // so the selected mode also takes effect for those streams.
        binding.playerView.requestLayout()
        binding.playerView.videoSurfaceView?.apply {
            requestLayout()
            invalidate()
        }
        Toast.makeText(this, mode.label, Toast.LENGTH_SHORT).show()
        Log.i(TAG, "Player resize mode changed to ${getString(mode.label)}")
    }

    private fun formatPlaybackTime(positionMs: Long): String {
        val totalSeconds = positionMs.coerceAtLeast(0L) / 1_000L
        val hours = totalSeconds / 3_600L
        val minutes = (totalSeconds % 3_600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            String.format(Locale.getDefault(), "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
        }
    }

    private fun loadAdjacentEpisode(delta: Int) {
        if (currentMediaType != TYPE_SERIES) return
        if (delta > 0) {
            loadNextEpisodeOrSeason()
            return
        }

        val season = currentSeason ?: return
        val episode = currentEpisode ?: return
        val previousEpisode = episode + delta
        if (previousEpisode >= 1) {
            loadEpisodeInPlace(season, previousEpisode, delta)
        } else {
            loadPreviousEpisodeOrSeason()
        }
    }

    /**
     * Loads the last available episode from the nearest earlier season when
     * the current episode is the first episode of its season.
     */
    private fun loadPreviousEpisodeOrSeason() {
        val season = currentSeason ?: return
        autoAdvanceJob?.cancel()
        autoAdvanceJob = lifecycleScope.launch {
            val tvShowDetail = withContext(Dispatchers.IO) {
                repository.getTvShowDetail(currentTmdbId).getOrNull()
            }
            val configuredSeasonNumbers = tvShowDetail
                ?.seasons
                ?.asSequence()
                ?.map { it.seasonNumber }
                ?.filter { it in 1 until season }
                ?.sortedDescending()
                ?.toList()
                .orEmpty()
            val seasonNumbers = if (configuredSeasonNumbers.isNotEmpty()) {
                configuredSeasonNumbers
            } else {
                (season - 1 downTo 1).toList()
            }

            for (candidateSeason in seasonNumbers) {
                val detail = withContext(Dispatchers.IO) {
                    repository.getSeasonDetail(currentTmdbId, candidateSeason).getOrNull()
                }
                val lastEpisode = detail
                    ?.episodes
                    ?.filter { it.episodeNumber > 0 }
                    ?.maxByOrNull { it.episodeNumber }
                if (lastEpisode != null) {
                    cachedSeasonDetail = detail
                    cachedSeasonFor = candidateSeason
                    loadEpisodeInPlace(candidateSeason, lastEpisode.episodeNumber, -1)
                    return@launch
                }
            }

            Log.i(
                PROVIDER_TAG,
                "No previous episode or season found for S${season}E${currentEpisode ?: 0}"
            )
        }
    }

    /**
     * Loads the next episode in the current season. When the current episode
     * is the final episode, the next available season is queried and started
     * from its first episode.
     */
    private fun loadNextEpisodeOrSeason() {
        val season = currentSeason ?: return
        val episode = currentEpisode ?: return
        if (preloadedNextEpisode?.let { it.season == season && it.episode == episode + 1 } == true) {
            Log.i(PROVIDER_TAG, "Using preloaded streams for S${season}E${episode + 1}")
            loadEpisodeInPlace(season, episode + 1, 1)
            return
        }
        // Media3 can report STATE_ENDED again while the replacement source is
        // being resolved. Do not cancel the first lookup and start over.
        if (autoAdvanceJob?.isActive == true) {
            Log.i(
                PROVIDER_TAG,
                "Ignoring duplicate next-episode request for S${season}E${episode}"
            )
            return
        }
        autoAdvanceJob = lifecycleScope.launch {
            try {
                val currentSeasonDetail = if (cachedSeasonFor == season) {
                    cachedSeasonDetail
                } else {
                    withContext(Dispatchers.IO) {
                        repository.getSeasonDetail(currentTmdbId, season).getOrNull()
                    }
                }

                val nextEpisode = currentSeasonDetail
                    ?.episodes
                    ?.filter { it.episodeNumber > episode }
                    ?.minByOrNull { it.episodeNumber }

                if (nextEpisode != null) {
                    cachedSeasonDetail = currentSeasonDetail
                    cachedSeasonFor = season
                    loadEpisodeInPlace(season, nextEpisode.episodeNumber, 1)
                    return@launch
                }

                val tvShowDetail = withContext(Dispatchers.IO) {
                    repository.getTvShowDetail(currentTmdbId).getOrNull()
                }
                val configuredSeasonNumbers = tvShowDetail
                    ?.seasons
                    ?.asSequence()
                    ?.map { it.seasonNumber }
                    ?.filter { it > season }
                    ?.sorted()
                    ?.toList()
                    .orEmpty()
                val seasonNumbers = if (configuredSeasonNumbers.isNotEmpty()) {
                    configuredSeasonNumbers
                } else {
                    val totalSeasons = tvShowDetail?.numberOfSeasons ?: 0
                    if (totalSeasons > season) {
                        (season + 1..totalSeasons).toList()
                    } else {
                        emptyList()
                    }
                }

                var nextSeasonEpisode: Episode? = null
                var nextSeasonNumber: Int? = null
                for (candidateSeason in seasonNumbers) {
                    val detail = withContext(Dispatchers.IO) {
                        repository.getSeasonDetail(currentTmdbId, candidateSeason).getOrNull()
                    }
                    val firstEpisode = detail
                        ?.episodes
                        ?.filter { it.episodeNumber > 0 }
                        ?.minByOrNull { it.episodeNumber }
                    if (firstEpisode != null) {
                        nextSeasonEpisode = firstEpisode
                        nextSeasonNumber = candidateSeason
                        cachedSeasonDetail = detail
                        cachedSeasonFor = candidateSeason
                        break
                    }
                }

                if (nextSeasonEpisode != null && nextSeasonNumber != null) {
                    loadEpisodeInPlace(nextSeasonNumber, nextSeasonEpisode.episodeNumber, 1)
                } else {
                    persistWatchProgress()
                    Log.i(PROVIDER_TAG, "No next episode or season found for S${season}E${episode}")
                    binding.playerStatus.visibility = View.GONE
                    hideLoadingArtwork()
                }
            } finally {
                autoAdvanceJob = null
            }
        }
    }

    private fun loadEpisodeInPlace(season: Int, episode: Int, delta: Int) {
        cancelNextEpisodeCountdown()
        // Save the episode being left before changing the identity fields used
        // by persistence. The old reset helper erased its resume position.
        persistWatchProgress()
        val keepsPreloadedTarget = preloadedNextEpisode?.let {
            it.season == season && it.episode == episode
        } == true
        if (!keepsPreloadedTarget) {
            nextEpisodePreloadJob?.cancel()
            nextEpisodePreloadJob = null
            preloadedNextEpisode = null
        }
        currentSeason = season
        currentEpisode = episode
        pendingStartPositionMs = 0L
        // Clear the previously cached TMDB runtime so the next fetch
        // populates the duration for the new episode.
        cachedEpisodeDurationMs = null
        episodeDurationFetchJob?.cancel()
        currentTitle = currentTitle.substringBefore(" • ")
        updatePlayerTitle()
        updateEpisodeButtons()
        if (::episodeAdapter.isInitialized) {
            episodeAdapter.setCurrentlyPlaying(episode)
        }
        trackDialog?.takeIf { it.isShowing }?.dismiss()
        streamDialog?.takeIf { it.isShowing }?.dismiss()
        engine.pause()
        showLoadingArtwork()
        Log.i(
            PROVIDER_TAG,
            "Loading adjacent episode season=$season episode=$episode delta=$delta"
        )
        // Kick off the TMDB episode-runtime lookup for the new episode.
        fetchEpisodeDurationFromTmdb()
        loadCurrentMedia()
        showControls()
    }

    private fun updateEpisodeButtons() {
        val isSeries = currentMediaType == TYPE_SERIES && currentEpisode != null
        binding.btnNextEpisode.visibility = if (isSeries) View.VISIBLE else View.GONE
        binding.btnPreviousEpisode.visibility =
            if (isSeries && ((currentEpisode ?: 1) > 1 || (currentSeason ?: 1) > 1)) {
                View.VISIBLE
            } else {
                View.GONE
            }
        binding.btnEpisodes.visibility = if (isSeries) View.VISIBLE else View.GONE
        updateBottomFocusChain()
    }

    private fun updatePlayerTitle() {
        val hasEpisodeNumber = Regex("""(?i)\bS\d+\s*E\d+\b""").containsMatchIn(currentTitle)
        binding.tvPlayerTitle.text = if (
            currentMediaType == TYPE_SERIES &&
            currentSeason != null &&
            currentEpisode != null &&
            !hasEpisodeNumber
        ) {
            "$currentTitle • S${currentSeason} E${currentEpisode}"
        } else {
            currentTitle
        }
    }

    private fun mediaLoadSignature(
        type: String,
        tmdbId: Int,
        season: Int?,
        episode: Int?,
        provider: StreamProviderChoice
    ): String = "$type|$tmdbId|${season ?: 0}|${episode ?: 0}|${provider.key}"

    /**
     * Kicks off an asynchronous lookup of the currently loaded TV episode's
     * runtime from TMDB's `tv/{tv_id}/season/{season}/episode/{episode}`
     * endpoint. The result (in milliseconds) is stored in
     * [cachedEpisodeDurationMs] for the seek-bar UI while the underlying
     * player is preparing. SkipDB requests wait for the player duration
     * instead. No-op for non-series content.
     */
    private fun fetchEpisodeDurationFromTmdb() {
        if (currentMediaType != TYPE_SERIES) return
        val tvId = currentTmdbId.takeIf { it > 0 } ?: return
        val season = currentSeason ?: return
        val episode = currentEpisode ?: return
        // Skip if we already have a positive cached value for the same episode.
        if (cachedEpisodeDurationMs != null && cachedEpisodeDurationMs!! > 0L) return
        episodeDurationFetchJob?.cancel()
        episodeDurationFetchJob = lifecycleScope.launch {
            val minutes = repository.getEpisodeRuntimeMinutes(tvId, season, episode)
            val ms = minutes?.takeIf { it > 0 }?.toLong()?.times(60_000L)
            if (ms != null) {
                cachedEpisodeDurationMs = ms
                Log.i(
                    TAG,
                    "TMDB episode runtime resolved: tvId=$tvId S${season}E${episode} " +
                        "${minutes}min -> ${ms}ms"
                )
                // Push the resolved duration into the seek bar so the UI shows
                // a meaningful total length even before the player reports it.
                if (::engine.isInitialized) {
                    val playerDuration = engine.player.duration.takeIf { it > 0L }
                    if (playerDuration == null) {
                        binding.seekBar.setDurationMs(ms)
                        binding.tvTotalTime.text = formatPlaybackTime(ms)
                    }
                }
            } else {
                Log.w(
                    TAG,
                    "TMDB did not return a runtime for tvId=$tvId S${season}E${episode}"
                )
            }
        }
    }

    /**
     * Suspends until Media3 reports a positive duration for the current item.
     * A duration of zero or `TIME_UNSET` is not valid for SkipDB matching.
     */
    private suspend fun awaitPlayerDuration(): Long {
        while (true) {
            val durationMs = engine.player.duration.takeIf { it > 0L }
            if (durationMs != null) return durationMs
            delay(SKIP_DURATION_POLL_INTERVAL_MS)
        }
    }

    private fun loadSkipSegments() {
        skipSegmentsFetchJob?.cancel()

        // Capture the media identity before waiting so a delayed response can
        // never be applied to a different episode or title.
        val requestImdb = currentImdbId
        val requestTmdb = currentTmdbId
        val requestMediaType = currentMediaType
        val requestSeason = currentSeason
        val requestEpisode = currentEpisode

        skipSegmentsFetchJob = lifecycleScope.launch {
            // Do not send SkipDB a null/zero duration. The player may report
            // STATE_READY before its timeline duration is populated.
            val durationMs = awaitPlayerDuration()

            if (
                requestImdb != currentImdbId ||
                requestTmdb != currentTmdbId ||
                requestMediaType != currentMediaType ||
                requestSeason != currentSeason ||
                requestEpisode != currentEpisode
            ) {
                return@launch
            }

            val result: SkipSegmentsResponse? = when {
                !requestImdb.isNullOrBlank() -> {
                    repository.fetchSkipSegments(
                        imdbId = requestImdb,
                        season = if (requestMediaType == TYPE_SERIES) requestSeason else null,
                        episode = if (requestMediaType == TYPE_SERIES) requestEpisode else null,
                        streamDurationMs = durationMs
                    )
                }
                requestMediaType == TYPE_SERIES && requestTmdb > 0 -> {
                    repository.fetchSkipSegmentsByTmdb(
                        tvId = requestTmdb,
                        season = requestSeason,
                        episode = requestEpisode,
                        streamDurationMs = durationMs
                    )
                }
                else -> null
            }

            // Ignore a response that completed after the activity moved to a
            // different media item.
            if (
                requestImdb != currentImdbId ||
                requestTmdb != currentTmdbId ||
                requestMediaType != currentMediaType ||
                requestSeason != currentSeason ||
                requestEpisode != currentEpisode
            ) {
                return@launch
            }

            // If we successfully fetched segments, record which content
            // they belong to and update the UI. If the fetch failed but
            // the previously-loaded segments belong to the same content,
            // keep them rather than clearing the UI (avoids blink when
            // switching streams). Only clear when we truly don't have
            // segments for this content.
            if (result != null) {
                skipData = result
                skipLoadedForImdbId = requestImdb
                skipLoadedForTmdbId = requestTmdb
                // Draw every valid intro/recap/outro/preview interval once
                // the SkipDB response arrives. The custom SeekBar keeps these
                // colors visible while playback continues.
                refreshDisplayedSkipSegments()
            } else {
                val sameContent = (skipLoadedForImdbId != null && skipLoadedForImdbId == requestImdb) ||
                    (skipLoadedForTmdbId != null && skipLoadedForTmdbId == requestTmdb && requestImdb.isNullOrBlank())
                if (!sameContent) {
                    skipData = null
                    skipLoadedForImdbId = null
                    skipLoadedForTmdbId = null
                    refreshDisplayedSkipSegments()
                    if (activeSkipSegments() == null) hideSkipButton()
                }
                // else: keep existing skipData for the same content
            }
        }
    }

    /**
     * The anime backend's per-stream timings are exact for the selected
     * source, so they override SkipDB's intro/outro where present. SkipDB
     * still supplies recap/preview and fills either missing provider interval.
     */
    private fun activeSkipSegments(): SkipSegments? {
        val provider = providerSkipSegments
        val fallback = skipSegmentsForCurrentContent()
        if (provider == null) return fallback
        return SkipSegments(
            intro = provider.intro ?: fallback?.intro,
            recap = fallback?.recap,
            outro = provider.outro ?: fallback?.outro,
            preview = fallback?.preview
        )
    }

    private fun skipSegmentsForCurrentContent(): SkipSegments? {
        val imdbMatches = !currentImdbId.isNullOrBlank() && skipLoadedForImdbId == currentImdbId
        val tmdbMatches = currentImdbId.isNullOrBlank() &&
            currentTmdbId > 0 &&
            skipLoadedForTmdbId == currentTmdbId
        return if (imdbMatches || tmdbMatches) skipData?.segments else null
    }

    private fun refreshDisplayedSkipSegments() {
        activeSkipSegments()?.let(binding.seekBar::setSegments)
            ?: binding.seekBar.clearHighlights()
    }

    private fun applyProviderSkipSegments(stream: StreamItem) {
        providerSkipSegments = stream.toProviderSkipSegments()
        if (providerSkipSegments != null) {
            Log.i(
                TAG,
                "Using provider anime segments provider=${stream.provider.ifBlank { "?" }} " +
                    "intro=${stream.intro?.startMs ?: "-"}-${stream.intro?.endMs ?: "-"} " +
                    "outro=${stream.outro?.startMs ?: "-"}-${stream.outro?.endMs ?: "-"}"
            )
        }
        refreshDisplayedSkipSegments()
    }

    private fun StreamItem.toProviderSkipSegments(): SkipSegments? {
        fun StreamSegment.toSkipSegment() = SkipSegment(
            startMs = startMs,
            endMs = endMs,
            match = "provider",
            adjusted = false,
            offsetMs = null,
            confidence = 1.0
        )
        val introSegment = intro?.toSkipSegment()
        val outroSegment = outro?.toSkipSegment()
        return if (introSegment == null && outroSegment == null) {
            null
        } else {
            SkipSegments(
                intro = introSegment,
                recap = null,
                outro = outroSegment,
                preview = null
            )
        }
    }

    private fun updateSkipButton() {
        if (nextEpisodeCountdownJob?.isActive == true) {
            cancelAutoSkipCountdown()
            hideSkipButton()
            return
        }
        val segments = activeSkipSegments() ?: run {
            binding.seekBar.clearHighlights()
            return
        }
        val duration = engine.player.duration
        if (duration > 0L) binding.seekBar.setDurationMs(duration)
        val positionMs = engine.player.currentPosition.coerceAtLeast(0L)
        val candidates = listOf(
            SkipSegmentType.RECAP to segments.recap,
            SkipSegmentType.INTRO to segments.intro,
            SkipSegmentType.OUTRO to segments.outro,
            SkipSegmentType.PREVIEW to segments.preview
        ).mapNotNull { (type, segment) ->
            val resolved = segment ?: return@mapNotNull null
            if (!SkipSegmentQuality.isUsable(resolved)) return@mapNotNull null
            type to resolved
        }

        val active = candidates.firstOrNull { (_, segment) -> isSkipActive(segment, positionMs) }

        if (active == null) {
            cancelAutoSkipCountdown()
            if (shownSkipType != null) hideSkipButton()
            return
        }

        // Auto-skip uses only the snackbar countdown; the manual skip button
        // remains hidden so the player UI presents one clear action.
        if (settingsManager.isAutoSkipSegmentsEnabled()) {
            hideSkipButton()
            val (type, segment) = active
            if (autoSkippedSegmentStartMs != segment.startMs) {
                if (engine.player.isPlaying) {
                    startAutoSkipCountdown(type, segment)
                } else {
                    cancelAutoSkipCountdown()
                }
            } else {
                cancelAutoSkipCountdown()
            }
            return
        }

        cancelAutoSkipCountdown()
        // Reset auto-skip tracker when auto-skip is disabled.
        autoSkippedSegmentStartMs = null

        val (type, segment) = active
        if (shownSkipType == type) {
            binding.btnSkipSegment.isEnabled = true
            binding.btnSkipSegment.alpha = 1f
            return
        }
        showSkipButton(type, segment)
        binding.btnSkipSegment.isEnabled = true
        binding.btnSkipSegment.alpha = 1f
    }


    private fun isSkipActive(segment: SkipSegment?, positionMs: Long): Boolean {
        if (segment == null) return false
        val startMs = segment.startMs
        val endMs = segment.endMs ?: (startMs + 5 * 60_000L)
        return positionMs in (startMs - 2_000L)..endMs
    }

    private fun showSkipButton(type: SkipSegmentType, segment: SkipSegment) {
        shownSkipType = type
        val label = when (type) {
            SkipSegmentType.INTRO -> getString(R.string.skip_intro)
            SkipSegmentType.RECAP -> getString(R.string.skip_recap)
            SkipSegmentType.OUTRO -> getString(R.string.skip_outro)
            SkipSegmentType.PREVIEW -> getString(R.string.skip_outro)
        }
        val durationSec = ((segment.endMs ?: segment.startMs) - segment.startMs).coerceAtLeast(0L) / 1000L
        binding.btnSkipSegment.text = if (durationSec > 0L) "$label • ${durationSec}s" else label
        binding.btnSkipSegment.isEnabled = true
        binding.btnSkipSegment.alpha = 1f
        binding.skipOverlayContainer.visibility = View.VISIBLE
        binding.btnSkipSegment.requestFocus()
    }

    private fun hideSkipButton() {
        if (shownSkipType == null && binding.skipOverlayContainer.visibility != View.VISIBLE) return
        shownSkipType = null
        binding.btnSkipSegment.isEnabled = false
        binding.btnSkipSegment.alpha = 0f
        binding.skipOverlayContainer.visibility = View.GONE
    }

    private fun startAutoSkipCountdown(type: SkipSegmentType, segment: SkipSegment) {
        if (autoSkipCountdownJob?.isActive == true && currentAutoSkipSegment == segment) return

        cancelAutoSkipCountdown()
        currentAutoSkipSegment = segment

        autoSkipCountdownJob = lifecycleScope.launch {
            val label = when (type) {
                SkipSegmentType.INTRO -> "Intro"
                SkipSegmentType.RECAP -> "Recap"
                SkipSegmentType.OUTRO -> "Outro"
                SkipSegmentType.PREVIEW -> "Preview"
            }

            binding.tvAutoSkipCountdown.visibility = View.VISIBLE
            for (i in 5 downTo 1) {
                binding.tvAutoSkipCountdown.text = getString(R.string.skipping_in_countdown, label, i)
                delay(1000L)
            }

            // Perform skip
            val segmentEnd = segment.endMs ?: (segment.startMs + 5 * 60_000L)
            autoSkippedSegmentStartMs = segment.startMs
            engine.player.seekTo(segmentEnd)

            binding.tvAutoSkipCountdown.visibility = View.GONE
            autoSkipCountdownJob = null
            currentAutoSkipSegment = null
            hideSkipButton()
        }
    }

    private fun cancelAutoSkipCountdown() {
        autoSkipCountdownJob?.cancel()
        autoSkipCountdownJob = null
        currentAutoSkipSegment = null
        if (nextEpisodeCountdownJob?.isActive != true) {
            binding.tvAutoSkipCountdown.visibility = View.GONE
        }
    }

    private fun onSkipClicked() {
        val type = shownSkipType ?: return
        val segment = activeSkipSegments()?.get(type) ?: return
        val targetMs = segment.endMs ?: (segment.startMs + 5 * 60_000L)
        cancelAutoSkipCountdown()
        engine.player.seekTo(targetMs)
        hideSkipButton()
    }

    private fun loadCurrentMedia() {
        val signature = mediaLoadSignature(
            type = currentMediaType,
            tmdbId = currentTmdbId,
            season = currentSeason,
            episode = currentEpisode,
            provider = currentProvider
        )
        if (lastLoadSignature == signature && streamJob?.isActive == true) return
        lastLoadSignature = signature
        val preloaded = preloadedNextEpisode?.takeIf {
            it.season == currentSeason && it.episode == currentEpisode
        }
        if (preloaded != null) {
            val playPreloaded = {
                preloadedNextEpisode = null
                nextEpisodePreloadJob = null
                loadAndPlayPreloaded(preloaded.streams, currentProvider)
            }
            if (settingsManager.shouldShowDirectStreamAdPrompt()) {
                Log.i(
                    TAG,
                    "Third direct-stream opening reached while using preloaded TV streams; " +
                        "showing ad prompt before playback"
                )
                showStreamAdPrompt(playPreloaded)
            } else {
                playPreloaded()
            }
        } else {
            loadAndPlay(
                currentMediaType,
                currentTmdbId,
                currentSeason,
                currentEpisode,
                currentProvider
            )
        }
    }

    private fun reloadCurrentMediaStreams() {
        if (isFinishing || isDestroyed) return

        val resumePositionMs = if (::engine.isInitialized) {
            engine.player.currentPosition.coerceAtLeast(0L)
        } else {
            0L
        }

        // Save before stopping the player. The new activity also receives the
        // position explicitly so it can resume even if the asynchronous history
        // write is cancelled as the old activity is destroyed.
        persistWatchProgress(resumePositionMs)
        restartingForReload = true
        stopWatchProgressUpdates()
        streamJob?.cancel()
        streamJob = null
        engine.player.stop()
        pendingStartPositionMs = 0L

        Log.i(
            PROVIDER_TAG,
            "Restarting activity to reload streams for current media type=$currentMediaType " +
                "tmdbId=$currentTmdbId season=${currentSeason ?: "-"} " +
                "episode=${currentEpisode ?: "-"} position=${resumePositionMs}ms"
        )

        val reloadIntent = createIntent(
            context = this,
            tmdbId = currentTmdbId,
            isTv = currentMediaType == TYPE_SERIES,
            season = currentSeason,
            episode = currentEpisode,
            imdbId = currentImdbId,
            title = currentTitle.substringBefore(" • "),
            posterPath = currentPosterPath,
            backdropPath = currentBackdropPath,
            overview = currentOverview,
            voteAverage = currentVoteAverage,
            releaseDate = currentReleaseDate
        ).apply {
            currentProvider.key.takeIf { it.isNotBlank() }?.let {
                putExtra(EXTRA_PROVIDER, it)
            }
            putExtra(EXTRA_RESUME_POSITION_MS, resumePositionMs)
        }

        // Deliberately do not copy sniffed-stream extras: reload must fetch a
        // fresh provider response rather than replaying the old stream.
        startActivity(reloadIntent)
        finish()
    }

    /**
     * Show the custom tracks button only when the manifest exposes at
     * least one track the user can switch to. HLS playlists with a single
     * video track and a single audio track will leave the button hidden.
     */
    private fun updateTracksButton(tracks: Tracks) {
        val hasVideoChoices = tracks.groups.any { it.type == C.TRACK_TYPE_VIDEO && it.length > 1 }
        val hasAudioChoices = tracks.groups.any { it.type == C.TRACK_TYPE_AUDIO && it.length > 1 }
        // A single subtitle track is still a real choice because the dialog
        // also provides an explicit Off row.
        val hasSubtitleChoices = tracks.groups.any { it.type == C.TRACK_TYPE_TEXT && it.length > 0 }
        val anyChoice = hasVideoChoices || hasAudioChoices || hasSubtitleChoices
        binding.btnPlayerTracks.visibility = if (anyChoice) View.VISIBLE else View.GONE
        updateBottomFocusChain()
        Log.i(
            TAG,
            "Tracks button visibility=$anyChoice " +
                "(video=$hasVideoChoices audio=$hasAudioChoices subtitle=$hasSubtitleChoices)"
        )
    }

    private fun showTrackDialog() {
        // Don't stack two dialogs.
        if (trackDialog?.isShowing == true) return
        val tracks = engine.currentTracks()
        if (tracks.groups.isEmpty()) {
            Toast.makeText(this, R.string.track_none_available, Toast.LENGTH_SHORT).show()
            return
        }
        trackDialog = TrackSelectionDialog(
            context = this,
            tracks = tracks,
            initialParameters = engine.currentTrackSelectionParameters(),
            onApply = { params -> engine.applyTrackSelectionParameters(params) }
        )
        trackDialog?.setOnDismissListener { trackDialog = null }
        trackDialog?.show()
    }

    /**
     * Shows short, focus-driven labels for the player chrome. This is aimed
     * at TV/D-pad navigation, while touch users get the same hint whenever a
     * button takes focus. Balloon is lifecycle-bound and auto-dismisses so a
     * tooltip never obscures controls after selection moves on.
     */
    private fun installPlayerControlTooltips() {
        listOf(
            binding.btnPlayerBack,
            binding.btnPlayerSettings,
            binding.btnRewind,
            binding.btnPlayPause,
            binding.btnForward,
            binding.btnSkipSegment,
            binding.btnPreviousEpisode,
            binding.btnFill,
            binding.btnPlayerSubtitles,
            binding.btnPlayerTracks,
            binding.btnPlayerStreams,
            binding.btnReloadStreams,
            binding.btnVolume,
            binding.btnNextEpisode,
            binding.btnEpisodes,
            binding.btnCloseEpisodesPanel
        ).forEach { button ->
            val materialButton = button as? MaterialButton
            val defaultTint = materialButton?.backgroundTintList
            button.setOnFocusChangeListener { view, hasFocus ->
                materialButton?.backgroundTintList = if (hasFocus) {
                    ColorStateList.valueOf(Color.parseColor("#38BDF8"))
                } else {
                    defaultTint
                }
                if (hasFocus) {
                    showPlayerTooltip(view)
                } else {
                    playerTooltips[view]?.dismiss()
                }
            }
        }
    }

    private fun showPlayerTooltip(anchor: View) {
        if (!anchor.isShown || !anchor.hasFocus()) return
        val label = anchor.contentDescription?.toString()?.trim().orEmpty()
        if (label.isBlank()) return

        anchor.post {
            if (!anchor.isShown || !anchor.hasFocus() || isFinishing || isDestroyed) return@post
            val balloon = playerTooltips.getOrPut(anchor) {
                Balloon.Builder(this)
                    .setWidth(BalloonSizeSpec.WRAP)
                    .setHeight(BalloonSizeSpec.WRAP)
                    .setText(label)
                    .setTextSize(14f)
                    .setTextColorResource(R.color.text_primary)
                    .setPadding(10)
                    .setCornerRadius(8f)
                    .setBackgroundColorResource(R.color.direct_stream_surface_high)
                    .setArrowSize(8)
                    .setArrowPositionRules(ArrowPositionRules.ALIGN_ANCHOR)
                    .setBalloonAnimation(BalloonAnimation.FADE)
                    .setAutoDismissDuration(1_800L)
                    // A player-control hint must not take D-pad focus or block the
                    // control's established click listener while it is visible.
                    .setFocusable(false)
                    .setLifecycleOwner(this)
                    .build()
            }
            if (activePlayerTooltip !== balloon) {
                activePlayerTooltip?.dismiss()
                activePlayerTooltip = balloon
            }
            if (
                anchor === binding.btnPlayerBack ||
                anchor === binding.btnPlayerSettings ||
                anchor === binding.btnSkipSegment
            ) {
                balloon.showAlignBottom(anchor)
            } else {
                balloon.showAlignTop(anchor)
            }
        }
    }

    private fun openSettings() {
        // MainActivity selects the TV or phone navigation graph from the
        // device configuration, so this always opens the matching Settings UI.
        startActivity(MainActivity.createSettingsIntent(this))
    }

    /**
     * Finds the active item in the selector by stream identity rather than
     * object identity. Stream validation and subtitle/token refreshes create
     * copied [StreamItem] instances, so `===` loses the active row. The model
     * identity survives those copies and distinguishes duplicate URLs.
     */
    private fun streamSelectionIndex(active: StreamItem?): Int? {
        val activeStreamId = active?.streamId ?: return null
        val selectableStreams = availableStreams.filterNot { it.shouldHideFromStreamPicker() }
        return selectableStreams
            .indexOfFirst { it.streamId == activeStreamId }
            .takeIf { it >= 0 }
            ?: selectableStreams.indexOfFirst { candidate ->
                candidate.provider.equals(active.provider, ignoreCase = true) &&
                    candidate.name == active.name &&
                    candidate.title == active.title &&
                    candidate.quality.equals(active.quality, ignoreCase = true) &&
                    candidate.type.equals(active.type, ignoreCase = true) &&
                    candidate.language.equals(active.language, ignoreCase = true)
            }
            .takeIf { it >= 0 }
    }

    /**
     * Playback is stronger evidence than a lightweight preflight probe. Keep a
     * source visible for retry and diagnostics, but replace an optimistic
     * validation result when Media3 receives an HTTP failure such as 502.
     */
    private fun markStreamPlaybackFailed(stream: StreamItem, statusCode: Int) {
        val failed = stream.copy(
            isValid = false,
            isChecking = false,
            isFailed = true,
            httpStatusCode = statusCode
        )
        if (streamSelectionIndex(stream) != null) activeStream = failed
        availableStreams = availableStreams.map { candidate ->
            if (candidate.streamId == stream.streamId) {
                candidate.copy(
                    isValid = false,
                    isChecking = false,
                    isFailed = true,
                    httpStatusCode = statusCode
                )
            } else {
                candidate
            }
        }
        streamDialog?.updateStreams(
            availableStreams,
            activeIndex = streamSelectionIndex(failed)
        )
        Log.w(
            PROVIDER_TAG,
            "Playback HTTP $statusCode; marked stream failed " +
                "provider=${stream.provider} quality=${stream.quality}"
        )
    }

    private fun showStreamDialog() {
        if (streamDialog?.isShowing == true || availableStreams.size < 2) return
        streamDialog = StreamSelectionDialog(
            context = this,
            streams = availableStreams,
            activeIndex = streamSelectionIndex(activeStream),
            onStreamSelected = ::switchStream
        )
        streamDialog?.setOnDismissListener { streamDialog = null }
        streamDialog?.show()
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
            val choices = mutableListOf<SubtitleChoice>()
            val failures = mutableListOf<Throwable>()

            if (subdlClient.isConfigured) {
                runCatching {
                    subdlClient.search(
                        tmdbId = currentTmdbId,
                        isTv = currentMediaType == TYPE_SERIES,
                        season = currentSeason,
                        episode = currentEpisode
                    )
                }.onSuccess { results ->
                    Log.i(TAG, "SubDL search returned ${results.size} selectable subtitles")
                    choices += results.map { result ->
                        SubtitleChoice(
                            label = "SubDL • ${result.displayName}",
                            download = { subdlClient.download(result) }
                        )
                    }
                }.onFailure { error ->
                    failures += error
                    Log.e(TAG, "SubDL subtitle search failed", error)
                }
            }

            if (openSubtitlesClient.isConfigured) {
                runCatching {
                    openSubtitlesClient.search(
                        tmdbId = currentTmdbId,
                        isTv = currentMediaType == TYPE_SERIES,
                        season = currentSeason,
                        episode = currentEpisode
                    )
                }.onSuccess { results ->
                    Log.i(TAG, "OpenSubtitles search returned ${results.size} selectable subtitles")
                    choices += results.map { result ->
                        SubtitleChoice(
                            label = "OpenSubtitles • ${result.displayName}",
                            download = { openSubtitlesClient.download(result) }
                        )
                    }
                }.onFailure { error ->
                    failures += error
                    Log.e(TAG, "OpenSubtitles subtitle search failed", error)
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
                Toast.makeText(
                    this@DirectStreamActivity,
                    message,
                    Toast.LENGTH_LONG
                ).show()
            } else {
                showSubtitleResults(choices)
            }
        }
    }

    private fun showSubtitleResults(choices: List<SubtitleChoice>) {
        val labels = choices.map { it.label }.toTypedArray()
        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle(R.string.subtitle_choose)
            .setIcon(R.drawable.ic_closed_caption)
            .setSingleChoiceItems(labels, -1) { chooser, index ->
                chooser.dismiss()
                downloadAndLoadSubtitle(choices[index])
            }
            .setNegativeButton(android.R.string.cancel, null)
            .create()

        subtitleDialog = dialog
        dialog.setOnDismissListener { subtitleDialog = null }
        dialog.show()
    }

    private fun downloadAndLoadSubtitle(choice: SubtitleChoice) {
        subtitleJob?.cancel()
        Toast.makeText(this, R.string.subtitle_downloading, Toast.LENGTH_SHORT).show()
        subtitleJob = lifecycleScope.launch {
            runCatching { choice.download() }
                .onSuccess { subtitle ->
                    loadExternalSubtitle(subtitle)
                    Toast.makeText(
                        this@DirectStreamActivity,
                        getString(R.string.subtitle_loaded, subtitle.language ?: "subtitle"),
                        Toast.LENGTH_SHORT
                    ).show()
                }
                .onFailure { error ->
                    Log.e(TAG, "External subtitle download failed", error)
                    Toast.makeText(
                        this@DirectStreamActivity,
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
        val stream = activeStream ?: run {
            Toast.makeText(this, R.string.playback_link_unavailable, Toast.LENGTH_SHORT).show()
            return
        }
        val positionMs = engine.player.currentPosition.coerceAtLeast(0L)
        supplementalSubtitles = listOf(subtitle) + supplementalSubtitles.filterNot {
            it.label?.startsWith("SubDL", ignoreCase = true) == true ||
                it.label?.startsWith("OpenSubtitles", ignoreCase = true) == true
        }
        val updatedStream = stream.copy(
            subtitles = (stream.subtitles + subtitle).distinctBy { it.url }
        )
        activeStream = updatedStream
        availableStreams = availableStreams.map { candidate ->
            if (candidate.streamId == stream.streamId) {
                candidate.copy(
                    subtitles = (candidate.subtitles + subtitle).distinctBy { it.url }
                )
            } else {
                candidate
            }
        }
        // Refresh an open selector immediately so the stream receives the
        // "with SRT" badge as soon as the downloaded track is attached.
        streamDialog?.updateStreams(
            availableStreams,
            activeIndex = streamSelectionIndex(updatedStream)
        )
        Log.i(
            TAG,
            "Loading external subtitle label=${subtitle.label.orEmpty()} " +
                "language=${subtitle.language.orEmpty()} mimeType=${subtitle.mimeType}"
        )
        pendingReadySeekPositionMs = playableStartPosition(updatedStream, positionMs)
        engine.play(updatedStream, 0L, activeSubtitles)
    }

    private fun switchStream(stream: StreamItem) {
        // Compare the stable row identity, not URL/name. Two selectable rows
        // may share both values but still represent different stream choices.
        if (stream.streamId == activeStream?.streamId) return
        val positionMs = engine.player.currentPosition.coerceAtLeast(0L)
        Log.i(
            PROVIDER_TAG,
            "Switching stream provider=${stream.provider.ifBlank { "?" }} " +
                "quality=${stream.quality} positionMs=$positionMs"
        )
        if (!stream.provider.equals("vidlink", ignoreCase = true)) {
            activeStream = stream
            if (StreamValidator.isDashCandidate(stream)) {
                preflightDashAndPlay(stream, positionMs)
            } else {
                startStreamPlayback(stream, positionMs)
            }
            return
        }

        showStatus(getString(R.string.directstream_activity_refreshing_vidlink_stream), retry = false)
        lifecycleScope.launch {
            val refreshed = withContext(Dispatchers.IO) {
                var match: StreamItem? = null
                repeat(2) { attempt ->
                    if (match != null) return@repeat
                    match = try {
                        ProvidersApi.streams(
                            type = currentMediaType,
                            tmdbId = currentTmdbId,
                            season = currentSeason,
                            episode = currentEpisode,
                            provider = stream.provider,
                            endpoint = directStreamEndpoint
                        ).streams.firstOrNull { candidate ->
                            candidate.provider.equals("vidlink", ignoreCase = true) &&
                                candidate.quality.equals(stream.quality, ignoreCase = true)
                        }
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (error: Exception) {
                        Log.w(
                            PROVIDER_TAG,
                            "Could not refresh Vidlink ${stream.quality} stream before playback " +
                                "(attempt ${attempt + 1})",
                            error
                        )
                        null
                    }
                    if (match == null && attempt == 0) {
                        Log.i(
                            PROVIDER_TAG,
                            "Vidlink ${stream.quality} refresh came back empty; retrying"
                        )
                    }
                }
                match
            }
            if (refreshed == null) {
                showStatus(getString(R.string.playback_link_unavailable), retry = true)
                return@launch
            }

            // Preserve the selected row identity across the provider refresh;
            // the refreshed URL is new, but it is still the same picker row.
            val refreshedStream = refreshed.copy(streamId = stream.streamId)

            availableStreams = availableStreams.map { candidate ->
                if (candidate.streamId == stream.streamId) refreshedStream else candidate
            }
            streamDialog?.updateStreams(
                availableStreams,
                activeIndex = streamSelectionIndex(refreshedStream)
            )
            activeStream = refreshedStream
            startStreamPlayback(refreshedStream, positionMs)
        }
    }

    private fun showPlaybackErrorDialog(errorMessage: String) {
        if (isFinishing || isDestroyed) return
        playbackErrorDialog?.takeIf { it.isShowing }?.dismiss()

        val messageView = TextView(this).apply {
            text = errorMessage.ifBlank { "Unknown playback error" }
            setTextIsSelectable(true)
            setPadding(48, 8, 48, 8)
            textSize = 14f
        }
        val scrollView = ScrollView(this).apply {
            addView(messageView)
        }
        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle(getString(R.string.iptvplayer_activity_playback_error))
            .setView(scrollView)
            .setPositiveButton(getString(R.string.track_close)) { currentDialog, _ ->
                currentDialog.dismiss()
            }
            .create()
        dialog.setOnDismissListener {
            if (playbackErrorDialog === dialog) playbackErrorDialog = null
        }
        playbackErrorDialog = dialog
        dialog.show()
        dialog.getButton(AlertDialog.BUTTON_POSITIVE)?.requestFocus()
    }

    private fun handlePlaybackError(code: String, playbackHttpStatus: Int? = null) {
        if (handlingPlaybackError || isFinishing || isDestroyed) return
        handlingPlaybackError = true
        Log.e(
            TAG,
            "Playback failed code=$code; keeping DirectStreamActivity open for stream selection"
        )
        stopWatchProgressUpdates()
        engine.pause()
        isPlaybackBuffering = false
        hideBufferingOverlay()
        binding.btnPlayPause.visibility = View.VISIBLE
        // Keep the movie or episode backdrop visible over the failed player
        // surface so playback errors do not leave a black screen.
        showLoadingArtwork()
        binding.playerStatus.visibility = View.GONE
        showControls()

        // Some devices report E-AC-3 5.1 as supported but cannot initialize
        // a six-channel AudioTrack. Try another loaded stream first; this is
        // the same recovery path as manually changing streams and avoids
        // presenting a recoverable audio-output error to the user.
        if (code == "5001" && availableStreams.size > 1) {
            val failedStreamId = activeStream?.streamId
            val fallback = availableStreams
                .filter { it.streamId != failedStreamId }
                .sortedByDescending { qualityRank(it.quality) }
                .firstOrNull()
            if (fallback != null) {
                val resumeMs = engine.player.currentPosition.coerceAtLeast(0L)
                Log.w(
                    TAG,
                    "AudioTrack initialization failed; retrying with " +
                        "provider=${fallback.provider} quality=${fallback.quality}"
                )
                Toast.makeText(
                    this,
                    "Audio format unavailable; trying another stream",
                    Toast.LENGTH_LONG
                ).show()
                handlingPlaybackError = false
                activeStream = fallback
                startStreamPlayback(fallback, resumeMs)
                return
            }
        }

        showPlaybackErrorDialog(code)
        // The ExoPlayer error name doesn't carry the underlying HTTP
        // status code, but Cloudflare-style 403 challenges are by far the
        // most common reason playback fails after a successful stream
        // load. Probe the active stream and, if it's actually a 403, swap
        // the generic "Playback failed" toast for the bypass dialog so
        // the user can solve the challenge instead of picking a
        // (probably identical) alternative source.
        val active = activeStream
        if (active != null) {
            cloudflareProbeJob?.cancel()
            cloudflareProbeJob = lifecycleScope.launch {
                Log.w(TAG, "Playback error for active stream; url=${active.url} provider=${active.provider} quality=${active.quality}")
                val statusCode = playbackHttpStatus ?: withContext(Dispatchers.IO) {
                    StreamValidator.probeStatus(active)
                }
                if (isFinishing || isDestroyed) return@launch
                if (statusCode != null && statusCode >= 400) {
                    markStreamPlaybackFailed(active, statusCode)
                }
                if (statusCode == HTTP_NOT_FOUND && isFileNotFoundPlaybackError(code)) {
                    availableStreams = availableStreams.filterNot { it.streamId == active.streamId }
                    playbackErrorDialog?.dismiss()
                    activeStream = null
                    streamDialog?.updateStreams(
                        availableStreams,
                        activeIndex = null
                    )
                    if (availableStreams.size < 2) {
                        binding.btnPlayerStreams.visibility = View.GONE
                        updateBottomFocusChain()
                    }
                    handlingPlaybackError = false
                    Log.w(
                        TAG,
                        "Removed stream after Media3 error 2004 / HTTP 404: ${active.url}"
                    )
                    return@launch
                }
                if (statusCode == 429 || statusCode == 426) {
                    val (_, isLocked) = withContext(Dispatchers.IO) {
                        StreamValidator.responseBodyContains(active, "<h1>Download Locked</h1>")
                    }
                    if (
                        isLocked &&
                        !isGoogleusercontentHost(active.url) &&
                        cloudflareDialog?.isShowing != true
                    ) {
                        Log.w(
                            TAG,
                            "Playback returned HTTP $statusCode with a locked-download page; " +
                                "opening CloudflareBypassActivity"
                        )
                        playbackErrorDialog?.dismiss()
                        pendingCloudflareStream = active
                        pendingCloudflareResumeMs = engine.player.currentPosition.coerceAtLeast(0L)
                        engine.player.stop()
                        launchCloudflareBypass(active, preserveCookies = true)
                        return@launch
                    }
                }
                if (
                    statusCode == 403 &&
                    !isGoogleusercontentHost(active.url) &&
                    cloudflareDialog?.isShowing != true &&
                    CloudflareBypassActivity.loadCookies(
                        applicationContext,
                        runCatching { Uri.parse(active.url).host.orEmpty() }
                            .getOrNull().orEmpty()
                    ).isNullOrBlank()
                ) {
                    Log.w(
                        TAG,
                        "Playback error mapped to HTTP 403; offering Cloudflare bypass"
                    )
                    val resumeMs = engine.player.currentPosition.coerceAtLeast(0L)
                    showCloudflareBypassDialog(active, resumeMs)
                    return@launch
                }
                if (binding.btnPlayerStreams.visibility == View.VISIBLE) {
                    binding.btnPlayerStreams.requestFocus()
                }
                Toast.makeText(
                    this@DirectStreamActivity,
                    R.string.playback_failed_try_another_stream,
                    Toast.LENGTH_LONG
                ).show()
            }
            return
        }
        if (binding.btnPlayerStreams.visibility == View.VISIBLE) {
            binding.btnPlayerStreams.requestFocus()
        }
        Toast.makeText(
            this,
            R.string.playback_failed_try_another_stream,
            Toast.LENGTH_LONG
        ).show()
    }

    private fun isFileNotFoundPlaybackError(error: String): Boolean =
        error.contains("Error code: 2004", ignoreCase = true)

    private fun loadAndPlayPreloaded(
        items: List<StreamItem>,
        provider: StreamProviderChoice
    ) {
        streamJob?.cancel()
        skipSegmentsFetchJob?.cancel()
        noStreamsDialog?.takeIf { it.isShowing }?.dismiss()
        noStreamsDialog = null
        backendDownDialog?.takeIf { it.isShowing }?.dismiss()
        backendDownDialog = null
        availableStreams = items
        activeStream = null
        providerSkipSegments = null
        providerSubtitles = emptyList()
        supplementalSubtitles = emptyList()
        pendingReadySeekPositionMs = 0L
        handlingPlaybackError = false
        hideProviderFetchProgress()
        hideStreamFetchCount()
        binding.btnPlayerStreams.visibility = if (items.size > 1) View.VISIBLE else View.GONE
        updateBottomFocusChain()
        binding.playerStatus.visibility = View.GONE
        Log.i(
            PROVIDER_TAG,
            "Playing ${items.size} preloaded streams for provider=${provider.displayName}"
        )
        playBest(items)
        validateStreamsInBackground(items)
    }

    private fun loadAndPlay(
        type: String,
        tmdbId: Int,
        season: Int?,
        episode: Int?,
        provider: StreamProviderChoice
    ) {
        streamJob?.cancel()
        skipSegmentsFetchJob?.cancel()
        noStreamsDialog?.takeIf { it.isShowing }?.dismiss()
        noStreamsDialog = null
        backendDownDialog?.takeIf { it.isShowing }?.dismiss()
        backendDownDialog = null
        availableStreams = emptyList()
        activeStream = null
        providersWithoutStreams.clear()
        hideProvidersWithoutStreams()
        providerSkipSegments = null
        providerSubtitles = emptyList()
        supplementalSubtitles = emptyList()
        pendingReadySeekPositionMs = 0L
        handlingPlaybackError = false
        binding.btnPlayerStreams.visibility = View.GONE
        updateBottomFocusChain()
        showStatus(getString(R.string.directstream_activity_checking_providers_backend_health), retry = false)
        streamJob = lifecycleScope.launch {
            val result = runCatching {
                resolver.load(
                    type = type,
                    tmdbId = tmdbId,
                    season = season,
                    episode = episode,
                    provider = provider,
                    endpoint = directStreamEndpoint,
                    onHealthCheckStart = {
                        withContext(Dispatchers.Main) {
                            showStatus(getString(R.string.directstream_activity_checking_providers_backend_health), retry = false)
                        }
                    },
                    onHealthCheckPassed = {
                        withContext(Dispatchers.Main) {
                            showStatus(getString(R.string.directstream_activity_backend_health_check_passed), retry = false)
                        }
                    },
                    onProviderDiscoveryStart = {
                        withContext(Dispatchers.Main) {
                            showStatus(getString(R.string.directstream_activity_fetching_providers), retry = false)
                        }
                    },
                    onProviderStreamsStart = { totalProviders ->
                        withContext(Dispatchers.Main) {
                            showProviderFetchProgress()
                            showStreamFetchCount()
                            updateProviderFetchProgress(0, totalProviders)
                            showStatus(getString(R.string.fetching_streams_from_providers, totalProviders), retry = false)
                        }
                    },
                    onProviderProgress = { index, total, providerName ->
                        withContext(Dispatchers.Main) {
                            updateProviderFetchProgress(index, total)
                            showStatus(
                                "Fetching streams · provider $index/$total completed: $providerName",
                                retry = false
                            )
                        }
                    },
                    onProviderFinished = { _, _, providerName, streamCount, failed ->
                        withContext(Dispatchers.Main) {
                            if (failed || streamCount == 0) {
                                providersWithoutStreams.add(providerName)
                                updateProvidersWithoutStreams()
                            }
                        }
                    },
                    onProviderRetry = { index, total, providerName ->
                        withContext(Dispatchers.Main) {
                            showStatus(
                                "Provider $index/$total enabled providers: $providerName\nretrying streams",
                                retry = false
                            )
                        }
                    },
                    onStreamProgress = { fetchedCount ->
                        withContext(Dispatchers.Main) {
                            updateStreamFetchCount(fetchedCount)
                        }
                    }
                )
            }
            result.onSuccess { items ->
                hideProviderFetchProgress()
                hideStreamFetchCount()
                hideProvidersWithoutStreams()
                Log.i(PROVIDER_TAG, "loadAndPlay received ${items.size} streams for provider=${provider.displayName}")
                if (items.isEmpty()) {
                    Log.w(PROVIDER_TAG, "Empty stream list for provider=${provider.displayName}")
                    showStatus(getString(R.string.streams_empty), retry = false)
                    showNoStreamsDialog()
                } else {
                    availableStreams = items
                    binding.btnPlayerStreams.visibility =
                        if (items.size > 1) View.VISIBLE else View.GONE
                    updateBottomFocusChain()
                    binding.playerStatus.visibility = View.GONE
                    playBest(items)
                    validateStreamsInBackground(items)
                }
            }.onFailure { error ->
                if (error is CancellationException) return@onFailure
                hideProviderFetchProgress()
                hideStreamFetchCount()
                hideProvidersWithoutStreams()
                Log.w(TAG, "Stream fetch failed: ${error.message}")
                Log.w(PROVIDER_TAG, "Stream fetch failed for provider=${provider.displayName}: ${error.message}")
                if (error is ProvidersBackendUnavailableException) {
                    showStatus(getString(R.string.providers_backend_down_status), retry = false)
                    showBackendDownDialog()
                } else {
                    showStatus(getString(R.string.streams_failed), retry = false)
                    showNoStreamsDialog()
                }
            }
        }
    }

    private fun showBackendDownDialog() {
        if (isFinishing || isDestroyed || backendDownDialog?.isShowing == true) return

        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle(R.string.providers_backend_down_title)
            .setMessage(getString(R.string.providers_backend_down_message, directStreamEndpoint))
            .setCancelable(false)
            .setPositiveButton(R.string.disable_direct_stream) { currentDialog, _ ->
                currentDialog.dismiss()
                settingsManager.setDirectStreamEnabled(false)
                setResult(RESULT_SHOW_STREAM_LINKS)
                finish()
            }
            .setNegativeButton(R.string.exit_player) { currentDialog, _ ->
                currentDialog.dismiss()
                finish()
            }
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE)?.requestFocus()
        }
        dialog.setOnDismissListener {
            if (backendDownDialog === dialog) backendDownDialog = null
        }
        backendDownDialog = dialog
        dialog.show()
    }

    private fun showNoStreamsDialog() {
        if (isFinishing || isDestroyed || noStreamsDialog?.isShowing == true) return

        val retryLabel = if (configuredDirectProviderIsSet) {
            R.string.no_streams_try_all_providers
        } else {
            R.string.no_streams_retry
        }
        val providerMessage = providersWithoutStreams
            .takeIf { it.isNotEmpty() }
            ?.joinToString(", ")
            ?.let { getString(R.string.no_streams_provider_list, it) }
        val dialogMessage = listOfNotNull(
            getString(R.string.no_streams_dialog_message),
            providerMessage
        ).joinToString("\n\n")
        val dialog = AlertDialog.Builder(this)
            .setTitle(R.string.no_streams_dialog_title)
            .setMessage(dialogMessage)
            .setCancelable(false)
            .setPositiveButton(retryLabel) { currentDialog, _ ->
                currentDialog.dismiss()
                if (configuredDirectProviderIsSet) {
                    currentProvider = StreamCatalog.default
                }
                loadCurrentMedia()
            }
            .setNegativeButton(R.string.no_streams_exit) { currentDialog, _ ->
                currentDialog.dismiss()
                finish()
            }
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE)?.requestFocus()
        }
        dialog.setOnDismissListener {
            if (noStreamsDialog === dialog) noStreamsDialog = null
        }
        noStreamsDialog = dialog
        dialog.show()
    }

    /** Shows the names of providers that completed with no stream while the
     * aggregate provider fetch is still running. */
    private fun updateProvidersWithoutStreams() {
        if (providersWithoutStreams.isEmpty()) {
            hideProvidersWithoutStreams()
            return
        }
        binding.providersWithoutStreams.text = getString(
            R.string.providers_without_streams,
            providersWithoutStreams.joinToString(", ")
        )
        binding.providersWithoutStreams.visibility = View.VISIBLE
    }

    private fun hideProvidersWithoutStreams() {
        binding.providersWithoutStreams.animate().cancel()
        binding.providersWithoutStreams.visibility = View.GONE
    }

    /**
     * Probe every loaded [StreamItem] in the background to confirm the
     * upstream CDN is reachable. Each result is written back to the item
     * (`isValid`, `isChecking`, `httpStatusCode`) and the open
     * [StreamSelectionDialog] — if any — is refreshed so the "stream ok"
     * badge can render.
     *
     * If the *currently playing* stream turns out to be a 403 (typically
     * because the user picked a stream that was already 403'ing at fetch
     * time, and the pre-flight 403 check raced the actual playback), the
     * user is offered the Cloudflare bypass via [offerCloudflareBypass].
     */
    private fun validateStreamsInBackground(items: List<StreamItem>) {
        lifecycleScope.launch {
            // CineSrc Mega manifests contain a token bound to the requesting
            // device. Refresh it before probing so the dialog validates the
            // playable URL instead of labelling every stale provider token
            // as unverified.
            val streamsWithFreshMegaTokens = withContext(Dispatchers.IO) {
                coroutineScope {
                    items.map { stream ->
                        async {
                            if (!MegaPlaybackToken.needsRefresh(stream)) {
                                stream
                            } else {
                                runCatching {
                                    MegaPlaybackToken.refresh(stream, stream.headers)
                                }.onFailure { error ->
                                    Log.w(
                                        PROVIDER_TAG,
                                        "Could not refresh CineSrc Mega token before validation: " +
                                            error.message
                                    )
                                }.getOrElse { stream }
                            }
                        }
                    }.awaitAll()
                }
            }
            val validated = StreamValidator.validateAll(streamsWithFreshMegaTokens)
            withContext(Dispatchers.Main) {
                availableStreams = validated
                if (engine.player.isPlaying) {
                    markActiveStreamPlayable()
                }
                // Update the stream picker regardless of current playback so
                // CineSrc Mega rows receive their probe result immediately.
                streamDialog?.updateStreams(
                    availableStreams,
                    activeIndex = streamSelectionIndex(activeStream)
                )
                val okCount = validated.count { it.isValid }
                val blockedCount = validated.count { it.httpStatusCode == 403 }
                Log.i(
                    PROVIDER_TAG,
                    "stream ok: $okCount/${validated.size} candidates validated " +
                        "(cloudflare-blocked=$blockedCount)"
                )
                val active = activeStream
                if (
                    active != null &&
                    !handlingPlaybackError &&
                    !engine.player.isPlaying &&
                    cloudflareDialog?.isShowing != true &&
                    !isGoogleusercontentHost(active.url) &&
                    active.httpStatusCode == 403 &&
                    CloudflareBypassActivity.loadCookies(
                        applicationContext,
                        runCatching { Uri.parse(active.url).host.orEmpty() }
                            .getOrNull().orEmpty()
                    ).isNullOrBlank()
                ) {
                    Log.w(
                        TAG,
                        "Background validation flagged active stream as 403; " +
                            "offering Cloudflare bypass"
                    )
                    val resumeMs = engine.player.currentPosition.coerceAtLeast(0L)
                    showCloudflareBypassDialog(active, resumeMs)
                }
            }
        }
    }

    /**
     * Actual decoded playback is stronger evidence than the lightweight HTTP
     * probe. Promote the active item to a successful state and replace the
     * list entries so an open Compose dialog observes the badge change.
     */
    private fun markActiveStreamPlayable() {
        val current = activeStream ?: return
        val wasMarkedFailed = current.isFailed || !current.isValid ||
            availableStreams.any { candidate ->
                candidate.streamId == current.streamId && (candidate.isFailed || !candidate.isValid)
            }
        val playable = current.copy(
            isValid = true,
            isChecking = false,
            isFailed = false,
            httpStatusCode = current.httpStatusCode?.takeIf { it in 200..299 } ?: 200
        )
        activeStream = playable
        availableStreams = availableStreams.map { candidate ->
            if (candidate.streamId == current.streamId) {
                candidate.copy(
                    isValid = true,
                    isChecking = false,
                    isFailed = false,
                    httpStatusCode = candidate.httpStatusCode?.takeIf { it in 200..299 } ?: 200
                )
            } else {
                candidate
            }
        }
        streamDialog?.updateStreams(
            availableStreams,
            activeIndex = streamSelectionIndex(activeStream)
        )
        if (wasMarkedFailed) {
            Log.i(
                PROVIDER_TAG,
                "Playback succeeded; promoted stream validation label to stream ok " +
                    "provider=${playable.provider.ifBlank { "?" }} quality=${playable.quality}"
            )
        }
    }

    /**
     * Automatically picks the best stream up to 1080p. Higher-bandwidth
     * 1440p/2160p streams remain available in the Streams dialog so the
     * viewer can opt into them explicitly.
     *
     * Before calling [startStreamPlayback] the chosen stream is probed
     * synchronously. A 403 response (typically a Cloudflare "Verify you
     * are human" challenge) is offered to the user as a Cloudflare bypass
     * flow instead of just failing playback.
     */
    private fun playBest(items: List<StreamItem>) {
        val automaticCandidates = items.filterNot {
            (qualityResolution(it.quality) ?: 0) >= 1440
        }
        val chosen = automaticCandidates
            .ifEmpty { items }
            .maxByOrNull { qualityRank(it.quality) }
            ?: items.first()
        activeStream = chosen
        val scheme = chosen.url.substringBefore(':').uppercase()
        Log.i(
            PROVIDER_TAG,
            "playBest picked provider=${chosen.provider.ifBlank { "?" }} " +
                "quality=${chosen.quality} scheme=$scheme " +
                "excludedHighResolution=${items.size - automaticCandidates.size} url=${chosen.url}"
        )
        val resumeMs = consumePendingStartPosition()
        // DahmerMovies playback is served through p.111477.xyz. When no
        // cf_clearance cookie has been captured yet, open the site's root
        // page first so Cloudflare can complete its browser challenge. The
        // resulting cookie is persisted by CloudflareBypassActivity and is
        // attached by PlayerEngine when this stream is retried.
        if (needsDahmerMoviesClearance(chosen)) {
            Log.i(
                TAG,
                "DahmerMovies bulk stream detected; always resolving via CloudflareBypassActivity"
            )
            pendingCloudflareStream = chosen
            pendingCloudflareResumeMs = resumeMs
            launchCloudflareBypass(chosen)
            return
        }
        // Proactive Cloudflare bypass for the oogachaka CDN: if the stream
        // comes from serve.oogachakacdn.store and we don't already have a
        // saved cf_clearance cookie, open the bypass activity immediately
        // instead of waiting for ExoPlayer to surface a generic 403 error.
        if (needsOogachakaBypass(chosen)) {
            Log.w(
                TAG,
                "Oogachaka CDN stream detected without saved cookies; " +
                    "launching CloudflareBypassActivity directly"
            )
            pendingCloudflareStream = chosen
            pendingCloudflareResumeMs = resumeMs
            launchCloudflareBypass(chosen)
            return
        }
        // Pre-flight 403 detection. If the manifest URL is gated by
        // Cloudflare, give the user the option to open the bypass screen
        // *before* ExoPlayer emits a generic "Playback failed" toast.
        if (com.kiduyuk.klausk.kiduyutv.ui.player.directstream.playback.MegaPlaybackToken.needsRefresh(chosen)) {
            startStreamPlayback(chosen, resumeMs)
        } else if (StreamValidator.isDashCandidate(chosen)) {
            preflightDashAndPlay(chosen, resumeMs)
        } else if (needsCloudflareBypass(chosen)) {
            offerCloudflareBypass(chosen, resumeMs)
        } else {
            startStreamPlayback(chosen, resumeMs)
        }
    }

    /**
     * A provider's `dash` hint is only trustworthy after its response begins
     * with an MPD element. This avoids forwarding provider error pages and
     * stale proxy responses into DashMediaSource, which reports opaque 3002
     * malformed-manifest failures.
     */
    private fun preflightDashAndPlay(stream: StreamItem, resumeMs: Long) {
        showStatus(getString(R.string.directstream_activity_checking_dash_manifest), retry = false)
        lifecycleScope.launch {
            val validManifest = withContext(Dispatchers.IO) {
                StreamValidator.validateDashManifest(stream)
            }
            if (isFinishing || isDestroyed) return@launch
            if (validManifest) {
                startStreamPlayback(stream, resumeMs)
                return@launch
            }

            val fallback = availableStreams
                .asSequence()
                .filter { it.url != stream.url && !it.isFailed }
                .sortedByDescending { qualityRank(it.quality) }
                .firstOrNull()
            if (fallback != null) {
                Log.w(
                    PROVIDER_TAG,
                    "DASH manifest rejected; trying fallback provider=${fallback.provider} " +
                        "quality=${fallback.quality}"
                )
                Toast.makeText(
                    this@DirectStreamActivity,
                    "DASH source was invalid; trying another stream",
                    Toast.LENGTH_LONG
                ).show()
                activeStream = fallback
                if (StreamValidator.isDashCandidate(fallback)) {
                    preflightDashAndPlay(fallback, resumeMs)
                } else {
                    startStreamPlayback(fallback, resumeMs)
                }
            } else {
                activeStream = stream
                showStatus(getString(R.string.directstream_activity_this_source_returned_an_invalid_dash), retry = true)
                showPlaybackErrorDialog("Invalid DASH manifest. Choose another stream or retry later.")
            }
        }
    }

    private fun isGoogleusercontentHost(url: String): Boolean =
        runCatching { Uri.parse(url).host.orEmpty() }
            .getOrDefault("")
            .equals(GOOGLE_DOWNLOADS_HOST, ignoreCase = true)

    /**
     * Detects streams hosted on the oogachaka CDN
     * (https://serve.oogachakacdn.store) that do not have a saved
     * `cf_clearance` cookie yet. The oogachaka CDN reliably responds with
     * a 403 challenge to fresh clients, so we short-circuit the
     * probe-and-prompt flow and launch the bypass activity directly.
     */
    private fun needsOogachakaBypass(stream: StreamItem): Boolean {
        if (stream.url.isBlank()) return false
        if (!stream.url.startsWith(OOGACHAKA_STREAM_PREFIX)) return false
        val host = runCatching { Uri.parse(stream.url).host }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
            ?: return false
        val saved = CloudflareBypassActivity.loadCookies(applicationContext, host)
        if (!saved.isNullOrBlank()) {
            Log.i(
                TAG,
                "Oogachaka bypass skipped for $host — saved Cloudflare " +
                    "cookie present (${saved.length} chars)"
            )
            return false
        }
        return true
    }

    /**
     * Only DahmerMovies bulk URLs use the WebView download flow. The resolved
     * retry skips this guard exactly once via [skipDahmerMoviesBypass].
     */
    private fun needsDahmerMoviesClearance(stream: StreamItem): Boolean {
        val isDahmerMovies = isDahmerMoviesStream(stream)
        val needsResolution = isDahmerMovies
        if (needsResolution) {
            Log.i(TAG, "DahmerMovies stream requires interactive download-link resolution")
        }
        return needsResolution
    }

    private fun isDahmerMoviesStream(stream: StreamItem): Boolean =
        stream.url.startsWith(DAHMER_BULK_PREFIX, ignoreCase = true)

    private fun isCfokDownloadStream(stream: StreamItem): Boolean {
        val host = runCatching { Uri.parse(stream.url).host.orEmpty() }.getOrDefault("")
        return host.endsWith(".workers.dev", ignoreCase = true) &&
            host.contains("cfok-", ignoreCase = true)
    }

    private fun containsCfClearance(cookies: String?): Boolean = cookies
        ?.split(';')
        ?.any { entry ->
            entry.substringBefore('=').trim()
                .equals(CloudflareBypassActivity.CF_CLEARANCE_COOKIE, ignoreCase = true) &&
                entry.substringAfter('=', missingDelimiterValue = "").trim().isNotEmpty()
        } == true

    /**
     * Quick check for a Cloudflare-style 403 on [stream]. Returns `true`
     * when the upstream replied with HTTP 403 (a "Verify you are human"
     * challenge) and the host does not already have a saved `cf_clearance`
     * cookie. When a saved cookie is present, the player will use it
     * automatically and the user does not need to be re-prompted.
     */
    private fun needsCloudflareBypass(stream: StreamItem): Boolean {
        // A server-issued Mega token can fail IP validation; refresh it on-device.
        if (com.kiduyuk.klausk.kiduyutv.ui.player.directstream.playback.MegaPlaybackToken.needsRefresh(stream)) return false
        if (stream.url.isBlank()) return false
        // Googleusercontent URLs are already resolved media files. Never
        // route them into the interactive WebView fallback, even on a
        // transient probe failure.
        if (isGoogleusercontentHost(stream.url)) return false
        if (stream.url.startsWith(DAHMER_BULK_PREFIX, ignoreCase = true)) {
            return true
        }
        val host = runCatching { Uri.parse(stream.url).host }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
            ?: return false
        // Skip the probe if we already have a saved cf_clearance for the
        // host — the bypass has been done before and the cookie should
        // already let the request through.
        val saved = CloudflareBypassActivity.loadCookies(applicationContext, host)
        if (!saved.isNullOrBlank()) {
            Log.i(
                TAG,
                "playBest skipping 403 probe for $host — saved Cloudflare " +
                    "cookie present (${saved.length} chars)"
            )
            return false
        }
        // Use the existing in-memory probe result if validateStreamsInBackground
        // has already classified this stream.
        stream.httpStatusCode?.let { code ->
            if (code == 403) return true
        }
        return false
    }

    private fun startStreamPlayback(
        stream: StreamItem,
        startPositionMs: Long = 0L,
        skipDahmerMoviesBypass: Boolean = false,
        skipGoogleusercontentHeaderCapture: Boolean = false
    ) {
        val playableStartPositionMs = playableStartPosition(stream, startPositionMs)
        val streamKey = "${stream.url}|${stream.provider}|${playableStartPositionMs}"
        if (lastStreamPlaybackKey == streamKey && engine.player.currentMediaItem != null) return
        lastStreamPlaybackKey = streamKey
        skipSegmentsFetchJob?.cancel()

        // This also covers stream switching, subtitle reloads and sniffed
        // playback paths that do not pass through playBest().
        // DahmerMovies must resolve the browser redirect whenever an
        // unresolved stream is selected, even if another stream is currently
        // playing and even when a clearance cookie is already saved.
        if (!skipDahmerMoviesBypass && needsDahmerMoviesClearance(stream)) {
            Log.w(
                TAG,
                "startStreamPlayback intercepted DahmerMovies without " +
                    "cf_clearance; opening the full blocked URL"
            )
            pendingCloudflareStream = stream
            pendingCloudflareResumeMs = playableStartPositionMs
            showStatus(getString(R.string.cloudflare_blocked_checking), retry = false)
            showLoadingArtwork()
            launchCloudflareBypass(stream)
            return
        }
        // Pre-load guard: the oogachaka CDN reliably 403s fresh clients, so
        // route every load to the bypass activity before handing the stream
        // to ExoPlayer. Catches streams that bypass the playBest() check
        // (e.g. switchStream, loadExternalSubtitle, sniffed playback).
        if (!engine.player.isPlaying && needsOogachakaBypass(stream)) {
            Log.w(
                TAG,
                "startStreamPlayback intercepted oogachaka stream without " +
                    "saved cookies; launching CloudflareBypassActivity"
            )
            pendingCloudflareStream = stream
            pendingCloudflareResumeMs = playableStartPositionMs
            showStatus(getString(R.string.cloudflare_blocked_checking), retry = false)
            showLoadingArtwork()
            launchCloudflareBypass(stream)
            return
        }
        handlingPlaybackError = false
        lastPlaybackHttpError = null
        activeStream = stream
        applyProviderSkipSegments(stream)
        providerSubtitles = stream.subtitles
        stopWatchProgressUpdates()
        showLoadingArtwork()
        // A replacement MediaSource has its own buffer. Clear the old
        // source's buffered marker so the seek bar reflects the new source
        // as Media3 fills it.
        binding.seekBar.secondaryProgress = 0
        engine.play(stream, playableStartPositionMs, activeSubtitles)
    }

    /**
     * Keep a requested resume position unless the caller has no saved
     * position. Googleusercontent/Vegamovies streams support byte ranges, so
     * Media3 can seek during preparation and resume normally.
     */
    private fun playableStartPosition(stream: StreamItem, requestedPositionMs: Long): Long {
        return requestedPositionMs.coerceAtLeast(0L)
    }

    /**
     * Run a synchronous 403 probe on [stream] and, if the upstream is gated
     * by Cloudflare, display the bypass dialog. A non-403 failure falls
     * through to plain playback so the user still gets a chance to retry.
     */
    private fun offerCloudflareBypass(stream: StreamItem, resumeMs: Long) {
        if (isFinishing || isDestroyed || engine.player.isPlaying) return
        showStatus(getString(R.string.cloudflare_blocked_checking), retry = false)
        showLoadingArtwork()
        cloudflareProbeJob?.cancel()
        cloudflareProbeJob = lifecycleScope.launch {
            val code = withContext(Dispatchers.IO) {
                StreamValidator.probeStatus(stream)
            }
            if (isFinishing || isDestroyed || engine.player.isPlaying) return@launch
            Log.i(
                TAG,
                "Cloudflare probe for ${stream.provider} ${stream.quality} " +
                    "url=${stream.url} -> HTTP $code"
            )
            if (code == 403 && !isGoogleusercontentHost(stream.url)) {
                showCloudflareBypassDialog(stream, resumeMs)
            } else {
                // 2xx, 4xx-other, 5xx, or null (network error): play
                // normally so the user gets a normal failure UI.
                startStreamPlayback(stream, resumeMs)
            }
        }
    }

    /**
     * Show an [AlertDialog] asking the user whether to open the
     * [CloudflareBypassActivity] to solve a 403 challenge. On accept we
     * stash [stream] / [resumeMs] into pending fields so the
     * [cloudflareBypassLauncher] callback can resume playback when the
     * bypass completes. On cancel we fall through to plain playback so
     * the user can pick a different stream from the dialog.
     */
    private fun showCloudflareBypassDialog(stream: StreamItem, resumeMs: Long) {
        if (isFinishing || isDestroyed || engine.player.isPlaying) return
        cloudflareDialog?.takeIf { it.isShowing }?.dismiss()
        engine.pause()
        hideLoadingArtwork()
        showStatus(getString(R.string.cloudflare_blocked_message), retry = false)
        pendingCloudflareStream = stream
        pendingCloudflareResumeMs = resumeMs
        val dialog = AlertDialog.Builder(this)
            .setTitle(R.string.cloudflare_blocked_title)
            .setMessage(R.string.cloudflare_blocked_message)
            .setCancelable(true)
            .setPositiveButton(R.string.cloudflare_blocked_solve) { dialog, _ ->
                dialog.dismiss()
                launchCloudflareBypass(stream)
            }
            .setNegativeButton(R.string.cloudflare_blocked_skip) { dialog, _ ->
                dialog.dismiss()
                pendingCloudflareStream = null
                pendingCloudflareResumeMs = 0L
                // Move to the next best stream instead of starting this one
                // (which would just 403 again). Fall back to the existing
                // "playback failed" UI so the user can pick a different
                // source from the Streams dialog.
                skipToNextAvailableStream()
            }
            .create()
        dialog.setOnDismissListener {
            if (cloudflareDialog === dialog) cloudflareDialog = null
        }
        cloudflareDialog = dialog
        dialog.show()
    }

    /**
     * Launches [CloudflareBypassActivity] in front of the user. The
     * activity loads the gated URL in a WebView and, on success, writes
     * the `cf_clearance` cookie to SharedPreferences and finishes with
     * `RESULT_OK`. Our [cloudflareBypassLauncher] picks that result up and
     * retries [stream].
     */
    private fun launchCloudflareBypass(
        stream: StreamItem,
        preserveCookies: Boolean = false,
        captureResponseHeaders: Boolean = false
    ) {
        // Cloudflare challenges can be scoped to a path/query rather than the
        // host root. Always pass the exact URL that returned 403; invalid stream
        // URLs are rejected instead of silently loading a different host page.
        val fullVerificationUrl = stream.url.trim()
            .takeIf {
                it.startsWith("https://", ignoreCase = true) ||
                    it.startsWith("http://", ignoreCase = true)
            }
        val bypassHost = fullVerificationUrl
            ?.let { url -> runCatching { Uri.parse(url).host.orEmpty() }.getOrDefault("") }
            ?.takeIf { it.isNotBlank() }
        if (bypassHost == null) {
            Log.e(TAG, "Could not resolve a full Cloudflare verification URL")
            return
        }

        val waitForDownload = isDahmerMoviesStream(stream) ||
            isCfokDownloadStream(stream) ||
            captureResponseHeaders
        val intent = Intent(this, CloudflareBypassActivity::class.java).apply {
            putExtra(CloudflareBypassActivity.EXTRA_HOST, bypassHost)
            putExtra(CloudflareBypassActivity.EXTRA_URL, fullVerificationUrl)
            putExtra(
                CloudflareBypassActivity.EXTRA_WAIT_FOR_DOWNLOAD,
                waitForDownload
            )
            putExtra(
                CloudflareBypassActivity.EXTRA_COMPLETE_ON_UNLOCK,
                isCfokDownloadStream(stream) || captureResponseHeaders
            )
            putExtra(
                CloudflareBypassActivity.EXTRA_REQUEST_HEADERS,
                JSONObject(stream.headers).toString()
            )
            putExtra(
                CloudflareBypassActivity.EXTRA_TITLE,
                if (stream.provider.isNotBlank()) {
                    "Verifying ${stream.provider}"
                } else {
                    "Verifying stream"
                }
            )
        }
        Log.i(
            TAG,
            "Launching CloudflareBypassActivity for ${stream.provider} " +
                "${stream.quality} verificationHost=$bypassHost"
        )
        if (preserveCookies) {
            Log.i(
                TAG,
                "Resolved-stream download-lock bypass: preserving existing cookies before " +
                    "opening CloudflareBypassActivity"
            )
            runCatching {
                cloudflareBypassLauncher.launch(intent)
            }.onFailure { error ->
                Log.e(TAG, "Failed to launch CloudflareBypassActivity", error)
                Toast.makeText(
                    this,
                    R.string.cloudflare_bypass_open_failed,
                    Toast.LENGTH_LONG
                ).show()
                pendingCloudflareStream = null
                pendingCloudflareResumeMs = 0L
            }
            return
        }
        if (isClearingCookiesForCloudflareBypass) {
            Log.w(TAG, "Cloudflare bypass launch already waiting for cookie deletion")
            return
        }
        isClearingCookiesForCloudflareBypass = true

        // A new bypass must never inherit a stale Cloudflare session. Clear
        // each cookie store before launching its WebView, and wait for the
        // asynchronous WebView deletion callback so no persisted cookies can
        // be sent with the first challenge request.
        CloudflareBypassActivity.clearAllCookies(applicationContext)
        HttpCookieStore.clearAll()
        val cookieManager = CookieManager.getInstance()
        cookieManager.removeAllCookies {
            cookieManager.flush()
            isClearingCookiesForCloudflareBypass = false
            Log.i(TAG, "Cleared saved WebView, HTTP, and Cloudflare cookies before bypass launch")
            runCatching {
                cloudflareBypassLauncher.launch(intent)
            }.onFailure { error ->
                Log.e(TAG, "Failed to launch CloudflareBypassActivity", error)
                Toast.makeText(
                    this,
                    R.string.cloudflare_bypass_open_failed,
                    Toast.LENGTH_LONG
                ).show()
                pendingCloudflareStream = null
                pendingCloudflareResumeMs = 0L
            }
        }
    }

    /**
     * Skip the gated stream and try the next one in [availableStreams].
     * Used when the user dismisses the 403 dialog with "Skip". Falls back
     * to the "playback failed" UI when no alternative is available.
     */
    private fun skipToNextAvailableStream() {
        val candidates = availableStreams
            .filter { it.streamId != activeStream?.streamId }
            .sortedByDescending { qualityRank(it.quality) }
        val next = candidates.firstOrNull()
        if (next == null) {
            showStatus(
                getString(R.string.playback_failed_try_another_stream),
                retry = true
            )
            return
        }
        Log.i(
            PROVIDER_TAG,
            "Skipping Cloudflare-gated stream; trying next best " +
                "provider=${next.provider} quality=${next.quality}"
        )
        activeStream = next
        startStreamPlayback(next, consumePendingStartPosition())
    }

    private fun consumePendingStartPosition(): Long {
        val position = pendingStartPositionMs.coerceAtLeast(0L)
        pendingStartPositionMs = 0L
        return position
    }

    private fun applyPendingReadySeek() {
        val requestedPosition = pendingReadySeekPositionMs
        if (requestedPosition <= 0L) return
        pendingReadySeekPositionMs = 0L
        val duration = engine.player.duration
        val target = if (duration > 0L) {
            requestedPosition.coerceAtMost((duration - 1_000L).coerceAtLeast(0L))
        } else {
            requestedPosition
        }
        engine.player.seekTo(target)
    }

    private fun qualityRank(quality: String): Int {
        return qualityResolution(quality) ?: 0
    }

    private fun qualityResolution(quality: String): Int? {
        val normalized = quality.lowercase()
        if (normalized.contains("4k")) return 2160
        if (normalized.contains("2k")) return 1440
        return Regex("""(\d{3,4})\s*p""")
            .find(normalized)
            ?.groupValues
            ?.getOrNull(1)
            ?.toIntOrNull()
    }

    private fun showStatus(message: String, retry: Boolean) {
        if (::engine.isInitialized && engine.player.isPlaying) {
            binding.playerStatus.setOnClickListener(null)
            binding.playerStatus.visibility = View.GONE
            return
        }
        binding.playerStatus.text = message
        binding.playerStatus.visibility = View.VISIBLE
        if (retry) {
            binding.playerStatus.setOnClickListener { loadCurrentMedia() }
        } else {
            binding.playerStatus.setOnClickListener(null)
        }
    }

    /**
     * Replaces all player buttons with the provider-fetch progress indicator.
     * Each control's original visibility is retained so feature-specific
     * controls (episodes, tracks, and streams) return to the correct state.
     */
    private fun showProviderFetchProgress() {
        if (providerFetchControlVisibility.isEmpty()) {
            listOf(
                binding.topBar,
                binding.btnRewind,
                binding.btnPlayPause,
                binding.btnForward,
                binding.skipOverlayContainer,
                binding.videoBottomStrip
            ).forEach { control ->
                providerFetchControlVisibility[control] = control.visibility
                control.visibility = View.GONE
            }
            binding.providerFetchProgress.reset()
            binding.providerFetchProgress.alpha = 1f
            binding.providerFetchProgress.visibility = View.VISIBLE
        }
        binding.providerFetchProgress.setProviderProgress(completed = 0, total = 0)
    }

    private fun updateProviderFetchProgress(completed: Int, total: Int) {
        if (binding.providerFetchProgress.visibility == View.VISIBLE) {
            binding.providerFetchProgress.setProviderProgress(completed, total)
        }
    }

    private fun showStreamFetchCount() {
        binding.streamFetchCount.text = getString(R.string.stream_fetch_count, 0)
        binding.streamFetchCount.alpha = 1f
        binding.streamFetchCount.visibility = View.VISIBLE
    }

    private fun updateStreamFetchCount(fetchedCount: Int) {
        if (binding.streamFetchCount.visibility == View.VISIBLE) {
            binding.streamFetchCount.text = getString(
                R.string.stream_fetch_count,
                fetchedCount.coerceAtLeast(0)
            )
        }
    }

    private fun hideStreamFetchCount() {
        binding.streamFetchCount.animate().cancel()
        binding.streamFetchCount.visibility = View.GONE
        binding.streamFetchCount.alpha = 1f
    }

    /**
     * The controls are restored only after the indicator's dismiss animation
     * completes, keeping the loading UI free of actionable player buttons.
     */
    private fun hideProviderFetchProgress() {
        if (providerFetchControlVisibility.isEmpty()) return
        binding.providerFetchProgress.animate()
            .alpha(0f)
            .setDuration(180L)
            .withEndAction {
                binding.providerFetchProgress.visibility = View.GONE
                binding.providerFetchProgress.alpha = 1f
                providerFetchControlVisibility.forEach { (control, visibility) ->
                    control.visibility = visibility
                }
                providerFetchControlVisibility.clear()
                updateBottomFocusChain()
            }
            .start()
    }

    private fun showLoadingArtwork() {
        binding.loadingArtwork.animate().cancel()
        binding.loadingArtwork.alpha = 1f
        binding.loadingArtwork.visibility = View.VISIBLE
    }

    private fun hideLoadingArtwork() {
        binding.loadingArtwork.animate()
            .alpha(0f)
            .setDuration(250L)
            .withEndAction {
                binding.loadingArtwork.visibility = View.GONE
                binding.loadingArtwork.alpha = 1f
            }
            .start()
    }

    private fun showBufferingOverlay() {
        binding.bufferingOverlay.visibility = View.VISIBLE
    }

    private fun hideBufferingOverlay() {
        binding.bufferingOverlay.visibility = View.GONE
    }

    // ── Episodes side panel helpers ────────────────────────────────────────

    private fun toggleEpisodesPanel() {
        if (isEpisodesPanelOpen) closeEpisodesPanel() else openEpisodesPanel()
    }

    private fun openEpisodesPanel() {
        if (isEpisodesPanelOpen) return
        if (currentMediaType != TYPE_SERIES) return
        isEpisodesPanelOpen = true

        // Keep the player playing — the user requested "without exiting the player".
        showControls()
        binding.episodesPanelContainer.visibility = View.VISIBLE
        binding.episodesPanelScrim.visibility = View.VISIBLE
        binding.episodesPanelScrim.alpha = 0f
        binding.episodesPanelScrim.animate().alpha(1f).setDuration(180L).start()

        val panelWidth = binding.episodesPanelContainer.width
            .takeIf { it > 0 } ?: (360 * resources.displayMetrics.density).toInt()
        binding.episodesPanelContainer.translationX = -panelWidth.toFloat()
        ObjectAnimator.ofFloat(binding.episodesPanelContainer, "translationX", 0f)
            .apply {
                duration = 220L
                interpolator = AccelerateDecelerateInterpolator()
            }
            .start()

        // Move focus into the panel for D-pad users.
        binding.rvEpisodes.post {
            val target = binding.rvEpisodes.layoutManager
                ?.findViewByPosition(currentEpisode?.minus(1)?.coerceAtLeast(0) ?: 0)
            (target ?: binding.rvEpisodes).requestFocus()
        }

        loadEpisodesForCurrentSeason()
    }

    private fun closeEpisodesPanel() {
        if (!isEpisodesPanelOpen) return
        isEpisodesPanelOpen = false
        val panelWidth = binding.episodesPanelContainer.width
            .takeIf { it > 0 } ?: (360 * resources.displayMetrics.density).toInt()
        ObjectAnimator.ofFloat(binding.episodesPanelContainer, "translationX", -panelWidth.toFloat())
            .apply {
                duration = 200L
                interpolator = AccelerateDecelerateInterpolator()
                addListener(object : AnimatorListenerAdapter() {
                    override fun onAnimationEnd(animation: Animator) {
                        binding.episodesPanelContainer.visibility = View.GONE
                    }
                })
            }
            .start()
        binding.episodesPanelScrim.animate()
            .alpha(0f)
            .setDuration(180L)
            .withEndAction { binding.episodesPanelScrim.visibility = View.GONE }
            .start()

        // Return focus to the button that opened the panel.
        binding.btnEpisodes.requestFocus()
    }

    private fun loadEpisodesForCurrentSeason() {
        val season = currentSeason ?: return
        val tmdbId = currentTmdbId.takeIf { it > 0 } ?: return

        if (cachedSeasonFor == season && cachedSeasonDetail != null) {
            bindEpisodes(cachedSeasonDetail!!)
            return
        }

        if (episodeFetchJob?.isActive == true && cachedSeasonFor == season) return

        binding.tvEpisodesPanelStatus.visibility = View.VISIBLE
        binding.tvEpisodesPanelStatus.text = getString(R.string.episode_panel_loading)

        episodeFetchJob?.cancel()
        episodeFetchJob = lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) {
                repository.getSeasonDetail(tmdbId, season)
            }
            result
                .onSuccess { detail ->
                    cachedSeasonDetail = detail
                    cachedSeasonFor = season
                    bindEpisodes(detail)
                }
                .onFailure { e ->
                    Log.w(TAG, "Failed to load season $season: ${e.message}")
                    binding.tvEpisodesPanelStatus.text =
                        getString(R.string.episode_panel_error)
                }
        }
    }

    private fun bindEpisodes(detail: SeasonDetail) {
        val episodes = detail.episodes.sortedBy { it.episodeNumber }
        if (binding.tvEpisodesPanelHeader.text.toString() == buildString {
                append(detail.name)
                append(" — ")
                append(episodes.size)
                append(if (episodes.size == 1) " episode" else " episodes")
            } && episodeAdapter.currentList == episodes) {
            return
        }

        binding.tvEpisodesPanelStatus.visibility = View.GONE
        binding.tvEpisodesPanelHeader.text = buildString {
            append(detail.name)
            append(" — ")
            append(episodes.size)
            append(if (episodes.size == 1) " episode" else " episodes")
        }
        episodeAdapter.setCurrentlyPlaying(currentEpisode)
        episodeAdapter.submitList(episodes)
    }

    private fun onEpisodeSelected(episode: Episode) {
        if (currentMediaType != TYPE_SERIES) return
        if (episode.seasonNumber == currentSeason && episode.episodeNumber == currentEpisode) {
            // Tapped the row that is already playing — just close the panel.
            closeEpisodesPanel()
            return
        }
        playEpisode(episode)
    }

    private fun playEpisode(episode: Episode) {
        // Persist the user's progress for the episode they're leaving so the
        // new instance of the activity can resume at the right place if the
        // user comes back.
        persistWatchProgress()

        val newIntent = DirectStreamActivity.createIntent(
            context = this,
            tmdbId = currentTmdbId,
            isTv = true,
            season = episode.seasonNumber,
            episode = episode.episodeNumber,
            title = currentTitle.substringBefore(" • "),
            posterPath = currentPosterPath,
            backdropPath = currentBackdropPath,
            overview = currentOverview,
            voteAverage = currentVoteAverage,
            releaseDate = currentReleaseDate
        )
        // Preserve the provider choice. Do not copy sniffed-stream extras:
        // those URLs belong to the old episode and would cause the new player
        // instance to replay the old captured stream instead of fetching the
        // selected episode.
        intent.getStringExtra(EXTRA_PROVIDER)?.let { newIntent.putExtra(EXTRA_PROVIDER, it) }

        // Cancel any in-flight panel fetch and dismiss the panel cleanly
        // *before* finishing so the user does not see the panel "snap shut"
        // after the new activity is already on top.
        episodeFetchJob?.cancel()
        isEpisodesPanelOpen = false
        binding.episodesPanelContainer.visibility = View.GONE
        binding.episodesPanelScrim.visibility = View.GONE

        DirectStreamLauncher.launch(this, newIntent)
        finish()
    }

    private fun showExitConfirmationDialog() {
        if (quitDialog?.isShowing == true) return
        quitDialog = QuitDialog(
            context = this,
            title = getString(R.string.player_activity_stop_playback),
            message = getString(R.string.player_activity_are_you_sure_you_want_to_stop_playback_and),
            positiveButtonText = getString(R.string.player_activity_stop),
            negativeButtonText = getString(R.string.player_activity_continue),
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

    private val hideControlsRunnable = Runnable {
        if (
            !controlsLockedVisible &&
            trackDialog?.isShowing != true &&
            streamDialog?.isShowing != true &&
            subtitleDialog?.isShowing != true
        ) {
            binding.overlayControls.visibility = View.GONE
        }
    }

    private fun showControls() {
        if (binding.overlayControls.visibility == View.VISIBLE) {
            uiHandler.removeCallbacks(hideControlsRunnable)
            uiHandler.postDelayed(hideControlsRunnable, 4_000)
            return
        }
        uiHandler.removeCallbacks(hideControlsRunnable)
        binding.overlayControls.visibility = View.VISIBLE
        if (!isPlaybackBuffering && binding.btnPlayPause.visibility == View.VISIBLE) {
            binding.btnPlayPause.post { binding.btnPlayPause.requestFocus() }
        }
        uiHandler.postDelayed(hideControlsRunnable, 4_000)
    }

    private fun updateBottomFocusChain() {
        val controls = listOf(
            binding.btnPreviousEpisode,
            binding.btnFill,
            binding.btnPlayerSubtitles,
            binding.btnPlayerTracks,
            binding.btnPlayerStreams,
            binding.btnReloadStreams,
            binding.btnVolume,
            binding.btnNextEpisode,
            binding.btnEpisodes
        ).filter { it.visibility == View.VISIBLE }

        val signature = buildString {
            controls.forEachIndexed { index, control ->
                append(control.id)
                append(':')
                append(control.visibility)
                append('|')
                append(index)
                append(';')
            }
            append(binding.btnPlayPause.id)
        }
        if (signature == lastFocusChainSignature) return
        lastFocusChainSignature = signature

        controls.forEachIndexed { index, control ->
            control.nextFocusLeftId = controls[(index - 1 + controls.size) % controls.size].id
            control.nextFocusRightId = controls[(index + 1) % controls.size].id
            control.nextFocusUpId = binding.btnPlayPause.id
        }
        binding.btnPlayPause.nextFocusDownId = binding.seekBar.id
        binding.seekBar.nextFocusUpId = binding.btnPlayPause.id
        binding.seekBar.nextFocusDownId = controls.firstOrNull()?.id ?: View.NO_ID
    }

    private fun handleSeekBarRemoteKey(event: KeyEvent, direction: Int): Boolean {
        val duration = engine.player.duration
        if (duration <= 0L) return true

        return when (event.action) {
            KeyEvent.ACTION_DOWN -> {
                binding.seekBar.setDurationMs(duration)
                remoteSeekInProgress = true
                userSeeking = true
                controlsLockedVisible = true

                val nextProgress = (binding.seekBar.progress +
                    (direction * REMOTE_SEEK_PROGRESS_STEP)).coerceIn(0, binding.seekBar.max)
                binding.seekBar.progress = nextProgress
                binding.tvCurrentTime.text =
                    formatPlaybackTime(binding.seekBar.getPositionMsFromProgress())
                true
            }
            KeyEvent.ACTION_UP -> {
                completeRemoteSeek()
                true
            }
            else -> true
        }
    }

    private fun completeRemoteSeek() {
        if (!remoteSeekInProgress) return
        remoteSeekInProgress = false
        val duration = engine.player.duration
        if (duration > 0L) {
            engine.player.seekTo(binding.seekBar.getPositionMsFromProgress())
        }
        userSeeking = false
        controlsLockedVisible = false
        showControls()
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        // Track dialog swallows its own back key; defer to the dialog first.
        if (trackDialog?.isShowing == true) {
            return super.dispatchKeyEvent(event)
        }
        if (streamDialog?.isShowing == true) {
            return super.dispatchKeyEvent(event)
        }
        if (subtitleDialog?.isShowing == true) {
            return super.dispatchKeyEvent(event)
        }
        showControls()
        when (event.keyCode) {
            KeyEvent.KEYCODE_MEDIA_REWIND -> {
                if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                    engine.seekBy(-SEEK_STEP_MS)
                }
                return true
            }

            KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> {
                if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                    engine.seekBy(SEEK_STEP_MS)
                }
                return true
            }

            KeyEvent.KEYCODE_MEDIA_PLAY -> {
                if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                    engine.resume()
                }
                return true
            }

            KeyEvent.KEYCODE_MEDIA_PAUSE -> {
                if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                    engine.pause()
                }
                return true
            }

            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
                if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                    if (engine.player.isPlaying) engine.pause() else engine.resume()
                }
                return true
            }

            KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_ESCAPE -> {
                if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                    if (isEpisodesPanelOpen) {
                        closeEpisodesPanel()
                    } else {
                        showExitConfirmationDialog()
                    }
                    return true
                }
                return true
            }

//            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
//                if (event.action == KeyEvent.ACTION_UP) {
//                    if (engine.player.isPlaying) engine.pause() else engine.resume()
//                    return true
//                }
//            }

            // KeyEvent.KEYCODE_DPAD_LEFT -> {
            //     return handleSkip(event.action, -1)
            // }

            // KeyEvent.KEYCODE_DPAD_RIGHT -> {
            //     return handleSkip(event.action, +1)
            // }
        }
        return super.dispatchKeyEvent(event)
    }

    private fun handleSkip(action: Int, dir: Int): Boolean = when (action) {
        KeyEvent.ACTION_DOWN -> {
            if (skipDirection != dir) {
                stopSkipRamp()
                skipDirection = dir
                skipHoldStart = System.currentTimeMillis()
                engine.seekBy(dir * SKIP_SEC_MIN * 1000L)
                uiHandler.postDelayed(skipRampTick, SKIP_REPEAT_MS)
            }
            true
        }
        KeyEvent.ACTION_UP -> {
            stopSkipRamp()
            true
        }
        else -> false
    }

    private fun stopSkipRamp() {
        skipDirection = 0
        uiHandler.removeCallbacks(skipRampTick)
    }

    private data class ResumeHistory(
        val positionMs: Long,
        val durationMs: Long = 0L,
        val season: Int? = null,
        val episode: Int? = null,
        val updatedAt: Long = 0L,
        val source: String
    )

    private fun checkAndAddToWatchHistory() {
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val isTv = currentMediaType == TYPE_SERIES
                val localHistory = repository.getWatchHistoryItem(
                    this@DirectStreamActivity,
                    currentTmdbId,
                    isTv
                )
                val firebaseHistory = if (AuthManager.isSignedIn.value) {
                    withTimeoutOrNull(FIREBASE_HISTORY_TIMEOUT_MS) {
                        FirebaseManager.getWatchHistoryOnce()
                    }
                } else {
                    Log.d(TAG, "[WatchHistory] User is signed out; skipping Firebase read")
                    null
                }
                val remoteHistory = extractFirebaseResumeHistory(firebaseHistory, isTv)
                val localResume = localHistory?.let {
                    ResumeHistory(
                        positionMs = it.playbackPosition.coerceAtLeast(0L),
                        season = it.seasonNumber,
                        episode = it.episodeNumber,
                        updatedAt = it.lastWatched,
                        source = "local"
                    )
                }
                val selectedResume = listOfNotNull(localResume, remoteHistory)
                    .filter { historyMatchesCurrentMedia(it, isTv) }
                    .maxWithOrNull(
                        compareBy<ResumeHistory> { it.updatedAt }
                            .thenBy { it.positionMs }
                    )
                val requestedResumePosition = intent
                    .getLongExtra(EXTRA_RESUME_POSITION_MS, -1L)
                    .takeIf { it >= 0L }
                val resumePosition = requestedResumePosition
                    ?: selectedResume?.positionMs?.coerceAtLeast(0L)
                    ?: 0L

                pendingStartPositionMs = resumePosition
                Log.i(
                    TAG,
                    "[WatchHistory] Resume resolved from ${selectedResume?.source ?: "new history"} " +
                        "at ${resumePosition}ms"
                )

                if (localHistory == null) {
                    DatabaseManager.addToWatchHistoryAsync(
                        id = currentTmdbId,
                        mediaType = if (isTv) "tv" else "movie",
                        title = currentTitle,
                        overview = currentOverview,
                        posterPath = currentPosterPath,
                        backdropPath = currentBackdropPath,
                        voteAverage = currentVoteAverage,
                        releaseDate = currentReleaseDate,
                        seasonNumber = currentSeason.takeIf { isTv },
                        episodeNumber = currentEpisode.takeIf { isTv },
                        playbackPosition = resumePosition
                    )
                } else {
                    val mediaType = if (isTv) "tv" else "movie"
                    DatabaseManager.watchHistoryDao().updatePlaybackPosition(
                        currentTmdbId,
                        mediaType,
                        resumePosition
                    )
                    if (isTv) {
                        DatabaseManager.watchHistoryDao().updateEpisodeInfo(
                            currentTmdbId,
                            mediaType,
                            currentSeason ?: 1,
                            currentEpisode ?: 1
                        )
                    }
                }
                syncWatchHistory(
                    position = resumePosition,
                    duration = selectedResume?.durationMs ?: 0L
                )
            } catch (error: Exception) {
                Log.e(TAG, "[WatchHistory] Could not initialize playback progress", error)
            }

            withContext(Dispatchers.Main) {
                watchHistoryReady = true
                val sniffedUrl = intent.getStringExtra(EXTRA_SNIFFED_URL)
                if (sniffedUrl.isNullOrBlank()) {
                    loadCurrentMedia()
                } else {
                    playSniffedStream(sniffedUrl)
                }
            }
        }
    }

    private fun extractFirebaseResumeHistory(
        watchHistory: Map<String, Any>?,
        isTv: Boolean
    ): ResumeHistory? {
        val mediaCollection = watchHistory
            ?.get(if (isTv) "tv" else "movies") as? Map<*, *>
            ?: return null
        val media = mediaCollection.entries
            .firstOrNull { it.key.toString() == currentTmdbId.toString() }
            ?.value as? Map<*, *>
            ?: return null

        return ResumeHistory(
            positionMs = media.longValue("playbackPosition").coerceAtLeast(0L),
            durationMs = media.longValue("duration").coerceAtLeast(0L),
            season = media.intValueOrNull("seasonNumber"),
            episode = media.intValueOrNull("episodeNumber"),
            updatedAt = media.longValue("updatedAt"),
            source = "firebase"
        )
    }

    private fun historyMatchesCurrentMedia(history: ResumeHistory, isTv: Boolean): Boolean {
        return !isTv ||
            (history.season == currentSeason && history.episode == currentEpisode)
    }

    private fun Map<*, *>.longValue(key: String): Long {
        return when (val value = this[key]) {
            is Number -> value.toLong()
            is String -> value.toLongOrNull() ?: 0L
            else -> 0L
        }
    }

    private fun Map<*, *>.intValueOrNull(key: String): Int? {
        return when (val value = this[key]) {
            is Number -> value.toInt()
            is String -> value.toIntOrNull()
            else -> null
        }
    }

    private fun startWatchProgressUpdates() {
        uiHandler.removeCallbacks(watchProgressTick)
        uiHandler.postDelayed(watchProgressTick, WATCH_PROGRESS_INTERVAL_MS)
    }

    private fun stopWatchProgressUpdates() {
        uiHandler.removeCallbacks(watchProgressTick)
    }

    private fun persistWatchProgress(positionOverrideMs: Long? = null) {
        if (
            !watchHistoryReady ||
            !::engine.isInitialized ||
            engine.player.currentMediaItem == null ||
            currentTmdbId <= 0
        ) return

        val isTv = currentMediaType == TYPE_SERIES
        val mediaType = if (isTv) "tv" else "movie"
        val position = (positionOverrideMs ?: engine.player.currentPosition).coerceAtLeast(0L)
        val duration = engine.player.duration.takeIf { it > 0 } ?: 0L
        val season = currentSeason
        val episode = currentEpisode

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                DatabaseManager.watchHistoryDao().updatePlaybackProgress(
                    currentTmdbId,
                    mediaType,
                    position,
                    duration
                )
                if (isTv) {
                    DatabaseManager.watchHistoryDao().updateEpisodeInfo(
                        currentTmdbId,
                        mediaType,
                        season ?: 1,
                        episode ?: 1
                    )
                }
                syncWatchHistory(position, duration, season, episode)
            } catch (error: Exception) {
                Log.e(TAG, "[WatchHistory] Could not persist playback progress", error)
            }
        }
    }

    private fun resetWatchProgressForCurrentEpisode() {
        if (currentMediaType != TYPE_SERIES) return
        val season = currentSeason ?: 1
        val episode = currentEpisode ?: 1
        lifecycleScope.launch(Dispatchers.IO) {
            DatabaseManager.watchHistoryDao().updatePlaybackPosition(currentTmdbId, "tv", 0L)
            DatabaseManager.watchHistoryDao().updateEpisodeInfo(
                currentTmdbId,
                "tv",
                season,
                episode
            )
            syncWatchHistory(0L, 0L, season, episode)
        }
    }

    private suspend fun syncWatchHistory(
        position: Long,
        duration: Long,
        season: Int? = currentSeason,
        episode: Int? = currentEpisode
    ) {
        if (!AuthManager.isSignedIn.value) {
            Log.d(TAG, "[WatchHistory] User is signed out; skipping Firebase write")
            return
        }
        val isTv = currentMediaType == TYPE_SERIES
        FirebaseManager.syncWatchHistory(
            tmdbId = currentTmdbId,
            isTv = isTv,
            seasonNumber = season.takeIf { isTv },
            episodeNumber = episode.takeIf { isTv },
            playbackPosition = position,
            duration = duration,
            title = currentTitle,
            overview = currentOverview,
            posterPath = currentPosterPath,
            backdropPath = currentBackdropPath,
            voteAverage = currentVoteAverage,
            releaseDate = currentReleaseDate
        ).await()
    }

    override fun onStart() {
        super.onStart()
        if (::engine.isInitialized) engine.resume()
        if (
            watchHistoryReady &&
            ::engine.isInitialized &&
            engine.player.playbackState == Player.STATE_READY
        ) {
            startWatchProgressUpdates()
        }
    }

    override fun onStop() {
        stopWatchProgressUpdates()
        cancelNextEpisodeCountdown()
        if (::engine.isInitialized && !restartingForReload) {
            persistWatchProgress()
            engine.pause()
        }
        super.onStop()
    }

    override fun onDestroy() {
        cancelAutoSkipCountdown()
        cancelNextEpisodeCountdown()
        streamJob?.cancel()
        nextEpisodePreloadJob?.cancel()
        nextEpisodePreloadJob = null
        preloadedNextEpisode = null
        subtitleJob?.cancel()
        cloudflareProbeJob?.cancel()
        cloudflareProbeJob = null
        episodeFetchJob?.cancel()
        episodeFetchJob = null
        autoAdvanceJob?.cancel()
        autoAdvanceJob = null
        episodeDurationFetchJob?.cancel()
        episodeDurationFetchJob = null
        skipSegmentsFetchJob?.cancel()
        skipSegmentsFetchJob = null
        trackDialog?.takeIf { it.isShowing }?.dismiss()
        trackDialog = null
        streamDialog?.takeIf { it.isShowing }?.dismiss()
        streamDialog = null
        subtitleDialog?.takeIf { it.isShowing }?.dismiss()
        subtitleDialog = null
        noStreamsDialog?.takeIf { it.isShowing }?.dismiss()
        noStreamsDialog = null
        backendDownDialog?.takeIf { it.isShowing }?.dismiss()
        backendDownDialog = null
        quitDialog?.takeIf { it.isShowing }?.dismiss()
        quitDialog = null
        cloudflareDialog?.takeIf { it.isShowing }?.dismiss()
        cloudflareDialog = null
        playbackErrorDialog?.takeIf { it.isShowing }?.dismiss()
        playbackErrorDialog = null
        streamAdPromptDialog?.takeIf { it.isShowing }?.dismiss()
        streamAdPromptDialog = null
        adLoadingDialog?.takeIf { it.isShowing }?.dismiss()
        adLoadingDialog = null
        adFailureDialog?.takeIf { it.isShowing }?.dismiss()
        adFailureDialog = null
        playerTooltips.values.forEach(Balloon::dismiss)
        playerTooltips.clear()
        activePlayerTooltip = null
        pendingCloudflareStream = null
        pendingCloudflareResumeMs = 0L
        uiHandler.removeCallbacksAndMessages(null)
        if (::engine.isInitialized) engine.release()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "KiduyuLitePlayer"
        private const val PROVIDER_TAG = "KiduyuLiteProvider"
        private const val HTTP_NOT_FOUND = 404
        private const val UNITY_AD_LOAD_TIMEOUT_MS = 5_000L
        private const val UNITY_AD_LOAD_POLL_MS = 100L
        private const val SKIP_DURATION_POLL_INTERVAL_MS = 100L
        private const val NEXT_EPISODE_PRELOAD_WINDOW_MS = 5 * 60 * 1000L
        private const val NEXT_EPISODE_COUNTDOWN_TRIGGER_MS = 90_000L
        private const val NEXT_EPISODE_COUNTDOWN_SECONDS = 5

        const val EXTRA_TYPE = "MEDIA_TYPE"
        const val EXTRA_IS_TV = "IS_TV"
        const val EXTRA_TMDB_ID = "TMDB_ID"
        const val EXTRA_IMDB_ID = "IMDB_ID"
        const val EXTRA_SEASON = "SEASON_NUMBER"
        const val EXTRA_EPISODE = "EPISODE_NUMBER"
        const val EXTRA_PROVIDER = "PROVIDER"
        const val EXTRA_BACKDROP_URL = "BACKDROP_PATH"
        const val EXTRA_TITLE = "TITLE"
        const val EXTRA_POSTER_PATH = "POSTER_PATH"
        const val EXTRA_OVERVIEW = "OVERVIEW"
        const val EXTRA_VOTE_AVERAGE = "VOTE_AVERAGE"
        const val EXTRA_RELEASE_DATE = "RELEASE_DATE"
        const val EXTRA_SNIFFED_URL = "SNIFFED_STREAM_URL"
        const val EXTRA_SNIFFED_HEADERS = "SNIFFED_STREAM_HEADERS"
        const val EXTRA_SNIFFED_COOKIE = "SNIFFED_STREAM_COOKIE"
        const val EXTRA_SNIFFED_TYPE = "SNIFFED_STREAM_TYPE"
        const val EXTRA_SNIFFED_MIME_TYPE = "SNIFFED_STREAM_MIME_TYPE"
        const val EXTRA_SNIFFED_SUBTITLES = "SNIFFED_SUBTITLES"
        const val EXTRA_RESUME_POSITION_MS = "RESUME_POSITION_MS"

        const val RESULT_SHOW_STREAM_LINKS = android.app.Activity.RESULT_FIRST_USER + 2801

        fun createIntent(
            context: Context,
            tmdbId: Int,
            isTv: Boolean,
            season: Int? = null,
            episode: Int? = null,
            imdbId: String? = null,
            title: String = "",
            posterPath: String? = null,
            backdropPath: String? = null,
            overview: String? = null,
            voteAverage: Double = 0.0,
            releaseDate: String? = null
        ): Intent {
            return Intent(context, DirectStreamActivity::class.java).apply {
            putExtra(EXTRA_TMDB_ID, tmdbId)
            putExtra(EXTRA_IMDB_ID, imdbId)
            putExtra(EXTRA_TYPE, if (isTv) TYPE_SERIES else TYPE_MOVIE)
            putExtra(EXTRA_IS_TV, isTv)
            putExtra(EXTRA_SEASON, season ?: 0)
            putExtra(EXTRA_EPISODE, episode ?: 0)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_POSTER_PATH, posterPath)
            putExtra(EXTRA_BACKDROP_URL, backdropPath)
            putExtra(EXTRA_OVERVIEW, overview)
            putExtra(EXTRA_VOTE_AVERAGE, voteAverage)
            putExtra(EXTRA_RELEASE_DATE, releaseDate)
            }
        }

        fun createSniffedIntent(
            context: Context,
            tmdbId: Int,
            isTv: Boolean,
            season: Int?,
            episode: Int?,
            title: String,
            posterPath: String?,
            backdropPath: String?,
            overview: String?,
            voteAverage: Double,
            releaseDate: String?,
            streamUrl: String,
            headers: Map<String, String>,
            cookie: String?,
            type: String,
            mimeType: String,
            subtitles: List<SniffedSubtitle>
        ): Intent = createIntent(
            context = context,
            tmdbId = tmdbId,
            isTv = isTv,
            season = season,
            episode = episode,
            title = title,
            posterPath = posterPath,
            backdropPath = backdropPath,
            overview = overview,
            voteAverage = voteAverage,
            releaseDate = releaseDate
        ).apply {
            putExtra(EXTRA_SNIFFED_URL, streamUrl)
            putExtra(EXTRA_SNIFFED_HEADERS, JSONObject(headers).toString())
            putExtra(EXTRA_SNIFFED_COOKIE, cookie)
            putExtra(EXTRA_SNIFFED_TYPE, type)
            putExtra(EXTRA_SNIFFED_MIME_TYPE, mimeType)
            putExtra(
                EXTRA_SNIFFED_SUBTITLES,
                JSONArray().apply {
                    subtitles.forEach { subtitle ->
                        put(
                            JSONObject()
                                .put("url", subtitle.url)
                                .put("mimeType", subtitle.mimeType)
                                .put("headers", JSONObject(subtitle.headers))
                                .put("cookie", subtitle.cookie.orEmpty())
                        )
                    }
                }.toString()
            )
        }

        const val TYPE_MOVIE  = "movie"
        const val TYPE_SERIES = "series"

        private const val OOGACHAKA_STREAM_PREFIX = "https://serve.oogachakacdn.store"
        private const val DAHMER_BULK_PREFIX = "https://p.111477.xyz/bulk?u="
        private const val GOOGLE_DOWNLOADS_HOST = "video-downloads.googleusercontent.com"

        private const val SKIP_SEC_MIN = 30
        private const val WATCH_PROGRESS_INTERVAL_MS = 15_000L
        private const val FIREBASE_HISTORY_TIMEOUT_MS = 8_000L
        private const val SKIP_SEC_MAX = 60
        private const val SEEK_STEP_MS = 30_000L
        // One D-pad press moves 1% of the media duration; repeat presses support fast seeking.
        private const val REMOTE_SEEK_PROGRESS_STEP = 10
        private const val SKIP_RAMP_DURATION_MS = 5_000L
        private const val SKIP_REPEAT_MS = 600L
    }

    private fun normalizeArtworkUrl(path: String?): String? = when {
        path.isNullOrBlank() -> null
        path.startsWith("http://") || path.startsWith("https://") -> path
        else -> "https://image.tmdb.org/t/p/original/${path.trimStart('/')}"
    }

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
}
