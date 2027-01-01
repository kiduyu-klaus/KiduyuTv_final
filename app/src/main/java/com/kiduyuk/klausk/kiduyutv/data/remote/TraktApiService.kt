package com.kiduyuk.klausk.kiduyutv.data.remote

import com.kiduyuk.klausk.kiduyutv.data.model.trakt.TraktCollectionItem
import com.kiduyuk.klausk.kiduyutv.data.model.trakt.TraktHistoryItem
import com.kiduyuk.klausk.kiduyutv.data.model.trakt.TraktList
import com.kiduyuk.klausk.kiduyutv.data.model.trakt.TraktListItem
import com.kiduyuk.klausk.kiduyutv.data.model.trakt.TraktMovie
import com.kiduyuk.klausk.kiduyutv.data.model.trakt.TraktPlaybackProgress
import com.kiduyuk.klausk.kiduyutv.data.model.trakt.TraktScrobbleRequest
import com.kiduyuk.klausk.kiduyutv.data.model.trakt.TraktScrobbleResponse
import com.kiduyuk.klausk.kiduyutv.data.model.trakt.TraktSettings
import com.kiduyuk.klausk.kiduyutv.data.model.trakt.TraktShow
import com.kiduyuk.klausk.kiduyutv.data.model.trakt.TraktSyncItems
import com.kiduyuk.klausk.kiduyutv.data.model.trakt.TraktSyncResponse
import com.kiduyuk.klausk.kiduyutv.data.model.trakt.TraktUser
import com.kiduyuk.klausk.kiduyutv.data.model.trakt.TraktUserStats
import com.kiduyuk.klausk.kiduyutv.data.model.trakt.TraktWatchedMovie
import com.kiduyuk.klausk.kiduyutv.data.model.trakt.TraktWatchedShow
import com.kiduyuk.klausk.kiduyutv.data.model.trakt.TraktWatchlistItem
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * TraktApiService - Retrofit service interface for Trakt API
 */
interface TraktApiService {

    // ── User ────────────────────────────────────────────────────────────────

    /**
     * Get user profile
     */
    @GET("users/me")
    suspend fun getUserProfile(
        @Header("Authorization") token: String,
        @Query("extended") extended: String = "full" // Defaults to "full" to always pull the bio
    ): Response<TraktUser>

    /** Get aggregate watch, collection, rating, and social totals for the signed-in user. */
    @GET("users/me/stats")
    suspend fun getUserStats(
        @Header("Authorization") token: String
    ): Response<TraktUserStats>

    /**
     * Get aggregate stats for a concrete Trakt username.
     *
     * Some API/proxy combinations acknowledge the me alias but return an empty
     * response body, so callers that already know the profile should use this endpoint.
     */
    @GET("users/{username}/stats")
    suspend fun getUserStatsForUser(
        @Path("username") username: String,
        @Header("Authorization") token: String
    ): Response<TraktUserStats>

    /**
     * Get user settings
     */
    @GET("users/me/settings")
    suspend fun getSettings(
        @Header("Authorization") token: String
    ): Response<TraktSettings>

    /**
     * Get watched movies
     */
    @GET("users/me/watched/movies")
    suspend fun getWatchedMovies(
        @Header("Authorization") token: String
    ): Response<List<TraktWatchedMovie>>

    /**
     * Get watched shows (includes all seasons/episodes)
     */
    @GET("users/me/watched/shows")
    suspend fun getWatchedShows(
        @Header("Authorization") token: String
    ): Response<List<TraktWatchedShow>>

    // ── Sync ────────────────────────────────────────────────────────────────

    /**
     * Get playback progress for movies and shows
     */
    @GET("sync/playback")
    suspend fun getPlaybackProgress(
        @Header("Authorization") token: String,
        @Query("type") type: String
    ): Response<List<TraktPlaybackProgress>>

    /**
     * Get watchlist
     */
    @GET("users/me/watchlist/{type}")
    suspend fun getWatchlist(
        @Header("Authorization") token: String,
        @Path("type") type: String,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 100
    ): Response<List<TraktWatchlistItem>>

    /**
     * Add item to watchlist
     */
    @POST("sync/watchlist")
    suspend fun addToWatchlist(
        @Header("Authorization") token: String,
        @Body items: TraktSyncItems
    ): Response<TraktSyncResponse>

