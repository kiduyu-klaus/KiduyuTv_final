package com.kiduyuk.klausk.kiduyutv.ui.screens.settings.tv

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.kiduyuk.klausk.kiduyutv.R
import com.kiduyuk.klausk.kiduyutv.data.api.ApiClient
import com.kiduyuk.klausk.kiduyutv.data.model.Movie
import com.kiduyuk.klausk.kiduyutv.data.model.TvShow
import com.kiduyuk.klausk.kiduyutv.data.model.trakt.TraktCollectionItem
import com.kiduyuk.klausk.kiduyutv.data.model.trakt.TraktMovie
import com.kiduyuk.klausk.kiduyutv.data.model.trakt.TraktShow
import com.kiduyuk.klausk.kiduyutv.data.model.trakt.TraktUser
import com.kiduyuk.klausk.kiduyutv.data.model.trakt.TraktUserStats
import com.kiduyuk.klausk.kiduyutv.data.model.trakt.TraktWatchlistItem
import com.kiduyuk.klausk.kiduyutv.data.remote.TraktApiClient
import com.kiduyuk.klausk.kiduyutv.data.repository.TraktRepository
import com.kiduyuk.klausk.kiduyutv.ui.components.MovieCard
import com.kiduyuk.klausk.kiduyutv.ui.components.TvShowCard
import com.kiduyuk.klausk.kiduyutv.ui.theme.BackgroundDark
import com.kiduyuk.klausk.kiduyutv.ui.theme.CardDark
import com.kiduyuk.klausk.kiduyutv.ui.theme.PrimaryRed
import com.kiduyuk.klausk.kiduyutv.ui.theme.SurfaceDark
import com.kiduyuk.klausk.kiduyutv.ui.theme.TextPrimary
import com.kiduyuk.klausk.kiduyutv.ui.theme.TextSecondary
import com.kiduyuk.klausk.kiduyutv.util.TraktAuthManager
import com.kiduyuk.klausk.kiduyutv.viewmodel.MyListItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Trakt Profile Screen - displays user profile information from Trakt.tv
 * Now with tabs for Collection, Watchlist and Recommendations.
 */
