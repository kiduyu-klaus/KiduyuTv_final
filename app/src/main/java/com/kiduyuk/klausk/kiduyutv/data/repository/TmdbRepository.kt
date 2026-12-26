package com.kiduyuk.klausk.kiduyutv.data.repository

import android.content.Context
import android.util.Log
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.kiduyuk.klausk.kiduyutv.data.api.ApiClient
import com.kiduyuk.klausk.kiduyutv.data.api.SkipDbApiService
import com.kiduyuk.klausk.kiduyutv.data.local.database.DatabaseManager
import com.kiduyuk.klausk.kiduyutv.data.local.entity.CachedMovieEntity
import com.kiduyuk.klausk.kiduyutv.data.local.entity.CachedTvShowEntity
import com.kiduyuk.klausk.kiduyutv.data.model.CollectionDetail
import com.kiduyuk.klausk.kiduyutv.data.model.CompaniesNetworksResponse
import com.kiduyuk.klausk.kiduyutv.data.model.Episode
import com.kiduyuk.klausk.kiduyutv.data.model.Genre
import com.kiduyuk.klausk.kiduyutv.data.model.Movie
import com.kiduyuk.klausk.kiduyutv.data.model.MovieCreditsResponse
import com.kiduyuk.klausk.kiduyutv.data.model.MovieDetail
import com.kiduyuk.klausk.kiduyutv.data.model.MovieImage
import com.kiduyuk.klausk.kiduyutv.data.model.MovieResponse
import com.kiduyuk.klausk.kiduyutv.data.model.Network
import com.kiduyuk.klausk.kiduyutv.data.model.PersonDetail
import com.kiduyuk.klausk.kiduyutv.data.model.PersonMovieCreditsResponse
import com.kiduyuk.klausk.kiduyutv.data.model.PersonTvCreditsResponse
import com.kiduyuk.klausk.kiduyutv.data.model.ProductionCompany
import com.kiduyuk.klausk.kiduyutv.data.model.ProfileImage
import com.kiduyuk.klausk.kiduyutv.data.model.SearchResult
import com.kiduyuk.klausk.kiduyutv.data.model.SeasonDetail
import com.kiduyuk.klausk.kiduyutv.data.model.SkipSegmentsResponse
import com.kiduyuk.klausk.kiduyutv.data.model.TvShow
import com.kiduyuk.klausk.kiduyutv.data.model.TvShowCreditsResponse
import com.kiduyuk.klausk.kiduyutv.data.model.TvShowDetail
import com.kiduyuk.klausk.kiduyutv.data.model.TvShowResponse
import com.kiduyuk.klausk.kiduyutv.data.model.Video
import com.kiduyuk.klausk.kiduyutv.data.model.WatchHistoryItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.Cache
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Repository class that handles data operations, specifically fetching data from the TMDB API.
 * Now uses Room database for caching and watch history management.
 *
 * This implementation provides:
 * - Automatic response caching with configurable expiration
 * - Offline support for previously fetched content
 * - Efficient watch history tracking
 * - Reduced network calls through intelligent cache management
 */
class TmdbRepository {

