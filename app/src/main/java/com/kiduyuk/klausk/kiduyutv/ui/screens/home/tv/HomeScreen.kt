package com.kiduyuk.klausk.kiduyutv.ui.screens.home.tv

import android.content.Intent
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kiduyuk.klausk.kiduyutv.data.model.Movie
import com.kiduyuk.klausk.kiduyutv.data.model.TvShow
import com.kiduyuk.klausk.kiduyutv.data.model.WatchHistoryItem
import com.kiduyuk.klausk.kiduyutv.ui.components.ContentRow
import com.kiduyuk.klausk.kiduyutv.ui.components.HeroCarouselItem
import com.kiduyuk.klausk.kiduyutv.ui.components.HeroSection
import com.kiduyuk.klausk.kiduyutv.ui.components.buildHeroCarouselItems
import com.kiduyuk.klausk.kiduyutv.ui.components.MovieCard
import com.kiduyuk.klausk.kiduyutv.ui.components.NetworkRow
import com.kiduyuk.klausk.kiduyutv.ui.components.SectionNativeAd
import com.kiduyuk.klausk.kiduyutv.ui.components.TopBar
import com.kiduyuk.klausk.kiduyutv.ui.components.TvShowCard
import com.kiduyuk.klausk.kiduyutv.ui.components.shimmer.TvHomeSkeleton
import com.kiduyuk.klausk.kiduyutv.ui.navigation.Screen
import com.kiduyuk.klausk.kiduyutv.ui.player.webview.PlayerActivity
import com.kiduyuk.klausk.kiduyutv.ui.theme.BackgroundDark
import com.kiduyuk.klausk.kiduyutv.ui.theme.TextPrimary
import com.kiduyuk.klausk.kiduyutv.util.SettingsManager
import com.kiduyuk.klausk.kiduyutv.viewmodel.HomeUiState
import com.kiduyuk.klausk.kiduyutv.viewmodel.HomeViewModel
import com.kiduyuk.klausk.kiduyutv.viewmodel.StreamLinksViewModel

