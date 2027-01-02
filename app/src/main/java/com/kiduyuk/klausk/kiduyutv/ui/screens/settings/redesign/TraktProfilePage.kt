package com.kiduyuk.klausk.kiduyutv.ui.screens.settings.redesign

import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.kiduyuk.klausk.kiduyutv.R
import com.kiduyuk.klausk.kiduyutv.data.api.ApiClient
import com.kiduyuk.klausk.kiduyutv.data.api.TmdbApiService
import com.kiduyuk.klausk.kiduyutv.data.model.trakt.TraktMovie
import com.kiduyuk.klausk.kiduyutv.data.model.trakt.TraktShow
import com.kiduyuk.klausk.kiduyutv.data.model.trakt.TraktUser
import com.kiduyuk.klausk.kiduyutv.data.model.trakt.TraktUserStats
import com.kiduyuk.klausk.kiduyutv.data.remote.TraktApiClient
import com.kiduyuk.klausk.kiduyutv.data.repository.TraktCustomList
import com.kiduyuk.klausk.kiduyutv.data.repository.TraktRepository
import com.kiduyuk.klausk.kiduyutv.util.TraktAuthManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

private const val TAG = "TraktProfilePage"

/** The DoH client can stall instead of failing; do not let it block the grid. */
private const val POSTER_TIMEOUT_MS = 8_000L

private data class PosterItem(
    val id: Int,
    val isMovie: Boolean,
    val title: String,
    val rating: Double,
    val posterPath: String?
) {
    val cacheKey: String get() = "${if (isMovie) "movie" else "show"}-$id"
}

/** Poster and vote average pulled from TMDB, shared across tabs. */
private data class PosterDetail(val posterPath: String?, val voteAverage: Double)

private val posterCache = mutableMapOf<String, PosterDetail>()

private sealed interface ProfileState {
    data object Loading : ProfileState
    data class Ready(val profile: TraktUser) : ProfileState
    data class Failed(val message: String) : ProfileState
}

private sealed interface MediaState {
    data object Loading : MediaState
    data class Ready(val items: List<PosterItem>) : MediaState
    data class Empty(val tabLabel: String) : MediaState
    data class Failed(val message: String) : MediaState
}

private sealed interface ListsState {
    data object Loading : ListsState
    data class Ready(val rows: List<ListsRow>) : ListsState
    data object Empty : ListsState
    data class Failed(val message: String) : ListsState
}

/** A full-width list title followed by that list's posters, in grid order. */
private sealed interface ListsRow {
    data class Header(val name: String, val movieCount: Int, val showCount: Int) : ListsRow
    data class Poster(val item: PosterItem) : ListsRow
}