    private val api = ApiClient.tmdbApiService
    private val gson = Gson()
    private val movieListType = TypeToken.getParameterized(List::class.java, Movie::class.java).type
    private val tvShowListType = TypeToken.getParameterized(List::class.java, TvShow::class.java).type
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val skipDbService: SkipDbApiService by lazy {
        Retrofit.Builder()
            .baseUrl(SkipDbApiService.BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .client(OkHttpClient.Builder().connectTimeout(15, TimeUnit.SECONDS).readTimeout(15, TimeUnit.SECONDS).build())
            .build()
            .create(SkipDbApiService::class.java)
    }

    companion object {
        private const val TAG = "TmdbRepository"

        // Cache type constants for different content categories
        const val CACHE_TYPE_TRENDING = "trending"
        const val CACHE_TYPE_POPULAR = "popular"
        const val CACHE_TYPE_TOP_RATED = "top_rated"
        const val CACHE_TYPE_NOW_PLAYING = "now_playing"
        const val CACHE_TYPE_GITHUB_LIST = "github_list"
        const val CACHE_TYPE_TIME_TRAVEL = "time_travel"

        // OkHttpClient for GitHub JSON fetching
// Uses longer timeouts suitable for larger JSON payloads
        private const val GITHUB_CACHE_SIZE = 5L * 1024 * 1024 // 5 MB cache (reduced from 10MB)

        @Volatile
        private var githubHttpClient: OkHttpClient? = null

        fun getGitHubOkHttpClient(context: Context): OkHttpClient {
            return githubHttpClient ?: synchronized(this) {
                githubHttpClient ?: createGitHubOkHttpClient(context).also { githubHttpClient = it }
            }
        }

        private fun createGitHubOkHttpClient(context: Context): OkHttpClient {
            val cacheDir = File(context.cacheDir, "github_json_cache")
            val cache = Cache(cacheDir, GITHUB_CACHE_SIZE)

            return OkHttpClient.Builder()
                .cache(cache)
                // GitHub raw content is used for the optional curated home rows.
                // Use Android's system DNS here instead of the app-wide DoH
                // resolver: some mobile networks/VPNs block or interfere with
                // the DoH bootstrap request, causing every curated list to be
                // converted into an empty list by the caller.
                // Longer timeouts suitable for fetching larger JSON payloads
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true)
                .build()
        }
    }

// ========== Trending Content ==========

    /** Fetches trending TV shows for today with caching. */
    suspend fun getTrendingTvToday(): Result<List<TvShow>> = runCatching {
// Try cache first
        val cached = tryGetCachedTvShows(CACHE_TYPE_TRENDING)
// Check if cached items have missing images
        val hasMissingImages = cached.any { it.posterPath.isNullOrEmpty() && it.backdropPath.isNullOrEmpty() }

// Return cached data if available and has images
        if (cached.isNotEmpty() && !hasMissingImages) {
            //Log.i(TAG, "Returning cached trending TV shows")
            return@runCatching cached
        }

        if (hasMissingImages) {
            //Log.i(TAG, "Cached trending TV shows have missing images, refreshing from API")
        }

// Fetch from API
        val result = api.getTrendingTvToday().results

// Cache the results
        cacheTvShows(result, CACHE_TYPE_TRENDING)

        result
    }

    /** Fetches trending movies for today with caching. */
    suspend fun getTrendingMoviesToday(): Result<List<Movie>> = runCatching {
        val cached = tryGetCachedMovies(CACHE_TYPE_TRENDING)
        val hasMissingImages = cached.any { it.posterPath.isNullOrEmpty() && it.backdropPath.isNullOrEmpty() }

// Return cached data if available and has images
        if (cached.isNotEmpty() && !hasMissingImages) {
            //Log.i(TAG, "Returning cached trending movies")
            return@runCatching cached
        }

        if (hasMissingImages) {
            //Log.i(TAG, "Cached trending movies have missing images, refreshing from API")
        }

        val result = api.getTrendingMoviesToday().results
        cacheMovies(result, CACHE_TYPE_TRENDING)

        result
    }

    /** Fetches trending TV shows for the week. */
    suspend fun getTrendingTvThisWeek(): Result<List<TvShow>> = runCatching {
        api.getTrendingTvThisWeek().results
    }

    /** Fetches trending movies for the week. */
    suspend fun getTrendingMoviesThisWeek(): Result<List<Movie>> = runCatching {
        api.getTrendingMoviesThisWeek().results
    }

// ========== General Content ==========

    /** Fetches movies currently playing in theaters with caching. */
    suspend fun getNowPlayingMovies(): Result<List<Movie>> = runCatching {
        val cached = tryGetCachedMovies(CACHE_TYPE_NOW_PLAYING)
        if (cached.isNotEmpty()) {
            //Log.i(TAG, "Returning cached now playing movies")
            return@runCatching cached
        }

        val result = api.getNowPlayingMovies().results
        cacheMovies(result, CACHE_TYPE_NOW_PLAYING)

        result
    }

    /** Fetches top-rated movies with caching. */
    suspend fun getTopRatedMovies(): Result<List<Movie>> = runCatching {
        val cached = tryGetCachedMovies(CACHE_TYPE_TOP_RATED)
// Return cached data if available with sufficient items
        if (cached.isNotEmpty() && cached.size > 25) {
            //Log.i(TAG, "Returning cached top rated movies")
            return@runCatching cached
        }

        val result = api.getTopRatedMovies().results
        cacheMovies(result, CACHE_TYPE_TOP_RATED)

        result
    }