    /**
     * Remove item from watchlist
     */
    @POST("sync/watchlist/remove")
    suspend fun removeFromWatchlist(
        @Header("Authorization") token: String,
        @Body items: TraktSyncItems
    ): Response<TraktSyncResponse>

    // ── Scrobble ────────────────────────────────────────────────────────────

    /**
     * Start scrobbling (start watching) for movie
     */
    @POST("scrobble/start")
    suspend fun scrobbleMovie(
        @Header("Authorization") token: String,
        @Body scrobble: TraktScrobbleRequest
    ): Response<TraktScrobbleResponse>

    /**
     * Start scrobbling (start watching) for episode
     */
    @POST("scrobble/start")
    suspend fun scrobbleEpisode(
        @Header("Authorization") token: String,
        @Body scrobble: TraktScrobbleRequest
    ): Response<TraktScrobbleResponse>

    /**
     * Pause scrobbling (update progress)
     */
    @POST("scrobble/pause")
    suspend fun scrobblePause(
        @Header("Authorization") token: String,
        @Body scrobble: TraktScrobbleRequest
    ): Response<TraktScrobbleResponse>

    /**
     * Stop scrobbling (mark as watched)
     */
    @POST("scrobble/stop")
    suspend fun scrobbleStop(
        @Header("Authorization") token: String,
        @Body scrobble: TraktScrobbleRequest
    ): Response<TraktScrobbleResponse>

    // ── History ──────────────────────────────────────────────────────────────

    /**
     * Add to watch history
     */
    @POST("sync/history")
    suspend fun addToHistory(
        @Header("Authorization") token: String,
        @Body items: TraktSyncItems
    ): Response<TraktSyncResponse>

    /**
     * Get watch history
     */
    @GET("users/me/history")
    suspend fun getWatchedHistory(
        @Header("Authorization") token: String,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 100
    ): Response<List<TraktHistoryItem>>

    // ── Collection ──────────────────────────────────────────────────────────

    /**
     * Get one page of the user's collection. Trakt paginates this endpoint
     * (10 items per page unless `limit` is raised), so callers must walk the
     * pages to see the whole library.
     */
    @GET("sync/collection/{type}")
    suspend fun getCollection(
        @Header("Authorization") token: String,
        @Path("type") type: String = "movies",
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 100
    ): Response<List<TraktCollectionItem>>

    // ── Custom lists ─────────────────────────────────────────────────────────

    /**
     * Get one page of the user's custom lists. Trakt pages this endpoint like
     * the collection, so callers walk it until the pagination header ends.
     */
    @GET("users/me/lists")
    suspend fun getCustomLists(
        @Header("Authorization") token: String,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 100
    ): Response<List<TraktList>>

    /** Movies of one custom list, addressed by slug or numeric id. */
    @GET("users/me/lists/{listId}/items/movies")
    suspend fun getListMovies(
        @Header("Authorization") token: String,
        @Path("listId") listId: String,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 100
    ): Response<List<TraktListItem>>

    /** Shows of one custom list, addressed by slug or numeric id. */
    @GET("users/me/lists/{listId}/items/shows")
    suspend fun getListShows(
        @Header("Authorization") token: String,
        @Path("listId") listId: String,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 100
    ): Response<List<TraktListItem>>

    // ── Recommendations ──────────────────────────────────────────────────────
    // NOTE: /recommendations/{type} returns a FLAT array of movie or show
    // objects directly — there is no {rank, listed_at, movie/show} wrapper
    // like /sync/watchlist or /sync/collection use. Two typed endpoints
    // are used here instead of one generic one, since Retrofit can't branch
    // the return type on a runtime "movies"/"shows" string.

    /**
     * Get user's personalized movie recommendations
     */
    @GET("recommendations/movies")
    suspend fun getMovieRecommendations(
        @Header("Authorization") token: String,
        @Query("ignore_collected") ignoreCollected: Boolean? = null,
        @Query("ignore_watchlisted") ignoreWatchlisted: Boolean? = null
    ): Response<List<TraktMovie>>

    /**
     * Get user's personalized show recommendations
     */
    @GET("recommendations/shows")
    suspend fun getShowRecommendations(
        @Header("Authorization") token: String,
        @Query("ignore_collected") ignoreCollected: Boolean? = null,
        @Query("ignore_watchlisted") ignoreWatchlisted: Boolean? = null
    ): Response<List<TraktShow>>
}