@Composable
fun HomeScreen(
    onMovieClick: (Int) -> Unit,
    onTvShowClick: (Int) -> Unit,
    onNavigate: (String) -> Unit = {},
    onSearchClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    viewModel: HomeViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val scrollState = rememberScrollState()
    var selectedRoute by remember { mutableStateOf("home") }
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.loadHomeContent(context)
    }

    val selectedMovie by remember(uiState.selectedItem) {
        derivedStateOf {
            when (val item = uiState.selectedItem) {
                is Movie -> item
                is WatchHistoryItem -> if (!item.isTv) Movie(
                    id = item.id,
                    title = item.title,
                    overview = item.overview ?: "",
                    posterPath = item.posterPath,
                    backdropPath = item.backdropPath,
                    voteAverage = item.voteAverage,
                    releaseDate = item.releaseDate ?: "",
                    genreIds = emptyList(),
                    popularity = 0.0
                ) else null
                else -> null
            }
        }
    }
    val selectedTvShow by remember(uiState.selectedItem) {
        derivedStateOf {
            when (val item = uiState.selectedItem) {
                is TvShow -> item
                is WatchHistoryItem -> if (item.isTv) TvShow(
                    id = item.id,
                    name = item.title,
                    overview = item.overview ?: "",
                    posterPath = item.posterPath,
                    backdropPath = item.backdropPath,
                    voteAverage = item.voteAverage,
                    firstAirDate = item.releaseDate ?: "",
                    genreIds = emptyList(),
                    popularity = 0.0
                ) else null
                else -> null
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundDark)
    ) {
        if (uiState.isLoading) {
            TvHomeSkeleton()
        } else if (uiState.error != null && uiState.trendingTvShows.isEmpty()) {
            ErrorContent(error = uiState.error!!)
        } else {
            HomeContent(
                uiState = uiState,
                selectedMovie = selectedMovie,
                selectedTvShow = selectedTvShow,
                scrollState = scrollState,
                selectedRoute = selectedRoute,
                onMovieClick = onMovieClick,
                onTvShowClick = onTvShowClick,
                onSearchClick = onSearchClick,
                onSettingsClick = onSettingsClick,
                onNavItemClick = { route ->
                    selectedRoute = route
                    onNavigate(route)
                },
                onNavItemFocused = { route ->
                    selectedRoute = route
                },
                onNavigate = onNavigate,
                onSelectItem = { viewModel.onItemSelected(it) },
                onSetLastClickedItemId = { viewModel.onItemClicked(it ?: 0) },
                lastClickedItemId = uiState.lastClickedItemId,
                onHeroInfoClick = { item ->
                    if (item.isTv) onTvShowClick(item.id) else onMovieClick(item.id)
                },
                onHeroPlayClick = { item ->
                    if (item.isTv) {
                        val title = item.title
                        if (title.isNotBlank()) {
                            val defaultProvider = SettingsManager(context).getDefaultProvider()
                            val directUrl = if (defaultProvider != SettingsManager.AUTO) {
                                StreamLinksViewModel.resolveProviderUrl(
                                    providerName = defaultProvider,
                                    tmdbId = item.id,
                                    isTv = true,
                                    season = 1,
                                    episode = 1,
                                    timestamp = 0L,
                                    isTvDevice = true
                                )
                            } else null

                            if (directUrl != null) {
                                val intent = Intent(context, PlayerActivity::class.java).apply {
                                    putExtra("STREAM_URL", directUrl)
                                    putExtra("TMDB_ID", item.id)
                                    putExtra("IS_TV", true)
                                    putExtra("TITLE", title)
                                    putExtra("OVERVIEW", item.overview)
                                    putExtra("POSTER_PATH", item.posterPath)
                                    putExtra("BACKDROP_PATH", item.backdropPath)
                                    putExtra("VOTE_AVERAGE", item.voteAverage)
                                    putExtra("RELEASE_DATE", item.year)
                                    putExtra("SEASON_NUMBER", 1)
                                    putExtra("EPISODE_NUMBER", 1)
                                }
                                context.startActivity(intent)
                            } else {
                                onNavigate(
                                    Screen.StreamLinks.createRoute(
                                        tmdbId = item.id,
                                        isTv = true,
                                        title = title,
                                        overview = item.overview,
                                        posterPath = item.posterPath,
                                        backdropPath = item.backdropPath,
                                        voteAverage = item.voteAverage,
                                        releaseDate = item.year,
                                        timestamp = 0L
                                    )
                                )
                            }
                        }
                    } else {
                        val title = item.title
                        if (title.isNotBlank()) {
                            val defaultProvider = SettingsManager(context).getDefaultProvider()
                            val directUrl = if (defaultProvider != SettingsManager.AUTO) {
                                StreamLinksViewModel.resolveProviderUrl(
                                    providerName = defaultProvider,
                                    tmdbId = item.id,
                                    isTv = false,
                                    season = null,
                                    episode = null,
                                    timestamp = 0L,
                                    isTvDevice = true
                                )
                            } else null

                            if (directUrl != null) {
                                val intent = Intent(context, PlayerActivity::class.java).apply {
                                    putExtra("STREAM_URL", directUrl)
                                    putExtra("TMDB_ID", item.id)
                                    putExtra("IS_TV", false)
                                    putExtra("TITLE", title)
                                    putExtra("OVERVIEW", item.overview)
                                    putExtra("POSTER_PATH", item.posterPath)
                                    putExtra("BACKDROP_PATH", item.backdropPath)
                                    putExtra("VOTE_AVERAGE", item.voteAverage)
                                    putExtra("RELEASE_DATE", item.year)
                                }
                                context.startActivity(intent)
                            } else {
                                onNavigate(
                                    Screen.StreamLinks.createRoute(
                                        tmdbId = item.id,
                                        isTv = false,
                                        title = title,
                                        overview = item.overview,
                                        posterPath = item.posterPath,
                                        backdropPath = item.backdropPath,
                                        voteAverage = item.voteAverage,
                                        releaseDate = item.year,
                                        timestamp = 0L
                                    )
                                )
                            }
                        }
                    }
                }
            )
        }
    }
}