    /** Fetches top-rated TV shows. */
    suspend fun getTopRatedTvShows(): Result<List<TvShow>> = runCatching {
        val cached = tryGetCachedTvShows(CACHE_TYPE_TOP_RATED)
// Return cached data if available with sufficient items
        if (cached.isNotEmpty() && cached.size > 25) {
            //Log.i(TAG, "Returning cached top rated TV shows")
            return@runCatching cached
        }

        val result = api.getTopRatedTvShows().results
        cacheTvShows(result, CACHE_TYPE_TOP_RATED)

        result
    }

    /** Fetches popular movies with caching. */
    suspend fun getPopularMovies(): Result<List<Movie>> = runCatching {
        val cached = tryGetCachedMovies(CACHE_TYPE_POPULAR)
        if (cached.isNotEmpty()) {
            //Log.i(TAG, "Returning cached popular movies")
            return@runCatching cached
        }

        val result = api.getPopularMovies().results
        cacheMovies(result, CACHE_TYPE_POPULAR)

        result
    }

    /** Fetches popular TV shows. */
    suspend fun getPopularTvShows(): Result<List<TvShow>> = runCatching {
        val cached = tryGetCachedTvShows(CACHE_TYPE_POPULAR)
        if (cached.isNotEmpty()) {
            //Log.i(TAG, "Returning cached popular TV shows")
            return@runCatching cached
        }

        val result = api.getPopularTvShows().results
        cacheTvShows(result, CACHE_TYPE_POPULAR)

        result
    }

    /** Fetches TV shows with the "time travel" keyword with caching. */
    suspend fun getTimeTravelTvShows(): Result<List<TvShow>> = runCatching {
        val cached = tryGetCachedTvShows(CACHE_TYPE_TIME_TRAVEL)
        if (cached.isNotEmpty()) {
            //Log.i(TAG, "Returning cached time travel TV shows")
            return@runCatching cached
        }

        val result = api.getTimeTravelTvShows().results
        cacheTvShows(result, CACHE_TYPE_TIME_TRAVEL)

        result
    }

// ========== Detail Endpoints ==========

    /** Fetches detailed information for a specific movie. */
    suspend fun getMovieDetail(movieId: Int): Result<MovieDetail> = runCatching {
        api.getMovieDetail(movieId)
    }

    suspend fun fetchSkipSegments(
        imdbId: String,
        season: Int? = null,
        episode: Int? = null,
        streamDurationMs: Long? = null
    ): SkipSegmentsResponse? = withContext(Dispatchers.IO) {
        if (imdbId.isBlank()) return@withContext null
        try {
            val durationSec = streamDurationMs?.div(1000L)
            skipDbService.getSegments(
                imdbId = imdbId,
                season = season,
                episode = episode,
                durationSec = durationSec
            )
        } catch (e: Exception) {
            Log.w(TAG, "SkipDB fetch failed for $imdbId S${season ?: "-"}E${episode ?: "-"}: ${e.message}")
            null
        }
    }

    /**
     * Fetch skip segments when only a TMDB TV id is available. This will
     * query TMDB's `external_ids` endpoint to obtain the `imdb_id` and
     * then call SkipDB.
     */
    suspend fun fetchSkipSegmentsByTmdb(
        tvId: Int,
        season: Int? = null,
        episode: Int? = null,
        streamDurationMs: Long? = null
    ): SkipSegmentsResponse? = withContext(Dispatchers.IO) {
        if (tvId <= 0) return@withContext null
        try {
            val external = runCatching { api.getTvExternalIds(tvId) }.getOrNull()
            val imdbId = external?.get("imdb_id")?.takeIf { it?.isNotBlank() == true } ?: return@withContext null
            val durationSec = streamDurationMs?.div(1000L)
            skipDbService.getSegments(
                imdbId = imdbId,
                season = season,
                episode = episode,
                durationSec = durationSec
            )
        } catch (e: Exception) {
            Log.w(TAG, "SkipDB fetch (via TMDB) failed for tvId=$tvId S${season ?: "-"}E${episode ?: "-"}: ${e.message}")
            null
        }
    }