@Composable
fun TraktProfileScreen(
    onBackClick: () -> Unit,
    onMovieClick: (Int) -> Unit = {},
    onTvShowClick: (Int) -> Unit = {}
) {
    val context = LocalContext.current
    var selectedTabIndex by remember { mutableIntStateOf(0) }
    val tabs = listOf("Collection", "Watchlist", "Recommended", "Stats", "Lists")

    var isLoadingProfile by remember { mutableStateOf(true) }
    var profile by remember { mutableStateOf<TraktUser?>(null) }
    var profileError by remember { mutableStateOf<String?>(null) }

    val traktAuthManager = remember(context) {
        com.kiduyuk.klausk.kiduyutv.util.TraktAuthManager.getInstance(context)
    }
    val avatarUrl by traktAuthManager.userAvatarUrl.collectAsState()

    val traktRepository = remember {
        TraktRepository(TraktApiClient.apiService, TraktAuthManager)
    }

    // Fetch profile on load
    LaunchedEffect(Unit) {
        isLoadingProfile = true
        profileError = null
        try {
            val token = TraktAuthManager.getValidAccessToken()
            if (token != null) {
                val response = TraktApiClient.apiService.getUserProfile(token = "Bearer $token")
                if (response.isSuccessful) {
                    profile = response.body()
                    Log.i("TraktProfileScreen", "Profile loaded: $profile")
                } else {
                    profileError = "Failed to load profile: ${response.code()}"
                }
            } else {
                profileError = "Not authenticated with Trakt.tv"
            }
        } catch (e: Exception) {
            profileError = "Error: ${e.message}"
        } finally {
            isLoadingProfile = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundDark)
            .padding(16.dp)
    ) {
        // Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IconButton(
                onClick = onBackClick,
                modifier = Modifier
                    .size(40.dp)
                    .background(color = CardDark, shape = RoundedCornerShape(10.dp))
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = context.getString(R.string.medialist_screen_back),
                    tint = TextPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }

            Box(
                modifier = Modifier
                    .background(
                        color = PrimaryRed.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(20.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = context.getString(R.string.mobilesettings_screen_trakt_tv),
                    color = PrimaryRed,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Profile Info Header (Avatar and Username)
        if (profile != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.padding(horizontal = 12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(CardDark)
                        .border(2.dp, PrimaryRed, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = avatarUrl,
                        contentDescription = context.getString(R.string.mobiletraktprofile_screen_profile_avatar),
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = profile!!.username,
                        color = TextPrimary,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (!profile!!.name.isNullOrBlank()) {
                        Text(
                            text = profile!!.name!!,
                            color = TextSecondary,
                            fontSize = 14.sp
                        )
                    }
                    if (!profile!!.about.isNullOrBlank()) {
                        Text(
                            text = profile!!.about!!,
                            color = TextSecondary,
                            fontSize = 13.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        } else if (isLoadingProfile) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 12.dp)
            ) {
                CircularProgressIndicator(modifier = Modifier.size(32.dp), color = PrimaryRed)
                Spacer(modifier = Modifier.width(12.dp))
                Text(text = context.getString(R.string.traktprofile_screen_loading_profile), color = TextSecondary, fontSize = 14.sp)
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        // Content Container
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(16.dp))
                .background(SurfaceDark)
                .padding(12.dp)
        ) {
            // Tab Row
            ScrollableTabRow(
                selectedTabIndex = selectedTabIndex,
                containerColor = Color.Transparent,
                contentColor = PrimaryRed,
                edgePadding = 0.dp,
                divider = {},
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTabIndex]),
                        color = PrimaryRed
                    )
                }
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTabIndex == index,
                        onClick = { selectedTabIndex = index },
                        text = {
                            Text(
                                text = title,
                                fontSize = 14.sp,
                                fontWeight = if (selectedTabIndex == index) FontWeight.Bold else FontWeight.Medium,
                                color = if (selectedTabIndex == index) PrimaryRed else TextSecondary
                            )
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Tab Content
            Box(modifier = Modifier.weight(1f)) {
                when (selectedTabIndex) {
                    0 -> TraktMediaTabContent(
                        traktRepository = traktRepository,
                        tabType = "collection",
                        onMovieClick = onMovieClick,
                        onTvShowClick = onTvShowClick
                    )
                    1 -> TraktMediaTabContent(
                        traktRepository = traktRepository,
                        tabType = "watchlist",
                        onMovieClick = onMovieClick,
                        onTvShowClick = onTvShowClick
                    )
                    2 -> TraktMediaTabContent(
                        traktRepository = traktRepository,
                        tabType = "recommendations",
                        onMovieClick = onMovieClick,
                        onTvShowClick = onTvShowClick
                    )
                    3 -> TraktStatsTabContent()
                    4 -> TraktListsTabContent(
                        onMovieClick = onMovieClick,
                        onTvShowClick = onTvShowClick
                    )
                }
            }
        }
    }
}

@Composable
private fun TraktStatsTabContent() {
    var stats by remember { mutableStateOf<TraktUserStats?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        isLoading = true
        error = null
        Log.i("TraktProfileScreen", "Stats tab opened; requesting Trakt user stats")
        try {
            val token = TraktAuthManager.getValidAccessToken()
                ?: throw IllegalStateException("Not authenticated with Trakt.tv")
            val authorization = "Bearer $token"
            val profileResponse = TraktApiClient.apiService.getUserProfile(authorization)
            if (!profileResponse.isSuccessful) {
                error = "Failed to identify Trakt profile: ${profileResponse.code()}"
                Log.w(
                    "TraktProfileScreen",
                    "Stats profile request failed: HTTP ${profileResponse.code()} ${profileResponse.message()}"
                )
            } else {
                val username = profileResponse.body()?.username?.trim().orEmpty()
                if (username.isBlank()) {
                    error = "Trakt profile did not include a username"
                    Log.w("TraktProfileScreen", "Stats profile request succeeded without a username")
                } else {
                    Log.i("TraktProfileScreen", "Stats: resolved Trakt username=$username; requesting authenticated stats endpoint")
                    val meStatsResponse = TraktApiClient.apiService.getUserStats(authorization)
                    val response = if (
                        meStatsResponse.isSuccessful && meStatsResponse.body() != null
                    ) {
                        meStatsResponse
                    } else {
                        Log.w(
                            "TraktProfileScreen",
                            "Authenticated stats endpoint returned no usable body " +
                                "(HTTP ${meStatsResponse.code()}); falling back to username endpoint"
                        )
                        TraktApiClient.apiService.getUserStatsForUser(username, authorization)
                    }
                    if (response.isSuccessful) {
                        stats = response.body()
                        if (stats == null) {
                            error = "Trakt returned an empty stats response"
                            Log.w(
                                "TraktProfileScreen",
                                "Stats request for username=$username succeeded but response body was empty: HTTP ${response.code()}"
                            )
                        } else {
                            Log.i(
                                "TraktProfileScreen",
                                "Stats loaded: movies=${stats!!.movies.watched}, shows=${stats!!.shows.watched}, episodes=${stats!!.episodes.watched}"
                            )
                        }
                    } else {
                        error = "Failed to load stats: ${response.code()}"
                        Log.w("TraktProfileScreen", "Stats request for username=$username failed: HTTP ${response.code()} ${response.message()}")
                    }
                }
            }
        } catch (exception: Exception) {
            error = exception.message ?: "Unable to load Trakt stats"
            Log.e("TraktProfileScreen", "Stats request threw an exception", exception)
        } finally {
            isLoading = false
            Log.d("TraktProfileScreen", "Stats request finished; loading=$isLoading, hasStats=${stats != null}, error=${error != null}")
        }
    }

    when {
        isLoading -> LoadingIndicator("Loading stats...")
        error != null -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(error!!, color = Color.Red, textAlign = TextAlign.Center)
        }
        stats != null -> LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 220.dp),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { TraktStatCard("Movies watched", stats!!.movies.watched.toString(), "${stats!!.movies.plays} plays · ${formatTraktMinutes(stats!!.movies.minutes)}") }
            item { TraktStatCard("Shows watched", stats!!.shows.watched.toString(), "${stats!!.shows.collected} collected") }
            item { TraktStatCard("Episodes watched", stats!!.episodes.watched.toString(), "${stats!!.episodes.plays} plays · ${formatTraktMinutes(stats!!.episodes.minutes)}") }
            item { TraktStatCard("Ratings", stats!!.ratings.total.toString(), "Movies ${stats!!.movies.ratings} · Shows ${stats!!.shows.ratings}") }
            item { TraktStatCard("Followers", stats!!.network.followers.toString(), "Following ${stats!!.network.following} · Friends ${stats!!.network.friends}") }
        }
    }
}

