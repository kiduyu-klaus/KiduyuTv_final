package com.kiduyuk.klausk.kiduyutv.data.repository

import android.util.Log
import com.kiduyuk.klausk.kiduyutv.data.model.trakt.TraktCollectionItem
import com.kiduyuk.klausk.kiduyutv.data.model.trakt.TraktIds
import com.kiduyuk.klausk.kiduyutv.data.model.trakt.TraktList
import com.kiduyuk.klausk.kiduyutv.data.model.trakt.TraktListItem
import com.kiduyuk.klausk.kiduyutv.data.model.trakt.TraktMovie
import com.kiduyuk.klausk.kiduyutv.data.model.trakt.TraktRecommendation
import com.kiduyuk.klausk.kiduyutv.data.model.trakt.TraktScrobbleEpisode
import com.kiduyuk.klausk.kiduyutv.data.model.trakt.TraktScrobbleMovie
import com.kiduyuk.klausk.kiduyutv.data.model.trakt.TraktScrobbleRequest
import com.kiduyuk.klausk.kiduyutv.data.model.trakt.TraktScrobbleResponse
import com.kiduyuk.klausk.kiduyutv.data.model.trakt.TraktSettings
import com.kiduyuk.klausk.kiduyutv.data.model.trakt.TraktShow
import com.kiduyuk.klausk.kiduyutv.data.model.trakt.TraktSyncItems
import com.kiduyuk.klausk.kiduyutv.data.model.trakt.TraktSyncMovie
import com.kiduyuk.klausk.kiduyutv.data.model.trakt.TraktWatchHistoryResponse
import com.kiduyuk.klausk.kiduyutv.data.model.trakt.TraktWatchlistItem
import com.kiduyuk.klausk.kiduyutv.data.remote.TraktApiService
import com.kiduyuk.klausk.kiduyutv.util.TraktAuthManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import retrofit2.Response

private const val TAG = "TraktRepository"
private const val COLLECTION_PAGE_LIMIT = 100
private const val MAX_COLLECTION_PAGES = 50

/** A custom list with the media it holds. People-only lists arrive empty. */
data class TraktCustomList(
    val list: TraktList,
    val movies: List<TraktMovie>,
    val shows: List<TraktShow>
) {
    val isEmpty: Boolean get() = movies.isEmpty() && shows.isEmpty()
}

data class TraktWatchHistoryPage(
    val items: TraktWatchHistoryResponse,
    val pageCount: Int?,
    val totalItemCount: Int?
)

/**
 * Repository for Trakt.tv API operations.
 * Handles data fetching and syncing with Trakt services.
 */
