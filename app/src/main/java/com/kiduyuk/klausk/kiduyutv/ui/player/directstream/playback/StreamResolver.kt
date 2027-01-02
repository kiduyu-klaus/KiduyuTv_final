package com.kiduyuk.klausk.kiduyutv.ui.player.directstream.playback

import android.util.Log
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.api.ProvidersApi
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.api.ProvidersApiHttpException
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.model.StreamItem
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.model.StreamResponse
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

/**
 * Fetches streams from the kiduyuTv_providers server and surfaces them as a
 * single list. When the aggregate provider is selected, the resolver first
 * reads the live provider configuration and then queries every enabled
 * provider individually so one slow or failing scraper does not hide the
 * streams returned by the others.
 */
class StreamResolver {

    private val tag = "KiduyuLiteProvider"

    /** Short label for a provider failure, used in the retry log lines. */
    private fun describeFailure(error: Throwable): String =
        if (error is ProvidersApiHttpException) "HTTP ${error.statusCode}"
        else error.message?.takeIf { it.isNotBlank() } ?: "request error"

    private companion object {
        /**
         * The TV player's provider fan-out. Each provider request is a blocking
         * HTTP call on its own IO thread, so seven permits means seven threads
         * talking to the backend at once.
         */
        const val PROVIDER_FETCH_THREADS = 7
        const val EXCLUDED_STREAM_EXTENSION = ".zip"
    }

    /**
     * Returns the providers that are enabled and compatible with this title, in
     * the order the backend configures them.
     *
     * The phone player walks this list one entry at a time and stops at the first
     * provider that returns streams, so it never fans out to every provider
     * unless the earlier ones come back empty.
     */
    suspend fun providersFor(
        type: String,
        tmdbId: Int,
        provider: StreamProviderChoice = StreamCatalog.default,
        endpoint: String? = null
    ): ProvidersApi.ProviderRoute = withContext(Dispatchers.IO) {
        ProvidersApi.requireBackendAvailable(endpoint)
        val route = ProvidersApi.providerRouteForMedia(type, tmdbId, endpoint)
        val preferred = provider.key
            .takeIf { it.isNotBlank() }
            ?.let { key -> route.providerNames.firstOrNull { it.equals(key, ignoreCase = true) } }
        if (preferred == null) {
            if (provider.key.isNotBlank()) {
                Log.w(
                    tag,
                    "Saved provider ${provider.key} is not enabled or compatible with this media; " +
                        "walking the compatible enabled providers"
                )
            }
            // The full list stays available so the server picker can offer every
            // enabled provider, not just the saved one.
            route
        } else {
            route.copy(
                providerNames = listOf(preferred) +
                    route.providerNames.filterNot { it.equals(preferred, ignoreCase = true) }
            )
        }
    }