@Composable
private fun TraktStatCard(label: String, value: String, detail: String) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(CardDark)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(label, color = TextSecondary, fontSize = 14.sp)
        Text(value, color = TextPrimary, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Text(detail, color = TextSecondary, fontSize = 12.sp)
    }
}

private fun formatTraktMinutes(minutes: Int): String {
    val hours = minutes / 60
    return if (hours >= 24) "${hours / 24}d ${hours % 24}h" else "${hours}h"
}

@Composable
private fun LoadingIndicator(message: String) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(48.dp),
                color = PrimaryRed,
                strokeWidth = 3.dp
            )
            Text(
                text = message,
                color = TextSecondary,
                fontSize = 16.sp
            )
        }
    }
}

@Composable
private fun ErrorMessage(message: String, onBackClick: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Person,
                contentDescription = null,
                tint = TextSecondary,
                modifier = Modifier.size(64.dp)
            )
            Text(
                text = message,
                color = Color(0xFFFF6B6B),
                fontSize = 16.sp,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedButton(onClick = onBackClick) {
                Text(stringResource(R.string.traktprofile_screen_go_back))
            }
        }
    }
}

/**
 * Appends a movie/show pair to [results] as a [MyListItem], deduping on a
 * "type-tmdbId" key so collection+watchlist+recommendations never double-add
 * the same title. No-op if there's no TMDB id to key/poster-fetch off of.
 */
private fun addMediaItem(
    results: MutableList<MyListItem>,
    processedIds: MutableSet<String>,
    movie: TraktMovie? = null,
    show: TraktShow? = null
) {
    if (movie != null) {
        movie.ids.tmdb?.let { tmdbId ->
            val key = "movie-$tmdbId"
            if (processedIds.add(key)) {
                results.add(
                    MyListItem(
                        id = tmdbId,
                        title = movie.title,
                        posterPath = null,
                        type = "movie",
                        voteAverage = movie.rating ?: 0.0
                    )
                )
            }
        }
    } else if (show != null) {
        show.ids.tmdb?.let { tmdbId ->
            val key = "tv-$tmdbId"
            if (processedIds.add(key)) {
                results.add(
                    MyListItem(
                        id = tmdbId,
                        title = show.title,
                        posterPath = null,
                        type = "tv",
                        voteAverage = show.rating ?: 0.0
                    )
                )
            }
        }
    }
}

