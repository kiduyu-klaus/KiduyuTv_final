package com.kiduyuk.klausk.kiduyutv.ui.screens.home.mobile

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kiduyuk.klausk.kiduyutv.R
import com.kiduyuk.klausk.kiduyutv.data.model.Movie
import com.kiduyuk.klausk.kiduyutv.data.model.TvShow
import com.kiduyuk.klausk.kiduyutv.data.repository.TmdbRepository
import com.kiduyuk.klausk.kiduyutv.ui.components.LottieLoadingView
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileChipRow
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileColors
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileNote
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobilePosterCard
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileScreenHeader
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileSearchBar
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.asPoster
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.mobileGridColumns
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.rememberPhoneInterstitialBackClick
import com.kiduyuk.klausk.kiduyutv.ui.navigation.Screen
import com.kiduyuk.klausk.kiduyutv.viewmodel.HomeViewModel

@Composable
fun SeeAllScreen(
    category: String,
    onBackClick: () -> Unit,
    onMovieClick: (Int) -> Unit,
    onTvShowClick: (Int) -> Unit,
    onNavigate: (String) -> Unit = {},
    viewModel: HomeViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val repository = remember { TmdbRepository() }
    val handleBackClick = rememberPhoneInterstitialBackClick(onBackClick)
    val configuration = LocalConfiguration.current

    BackHandler(onBack = handleBackClick)

    // SeeAllScreen gets its own ViewModel instance scoped to the NavBackStackEntry,
    // so uiState starts empty and the content has to be loaded here.
    LaunchedEffect(Unit) {
        viewModel.loadHomeContent(context)
    }

    val title = when (category) {
        "trending_movies" -> "Trending Movies"
        "latest_movies" -> "Latest Releases"
        "box_office" -> "Box Office"
        "trending_tv" -> "Trending TV Shows"
        "watched_tv" -> "Watched TV Shows"
        "popular_tv" -> "Popular TV Shows"
        "favorite_tv" -> "All Time Favorite TV Shows"
        "continue_watching" -> "Continue Watching"
        "now_playing" -> "Now Playing"
        "time_travel_movies" -> "Time Travel Movies"
        "time_travel_tv" -> "Time Travel TV Shows"
        "oscar_winners" -> "2026 Oscar Winners"
        "hallmark" -> "Hallmark Movies"
        "true_story" -> "True Story Movies"
        "classics" -> "Best Classics"
        "spy_movies" -> "Spy Movies"
        "statham_movies" -> "Jason Statham Movies"
        "networks" -> "Popular Networks"
        "companies" -> "Production Companies"
        "christian_movies" -> "Christian Movies"
        "bible_movies" -> "Movies from the Bible"
        "christian_tv" -> "Christian TV Shows"
        else -> "All Content"
    }

    // ── JSON-backed categories, read straight from uiState ───────────────────
    val jsonItems: List<Any>? = when (category) {
        "oscar_winners" -> uiState.oscarWinners2026
        "hallmark" -> uiState.hallmarkMovies
        "true_story" -> uiState.trueStoryMovies
        "classics" -> uiState.bestClassics
        "spy_movies" -> uiState.spyMovies
        "statham_movies" -> uiState.stathamMovies
        "time_travel_movies" -> uiState.timeTravelMovies
        "time_travel_tv" -> uiState.timeTravelTvShows
        "favorite_tv" -> uiState.bestSitcoms
        "christian_movies" -> uiState.christianMovies
        "bible_movies" -> uiState.bibleMovies
        "christian_tv" -> uiState.christianTvShows
        else -> null
    }

    // ── TMDB-backed categories, read from the home state the rail came from ──
    // Reading the state keeps the grid identical to the rail instead of
    // refetching the whole home feed on every See All tap.
    val stateItems: List<Any>? = when (category) {
        "trending_movies" -> uiState.trendingMovies.ifEmpty { null }
        "latest_movies" -> (uiState.trendingMoviesThisWeek.ifEmpty { uiState.latestMovies })
            .ifEmpty { null }
        "box_office" -> uiState.latestMovies.ifEmpty { null }
        "trending_tv" -> uiState.trendingTvShows.ifEmpty { null }
        "popular_tv" -> uiState.topTvShows.ifEmpty { null }
        "now_playing" -> uiState.nowPlayingMovies.ifEmpty { null }
        "watched_tv" -> uiState.continueWatching.filter { it.isTv }.map { history ->
            TvShow(
                id = history.id,
                name = history.title,
                overview = history.overview ?: "",
                posterPath = history.posterPath,
                backdropPath = history.backdropPath,
                voteAverage = history.voteAverage,
                firstAirDate = history.releaseDate ?: "",
                genreIds = emptyList(),
                popularity = 0.0
            )
        }
        "continue_watching" -> uiState.continueWatching.map { history ->
            if (history.isTv) {
                TvShow(
                    id = history.id,
                    name = history.title,
                    overview = history.overview ?: "",
                    posterPath = history.posterPath,
                    backdropPath = history.backdropPath,
                    voteAverage = history.voteAverage,
                    firstAirDate = history.releaseDate ?: "",
                    genreIds = emptyList(),
                    popularity = 0.0
                )
            } else {
                Movie(
                    id = history.id,
                    title = history.title,
                    overview = history.overview ?: "",
                    posterPath = history.posterPath,
                    backdropPath = history.backdropPath,
                    voteAverage = history.voteAverage,
                    releaseDate = history.releaseDate ?: "",
                    genreIds = emptyList(),
                    popularity = 0.0
                )
            }
        }
        else -> null
    }

    // Network fallback for a cold state: deep links, or a failed home load.
    var asyncItems by remember { mutableStateOf<List<Any>>(emptyList()) }
    var isAsyncLoading by remember { mutableStateOf(false) }

    LaunchedEffect(category, stateItems) {
        if (jsonItems != null || stateItems != null) {
            isAsyncLoading = false
            return@LaunchedEffect
        }
        isAsyncLoading = true
        asyncItems = when (category) {
            "trending_movies" -> repository.getTrendingMoviesToday().getOrNull() ?: emptyList()
            "latest_movies" -> repository.getTrendingMoviesThisWeek().getOrNull() ?: emptyList()
            "box_office" -> repository.getTopRatedMovies().getOrNull() ?: emptyList()
            "trending_tv" -> repository.getTrendingTvToday().getOrNull() ?: emptyList()
            "popular_tv" -> repository.getPopularTvShows().getOrNull() ?: emptyList()
            "now_playing" -> repository.getNowPlayingMovies().getOrNull() ?: emptyList()
            else -> emptyList()
        }
        isAsyncLoading = false
    }

    val items: List<Any> = jsonItems ?: stateItems ?: asyncItems
    // Only gate on loading while there is nothing to show yet.
    val isLoading = items.isEmpty() && (uiState.isLoading || isAsyncLoading)

    val sortOptions = listOf(
        stringResource(R.string.movies2_sort_default),
        stringResource(R.string.movies2_sort_top_rated),
        stringResource(R.string.movies2_sort_az)
    )
    var sort by remember { mutableStateOf(sortOptions[0]) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val sortedItems = when (sort) {
        sortOptions[1] -> items.sortedByDescending { it.ratingOf() }
        sortOptions[2] -> items.sortedBy { it.titleOf().lowercase() }
        else -> items
    }

    val columns = mobileGridColumns(configuration.screenWidthDp)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MobileColors.Background)
    ) {
        MobileScreenHeader(
            title = title,
            onBack = handleBackClick,
            onSettings = { onNavigate(Screen.Settings.route) }
        )
        MobileSearchBar(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            onSubmit = {
                if (searchQuery.isNotBlank()) onNavigate(Screen.MobileSearch.createRoute(searchQuery))
            },
            placeholder = stringResource(R.string.movies2_search_movies),
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
        )
        MobileChipRow(
            items = sortOptions,
            selected = sort,
            onSelect = { sort = it },
            modifier = Modifier.padding(bottom = 12.dp)
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            when {
                isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        LottieLoadingView(size = 150.dp)
                    }
                }
                sortedItems.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = stringResource(R.string.seeall_screen_no_content_available),
                            color = MobileColors.Text
                        )
                    }
                }
                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(columns),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        itemsIndexed(sortedItems) { index, item ->
                            when (item) {
                                is Movie -> MobilePosterCard(
                                    poster = item.asPoster(),
                                    index = index,
                                    onClick = { onMovieClick(item.id) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                is TvShow -> MobilePosterCard(
                                    poster = item.asPoster(),
                                    index = index,
                                    onClick = { onTvShowClick(item.id) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                else -> MobileNote(text = "")
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun Any.ratingOf(): Double = when (this) {
    is Movie -> voteAverage
    is TvShow -> voteAverage
    else -> 0.0
}

private fun Any.titleOf(): String = when (this) {
    is Movie -> title.orEmpty()
    is TvShow -> name.orEmpty()
    else -> ""
}