    /** Fetches poster and backdrop images for a specific movie. */
    suspend fun getMovieImages(movieId: Int): Result<List<MovieImage>> = runCatching {
        val response = api.getMovieImages(movieId)
        (response.posters.orEmpty() + response.backdrops.orEmpty())
            .filter(::isEnglishOrLanguageNeutralImage)
    }

    /** Fetches poster and backdrop images for a specific TV show. */
    suspend fun getTvShowImages(tvId: Int): Result<List<MovieImage>> = runCatching {
        val response = api.getTvShowImages(tvId)
        (response.posters.orEmpty() + response.backdrops.orEmpty())
            .filter(::isEnglishOrLanguageNeutralImage)
    }

    /** Fetches detailed information for a specific TV show. */
    suspend fun getTvShowDetail(tvId: Int): Result<TvShowDetail> = runCatching {
        api.getTvShowDetail(tvId)
    }

    /** Fetches detailed information for a specific season of a TV show. */
    suspend fun getSeasonDetail(tvId: Int, seasonNumber: Int): Result<SeasonDetail> = runCatching {
        api.getSeasonDetail(tvId, seasonNumber)
    }

    /** Fetches the full TMDB record for one TV episode, including credits. */
    suspend fun getEpisodeDetails(
        tvId: Int,
        seasonNumber: Int,
        episodeNumber: Int
    ): Result<Episode> = runCatching {
        api.getEpisodeDetails(tvId, seasonNumber, episodeNumber)
    }

    /** Fetches all language-neutral and English stills for a TV episode. */
    suspend fun getEpisodeImages(
        tvId: Int,
        seasonNumber: Int,
        episodeNumber: Int
    ): Result<List<MovieImage>> = runCatching {
        api.getEpisodeImages(tvId, seasonNumber, episodeNumber)
            .stills.orEmpty()
            .filter(::isEnglishOrLanguageNeutralImage)
    }

    /**
     * Fetches the canonical runtime (in minutes) for a single TV episode from
     * TMDB's `tv/{tv_id}/season/{season_number}/episode/{episode_number}`
     * endpoint. Returns `null` if TMDB has no runtime recorded for the
     * episode or if the request fails. The caller is expected to convert
     * the result from minutes to milliseconds before using it as a
     * playback [durationMs].
     */
    suspend fun getEpisodeRuntimeMinutes(
        tvId: Int,
        seasonNumber: Int,
        episodeNumber: Int
    ): Int? = withContext(Dispatchers.IO) {
        if (tvId <= 0 || seasonNumber <= 0 || episodeNumber <= 0) return@withContext null
        runCatching { api.getEpisodeDetails(tvId, seasonNumber, episodeNumber).runtime }
            .onFailure {
                Log.w(
                    TAG,
                    "TMDB episode runtime fetch failed for tvId=$tvId " +
                        "S${seasonNumber}E${episodeNumber}: ${it.message}"
                )
            }
            .getOrNull()
            ?.takeIf { it > 0 }
    }

// ========== Genre Endpoints ==========