@Composable
private fun TraktMediaTabContent(
    traktRepository: TraktRepository,
    tabType: String,
    onMovieClick: (Int) -> Unit,
    onTvShowClick: (Int) -> Unit
) {
    val tmdbApiService = remember { ApiClient.tmdbApiService }
    val posterCache = remember { mutableStateMapOf<String, String?>() }
    var mediaItems by remember { mutableStateOf<List<MyListItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(tabType) {
        isLoading = true
        error = null
        try {
            val results = mutableListOf<MyListItem>()
            val processedIds = mutableSetOf<String>()

            when (tabType) {
                "collection" -> {
                    for (type in listOf("movies", "shows")) {
                        traktRepository.getAllCollection(type).collect { result ->
                            result.onSuccess { items: List<TraktCollectionItem> ->
                                items.forEach { item ->
                                    addMediaItem(results, processedIds, movie = item.movie, show = item.show)
                                }
                            }.onFailure { e ->
                                Log.e("TraktProfileScreen", "Failed to fetch collection $type: ${e.message}")
                            }
                        }
                    }
                }
                "watchlist" -> {
                    for (type in listOf("movies", "shows")) {
                        traktRepository.getWatchlist(type).collect { result ->
                            result.onSuccess { items: List<TraktWatchlistItem> ->
                                items.forEach { item ->
                                    addMediaItem(results, processedIds, movie = item.movie, show = item.show)
                                }
                            }.onFailure { e ->
                                Log.e("TraktProfileScreen", "Failed to fetch watchlist $type: ${e.message}")
                            }
                        }
                    }
                }
                else -> {
                    // "recommendations" — /recommendations/movies and
                    // /recommendations/shows each return a flat list of
                    // TraktMovie / TraktShow directly, no wrapper object.
                    traktRepository.getMovieRecommendations().collect { result ->
                        result.onSuccess { movies: List<TraktMovie> ->
                            movies.forEach { movie ->
                                addMediaItem(results, processedIds, movie = movie)
                            }
                        }.onFailure { e ->
                            Log.e("TraktProfileScreen", "Failed to fetch movie recommendations: ${e.message}")
                        }
                    }
                    traktRepository.getShowRecommendations().collect { result ->
                        result.onSuccess { shows: List<TraktShow> ->
                            shows.forEach { show ->
                                addMediaItem(results, processedIds, show = show)
                            }
                        }.onFailure { e ->
                            Log.e("TraktProfileScreen", "Failed to fetch show recommendations: ${e.message}")
                        }
                    }
                }
            }

            mediaItems = results.toList()

            // Background loading for posters and ratings
            withContext(Dispatchers.IO) {
                mediaItems.forEachIndexed { index, item ->
                    val key = "${item.type}-${item.id}"
                    val cachedPath = posterCache[key]
                    val needsPoster = item.posterPath == null && cachedPath == null
                    val needsRating = item.voteAverage == 0.0

                    if (needsPoster || needsRating) {
                        try {
                            val (path, rating) = if (item.type == "movie") {
                                val detail = tmdbApiService.getMovieDetail(item.id)
                                detail.posterPath to detail.voteAverage
                            } else {
                                val detail = tmdbApiService.getTvShowDetail(item.id)
                                detail.posterPath to detail.voteAverage
                            }

                            withContext(Dispatchers.Main) {
                                if (path != null) posterCache[key] = path
                                mediaItems = mediaItems.toMutableList().apply {
                                    this[index] = this[index].copy(
                                        posterPath = path ?: cachedPath,
                                        voteAverage = if (needsRating) rating else item.voteAverage
                                    )
                                }
                            }
                        } catch (e: Exception) {
                            Log.e("TraktProfileScreen", "Failed to fetch TMDB details for ${item.type}-${item.id}: ${e.message}")
                        }
                    } else if (item.posterPath == null && cachedPath != null) {
                        // Use cached poster if available
                        withContext(Dispatchers.Main) {
                            mediaItems = mediaItems.toMutableList().apply {
                                this[index] = this[index].copy(posterPath = cachedPath)
                            }
                        }
                    }
                }
            }
        } catch (e: Exception) {
            error = e.message
        } finally {
            isLoading = false
        }
    }

    if (isLoading && mediaItems.isEmpty()) {
        LoadingIndicator("Loading $tabType...")
    } else if (error != null && mediaItems.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(text = stringResource(R.string.trakt_profile_error, error.orEmpty()), color = Color.Red)
        }
    } else if (mediaItems.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(text = stringResource(R.string.trakt_profile_no_items, tabType), color = TextSecondary)
        }
    } else {
        TraktMediaGrid(
            items = mediaItems,
            onMovieClick = onMovieClick,
            onTvShowClick = onTvShowClick
        )
    }
}