class TraktRepository(
    private val traktApiService: TraktApiService,
    private val traktAuthManager: TraktAuthManager
) {

    /**
     * Get the user's Trakt profile/settings.
     */
    fun getUserSettings(): Flow<Result<TraktSettings>> = flow {
        try {
            val token = traktAuthManager.getValidAccessToken()
            if (token == null) {
                emit(Result.failure(Exception("Not authenticated with Trakt.tv")))
                return@flow
            }

            val response = traktApiService.getSettings("Bearer $token")
            if (response.isSuccessful && response.body() != null) {
                emit(Result.success(response.body()!!))
            } else {
                emit(Result.failure(Exception("Failed to fetch settings: ${response.code()}")))
            }
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }

    /**
     * Get user's watch history (movies and shows) from Trakt.tv.
     * Renamed to avoid conflict with TmdbRepository.getWatchHistory.
     */
    fun getTraktWatchHistory(page: Int = 1, limit: Int = 20): Flow<Result<TraktWatchHistoryResponse>> = flow {
        try {
            val token = traktAuthManager.getValidAccessToken()
            if (token == null) {
                emit(Result.failure(Exception("Not authenticated with Trakt.tv")))
                return@flow
            }

            val response = traktApiService.getWatchedHistory(
                token = "Bearer $token",
                page = page,
                limit = limit
            )
            if (response.isSuccessful && response.body() != null) {
                emit(Result.success(response.body()!!))
            } else {
                emit(Result.failure(Exception("Failed to fetch watch history: ${response.code()}")))
            }
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }

    /**
     * Gets one Trakt history page together with the server's total page count.
     * The `X-Pagination-Page-Count` header is the authoritative signal for
     * stopping large history pagination because a final page may still contain
     * the requested number of history records.
     */
    fun getTraktWatchHistoryPage(
        page: Int = 1,
        limit: Int = 20
    ): Flow<Result<TraktWatchHistoryPage>> = flow {
        Log.i(TAG, "getTraktWatchHistoryPage started page=$page limit=$limit")
        try {
            val token = traktAuthManager.getValidAccessToken()
            Log.d(TAG, "Trakt access token lookup completed: available=${token != null}")
            if (token == null) {
                Log.w(TAG, "getTraktWatchHistoryPage aborted: no valid Trakt access token")
                emit(Result.failure(Exception("Not authenticated with Trakt.tv")))
                return@flow
            }

            Log.d(TAG, "Requesting Trakt watched history page=$page limit=$limit")
            val response = traktApiService.getWatchedHistory(
                token = "Bearer $token",
                page = page,
                limit = limit
            )
            val requestUrl = response.raw().request.url.toString()
            val pageCountHeader = response.headers()["X-Pagination-Page-Count"]
            val itemCountHeader = response.headers()["X-Pagination-Item-Count"]
            Log.i(
                TAG,
                "Trakt watched history response page=$page code=${response.code()} " +
                        "successful=${response.isSuccessful} message=${response.message()} " +
                        "url=$requestUrl pageCountHeader=$pageCountHeader itemCountHeader=$itemCountHeader"
            )

            val body = response.body()
            if (response.isSuccessful && body != null) {
                val pageCount = pageCountHeader?.toIntOrNull()
                val totalItemCount = itemCountHeader?.toIntOrNull()
                val typeCounts = body.groupingBy { it.type }.eachCount()
                val tmdbIds = body.mapNotNull { it.movie?.ids?.tmdb ?: it.show?.ids?.tmdb }
                Log.i(
                    TAG,
                    "Parsed Trakt watched history page=$page records=${body.size} " +
                            "types=$typeCounts tmdbIds=${tmdbIds.take(10)} " +
                            "pageCount=$pageCount totalItemCount=$totalItemCount"
                )
                emit(Result.success(TraktWatchHistoryPage(body, pageCount, totalItemCount)))
            } else {
                val errorBody = response.errorBody()?.string()?.take(1_000)
                Log.e(
                    TAG,
                    "Trakt watched history request failed page=$page code=${response.code()} " +
                            "errorBody=${errorBody ?: "<empty>"}"
                )
                emit(Result.failure(Exception("Failed to fetch watch history: ${response.code()}")))
            }
        } catch (e: Exception) {
            Log.e(TAG, "getTraktWatchHistoryPage threw for page=$page limit=$limit", e)
            emit(Result.failure(e))
        }
    }

    /**
     * Get user's collection (movies and shows added to library).
     *
     * `sync/collection` is paginated server-side, so every page is walked;
     * `X-Pagination-Page-Count` is authoritative when the proxy forwards it and
     * a short page ends the walk when it does not.
     */
    fun getCollection(
        type: String = "movies"
    ): Flow<Result<List<TraktCollectionItem>>> = flow {
        try {
            val token = traktAuthManager.getValidAccessToken()
            if (token == null) {
                emit(Result.failure(Exception("Not authenticated with Trakt.tv")))
                return@flow
            }

            val items = mutableListOf<TraktCollectionItem>()
            var page = 1
            var pageCount: Int? = null
            while (true) {
                val response = traktApiService.getCollection(
                    token = "Bearer $token",
                    type = type,
                    page = page,
                    limit = COLLECTION_PAGE_LIMIT
                )
                val body = response.body()
                if (!response.isSuccessful || body == null) {
                    if (items.isEmpty()) {
                        emit(Result.failure(Exception("Failed to fetch collection: ${response.code()}")))
                        return@flow
                    }
                    Log.w(
                        TAG,
                        "Collection $type page $page failed with ${response.code()}; keeping ${items.size} items"
                    )
                    break
                }

                items += body
                pageCount = response.headers()["X-Pagination-Page-Count"]?.toIntOrNull() ?: pageCount
                val hasMore = if (pageCount != null) {
                    page < pageCount
                } else {
                    body.size >= COLLECTION_PAGE_LIMIT
                }
                if (!hasMore || page >= MAX_COLLECTION_PAGES) break
                page++
            }
            emit(Result.success(items))
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }

    /**
     * Get the user's complete collection. Trakt serves the sync endpoint in
     * pages, so this is the same paged walk as [getCollection].
     */
    fun getAllCollection(
        type: String = "movies"
    ): Flow<Result<List<TraktCollectionItem>>> = getCollection(type)

    // ── Custom lists ─────────────────────────────────────────────────────────

    /**
     * Every custom list the user created. The endpoint is paginated like the
     * collection, so the whole walk is returned instead of one page.
     */
    fun getCustomLists(): Flow<Result<List<TraktList>>> = flow {
        try {
            val token = traktAuthManager.getValidAccessToken()
            if (token == null) {
                emit(Result.failure(Exception("Not authenticated with Trakt.tv")))
                return@flow
            }
            emit(Result.success(fetchCustomLists(token)))
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }

    /**
     * Movies (`type = "movies"`) or shows (`type = "shows"`) of one custom list,
     * addressed by its slug.
     */
    fun getListItems(
        listId: String,
        type: String = "movies"
    ): Flow<Result<List<TraktListItem>>> = flow {
        try {
            val token = traktAuthManager.getValidAccessToken()
            if (token == null) {
                emit(Result.failure(Exception("Not authenticated with Trakt.tv")))
                return@flow
            }
            emit(Result.success(fetchListItems(token, listId, type)))
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }

    /**
     * Every custom list together with its movies and shows. Lists that only hold
     * people (actors, crew) are dropped, since the profile grids have nothing to
     * show for them. A list whose media fails to load is kept empty instead of
     * failing the whole profile.
     */
    fun getCustomListsWithItems(): Flow<Result<List<TraktCustomList>>> = flow {
        try {
            val token = traktAuthManager.getValidAccessToken()
            if (token == null) {
                emit(Result.failure(Exception("Not authenticated with Trakt.tv")))
                return@flow
            }
            val populated = fetchCustomLists(token).map { list ->
                val slug = list.slug
                if (slug.isBlank()) {
                    TraktCustomList(list, emptyList(), emptyList())
                } else {
                    val movies = runCatching { fetchListItems(token, slug, "movies") }
                        .onFailure { Log.w(TAG, "Movies of list '${list.name}' failed: ${it.message}") }
                        .getOrDefault(emptyList())
                        .mapNotNull { it.movie }
                    val shows = runCatching { fetchListItems(token, slug, "shows") }
                        .onFailure { Log.w(TAG, "Shows of list '${list.name}' failed: ${it.message}") }
                        .getOrDefault(emptyList())
                        .mapNotNull { it.show }
                    TraktCustomList(list, movies, shows)
                }
            }.filterNot { it.isEmpty }
            emit(Result.success(populated))
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }

    private suspend fun fetchCustomLists(token: String): List<TraktList> = walkPages { page ->
        traktApiService.getCustomLists("Bearer $token", page, COLLECTION_PAGE_LIMIT)
    }

    private suspend fun fetchListItems(
        token: String,
        listId: String,
        type: String
    ): List<TraktListItem> = walkPages { page ->
        if (type == "shows") {
            traktApiService.getListShows("Bearer $token", listId, page, COLLECTION_PAGE_LIMIT)
        } else {
            traktApiService.getListMovies("Bearer $token", listId, page, COLLECTION_PAGE_LIMIT)
        }
    }

    /** Walks a paginated endpoint, keeping the pages read before a failure. */
    private suspend fun <T> walkPages(
        fetch: suspend (page: Int) -> Response<List<T>>
    ): List<T> {
        val items = mutableListOf<T>()
        var page = 1
        var pageCount: Int? = null
        while (true) {
            val response = fetch(page)
            val body = response.body()
            if (!response.isSuccessful || body == null) {
                if (items.isEmpty()) {
                    throw IllegalStateException("Failed to fetch page $page: ${response.code()}")
                }
                Log.w(TAG, "Page $page failed with ${response.code()}; keeping ${items.size} items")
                break
            }
            items += body
            pageCount = response.headers()["X-Pagination-Page-Count"]?.toIntOrNull() ?: pageCount
            val hasMore = if (pageCount != null) {
                page < pageCount
            } else {
                body.size >= COLLECTION_PAGE_LIMIT
            }
            if (!hasMore || page >= MAX_COLLECTION_PAGES) break
            page++
        }
        return items
    }

    /**
     * Get user's watchlist.
     */
    fun getWatchlist(type: String = "movies"): Flow<Result<List<TraktWatchlistItem>>> = flow {
        try {
            val token = traktAuthManager.getValidAccessToken()
            if (token == null) {
                emit(Result.failure(Exception("Not authenticated with Trakt.tv")))
                return@flow
            }

            val response = traktApiService.getWatchlist(
                token = "Bearer $token",
                type = type
            )
            if (response.isSuccessful && response.body() != null) {
                emit(Result.success(response.body()!!))
            } else {
                emit(Result.failure(Exception("Failed to fetch watchlist: ${response.code()}")))
            }
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }

    /**
     * Get user's personalized movie recommendations.
     * NOTE: /recommendations/movies returns a flat array of TraktMovie
     * objects directly — there is no wrapper like collection/watchlist use.
     */
    fun getMovieRecommendations(): Flow<Result<List<TraktMovie>>> = flow {
        try {
            val token = traktAuthManager.getValidAccessToken()
            if (token == null) {
                emit(Result.failure(Exception("Not authenticated with Trakt.tv")))
                return@flow
            }

            val response = traktApiService.getMovieRecommendations("Bearer $token")
            if (response.isSuccessful && response.body() != null) {
                emit(Result.success(response.body()!!))
            } else {
                emit(Result.failure(Exception("Failed to fetch movie recommendations: ${response.code()}")))
            }
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }

    /**
     * Get user's personalized show recommendations.
     * NOTE: /recommendations/shows returns a flat array of TraktShow
     * objects directly — there is no wrapper like collection/watchlist use.
     */
    fun getShowRecommendations(): Flow<Result<List<TraktShow>>> = flow {
        try {
            val token = traktAuthManager.getValidAccessToken()
            if (token == null) {
                emit(Result.failure(Exception("Not authenticated with Trakt.tv")))
                return@flow
            }

            val response = traktApiService.getShowRecommendations("Bearer $token")
            if (response.isSuccessful && response.body() != null) {
                emit(Result.success(response.body()!!))
            } else {
                emit(Result.failure(Exception("Failed to fetch show recommendations: ${response.code()}")))
            }
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }

    /**
     * Compatibility adapter for the mobile profile screen. The supplied
     * implementation uses typed flat recommendation endpoints; this method
     * wraps those results in the legacy movie/show container shape.
     */
    fun getRecommendations(type: String = "movies"): Flow<Result<List<TraktRecommendation>>> = flow {
        try {
            val token = traktAuthManager.getValidAccessToken()
            if (token == null) {
                emit(Result.failure(Exception("Not authenticated with Trakt.tv")))
                return@flow
            }

            if (type == "shows") {
                val response = traktApiService.getShowRecommendations("Bearer $token")
                if (response.isSuccessful && response.body() != null) {
                    emit(Result.success(response.body()!!.mapIndexed { index, show ->
                        TraktRecommendation(index + 1, "", "show", null, show)
                    }))
                } else {
                    emit(Result.failure(Exception("Failed to fetch show recommendations: ${response.code()}")))
                }
            } else {
                val response = traktApiService.getMovieRecommendations("Bearer $token")
                if (response.isSuccessful && response.body() != null) {
                    emit(Result.success(response.body()!!.mapIndexed { index, movie ->
                        TraktRecommendation(index + 1, "", "movie", movie, null)
                    }))
                } else {
                    emit(Result.failure(Exception("Failed to fetch movie recommendations: ${response.code()}")))
                }
            }
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }

    /**
     * Scrobble a movie (report watching progress).
     */
    suspend fun scrobbleMovie(
        traktId: Int? = null,
        tmdbId: Int? = null,
        progress: Float,
        status: String = "start" // start, pause, scrobble
    ): Result<TraktScrobbleResponse> {
        return try {
            val token = traktAuthManager.getValidAccessToken()
                ?: return Result.failure(Exception("Not authenticated with Trakt.tv"))

            val ids = buildIds(traktId = traktId, tmdbId = tmdbId)

            val response = when (status.lowercase()) {
                "pause" -> traktApiService.scrobblePause(
                    token = "Bearer $token",
                    scrobble = TraktScrobbleRequest(
                        movie = TraktScrobbleMovie(ids = ids),
                        episode = null,
                        progress = progress.toDouble(),
                        appVersion = "1.0"
                    )
                )
                "scrobble", "stop" -> traktApiService.scrobbleStop(
                    token = "Bearer $token",
                    scrobble = TraktScrobbleRequest(
                        movie = TraktScrobbleMovie(ids = ids),
                        episode = null,
                        progress = progress.toDouble(),
                        appVersion = "1.0"
                    )
                )
                else -> traktApiService.scrobbleMovie(
                    token = "Bearer $token",
                    scrobble = TraktScrobbleRequest(
                        movie = TraktScrobbleMovie(ids = ids),
                        episode = null,
                        progress = progress.toDouble(),
                        appVersion = "1.0"
                    )
                )
            }

            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception("Scrobble failed: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Scrobble an episode (report watching progress).
     */
    suspend fun scrobbleEpisode(
        traktId: Int? = null,
        tmdbId: Int? = null,
        season: Int,
        episode: Int,
        progress: Float,
        status: String = "start"
    ): Result<TraktScrobbleResponse> {
        return try {
            val token = traktAuthManager.getValidAccessToken()
                ?: return Result.failure(Exception("Not authenticated with Trakt.tv"))

            val ids = buildIds(traktId = traktId, tmdbId = tmdbId)

            val response = when (status.lowercase()) {
                "pause" -> traktApiService.scrobblePause(
                    token = "Bearer $token",
                    scrobble = TraktScrobbleRequest(
                        movie = null,
                        episode = TraktScrobbleEpisode(
                            ids = ids,
                            season = season,
                            episode = episode
                        ),
                        progress = progress.toDouble(),
                        appVersion = "1.0"
                    )
                )
                "scrobble", "stop" -> traktApiService.scrobbleStop(
                    token = "Bearer $token",
                    scrobble = TraktScrobbleRequest(
                        movie = null,
                        episode = TraktScrobbleEpisode(
                            ids = ids,
                            season = season,
                            episode = episode
                        ),
                        progress = progress.toDouble(),
                        appVersion = "1.0"
                    )
                )
                else -> traktApiService.scrobbleEpisode(
                    token = "Bearer $token",
                    scrobble = TraktScrobbleRequest(
                        movie = null,
                        episode = TraktScrobbleEpisode(
                            ids = ids,
                            season = season,
                            episode = episode
                        ),
                        progress = progress.toDouble(),
                        appVersion = "1.0"
                    )
                )
            }

            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception("Scrobble failed: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Add a movie to the user's watchlist.
     */
    suspend fun addToWatchlist(traktId: Int): Result<Unit> {
        return try {
            val token = traktAuthManager.getValidAccessToken()
                ?: return Result.failure(Exception("Not authenticated with Trakt.tv"))

            val response = traktApiService.addToWatchlist(
                token = "Bearer $token",
                items = TraktSyncItems(
                    movies = listOf(TraktSyncMovie(ids = TraktIds(trakt = traktId, slug = "", imdb = null, tmdb = null, tvdb = null))),
                    shows = null,
                    episodes = null
                )
            )

            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                Result.failure(Exception("Failed to add to watchlist: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Remove a movie from the user's watchlist.
     */
    suspend fun removeFromWatchlist(traktId: Int): Result<Unit> {
        return try {
            val token = traktAuthManager.getValidAccessToken()
                ?: return Result.failure(Exception("Not authenticated with Trakt.tv"))

            val response = traktApiService.removeFromWatchlist(
                token = "Bearer $token",
                items = TraktSyncItems(
                    movies = listOf(TraktSyncMovie(ids = TraktIds(trakt = traktId, slug = "", imdb = null, tmdb = null, tvdb = null))),
                    shows = null,
                    episodes = null
                )
            )

            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                Result.failure(Exception("Failed to remove from watchlist: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Check if the user is authenticated with Trakt.
     */
    suspend fun isAuthenticated(): Boolean {
        return traktAuthManager.getValidAccessToken() != null
    }

    /**
     * Get the current user's username.
     */
    fun getUsername(): String? {
        return traktAuthManager.getUsername()
    }

    /**
     * Sign out from Trakt (clear tokens).
     */
    suspend fun signOut() {
        traktAuthManager.clearTokens()
    }

    private fun buildIds(traktId: Int? = null, tmdbId: Int? = null): TraktIds {
        return TraktIds(
            trakt = traktId,
            slug = null,
            imdb = null,
            tmdb = tmdbId,
            tvdb = null
        )
    }
}