    /** Fetches the list of available movie genres with caching. */
    suspend fun getMovieGenres(): Result<List<Genre>> = runCatching {
        try {
// Try to get from cache first
            val cachedGenres = DatabaseManager.getCachedMovieGenres().first()
            if (cachedGenres.isNotEmpty()) {
                //Log.i(TAG, "Returning cached movie genres")
                return@runCatching cachedGenres.map { DatabaseManager.entityToGenre(it) }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to get cached genres", e)
        }

// Fetch from API
        val result = api.getMovieGenres().genres

// Cache the genres
        DatabaseManager.cacheGenres(result, "movie")

        result
    }

    /** Fetches the list of available TV show genres with caching. */
    suspend fun getTvGenres(): Result<List<Genre>> = runCatching {
        try {
            val cachedGenres = DatabaseManager.getCachedTvGenres().first()
            if (cachedGenres.isNotEmpty()) {
                //Log.i(TAG, "Returning cached TV genres")
                return@runCatching cachedGenres.map { DatabaseManager.entityToGenre(it) }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to get cached genres", e)
        }

        val result = api.getTvGenres().genres
        DatabaseManager.cacheGenres(result, "tv")

        result
    }

// ========== Company/Network Endpoints ==========

    /** Fetches movies filtered by a specific production company. */
    suspend fun getMoviesByCompany(companyId: Int, page: Int = 1): Result<MovieResponse> =
        runCatching {
            api.getMoviesByCompany(companyId, page = page)
        }

    /** Fetches TV shows filtered by a specific production company. */
    suspend fun getTvShowsByCompany(companyId: Int, page: Int = 1): Result<TvShowResponse> =
        runCatching {
            api.getTvShowsByCompany(companyId, page = page)
        }

    /** Fetches TV shows filtered by a specific network. */
    suspend fun getTvShowsByNetwork(networkId: Int, page: Int = 1): Result<TvShowResponse> =
        runCatching {
            api.getTvShowsByNetwork(networkId, page = page)
        }

    /** Fetches movies filtered by a specific genre. */
    suspend fun getMoviesByGenre(genreId: Int, page: Int = 1): Result<MovieResponse> =
        runCatching {
            api.getMoviesByGenre(genreId, page = page)
        }


    /** Fetches TV shows filtered by a specific genre. */
    suspend fun getTvShowsByGenre(genreId: Int, page: Int = 1): Result<TvShowResponse> =
        runCatching {
            api.getTvShowsByGenre(genreId, page = page)
        }

    /** Fetches details for a specific network. */
    suspend fun getNetworkDetails(networkId: Int): Result<Network> = runCatching {
        api.getNetworkDetails(networkId)
    }

    /** Fetches details for a specific production company. */
    suspend fun getCompanyDetails(companyId: Int): Result<ProductionCompany> = runCatching {
        api.getCompanyDetails(companyId)
    }

// ========== Video Endpoints ==========

    /** Fetches videos (trailers, etc.) for a specific movie. */
    suspend fun getMovieVideos(movieId: Int): Result<List<Video>> = runCatching {
        api.getMovieVideos(movieId).results
    }

    /** Fetches videos (trailers, etc.) for a specific TV show. */
    suspend fun getTvShowVideos(tvId: Int): Result<List<Video>> = runCatching {
        api.getTvShowVideos(tvId).results
    }

// ========== Search Endpoints ==========

    /** Searches for movies matching a query string. */
    suspend fun searchMovies(query: String): Result<List<Movie>> = runCatching {
        api.searchMovies(query).results
    }

    /** Searches for TV shows matching a query string. */
    suspend fun searchTvShows(query: String): Result<List<TvShow>> = runCatching {
        api.searchTvShows(query).results
    }

    /** Searches for both movies and TV shows matching a query string. */
    suspend fun searchMulti(query: String): Result<List<SearchResult>> = runCatching {
        val response = api.searchMulti(query)
        response.results.mapNotNull { it.toSearchResult() }
    }

// ========== Recommendations ==========

    /** Fetches recommended movies for a specific movie. */
    suspend fun getRecommendedMovies(movieId: Int): Result<List<Movie>> = runCatching {
        api.getRecommendedMovies(movieId).results
    }

    /** Fetches recommended TV shows for a specific TV show. */
    suspend fun getRecommendedTvShows(tvId: Int): Result<List<TvShow>> = runCatching {
        api.getRecommendedTvShows(tvId).results
    }

    /** Fetches detailed information for a movie collection. */
    suspend fun getCollectionDetails(collectionId: Int): Result<CollectionDetail> = runCatching {
        api.getCollectionDetails(collectionId)
    }

// ========== Credits (Cast & Crew) ==========

    /** Fetches movie credits (cast and crew) for a specific movie. */
    suspend fun getMovieCredits(movieId: Int): Result<MovieCreditsResponse> = runCatching {
        api.getMovieCredits(movieId)
    }

    /** Fetches TV show credits (cast and crew) for a specific TV show. */
    suspend fun getTvShowCredits(tvId: Int): Result<TvShowCreditsResponse> = runCatching {
        api.getTvShowCredits(tvId)
    }

// ========== Person Credits ==========

    /** Fetches movie credits for a specific person. */
    suspend fun getPersonMovieCredits(personId: Int): Result<PersonMovieCreditsResponse> = runCatching {
        api.getPersonMovieCredits(personId)
    }

    /** Fetches TV show credits for a specific person. */
    suspend fun getPersonTvCredits(personId: Int): Result<PersonTvCreditsResponse> = runCatching {
        api.getPersonTvCredits(personId)
    }

    /** Fetches detailed information for a specific person. */
    suspend fun getPersonDetails(personId: Int): Result<PersonDetail> = runCatching {
        api.getPersonDetails(personId)
    }

// ========== Watch History (Now using Room) ==========


    /**
     * Saves a media item to the watch history using Room database.
     * Replaces the old SharedPreferences-based implementation.
     *
     * @param context Context for database operations
     * @param item The watch history item to save
     */
    fun saveToWatchHistory(context: Context, item: WatchHistoryItem) {
        DatabaseManager.init(context)

        DatabaseManager.addToWatchHistory(
            id = item.id,
            mediaType = if (item.isTv) "tv" else "movie",
            title = item.title,
            overview = item.overview,
            posterPath = item.posterPath,
            backdropPath = item.backdropPath,
            voteAverage = item.voteAverage,
            releaseDate = item.releaseDate,
            seasonNumber = item.seasonNumber,
            episodeNumber = item.episodeNumber
        )
    }

    /**
     * Retrieves the watch history from Room database.
     *
     * @param context Context for database operations
     * @return List of watch history items
     */
    suspend fun getWatchHistory(context: Context): List<WatchHistoryItem> {
        DatabaseManager.init(context)

        return withContext(Dispatchers.IO) {
            try {
                val dao = DatabaseManager.watchHistoryDao()
                val items = dao.getAllWatchHistoryItems().map {
                    DatabaseManager.entityToWatchHistoryItem(it)
                }
                Log.d(TAG, "[WatchHistory] getWatchHistory returned ${items.size} items")
                items
            } catch (e: Exception) {
                Log.e(TAG, "Failed to get watch history", e)
                emptyList()
            }
        }
    }

    /**
     * Gets watch history as a Flow for reactive updates.
     * Pass limit = 0 to get all items without limit.
     *
     * @param limit Maximum number of items to return (0 = unlimited)
     * @return Flow of watch history items
     */
    fun getWatchHistoryFlow(limit: Int = 0): Flow<List<WatchHistoryItem>> {
        return if (limit > 0) {
            DatabaseManager.getRecentWatchHistory(limit).map { entities ->
                entities.map { DatabaseManager.entityToWatchHistoryItem(it) }
            }
        } else {
            DatabaseManager.getAllWatchHistory().map { entities ->
                entities.map { DatabaseManager.entityToWatchHistoryItem(it) }
            }
        }
    }

    /**
     * Gets "Continue Watching" items as a Flow.
     *
     * @param limit Maximum number of items to return
     * @return Flow of continue watching items
     */
    fun getContinueWatchingFlow(limit: Int = 10): Flow<List<WatchHistoryItem>> {
        return DatabaseManager.getContinueWatching(limit).map { entities ->
            entities.map { DatabaseManager.entityToWatchHistoryItem(it) }
        }
    }

    /**
     * Updates playback position for a media item.
     *
     * @param mediaId The TMDB ID of the media
     * @param mediaType "movie" or "tv"
     * @param position The playback position in milliseconds
     */
    fun updatePlaybackPosition(mediaId: Int, mediaType: String, position: Long) {
        DatabaseManager.updatePlaybackPosition(mediaId, mediaType, position)
    }

    /**
     * Updates episode info for a TV show.
     *
     * @param mediaId The TMDB ID of the TV show
     * @param mediaType "tv"
     * @param seasonNumber The current season number
     * @param episodeNumber The current episode number
     */
    fun updateEpisodeInfo(mediaId: Int, mediaType: String, seasonNumber: Int, episodeNumber: Int) {
        DatabaseManager.updateEpisodeInfo(mediaId, mediaType, seasonNumber, episodeNumber)
    }

    /**
     * Checks if a media item is in the watch history.
     */
    fun getWatchHistoryItem(context: Context, id: Int, isTv: Boolean): WatchHistoryItem? {
        DatabaseManager.init(context)

        return try {
            val dao = DatabaseManager.watchHistoryDao()
            kotlinx.coroutines.runBlocking {
                val entity = dao.getWatchHistoryItem(id, if (isTv) "tv" else "movie")
                entity?.let { DatabaseManager.entityToWatchHistoryItem(it) }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to get watch history item", e)
            null
        }
    }

    /**
     * Checks if a media item exists in the watch history.
     * This is a synchronous check using runBlocking.
     *
     * @param context Context for database operations
     * @param id The TMDB ID of the media
     * @param isTv Whether the media is a TV show
     * @return true if the item exists in watch history, false otherwise
     */
    fun isInWatchHistory(context: Context, id: Int, isTv: Boolean): Boolean {
        DatabaseManager.init(context)

        return try {
            val dao = DatabaseManager.watchHistoryDao()
            kotlinx.coroutines.runBlocking {
                dao.isInWatchHistory(id, if (isTv) "tv" else "movie")
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to check watch history existence", e)
            false
        }
    }

    /**
     * Clears all watch history.
     */
    fun clearWatchHistory() {
        DatabaseManager.clearWatchHistory()
    }

    /**
     * Gets the playback position for a media item from watch history.
     * This is a synchronous call using runBlocking.
     *
     * @param context Context for database operations
     * @param id The TMDB ID of the media
     * @param isTv Whether the media is a TV show
     * @return The saved playback position in milliseconds, or 0 if not found
     */
    fun getPlaybackPosition(context: Context, id: Int, isTv: Boolean): Long {
        DatabaseManager.init(context)

        return try {
            val dao = DatabaseManager.watchHistoryDao()
            kotlinx.coroutines.runBlocking {
                val entity = dao.getWatchHistoryItem(id, if (isTv) "tv" else "movie")
                entity?.playbackPosition ?: 0L
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to get playback position", e)
            0L
        }
    }

// ========== GitHub Lists with Caching ==========

    /**
     * Fetches movies from a GitHub JSON list with caching.
     * Now uses OkHttpClient for better connection management and caching.
     */
    suspend fun getGitHubMovieList(context: Context, urlString: String): Result<List<Movie>> =
        withContext(Dispatchers.IO) {
            runCatching {
                //Log.i(TAG, "Fetching GitHub movie list from: $urlString")

                val client = getGitHubOkHttpClient(context)
                val request = Request.Builder()
                    .url(urlString)
                    .build()

                val response = client.newCall(request).execute()

                if (!response.isSuccessful) {
                    val errorBody = response.body?.string() ?: "Unknown error"
                    Log.e(TAG, "GitHub API error: ${response.code} - $errorBody")
                    response.close()
                    throw Exception("Failed to fetch GitHub list: HTTP ${response.code}")
                }

                val responseBody = response.body?.string()
                if (responseBody.isNullOrEmpty()) {
                    response.close()
                    throw Exception("Empty response from GitHub")
                }

                response.close()

                val movies: List<Movie> = gson.fromJson(responseBody, movieListType)

                //Log.i(TAG, "Fetched ${movies.size} movies from GitHub")

// Cache the movies for offline access
                cacheMovies(
                    movies,
                    CACHE_TYPE_GITHUB_LIST,
                    CachedMovieEntity.LONG_CACHE_DURATION_MS
                )

                movies
            }.onFailure { error ->
                Log.e(TAG, "Failed to fetch GitHub movie list: $urlString", error)
            }
        }

    /**
     * Fetches TV shows from a GitHub JSON list with caching.
     * Now uses OkHttpClient for better connection management and caching.
     */
    suspend fun getGitHubTvShowList(context: Context, urlString: String): Result<List<TvShow>> =
        withContext(Dispatchers.IO) {
            runCatching {
                //Log.i(TAG, "Fetching GitHub TV show list from: $urlString")

                val client = getGitHubOkHttpClient(context)
                val request = Request.Builder()
                    .url(urlString)
                    .build()

                val response = client.newCall(request).execute()

                if (!response.isSuccessful) {
                    val errorBody = response.body?.string() ?: "Unknown error"
                    Log.e(TAG, "GitHub API error: ${response.code} - $errorBody")
                    response.close()
                    throw Exception("Failed to fetch GitHub list: HTTP ${response.code}")
                }

                val responseBody = response.body?.string()
                if (responseBody.isNullOrEmpty()) {
                    response.close()
                    throw Exception("Empty response from GitHub")
                }

                response.close()

                val tvShows: List<TvShow> = gson.fromJson(responseBody, tvShowListType)

                //Log.i(TAG, "Fetched ${tvShows.size} TV shows from GitHub")

// Cache the TV shows for offline access
                cacheTvShows(
                    tvShows,
                    CACHE_TYPE_GITHUB_LIST,
                    CachedTvShowEntity.LONG_CACHE_DURATION_MS
                )

                tvShows
            }.onFailure { error ->
                Log.e(TAG, "Failed to fetch GitHub TV list: $urlString", error)
            }
        }

    /**
     * Fetches companies and networks from a GitHub JSON list.
     * Now uses OkHttpClient for better connection management and caching.
     */
    suspend fun getGitHubCompaniesNetworks(context: Context, urlString: String): Result<CompaniesNetworksResponse> =
        withContext(Dispatchers.IO) {
            runCatching {
                //Log.i(TAG, "Fetching GitHub companies/networks list from: $urlString")

                val client = getGitHubOkHttpClient(context)
                val request = Request.Builder()
                    .url(urlString)
                    .build()

                val response = client.newCall(request).execute()

                if (!response.isSuccessful) {
                    val errorBody = response.body?.string() ?: "Unknown error"
                    Log.e(TAG, "GitHub API error: ${response.code} - $errorBody")
                    response.close()
                    throw Exception("Failed to fetch GitHub list: HTTP ${response.code}")
                }

                val responseBody = response.body?.string()
                if (responseBody.isNullOrEmpty()) {
                    response.close()
                    throw Exception("Empty response from GitHub")
                }

                response.close()

                val result: CompaniesNetworksResponse = gson.fromJson(responseBody, CompaniesNetworksResponse::class.java)

                //Log.i(TAG, "Fetched companies/networks from GitHub")

                result
            }.onFailure { error ->
                Log.e(TAG, "Failed to fetch GitHub companies/networks: $urlString", error)
            }
        }

// ========== Private Helper Methods ==========

    /**
     * Attempts to get cached movies of a specific type.
     * Returns empty list if no valid cache exists.
     */
    private suspend fun tryGetCachedMovies(cacheType: String): List<Movie> {
        return try {
            DatabaseManager.getCachedMoviesByType(cacheType).first()
                .map { DatabaseManager.entityToMovie(it) }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to get cached movies for type: $cacheType", e)
            emptyList()
        }
    }

    /**
     * Attempts to get cached TV shows of a specific type.
     * Returns empty list if no valid cache exists.
     */
    private suspend fun tryGetCachedTvShows(cacheType: String): List<TvShow> {
        return try {
            DatabaseManager.getCachedTvShowsByType(cacheType).first()
                .map { DatabaseManager.entityToTvShow(it) }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to get cached TV shows for type: $cacheType", e)
            emptyList()
        }
    }

    /**
     * Caches movies with the specified type and expiration.
     */
    private fun cacheMovies(
        movies: List<Movie>,
        cacheType: String,
        expirationMs: Long = CachedMovieEntity.CACHE_DURATION_MS
    ) {
        DatabaseManager.cacheMovies(movies, cacheType, expirationMs)
    }

    /**
     * Caches TV shows with the specified type and expiration.
     */
    private fun cacheTvShows(
        tvShows: List<TvShow>,
        cacheType: String,
        expirationMs: Long = CachedTvShowEntity.CACHE_DURATION_MS
    ) {
        DatabaseManager.cacheTvShows(tvShows, cacheType, expirationMs)
    }

    /**
     * Cleans up expired cache entries.
     */
    fun cleanExpiredCache() {
        DatabaseManager.cleanExpiredCache()
    }

    private fun isEnglishOrLanguageNeutralImage(image: MovieImage): Boolean {
        return image.iso6391 == null || image.iso6391.equals("en", ignoreCase = true)
    }

    /** Fetches images for a specific person. */
    suspend fun getPersonImages(personId: Int): Result<List<ProfileImage>> = runCatching {
        api.getPersonImages(personId).profiles
    }
}