/** Trakt profile: hero card, tab chips and the three-column poster grid. */
@Composable
fun TraktProfilePage(
    onBackClick: () -> Unit,
    onMovieClick: (Int) -> Unit,
    onTvShowClick: (Int) -> Unit
) {
    val context = LocalContext.current
    val traktAuthManager = remember { TraktAuthManager.getInstance(context) }
    val avatarUrl by traktAuthManager.userAvatarUrl.collectAsState()
    val repository = remember { TraktRepository(TraktApiClient.apiService, TraktAuthManager) }

    val tabs = listOf(
        stringResource(R.string.settings2_trakt_tab_collection),
        stringResource(R.string.settings2_trakt_tab_watchlist),
        stringResource(R.string.settings2_trakt_tab_recommended),
        stringResource(R.string.settings2_trakt_tab_stats),
        stringResource(R.string.settings2_trakt_tab_lists)
    )
    var selectedTab by rememberSaveable { mutableStateOf(0) }

    var profileState by remember { mutableStateOf<ProfileState>(ProfileState.Loading) }
    var profileRetry by remember { mutableIntStateOf(0) }

    LaunchedEffect(profileRetry) {
        profileState = ProfileState.Loading
        val token = TraktAuthManager.getValidAccessToken()
        if (token == null) {
            profileState = ProfileState.Failed(
                context.getString(R.string.settings2_trakt_not_authenticated)
            )
            return@LaunchedEffect
        }
        profileState = try {
            val response = TraktApiClient.apiService.getUserProfile(token = "Bearer $token")
            val body = response.body()
            if (response.isSuccessful && body != null) {
                ProfileState.Ready(body)
            } else {
                ProfileState.Failed(
                    context.getString(R.string.settings2_trakt_profile_error, response.code())
                )
            }
        } catch (exception: Exception) {
            ProfileState.Failed(
                exception.message ?: context.getString(R.string.settings2_trakt_profile_offline)
            )
        }
    }

    var mediaRetry by remember { mutableIntStateOf(0) }
    val mediaState: MediaState = rememberTraktMedia(
        repository = repository,
        tabIndex = selectedTab,
        tabLabels = tabs,
        retryKey = mediaRetry
    )

    var listsRetry by remember { mutableIntStateOf(0) }
    val listsState: ListsState = rememberTraktLists(
        repository = repository,
        tabIndex = selectedTab,
        retryKey = listsRetry
    )

    BackHandler(onBack = onBackClick)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SettingsColors.Background)
            .statusBarsPadding()
    ) {
        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
            SettingsHeader(
                title = stringResource(R.string.mobiletraktprofile_screen_trakt_profile),
                onBack = onBackClick,
                backDescription = stringResource(R.string.medialist_screen_back)
            )
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                ProfileHero(
                    state = profileState,
                    avatarUrl = avatarUrl,
                    onRetry = { profileRetry++ }
                )
            }
            item(span = { GridItemSpan(maxLineSpan) }) {
                SettingsChips(
                    options = tabs,
                    selected = tabs[selectedTab],
                    onSelect = { label ->
                        selectedTab = tabs.indexOf(label).coerceAtLeast(0)
                    },
                    modifier = Modifier.padding(top = 2.dp, bottom = 4.dp),
                    wrap = true
                )
            }

            if (selectedTab == 3) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    TraktStatsSection()
                }
            } else if (selectedTab == 4) {
                when (val lists = listsState) {
                    is ListsState.Loading -> item(span = { GridItemSpan(maxLineSpan) }) {
                        LoadingBlock(stringResource(R.string.settings2_trakt_loading_items))
                    }
                    is ListsState.Failed -> item(span = { GridItemSpan(maxLineSpan) }) {
                        FailedBlock(message = lists.message, onRetry = { listsRetry++ })
                    }
                    is ListsState.Empty -> item(span = { GridItemSpan(maxLineSpan) }) {
                        EmptyBlock(tab = stringResource(R.string.settings2_trakt_tab_lists))
                    }
                    is ListsState.Ready -> lists.rows.forEachIndexed { index, row ->
                        when (row) {
                            is ListsRow.Header -> item(
                                span = { GridItemSpan(maxLineSpan) },
                                key = "list-header-$index-${row.name}"
                            ) {
                                TraktListHeader(row)
                            }
                            is ListsRow.Poster -> item(
                                key = "list-poster-$index-${row.item.cacheKey}"
                            ) {
                                PosterCard(
                                    item = row.item,
                                    index = index,
                                    onClick = {
                                        if (row.item.isMovie) {
                                            onMovieClick(row.item.id)
                                        } else {
                                            onTvShowClick(row.item.id)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            } else {
                when (val media = mediaState) {
                    is MediaState.Loading -> item(span = { GridItemSpan(maxLineSpan) }) {
                        LoadingBlock(stringResource(R.string.settings2_trakt_loading_items))
                    }
                    is MediaState.Failed -> item(span = { GridItemSpan(maxLineSpan) }) {
                        FailedBlock(message = media.message, onRetry = { mediaRetry++ })
                    }
                    is MediaState.Empty -> item(span = { GridItemSpan(maxLineSpan) }) {
                        EmptyBlock(tab = media.tabLabel)
                    }
                    is MediaState.Ready -> itemsIndexed(
                        items = media.items,
                        key = { _, item -> "${item.isMovie}-${item.id}" }
                    ) { index, item ->
                        PosterCard(
                            item = item,
                            index = index,
                            onClick = {
                                if (item.isMovie) onMovieClick(item.id) else onTvShowClick(item.id)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileHero(
    state: ProfileState,
    avatarUrl: String?,
    onRetry: () -> Unit
) {
    SettingsCard(heroGradient = true) {
        when (state) {
            is ProfileState.Loading -> Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(13.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(SettingsColors.Surface)
                        .border(2.dp, SettingsColors.Red, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = SettingsColors.Red,
                        strokeWidth = 2.dp
                    )
                }
                Text(
                    text = stringResource(R.string.settings2_trakt_profile_loading),
                    color = SettingsColors.Muted,
                    fontSize = 13.sp
                )
            }
            is ProfileState.Failed -> Column(modifier = Modifier.padding(14.dp)) {
                SettingsNote(state.message)
                SettingsButton(
                    text = stringResource(R.string.settings2_try_again),
                    onClick = onRetry,
                    style = SettingsButtonStyle.Surface
                )
            }
            is ProfileState.Ready -> {
                val profile = state.profile
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(13.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(SettingsColors.Surface)
                            .border(2.dp, SettingsColors.Red, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!avatarUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = avatarUrl,
                                contentDescription = stringResource(R.string.mobiletraktprofile_screen_profile_avatar),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(60.dp)
                                    .clip(CircleShape)
                            )
                        } else {
                            Text(
                                text = profile.username.take(1).uppercase(),
                                color = SettingsColors.Text,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = profile.username,
                                color = SettingsColors.Text,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (profile.vip) {
                                Text(
                                    text = stringResource(R.string.mobiletraktprofile_screen_vip),
                                    color = SettingsColors.Amber,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        if (!profile.name.isNullOrBlank()) {
                            Text(
                                text = profile.name,
                                color = SettingsColors.Text,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (!profile.about.isNullOrBlank()) {
                            Text(
                                text = profile.about,
                                color = SettingsColors.Muted,
                                fontSize = 13.sp,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LoadingBlock(label: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(32.dp),
            color = SettingsColors.Red,
            strokeWidth = 3.dp
        )
        Text(label, color = SettingsColors.Muted, fontSize = 14.sp)
    }
}

@Composable
private fun FailedBlock(message: String, onRetry: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = message,
            color = SettingsColors.SoftRed,
            fontSize = 14.sp,
            modifier = Modifier.padding(bottom = 12.dp)
        )
        SettingsButton(
            text = stringResource(R.string.settings2_try_again),
            onClick = onRetry,
            style = SettingsButtonStyle.Surface
        )
    }
}

@Composable
private fun EmptyBlock(tab: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 32.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = stringResource(R.string.trakt_profile_no_items, tab.lowercase()),
            color = SettingsColors.Muted,
            fontSize = 14.sp
        )
    }
}

@Composable
private fun PosterCard(item: PosterItem, index: Int, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .aspectRatio(2f / 3f)
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.linearGradient(
                    listOf(posterGradientStart(index), SettingsColors.Card)
                )
            )
            .clickable(onClick = onClick)
    ) {
        if (!item.posterPath.isNullOrBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data("${TmdbApiService.IMAGE_BASE_URL}${TmdbApiService.POSTER_SIZE}${item.posterPath}")
                    .crossfade(true)
                    .build(),
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.55f to Color.Transparent,
                            1f to Color(0xCC000000)
                        )
                    )
            )
        }
        if (item.rating > 0.0) {
            Text(
                text = "★ ${String.format(java.util.Locale.US, "%.1f", item.rating)}",
                color = SettingsColors.Text,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 6.dp, end = 6.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xBB000000))
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            )
        }
        Text(
            text = item.title,
            color = SettingsColors.Text,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(8.dp)
        )
    }
}

@Composable
private fun TraktStatsSection() {
    val context = LocalContext.current
    var stats by remember { mutableStateOf<TraktUserStats?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var retry by remember { mutableIntStateOf(0) }

    LaunchedEffect(retry) {
        isLoading = true
        error = null
        try {
            val token = TraktAuthManager.getValidAccessToken()
                ?: throw IllegalStateException(context.getString(R.string.settings2_trakt_not_authenticated))
            val authorization = "Bearer $token"
            val profileResponse = TraktApiClient.apiService.getUserProfile(authorization)
            if (!profileResponse.isSuccessful) {
                error = context.getString(R.string.settings2_trakt_stats_error, profileResponse.code())
            } else {
                val username = profileResponse.body()?.username?.trim().orEmpty()
                if (username.isBlank()) {
                    error = context.getString(R.string.settings2_trakt_profile_error, profileResponse.code())
                } else {
                    val meStats = TraktApiClient.apiService.getUserStats(authorization)
                    val response = if (meStats.isSuccessful && meStats.body() != null) {
                        meStats
                    } else {
                        TraktApiClient.apiService.getUserStatsForUser(username, authorization)
                    }
                    val body = response.body()
                    if (response.isSuccessful && body != null) {
                        stats = body
                    } else {
                        error = context.getString(R.string.settings2_trakt_stats_error, response.code())
                    }
                }
            }
        } catch (exception: Exception) {
            error = exception.message ?: context.getString(R.string.settings2_trakt_profile_offline)
        } finally {
            isLoading = false
        }
    }

    when {
        isLoading -> LoadingBlock(stringResource(R.string.mobiletraktprofile_screen_loading_trakt_stats))
        error != null -> FailedBlock(message = error.orEmpty(), onRetry = { retry++ })
        stats != null -> {
            val loaded = stats!!
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard(
                    label = stringResource(R.string.settings2_trakt_stat_movies),
                    value = loaded.movies.watched.toString(),
                    detail = stringResource(
                        R.string.settings2_trakt_stat_plays_time,
                        loaded.movies.plays,
                        formatMinutes(loaded.movies.minutes)
                    )
                )
                StatCard(
                    label = stringResource(R.string.settings2_trakt_stat_shows),
                    value = loaded.shows.watched.toString(),
                    detail = stringResource(R.string.settings2_trakt_stat_collected, loaded.shows.collected)
                )
                StatCard(
                    label = stringResource(R.string.settings2_trakt_stat_episodes),
                    value = loaded.episodes.watched.toString(),
                    detail = stringResource(
                        R.string.settings2_trakt_stat_plays_time,
                        loaded.episodes.plays,
                        formatMinutes(loaded.episodes.minutes)
                    )
                )
                StatCard(
                    label = stringResource(R.string.settings2_trakt_stat_ratings),
                    value = loaded.ratings.total.toString(),
                    detail = stringResource(
                        R.string.settings2_trakt_stat_ratings_detail,
                        loaded.movies.ratings,
                        loaded.shows.ratings
                    )
                )
                StatCard(
                    label = stringResource(R.string.settings2_trakt_stat_followers),
                    value = loaded.network.followers.toString(),
                    detail = stringResource(
                        R.string.settings2_trakt_stat_network,
                        loaded.network.following,
                        loaded.network.friends
                    )
                )
            }
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, detail: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(SettingsColors.Card)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(label, color = SettingsColors.Muted, fontSize = 12.sp)
        Text(value, color = SettingsColors.Text, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text(detail, color = SettingsColors.Muted, fontSize = 11.sp)
    }
}

private fun formatMinutes(minutes: Int): String {
    val hours = minutes / 60
    return if (hours >= 24) "${hours / 24}d ${hours % 24}h" else "${hours}h"
}

/**
 * Loads the selected media tab, then enriches posters and ratings from TMDB in
 * small parallel batches so a large collection does not flood the API.
 */
@Composable
private fun rememberTraktMedia(
    repository: TraktRepository,
    tabIndex: Int,
    tabLabels: List<String>,
    retryKey: Int
): MediaState {
    var state by remember(tabIndex) { mutableStateOf<MediaState>(MediaState.Loading) }

    LaunchedEffect(tabIndex, retryKey) {
        if (tabIndex >= 3) return@LaunchedEffect
        val tabLabel = tabLabels.getOrElse(tabIndex) { "" }
        state = MediaState.Loading
        val collected = LinkedHashMap<String, PosterItem>()
        var failure: String? = null

        when (tabIndex) {
            0 -> for (type in listOf("movies", "shows")) {
                failure = collectCollection(repository, type, collected) ?: failure
            }
            1 -> for (type in listOf("movies", "shows")) {
                failure = collectWatchlist(repository, type, collected) ?: failure
            }
            else -> for (type in listOf("movies", "shows")) {
                failure = collectRecommendations(repository, type, collected) ?: failure
            }
        }

        if (collected.isEmpty()) {
            state = if (failure != null) {
                MediaState.Failed(failure.orEmpty())
            } else {
                MediaState.Empty(tabLabel)
            }
            return@LaunchedEffect
        }

        val items = collected.values.toMutableList()
        // Reuse posters fetched for an earlier visit to any tab.
        items.forEachIndexed { index, item ->
            posterCache[item.cacheKey]?.let { cached ->
                items[index] = item.copy(
                    posterPath = item.posterPath ?: cached.posterPath,
                    rating = if (item.rating > 0.0) item.rating else cached.voteAverage
                )
            }
        }
        state = MediaState.Ready(items.toList())

        withContext(Dispatchers.IO) {
            items.indices.forEach { index ->
                val item = items[index]
                if (item.posterPath != null && item.rating > 0.0) return@forEach
                val detail = fetchPosterDetail(item) ?: return@forEach
                posterCache[item.cacheKey] = detail
                items[index] = item.copy(
                    posterPath = item.posterPath ?: detail.posterPath,
                    rating = if (item.rating > 0.0) item.rating else detail.voteAverage
                )
                val snapshot = items.toList()
                withContext(Dispatchers.Main) { state = MediaState.Ready(snapshot) }
            }
        }
    }
    return state
}

/**
 * Poster and rating for one entry. The DoH client is tried first and the plain
 * resolver afterwards, so a broken DoH endpoint degrades instead of blanking
 * every poster in the grid.
 */
private suspend fun fetchPosterDetail(item: PosterItem): PosterDetail? {
    val primary = runCatching {
        withTimeout(POSTER_TIMEOUT_MS) { requestPosterDetail(ApiClient.tmdbApiService, item) }
    }
    primary.getOrNull()?.let { return it }
    Log.w(TAG, "TMDB detail failed for ${item.cacheKey}: ${primary.exceptionOrNull()?.message}")
    val fallback = runCatching {
        withTimeout(POSTER_TIMEOUT_MS) { requestPosterDetail(ApiClient.tmdbFallbackApiService, item) }
    }
    fallback.exceptionOrNull()?.let {
        Log.w(TAG, "TMDB fallback failed for ${item.cacheKey}: ${it.message}")
    }
    return fallback.getOrNull()
}

private suspend fun requestPosterDetail(
    api: TmdbApiService,
    item: PosterItem
): PosterDetail = if (item.isMovie) {
    api.getMovieDetail(item.id).let { PosterDetail(it.posterPath, it.voteAverage) }
} else {
    api.getTvShowDetail(item.id).let { PosterDetail(it.posterPath, it.voteAverage) }
}

private suspend fun collectCollection(
    repository: TraktRepository,
    type: String,
    into: MutableMap<String, PosterItem>
): String? {
    var failure: String? = null
    repository.getAllCollection(type).collect { result ->
        result.onSuccess { entries ->
            entries.forEach { entry -> addPoster(into, entry.movie, entry.show) }
        }.onFailure { failure = it.message }
    }
    return failure
}

private suspend fun collectWatchlist(
    repository: TraktRepository,
    type: String,
    into: MutableMap<String, PosterItem>
): String? {
    var failure: String? = null
    repository.getWatchlist(type).collect { result ->
        result.onSuccess { entries ->
            entries.forEach { entry -> addPoster(into, entry.movie, entry.show) }
        }.onFailure { failure = it.message }
    }
    return failure
}

private suspend fun collectRecommendations(
    repository: TraktRepository,
    type: String,
    into: MutableMap<String, PosterItem>
): String? {
    var failure: String? = null
    repository.getRecommendations(type).collect { result ->
        result.onSuccess { entries ->
            entries.forEach { entry -> addPoster(into, entry.movie, entry.show) }
        }.onFailure { failure = it.message }
    }
    return failure
}

private fun addPoster(
    into: MutableMap<String, PosterItem>,
    movie: TraktMovie?,
    show: TraktShow?
) {
    if (movie != null) {
        val tmdbId = movie.ids.tmdb ?: return
        into.putIfAbsent(
            "movie-$tmdbId",
            PosterItem(tmdbId, isMovie = true, title = movie.title, rating = movie.rating ?: 0.0, posterPath = null)
        )
    } else if (show != null) {
        val tmdbId = show.ids.tmdb ?: return
        into.putIfAbsent(
            "tv-$tmdbId",
            PosterItem(tmdbId, isMovie = false, title = show.title, rating = show.rating ?: 0.0, posterPath = null)
        )
    }
}

/**
 * Loads the user's custom lists and flattens them into grid rows: one full-width
 * header per list, then its movies and shows. Posters and ratings are filled from
 * TMDB the same way the media tabs do it, reusing [posterCache].
 */
@Composable
private fun rememberTraktLists(
    repository: TraktRepository,
    tabIndex: Int,
    retryKey: Int
): ListsState {
    var state by remember { mutableStateOf<ListsState>(ListsState.Loading) }

    LaunchedEffect(tabIndex, retryKey) {
        if (tabIndex != 4) return@LaunchedEffect
        state = ListsState.Loading
        var failure: String? = null
        val lists = mutableListOf<TraktCustomList>()
        repository.getCustomListsWithItems().collect { result ->
            result.onSuccess { loaded -> lists += loaded }
                .onFailure { failure = it.message }
        }

        val rows = buildListRows(lists)
        if (rows.isEmpty()) {
            state = if (failure != null) {
                ListsState.Failed(failure.orEmpty())
            } else {
                ListsState.Empty
            }
            return@LaunchedEffect
        }

        state = ListsState.Ready(rows)
        enrichListRows(rows.toMutableList()) { enriched -> state = ListsState.Ready(enriched) }
    }
    return state
}

private fun buildListRows(lists: List<TraktCustomList>): List<ListsRow> {
    val rows = mutableListOf<ListsRow>()
    lists.forEach { entry ->
        val movies = entry.movies
            .mapNotNull { movie -> movie.ids.tmdb?.let { id -> movie.toPosterItem(id, isMovie = true) } }
            .distinctBy { it.cacheKey }
        val shows = entry.shows
            .mapNotNull { show -> show.ids.tmdb?.let { id -> show.toPosterItem(id, isMovie = false) } }
            .distinctBy { it.cacheKey }
        if (movies.isEmpty() && shows.isEmpty()) return@forEach
        rows += ListsRow.Header(entry.list.name, movies.size, shows.size)
        movies.forEach { rows += ListsRow.Poster(it) }
        shows.forEach { rows += ListsRow.Poster(it) }
    }
    return rows
}

private fun TraktMovie.toPosterItem(tmdbId: Int, isMovie: Boolean) = PosterItem(
    id = tmdbId,
    isMovie = isMovie,
    title = title,
    rating = rating ?: 0.0,
    posterPath = null
)

private fun TraktShow.toPosterItem(tmdbId: Int, isMovie: Boolean) = PosterItem(
    id = tmdbId,
    isMovie = isMovie,
    title = title,
    rating = rating ?: 0.0,
    posterPath = null
)

/**
 * Fills poster and rating for each list poster in order, publishing a new
 * snapshot after every hit so the grid fills in as the requests land.
 */
private suspend fun enrichListRows(
    rows: MutableList<ListsRow>,
    onUpdate: (List<ListsRow>) -> Unit
) {
    withContext(Dispatchers.IO) {
        rows.indices.forEach { index ->
            val row = rows[index] as? ListsRow.Poster ?: return@forEach
            val item = row.item
            if (item.posterPath != null && item.rating > 0.0) return@forEach

            val cached = posterCache[item.cacheKey]
            if (cached != null) {
                rows[index] = ListsRow.Poster(
                    item.copy(
                        posterPath = item.posterPath ?: cached.posterPath,
                        rating = if (item.rating > 0.0) item.rating else cached.voteAverage
                    )
                )
                withContext(Dispatchers.Main) { onUpdate(rows.toList()) }
                return@forEach
            }

            val detail = fetchPosterDetail(item) ?: return@forEach
            posterCache[item.cacheKey] = detail
            rows[index] = ListsRow.Poster(
                item.copy(
                    posterPath = item.posterPath ?: detail.posterPath,
                    rating = if (item.rating > 0.0) item.rating else detail.voteAverage
                )
            )
            withContext(Dispatchers.Main) { onUpdate(rows.toList()) }
        }
    }
}

@Composable
private fun TraktListHeader(row: ListsRow.Header) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 2.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = row.name,
            color = SettingsColors.Text,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = stringResource(R.string.settings2_trakt_list_counts, row.movieCount, row.showCount),
            color = SettingsColors.Muted,
            fontSize = 12.sp
        )
    }
}