    /**
     * Fetches streams from a single provider, using the same two-attempt rule as
     * [load]: a provider that answers with no streams, or fails with any request
     * error, is tried once more before it counts as empty.
     *
     * The phone player calls this once per provider and only moves on when the
     * current provider answers, so exactly one provider request is ever in
     * flight on a phone. Do not fan out here: that is what [load] is for.
     */
    suspend fun streamsFrom(
        route: ProvidersApi.ProviderRoute,
        providerName: String,
        tmdbId: Int,
        season: Int? = null,
        episode: Int? = null,
        endpoint: String? = null,
        onRetry: suspend () -> Unit = {}
    ): List<StreamItem> = withContext(Dispatchers.IO) {
        var response: StreamResponse? = null
        var failure: Throwable? = null

        repeat(2) { attempt ->
            if (response?.streams?.isNotEmpty() == true) return@repeat

            try {
                val result = ProvidersApi.streams(
                    type = route.streamType,
                    tmdbId = tmdbId,
                    season = season,
                    episode = episode,
                    provider = providerName,
                    endpoint = endpoint
                )
                response = result
                if (result.streams.isEmpty() && attempt == 0) {
                    Log.w(tag, "Provider $providerName returned no streams; retrying stream fetch")
                    onRetry()
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                failure = error
                if (attempt == 0) {
                    Log.w(
                        tag,
                        "Provider $providerName failed with ${describeFailure(error)}; retrying stream fetch"
                    )
                    onRetry()
                }
            }
        }

        val streams = response?.streams.orEmpty()
        if (response == null) {
            Log.w(tag, "Provider $providerName failed: ${failure?.message}")
        } else {
            Log.i(tag, "Provider $providerName returned ${streams.size} streams")
        }

        streams
            .filterNot { stream ->
                val urlWithoutQuery = stream.url.substringBefore('?').substringBefore('#')
                urlWithoutQuery.endsWith(EXCLUDED_STREAM_EXTENSION, ignoreCase = true)
            }
            .distinctBy { "${it.provider.lowercase()}|${it.url}" }
    }

    /**
     * Returns the combined stream list in provider response order. For series
     * titles, both [season] and [episode] are required and must be > 0.
     * Every enabled provider is queried, with at most seven requests active at
     * once; [provider] only moves the saved provider to the front. [onProviderProgress]
     * is invoked after each provider completes, so its [index] is the number
     * of completed providers. [onProviderRetry] is invoked before retrying a
     * failed or empty request. [onStreamProgress] reports the aggregate number
     * of streams returned so far as provider requests complete.
     */
    suspend fun load(
        type: String,
        tmdbId: Int,
        season: Int? = null,
        episode: Int? = null,
        provider: StreamProviderChoice = StreamCatalog.default,
        endpoint: String? = null,
        onHealthCheckStart: suspend () -> Unit = {},
        onHealthCheckPassed: suspend () -> Unit = {},
        onProviderDiscoveryStart: suspend () -> Unit = {},
        onProviderStreamsStart: suspend (totalProviders: Int) -> Unit = {},
        onProviderStarted: suspend (index: Int, total: Int, providerName: String) -> Unit = { _, _, _ -> },
        onProviderFinished: suspend (index: Int, total: Int, providerName: String, streamCount: Int, failed: Boolean) -> Unit = { _, _, _, _, _ -> },
        onProviderProgress: suspend (index: Int, total: Int, providerName: String) -> Unit = { _, _, _ -> },
        onProviderRetry: suspend (index: Int, total: Int, providerName: String) -> Unit = { _, _, _ -> },
        onStreamProgress: suspend (fetchedCount: Int) -> Unit = {}
    ): List<StreamItem> = withContext(Dispatchers.IO) {
        onHealthCheckStart()
        ProvidersApi.requireBackendAvailable(endpoint)
        onHealthCheckPassed()

        // Use the backend's category assignments and anime route. This keeps
        // provider compatibility authoritative on the server.
        onProviderDiscoveryStart()
        val providerRoute = ProvidersApi.providerRouteForMedia(type, tmdbId, endpoint)
        val enabledProviderNames = providerRoute.providerNames
        val requestType = providerRoute.streamType
        // The TV player fetches every provider the backend enables for this
        // title. The saved provider used to narrow the request to itself, which
        // hid every stream the other providers could serve and made the TV come
        // back empty while the phone player found those same streams. It now
        // only decides the order, so ties inside playBest stay on it.
        val preferredProvider = provider.key.takeIf { selected ->
            selected.isNotBlank() &&
                enabledProviderNames.any { it.equals(selected, ignoreCase = true) }
        }
        val providerNames = preferredProvider?.let { selected ->
            listOf(enabledProviderNames.first { it.equals(selected, ignoreCase = true) }) +
                enabledProviderNames.filterNot { it.equals(selected, ignoreCase = true) }
        } ?: enabledProviderNames

        if (provider.key.isNotBlank() && preferredProvider == null) {
            Log.w(
                tag,
                "Saved provider ${provider.key} is not enabled or compatible with this media; using compatible enabled providers"
            )
        }

        if (providerNames.isEmpty()) {
            Log.w(tag, "No enabled providers returned by the providers API")
            return@withContext emptyList()
        }

        val totalProviders = providerNames.size
        onProviderStreamsStart(totalProviders)
        val completedProviders = AtomicInteger(0)
        val fetchedStreamCount = AtomicInteger(0)
        val requestLimiter = Semaphore(PROVIDER_FETCH_THREADS)
        Log.i(
            tag,
            "Resolver.load fetching ${providerNames.size} providers with " +
                "$PROVIDER_FETCH_THREADS in flight: ${providerNames.joinToString()}"
        )

        val providerResults = coroutineScope {
            providerNames.mapIndexed { index, providerName ->
                async {
                    requestLimiter.withPermit {
                        onProviderStarted(index + 1, totalProviders, providerName)
                        Log.i(
                            tag,
                            "Resolver.load provider=$providerName type=$requestType category=${providerRoute.category} " +
                                "tmdbId=$tmdbId season=${season ?: "-"} episode=${episode ?: "-"}"
                        )

                        var response: StreamResponse? = null
                        var failure: Throwable? = null
                        repeat(2) { attempt ->
                            if (response?.streams?.isNotEmpty() == true) return@repeat

                            try {
                                val result = ProvidersApi.streams(
                                    type = requestType,
                                    tmdbId = tmdbId,
                                    season = season,
                                    episode = episode,
                                    provider = providerName,
                                    endpoint = endpoint
                                )
                                response = result
                                if (result.streams.isEmpty() && attempt == 0) {
                                    Log.w(
                                        tag,
                                        "Provider $providerName returned no streams; retrying stream fetch"
                                    )
                                    onProviderRetry(index + 1, totalProviders, providerName)
                                }
                            } catch (cancelled: CancellationException) {
                                throw cancelled
                            } catch (error: Exception) {
                                failure = error
                                if (attempt == 0) {
                                    Log.w(
                                        tag,
                                        "Provider $providerName failed with " +
                                            "${describeFailure(error)}; retrying stream fetch"
                                    )
                                    onProviderRetry(index + 1, totalProviders, providerName)
                                }
                            }
                        }

                        val streams = response?.streams.orEmpty()
                        if (response != null) {
                            Log.i(tag, "Provider $providerName returned ${streams.size} streams")
                        } else {
                            Log.w(tag, "Provider $providerName failed: ${failure?.message}")
                        }

                        val completed = completedProviders.incrementAndGet()
                        onProviderFinished(
                            index + 1,
                            totalProviders,
                            providerName,
                            streams.size,
                            response == null
                        )
                        onProviderProgress(completed, totalProviders, providerName)
                        onStreamProgress(fetchedStreamCount.addAndGet(streams.size))
                        streams
                    }
                }
            }.awaitAll()
        }

        // Every stream a provider reports is surfaced. Only genuinely
        // unusable sources are dropped here; duplicate suppression is left to
        // the provider server, because collapsing identical URLs here would hide
        // how many sources a provider actually returned.
        // Order follows configured provider order; completion order is used only
        // for progress reporting.
        providerResults.flatten()
            .filterNot { stream ->
                val urlWithoutQuery = stream.url.substringBefore('?').substringBefore('#')
                urlWithoutQuery.endsWith(EXCLUDED_STREAM_EXTENSION, ignoreCase = true)
            }
            .distinctBy { "${it.provider.lowercase()}|${it.url}" }
            .also {
                Log.i(tag, "Resolver.load returned ${it.size} combined streams")
            }
    }
}