@Composable
private fun TraktMediaGrid(
    items: List<MyListItem>,
    onMovieClick: (Int) -> Unit,
    onTvShowClick: (Int) -> Unit
) {
    val spacing = 8.dp
    val calculatedCardWidth = traktCardWidth()
    val calculatedCardHeight = calculatedCardWidth * 1.5f

    LazyVerticalGrid(
        columns = GridCells.Fixed(TRAKT_GRID_COLUMNS),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(spacing),
        verticalArrangement = Arrangement.spacedBy(spacing)
    ) {
        items(items) { item ->
            TraktGridCard(
                item = item,
                cardWidth = calculatedCardWidth,
                cardHeight = calculatedCardHeight,
                onMovieClick = onMovieClick,
                onTvShowClick = onTvShowClick
            )
        }
    }
}

@Composable
private fun TraktGridCard(
    item: MyListItem,
    cardWidth: Dp,
    cardHeight: Dp,
    onMovieClick: (Int) -> Unit,
    onTvShowClick: (Int) -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    if (item.type == "movie") {
        MovieCard(
            movie = Movie(
                id = item.id,
                title = item.title,
                overview = "",
                posterPath = item.posterPath,
                backdropPath = null,
                voteAverage = item.voteAverage,
                releaseDate = null,
                genreIds = null,
                popularity = 0.0
            ),
            isSelected = isFocused,
            onClick = { onMovieClick(item.id) },
            modifier = Modifier
                .width(cardWidth)
                .height(cardHeight)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null
                ) { onMovieClick(item.id) }
        )
    } else {
        TvShowCard(
            tvShow = TvShow(
                id = item.id,
                name = item.title,
                overview = "",
                posterPath = item.posterPath,
                backdropPath = null,
                voteAverage = item.voteAverage,
                firstAirDate = null,
                genreIds = null,
                popularity = 0.0
            ),
            isSelected = isFocused,
            onClick = { onTvShowClick(item.id) },
            modifier = Modifier
                .width(cardWidth)
                .height(cardHeight)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null
                ) { onTvShowClick(item.id) }
        )
    }
}

private fun formatTraktDate(dateString: String): String {
    return try {
        // Trakt date format: 2010-09-01T12:34:56.000Z
        val parts = dateString.split("T")
        if (parts.isNotEmpty()) {
            parts[0] // Return just the date part
        } else {
            dateString
        }
    } catch (e: Exception) {
        dateString
    }
}

private const val TRAKT_GRID_COLUMNS = 7

/** Card width that fits [TRAKT_GRID_COLUMNS] posters across the current screen. */
@Composable
private fun traktCardWidth(): Dp {
    val screenWidth = LocalConfiguration.current.screenWidthDp.dp
    val spacing = 8.dp
    return (screenWidth - 64.dp - (spacing * (TRAKT_GRID_COLUMNS - 1))) / TRAKT_GRID_COLUMNS
}

/** One custom list and the movies and shows it holds. */
private data class TraktListSection(val title: String, val items: List<MyListItem>)

/**
 * Custom lists tab: every list the user created, with its movies and shows under
 * a full-width title. People-only lists arrive empty from the repository and are
 * skipped, so an actors list does not show up as an empty heading.
 */