@Composable
private fun ErrorContent(error: String) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = error,
            style = MaterialTheme.typography.bodyLarge,
            color = TextPrimary
        )
    }
}

@Composable
private fun HomeContent(
    uiState: HomeUiState,
    selectedMovie: Movie?,
    selectedTvShow: TvShow?,
    scrollState: ScrollState,
    selectedRoute: String,
    onMovieClick: (Int) -> Unit,
    onTvShowClick: (Int) -> Unit,
    onSearchClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onNavItemClick: (String) -> Unit,
    onNavItemFocused: (String) -> Unit,
    onNavigate: (String) -> Unit,
    onSelectItem: (Any?) -> Unit,
    onSetLastClickedItemId: (Int?) -> Unit = {},
    lastClickedItemId: Int? = null,
    onHeroInfoClick: (HeroCarouselItem) -> Unit = {},
    onHeroPlayClick: (HeroCarouselItem) -> Unit = {}
) {
    val firstItemFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        if (lastClickedItemId == null) {
            firstItemFocusRequester.requestFocus()
        }
    }

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            HeroSection(
                movie = selectedMovie,
                tvShow = selectedTvShow,
                carouselItems = buildHeroCarouselItems(
                    movies = uiState.trendingMovies,
                    tvShows = uiState.trendingTvShows
                ),
                onInfoClick = onHeroInfoClick,
                onPlayClick = onHeroPlayClick
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                ) {
                    // Spacer to push content down slightly if needed,
                    // or just start the rows.
                    // Spacer(modifier = Modifier.height(5.dp))

                    // Now Playing Row - First row, gets initial focus
                    if (uiState.nowPlayingMovies.isNotEmpty()) {
                        ContentRow(
                            title = context.getString(R.string.mobilemovies_screen_now_playing),
                            items = uiState.nowPlayingMovies,
                            initialFocusRequester = firstItemFocusRequester,
                            restoreFocusItemId = lastClickedItemId,
                            getItemId = { it.id },
                            onItemFocus = { movie -> onSelectItem(movie) },
                            onItemClick = { movie ->
                                onSelectItem(movie)
                                onSetLastClickedItemId(movie.id)
                                onMovieClick(movie.id)
                            }
                        ) { movie, isFocused, onClick ->
                            MovieCard(
                                movie = movie,
                                isSelected = isFocused,
                                onClick = onClick
                            )
                        }
                    }

                    if (uiState.continueWatching.isNotEmpty()) {
                        ContentRow(
                            title = context.getString(R.string.continue_watching),
                            items = uiState.continueWatching,
                            restoreFocusItemId = lastClickedItemId,
                            getItemId = { it.id },
                            onItemFocus = { item -> onSelectItem(item) },
                            onItemClick = { item ->
                                onSetLastClickedItemId(item.id)
                                if (item.isTv) onTvShowClick(item.id) else onMovieClick(item.id)
                            }
                        ) { item, isFocused, onClick ->
                            if (item.isTv) {
                                TvShowCard(
                                    tvShow = TvShow(
                                        id = item.id,
                                        name = item.title,
                                        overview = item.overview ?: "",
                                        posterPath = item.posterPath,
                                        backdropPath = item.backdropPath,
                                        voteAverage = item.voteAverage,
                                        firstAirDate = item.releaseDate ?: "",
                                        genreIds = emptyList(),
                                        popularity = 0.0
                                    ),
                                    isSelected = isFocused,
                                    onClick = onClick
                                )
                            } else {
                                MovieCard(
                                    movie = Movie(
                                        id = item.id,
                                        title = item.title,
                                        overview = item.overview ?: "",
                                        posterPath = item.posterPath,
                                        backdropPath = item.backdropPath,
                                        voteAverage = item.voteAverage,
                                        releaseDate = item.releaseDate ?: "",
                                        genreIds = emptyList(),
                                        popularity = 0.0
                                    ),
                                    isSelected = isFocused,
                                    onClick = onClick
                                )
                            }
                        }
                    }


                    if (uiState.popularNetworks.isNotEmpty()) {
                        NetworkRow(
                            title = context.getString(R.string.popular_networks),
                            items = uiState.popularNetworks,
                            restoreFocusItemId = lastClickedItemId,  // Added
                            onItemClick = { network ->
                                onSetLastClickedItemId(network.id)
                                onNavigate("media_list/network/${network.id}/${network.name}")
                            }
                        )
                    }

                    if (uiState.popularCompanies.isNotEmpty()) {
                        NetworkRow(
                            title = context.getString(R.string.popular_companies),
                            items = uiState.popularCompanies,
                            restoreFocusItemId = lastClickedItemId,  // Added
                            onItemClick = { company ->
                                onSetLastClickedItemId(company.id)
                                onNavigate("media_list/company/${company.id}/${company.name}")
                            }
                        )
                    }
                    ContentRow(
                        title = context.getString(R.string.trending_tv_shows),
                        items = uiState.trendingTvShows,
                        restoreFocusItemId = lastClickedItemId,
                        getItemId = { it.id },
                        onItemFocus = { tvShow -> onSelectItem(tvShow) },
                        onItemClick = { tvShow ->
                            onSelectItem(tvShow)
                            onSetLastClickedItemId(tvShow.id)
                            onTvShowClick(tvShow.id)
                        }
                    ) { tvShow, isFocused, onClick ->
                        TvShowCard(
                            tvShow = tvShow,
                            isSelected = isFocused,
                            onClick = onClick
                        )
                    }
                    // Several catalog rows precede this native in-feed placement.
                    SectionNativeAd()

                    // Content Row for Movies Trending This Week.
                    if (uiState.trendingMoviesThisWeek.isNotEmpty()) {
                        ContentRow(
                            title = context.getString(R.string.home_screen_movies_trending_this_week),
                            items = uiState.trendingMoviesThisWeek,
                            onItemFocus = { movie -> onSelectItem(movie) },
                            onItemClick = { movie -> onMovieClick(movie.id) }
                        ) { movie, isSelected, onClick ->
                            MovieCard(
                                movie = movie,
                                isSelected = isSelected,
                                onClick = onClick
                            )
                        }
                    }
//
//                    ContentRow(
//                        title = "Movies Trending Today",
//                        items = uiState.trendingMovies,
//                        restoreFocusItemId = lastClickedItemId,
//                        getItemId = { it.id },
//                        onItemFocus = { movie -> onSelectItem(movie) },
//                        onItemClick = { movie ->
//                            onSelectItem(movie)
//                            onSetLastClickedItemId(movie.id)
//                            onMovieClick(movie.id)
//                        }
//                    ) { movie, isFocused, onClick ->
//                        MovieCard(
//                            movie = movie,
//                            isSelected = isFocused,
//                            onClick = onClick
//                        )
//                    }



                    ContentRow(
                        title = context.getString(R.string.home_screen_top_rated_movies),
                        items = uiState.latestMovies,
                        restoreFocusItemId = lastClickedItemId,
                        getItemId = { it.id },
                        onItemFocus = { movie -> onSelectItem(movie) },
                        onItemClick = { movie ->
                            onSetLastClickedItemId(movie.id)
                            onMovieClick(movie.id)
                        }
                    ) { movie, isFocused, onClick ->
                        MovieCard(
                            movie = movie,
                            isSelected = isFocused,
                            onClick = onClick
                        )
                    }

                    ContentRow(
                        title = context.getString(R.string.home_screen_top_rated_tv_shows),
                        items = uiState.topTvShows,
                        restoreFocusItemId = lastClickedItemId,
                        getItemId = { it.id },
                        onItemFocus = { tvShow -> onSelectItem(tvShow) },
                        onItemClick = { tvShow ->
                            onSetLastClickedItemId(tvShow.id)
                            onTvShowClick(tvShow.id)
                        }
                    ) { tvShow, isFocused, onClick ->
                        TvShowCard(
                            tvShow = tvShow,
                            isSelected = isFocused,
                            onClick = onClick
                        )
                    }

                    SectionNativeAd()

                    when {
                        // Secondary requests are coordinated with the primary
                        // requests, so this branch is evaluated only after the
                        // complete home state has been published.
                        uiState.secondaryError != null && !uiState.hasSecondaryContent() -> {
                            SecondaryContentFallback(
                                message = context.getString(R.string.home_screen_recommendations_are_temporarily_unavailable)
                            )
                        }

                        !uiState.hasSecondaryContent() -> {
                            SecondaryContentFallback(
                                message = context.getString(R.string.home_screen_no_additional_recommendations_are_available)
                            )
                        }
                    }

                    if (uiState.oscarWinners2026.isNotEmpty()) {
                        ContentRow(
                            title = context.getString(R.string.home_screen_2026_oscar_winners),
                            items = uiState.oscarWinners2026,
                            restoreFocusItemId = lastClickedItemId,
                            getItemId = { it.id },
                            onItemFocus = { movie -> onSelectItem(movie) },
                            onItemClick = { movie ->
                                onSetLastClickedItemId(movie.id)
                                onMovieClick(movie.id)
                            }
                        ) { movie, isFocused, onClick ->
                            MovieCard(
                                movie = movie,
                                isSelected = isFocused,
                                onClick = onClick
                            )
                        }
                    }

                    if (uiState.marvelCinematicUniverse.isNotEmpty()) {
                        ContentRow(
                            title = context.getString(R.string.home_screen_marvel_cinematic_universe),
                            items = uiState.marvelCinematicUniverse,
                            restoreFocusItemId = lastClickedItemId,
                            getItemId = { it.id },
                            onItemFocus = { movie -> onSelectItem(movie) },
                            onItemClick = { movie ->
                                onSetLastClickedItemId(movie.id)
                                onMovieClick(movie.id)
                            }
                        ) { movie, isFocused, onClick ->
                            MovieCard(
                                movie = movie,
                                isSelected = isFocused,
                                onClick = onClick
                            )
                        }
                    }

                    if (uiState.harryPotterCollection.isNotEmpty()) {
                        ContentRow(
                            title = context.getString(R.string.home_screen_harry_potter_collection),
                            items = uiState.harryPotterCollection,
                            restoreFocusItemId = lastClickedItemId,
                            getItemId = { it.id },
                            onItemFocus = { movie -> onSelectItem(movie) },
                            onItemClick = { movie ->
                                onSetLastClickedItemId(movie.id)
                                onMovieClick(movie.id)
                            }
                        ) { movie, isFocused, onClick ->
                            MovieCard(movie = movie, isSelected = isFocused, onClick = onClick)
                        }
                    }

                    if (uiState.animeToWatch.isNotEmpty()) {
                        ContentRow(
                            title = context.getString(R.string.home_screen_100_anime_to_watch_before_you_die),
                            items = uiState.animeToWatch,
                            restoreFocusItemId = lastClickedItemId,
                            getItemId = { it.id },
                            onItemFocus = { tvShow -> onSelectItem(tvShow) },
                            onItemClick = { tvShow ->
                                onSetLastClickedItemId(tvShow.id)
                                onTvShowClick(tvShow.id)
                            }
                        ) { tvShow, isFocused, onClick ->
                            TvShowCard(tvShow = tvShow, isSelected = isFocused, onClick = onClick)
                        }
                    }

                    SectionNativeAd()

                    if (uiState.popularHorror.isNotEmpty()) {
                        ContentRow(
                            title = context.getString(R.string.home_screen_popular_horror),
                            items = uiState.popularHorror,
                            restoreFocusItemId = lastClickedItemId,
                            getItemId = { it.id },
                            onItemFocus = { movie -> onSelectItem(movie) },
                            onItemClick = { movie ->
                                onSetLastClickedItemId(movie.id)
                                onMovieClick(movie.id)
                            }
                        ) { movie, isFocused, onClick ->
                            MovieCard(movie = movie, isSelected = isFocused, onClick = onClick)
                        }
                    }

                    if (uiState.shutUpAndWatch.isNotEmpty()) {
                        ContentRow(
                            title = context.getString(R.string.home_screen_shut_up_and_watch),
                            items = uiState.shutUpAndWatch,
                            restoreFocusItemId = lastClickedItemId,
                            getItemId = { it.id },
                            onItemFocus = { tvShow -> onSelectItem(tvShow) },
                            onItemClick = { tvShow ->
                                onSetLastClickedItemId(tvShow.id)
                                onTvShowClick(tvShow.id)
                            }
                        ) { tvShow, isFocused, onClick ->
                            TvShowCard(tvShow = tvShow, isSelected = isFocused, onClick = onClick)
                        }
                    }

                    if (uiState.jamesBondCollection.isNotEmpty()) {
                        ContentRow(
                            title = context.getString(R.string.home_screen_james_bond_collection),
                            items = uiState.jamesBondCollection,
                            restoreFocusItemId = lastClickedItemId,
                            getItemId = { it.id },
                            onItemFocus = { movie -> onSelectItem(movie) },
                            onItemClick = { movie ->
                                onSetLastClickedItemId(movie.id)
                                onMovieClick(movie.id)
                            }
                        ) { movie, isFocused, onClick ->
                            MovieCard(movie = movie, isSelected = isFocused, onClick = onClick)
                        }
                    }

                    if (uiState.piratesOfTheCaribbean.isNotEmpty()) {
                        ContentRow(
                            title = context.getString(R.string.home_screen_pirates_of_the_caribbean),
                            items = uiState.piratesOfTheCaribbean,
                            restoreFocusItemId = lastClickedItemId,
                            getItemId = { it.id },
                            onItemFocus = { movie -> onSelectItem(movie) },
                            onItemClick = { movie ->
                                onSetLastClickedItemId(movie.id)
                                onMovieClick(movie.id)
                            }
                        ) { movie, isFocused, onClick ->
                            MovieCard(movie = movie, isSelected = isFocused, onClick = onClick)
                        }
                    }

                    if (uiState.hallmarkMovies.isNotEmpty()) {
                        ContentRow(
                            title = context.getString(R.string.mobilemovies_screen_hallmark_movies),
                            items = uiState.hallmarkMovies,
                            restoreFocusItemId = lastClickedItemId,
                            getItemId = { it.id },
                            onItemFocus = { movie -> onSelectItem(movie) },
                            onItemClick = { movie ->
                                onSetLastClickedItemId(movie.id)
                                onMovieClick(movie.id)
                            }
                        ) { movie, isFocused, onClick ->
                            MovieCard(
                                movie = movie,
                                isSelected = isFocused,
                                onClick = onClick
                            )
                        }
                    }

                    if (uiState.trueStoryMovies.isNotEmpty()) {
                        ContentRow(
                            title = context.getString(R.string.home_screen_movies_based_on_true_stories),
                            items = uiState.trueStoryMovies,
                            restoreFocusItemId = lastClickedItemId,
                            getItemId = { it.id },
                            onItemFocus = { movie -> onSelectItem(movie) },
                            onItemClick = { movie ->
                                onSetLastClickedItemId(movie.id)
                                onMovieClick(movie.id)
                            }
                        ) { movie, isFocused, onClick ->
                            MovieCard(
                                movie = movie,
                                isSelected = isFocused,
                                onClick = onClick
                            )
                        }
                    }

                    if (uiState.bestSitcoms.isNotEmpty()) {
                        ContentRow(
                            title = context.getString(R.string.home_screen_best_sitcoms_ever),
                            items = uiState.bestSitcoms,
                            restoreFocusItemId = lastClickedItemId,
                            getItemId = { it.id },
                            onItemFocus = { tvShow -> onSelectItem(tvShow) },
                            onItemClick = { tvShow ->
                                onSetLastClickedItemId(tvShow.id)
                                onTvShowClick(tvShow.id)
                            }
                        ) { tvShow, isFocused, onClick ->
                            TvShowCard(
                                tvShow = tvShow,
                                isSelected = isFocused,
                                onClick = onClick
                            )
                        }
                    }

                    if (uiState.bestClassics.isNotEmpty()) {
                        ContentRow(
                            title = context.getString(R.string.home_screen_best_movie_classics),
                            items = uiState.bestClassics,
                            restoreFocusItemId = lastClickedItemId,
                            getItemId = { it.id },
                            onItemFocus = { movie -> onSelectItem(movie) },
                            onItemClick = { movie ->
                                onSetLastClickedItemId(movie.id)
                                onMovieClick(movie.id)
                            }
                        ) { movie, isFocused, onClick ->
                            MovieCard(
                                movie = movie,
                                isSelected = isFocused,
                                onClick = onClick
                            )
                        }
                    }

                    if (uiState.spyMovies.isNotEmpty()) {
                        ContentRow(
                            title = context.getString(R.string.home_screen_cia_mossad_spies),
                            items = uiState.spyMovies,
                            restoreFocusItemId = lastClickedItemId,
                            getItemId = { it.id },
                            onItemFocus = { movie -> onSelectItem(movie) },
                            onItemClick = { movie ->
                                onSetLastClickedItemId(movie.id)
                                onMovieClick(movie.id)
                            }
                        ) { movie, isFocused, onClick ->
                            MovieCard(
                                movie = movie,
                                isSelected = isFocused,
                                onClick = onClick
                            )
                        }
                    }

                    if (uiState.stathamMovies.isNotEmpty()) {
                        ContentRow(
                            title = context.getString(R.string.home_screen_jason_statham_movies),
                            items = uiState.stathamMovies,
                            restoreFocusItemId = lastClickedItemId,
                            getItemId = { it.id },
                            onItemFocus = { movie -> onSelectItem(movie) },
                            onItemClick = { movie ->
                                onSetLastClickedItemId(movie.id)
                                onMovieClick(movie.id)
                            }
                        ) { movie, isFocused, onClick ->
                            MovieCard(
                                movie = movie,
                                isSelected = isFocused,
                                onClick = onClick
                            )
                        }
                    }

                    if (uiState.timeTravelMovies.isNotEmpty()) {
                        ContentRow(
                            title = context.getString(R.string.home_screen_time_travel_movies),
                            items = uiState.timeTravelMovies,
                            restoreFocusItemId = lastClickedItemId,
                            getItemId = { it.id },
                            onItemFocus = { movie -> onSelectItem(movie) },
                            onItemClick = { movie ->
                                onSetLastClickedItemId(movie.id)
                                onMovieClick(movie.id)
                            }
                        ) { movie, isFocused, onClick ->
                            MovieCard(
                                movie = movie,
                                isSelected = isFocused,
                                onClick = onClick
                            )
                        }
                    }

                    if (uiState.timeTravelTvShows.isNotEmpty()) {
                        ContentRow(
                            title = context.getString(R.string.home_screen_time_travel_tv_shows),
                            items = uiState.timeTravelTvShows,
                            restoreFocusItemId = lastClickedItemId,
                            getItemId = { it.id },
                            onItemFocus = { tvShow -> onSelectItem(tvShow) },
                            onItemClick = { tvShow ->
                                onSetLastClickedItemId(tvShow.id)
                                onTvShowClick(tvShow.id)
                            }
                        ) { tvShow, isFocused, onClick ->
                            TvShowCard(
                                tvShow = tvShow,
                                isSelected = isFocused,
                                onClick = onClick
                            )
                        }
                    }

                    if (uiState.christianMovies.isNotEmpty()) {
                        ContentRow(
                            title = context.getString(R.string.mobilemovies_screen_christian_movies),
                            items = uiState.christianMovies,
                            restoreFocusItemId = lastClickedItemId,
                            getItemId = { it.id },
                            onItemFocus = { movie -> onSelectItem(movie) },
                            onItemClick = { movie ->
                                onSetLastClickedItemId(movie.id)
                                onMovieClick(movie.id)
                            }
                        ) { movie, isFocused, onClick ->
                            MovieCard(
                                movie = movie,
                                isSelected = isFocused,
                                onClick = onClick
                            )
                        }
                    }

                    if (uiState.bibleMovies.isNotEmpty()) {
                        ContentRow(
                            title = context.getString(R.string.mobilemovies_screen_movies_from_the_bible),
                            items = uiState.bibleMovies,
                            restoreFocusItemId = lastClickedItemId,
                            getItemId = { it.id },
                            onItemFocus = { movie -> onSelectItem(movie) },
                            onItemClick = { movie ->
                                onSetLastClickedItemId(movie.id)
                                onMovieClick(movie.id)
                            }
                        ) { movie, isFocused, onClick ->
                            MovieCard(
                                movie = movie,
                                isSelected = isFocused,
                                onClick = onClick
                            )
                        }
                    }

                    if (uiState.christianTvShows.isNotEmpty()) {
                        ContentRow(
                            title = context.getString(R.string.mobiletvshows_screen_christian_tv_shows),
                            items = uiState.christianTvShows,
                            restoreFocusItemId = lastClickedItemId,
                            getItemId = { it.id },
                            onItemFocus = { tvShow -> onSelectItem(tvShow) },
                            onItemClick = { tvShow ->
                                onSetLastClickedItemId(tvShow.id)
                                onTvShowClick(tvShow.id)
                            }
                        ) { tvShow, isFocused, onClick ->
                            TvShowCard(
                                tvShow = tvShow,
                                isSelected = isFocused,
                                onClick = onClick
                            )
                        }
                    }

                    if (uiState.doctorWhoSpecials.isNotEmpty()) {
                        ContentRow(
                            title = context.getString(R.string.mobilemovies_screen_doctor_who_specials),
                            items = uiState.doctorWhoSpecials,
                            restoreFocusItemId = lastClickedItemId,
                            getItemId = { it.id },
                            onItemFocus = { movie -> onSelectItem(movie) },
                            onItemClick = { movie ->
                                onSetLastClickedItemId(movie.id)
                                onMovieClick(movie.id)
                            }
                        ) { movie, isFocused, onClick ->
                            MovieCard(
                                movie = movie,
                                isSelected = isFocused,
                                onClick = onClick
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(15.dp))
                }

                // Top gradient overlay to blend with HeroSection
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    BackgroundDark,
                                    Color.Transparent
                                )
                            )
                        )
                )
            }
        }

        TopBar(
            selectedRoute = selectedRoute,
            onNavItemClick = onNavItemClick,
            onNavItemFocused = onNavItemFocused,
            onSearchClick = onSearchClick,
            onSettingsClick = onSettingsClick,
            onNotificationClick = { id, type ->
                if (type == "movie") {
                    onMovieClick(id)
                } else {
                    onTvShowClick(id)
                }
            }
        )
    }
}

private fun HomeUiState.hasSecondaryContent(): Boolean =
    oscarWinners2026.isNotEmpty() ||
        marvelCinematicUniverse.isNotEmpty() ||
        harryPotterCollection.isNotEmpty() ||
        animeToWatch.isNotEmpty() ||
        popularHorror.isNotEmpty() ||
        shutUpAndWatch.isNotEmpty() ||
        jamesBondCollection.isNotEmpty() ||
        piratesOfTheCaribbean.isNotEmpty() ||
        hallmarkMovies.isNotEmpty() ||
        trueStoryMovies.isNotEmpty() ||
        bestSitcoms.isNotEmpty() ||
        bestClassics.isNotEmpty() ||
        spyMovies.isNotEmpty() ||
        stathamMovies.isNotEmpty() ||
        timeTravelMovies.isNotEmpty() ||
        timeTravelTvShows.isNotEmpty() ||
        christianMovies.isNotEmpty() ||
        bibleMovies.isNotEmpty() ||
        christianTvShows.isNotEmpty() ||
        doctorWhoSpecials.isNotEmpty()

@Composable
private fun SecondaryContentFallback(message: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 20.dp)
    ) {
        Text(
            text = stringResource(R.string.home_screen_more_recommendations),
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = TextPrimary.copy(alpha = 0.7f),
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}