@Composable
private fun TraktListsTabContent(
    onMovieClick: (Int) -> Unit,
    onTvShowClick: (Int) -> Unit
) {
    val traktRepository = remember { TraktRepository(TraktApiClient.apiService, TraktAuthManager) }
    val tmdbApiService = remember { ApiClient.tmdbApiService }
    val posterCache = remember { mutableStateMapOf<String, String?>() }
    var sections by remember { mutableStateOf<List<TraktListSection>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var retry by remember { mutableIntStateOf(0) }

    LaunchedEffect(retry) {
        isLoading = true
        error = null
        Log.i("TraktProfileScreen", "Lists tab opened; requesting custom lists")
        try {
            val loaded = mutableListOf<TraktListSection>()
            traktRepository.getCustomListsWithItems().collect { result ->
                result.onSuccess { lists ->
                    lists.forEach { entry ->
                        val items = mutableListOf<MyListItem>()
                        val processedIds = mutableSetOf<String>()
                        entry.movies.forEach { addMediaItem(items, processedIds, movie = it) }
                        entry.shows.forEach { addMediaItem(items, processedIds, show = it) }
                        if (items.isNotEmpty()) {
                            loaded += TraktListSection(entry.list.name, items)
                        }
                    }
                }.onFailure { e ->
                    Log.e("TraktProfileScreen", "Failed to fetch custom lists: ${e.message}")
                    error = e.message
                }
            }
            sections = loaded

            withContext(Dispatchers.IO) {
                sections.forEachIndexed { sectionIndex, section ->
                    section.items.forEachIndexed { itemIndex, item ->
                        val key = "${item.type}-${item.id}"
                        val cachedPath = posterCache[key]
                        if (item.posterPath == null && cachedPath != null) {
                            withContext(Dispatchers.Main) {
                                sections = sections.withItem(
                                    sectionIndex,
                                    itemIndex,
                                    item.copy(posterPath = cachedPath)
                                )
                            }
                        }
                        if (item.posterPath == null || item.voteAverage == 0.0) {
                            // Both detail types are mapped to a pair here: the movie
                            // and show models share the fields but not a supertype.
                            runCatching {
                                if (item.type == "movie") {
                                    tmdbApiService.getMovieDetail(item.id)
                                        .let { it.posterPath to it.voteAverage }
                                } else {
                                    tmdbApiService.getTvShowDetail(item.id)
                                        .let { it.posterPath to it.voteAverage }
                                }
                            }.onSuccess { (path, rating) ->
                                if (path != null) posterCache[key] = path
                                withContext(Dispatchers.Main) {
                                    // Read the live row: the cached-poster pass above
                                    // may already have filled it for this item.
                                    val latest = sections.getOrNull(sectionIndex)
                                        ?.items?.getOrNull(itemIndex)
                                        ?: item
                                    sections = sections.withItem(
                                        sectionIndex,
                                        itemIndex,
                                        latest.copy(
                                            posterPath = latest.posterPath ?: path,
                                            voteAverage = if (latest.voteAverage > 0.0) {
                                                latest.voteAverage
                                            } else {
                                                rating
                                            }
                                        )
                                    )
                                }
                            }.onFailure { e ->
                                Log.w("TraktProfileScreen", "TMDB details for $key failed: ${e.message}")
                            }
                        }
                    }
                }
            }
        } catch (e: Exception) {
            error = e.message
        } finally {
            isLoading = false
        }
    }

    if (isLoading && sections.isEmpty()) {
        LoadingIndicator("Loading lists...")
    } else if (error != null && sections.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(text = stringResource(R.string.trakt_profile_error, error.orEmpty()), color = Color.Red)
        }
    } else if (sections.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(text = stringResource(R.string.trakt_profile_no_items, "lists"), color = TextSecondary)
        }
    } else {
        TraktListsGrid(
            sections = sections,
            onMovieClick = onMovieClick,
            onTvShowClick = onTvShowClick
        )
    }
}

@Composable
private fun TraktListsGrid(
    sections: List<TraktListSection>,
    onMovieClick: (Int) -> Unit,
    onTvShowClick: (Int) -> Unit
) {
    val spacing = 8.dp
    val cardWidth = traktCardWidth()
    val cardHeight = cardWidth * 1.5f

    LazyVerticalGrid(
        columns = GridCells.Fixed(TRAKT_GRID_COLUMNS),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(spacing),
        verticalArrangement = Arrangement.spacedBy(spacing)
    ) {
        sections.forEachIndexed { sectionIndex, section ->
            item(span = { GridItemSpan(maxLineSpan) }, key = "list-header-$sectionIndex") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp, bottom = 2.dp)
                ) {
                    Text(
                        text = section.title,
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(
                            R.string.settings2_trakt_list_counts,
                            section.items.count { it.type == "movie" },
                            section.items.count { it.type != "movie" }
                        ),
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }
            }
            items(
                items = section.items,
                key = { item -> "list-item-$sectionIndex-${item.type}-${item.id}" }
            ) { item ->
                TraktGridCard(
                    item = item,
                    cardWidth = cardWidth,
                    cardHeight = cardHeight,
                    onMovieClick = onMovieClick,
                    onTvShowClick = onTvShowClick
                )
            }
        }
    }
}

/** Replaces one item without disturbing the poster cache or the other sections. */
private fun List<TraktListSection>.withItem(
    sectionIndex: Int,
    itemIndex: Int,
    item: MyListItem
): List<TraktListSection> {
    if (sectionIndex !in indices) return this
    val section = this[sectionIndex]
    if (itemIndex !in section.items.indices) return this
    return toMutableList().also { sections ->
        sections[sectionIndex] = section.copy(
            items = section.items.toMutableList().also { it[itemIndex] = item }
        )
    }
}
