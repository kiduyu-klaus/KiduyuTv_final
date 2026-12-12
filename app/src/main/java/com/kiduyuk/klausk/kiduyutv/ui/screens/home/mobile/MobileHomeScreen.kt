package com.kiduyuk.klausk.kiduyutv.ui.screens.home.mobile

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import coil.compose.AsyncImage
import com.kiduyuk.klausk.kiduyutv.data.api.TmdbApiService
import com.kiduyuk.klausk.kiduyutv.data.model.Movie
import com.kiduyuk.klausk.kiduyutv.data.model.TvShow
import com.kiduyuk.klausk.kiduyutv.data.model.WatchHistoryItem
import com.kiduyuk.klausk.kiduyutv.data.repository.MyListManager
import com.kiduyuk.klausk.kiduyutv.ui.components.SectionNativeAd
import com.kiduyuk.klausk.kiduyutv.ui.components.HeroCarouselItem
import com.kiduyuk.klausk.kiduyutv.ui.components.buildHeroCarouselItems
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.MobileBottomNavigation
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.MobileMovieCard
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.MobileNetworkCard
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.MobileSearchTopBar
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.MobileTvShowCard
import com.kiduyuk.klausk.kiduyutv.ui.components.shimmer.MobileHomeSkeleton
import com.kiduyuk.klausk.kiduyutv.ui.components.shimmer.MobilePosterRowSkeleton
import com.kiduyuk.klausk.kiduyutv.ui.navigation.Screen
import com.kiduyuk.klausk.kiduyutv.ui.player.webview.PlayerActivity
import com.kiduyuk.klausk.kiduyutv.ui.theme.BackgroundDark
import com.kiduyuk.klausk.kiduyutv.ui.theme.CardDark
import com.kiduyuk.klausk.kiduyutv.ui.theme.PrimaryRed
import com.kiduyuk.klausk.kiduyutv.ui.theme.TextPrimary
import com.kiduyuk.klausk.kiduyutv.util.SettingsManager
import com.kiduyuk.klausk.kiduyutv.viewmodel.HomeViewModel
import com.kiduyuk.klausk.kiduyutv.viewmodel.MyListItem
import com.kiduyuk.klausk.kiduyutv.viewmodel.NetworkItem
import com.kiduyuk.klausk.kiduyutv.viewmodel.StreamLinksViewModel

@Composable
fun MobileHomeScreen(
    navController: NavController,
    onMovieClick: (Int) -> Unit,
    onTvShowClick: (Int) -> Unit,
    onNavigate: (String) -> Unit,
    viewModel: HomeViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val currentRoute = navController.currentBackStackEntryAsState().value?.destination?.route

    LaunchedEffect(Unit) {
        viewModel.loadHomeContent(context)
    }

    // Get selected item for HeroSection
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

    // My List state
    val myList by MyListManager.myList.collectAsState()

    val isInMyList: (HeroCarouselItem) -> Boolean = { heroItem ->
        val type = if (heroItem.isTv) "tv" else "movie"
        myList.any { item -> item.id == heroItem.id && item.type == type }
    }

    Scaffold(
        topBar = {
            MobileSearchTopBar(
                onSearchClick = { onNavigate(Screen.Search.route) },
                onSettingsClick = { onNavigate(Screen.Settings.route) },
                title = "KiduyuTV"
            )
        },
        bottomBar = { MobileBottomNavigation(navController, currentRoute) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BackgroundDark)
                .padding(innerPadding)
        ) {
            if (uiState.isLoading && uiState.trendingTvShows.isEmpty()) {
                MobileHomeSkeleton()
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    // Hero Section
                    item {
                        MobileHeroSection(
                            movie = selectedMovie,
                            tvShow = selectedTvShow,
                            carouselItems = buildHeroCarouselItems(
                                movies = uiState.trendingMovies,
                                tvShows = uiState.trendingTvShows
                            ),
                            onPlayClick = { heroItem ->
                                val selectedItem: Any = if (heroItem.isTv) {
                                    TvShow(
                                        id = heroItem.id,
                                        name = heroItem.title,
                                        overview = heroItem.overview,
                                        posterPath = heroItem.posterPath,
                                        backdropPath = heroItem.backdropPath,
                                        voteAverage = heroItem.voteAverage,
                                        firstAirDate = heroItem.year,
                                        genreIds = emptyList(),
                                        popularity = 0.0
                                    )
                                } else {
                                    Movie(
                                        id = heroItem.id,
                                        title = heroItem.title,
                                        overview = heroItem.overview,
                                        posterPath = heroItem.posterPath,
                                        backdropPath = heroItem.backdropPath,
                                        voteAverage = heroItem.voteAverage,
                                        releaseDate = heroItem.year,
                                        genreIds = emptyList(),
                                        popularity = 0.0
                                    )
                                }
                                val defaultProvider = SettingsManager(context).getDefaultProvider()
                                when (selectedItem) {
                                    is Movie -> {
                                        val directUrl = if (defaultProvider != SettingsManager.AUTO) {
                                            StreamLinksViewModel.resolveProviderUrl(
                                                providerName = defaultProvider,
                                                tmdbId = selectedItem.id,
                                                isTv = false,
                                                season = null,
                                                episode = null,
                                                timestamp = 0L,
                                                isTvDevice = false
                                            )
                                        } else null
                                        if (directUrl != null) {
                                            val intent = Intent(context, PlayerActivity::class.java).apply {
                                                putExtra("STREAM_URL", directUrl)
                                                putExtra("TMDB_ID", selectedItem.id)
                                                putExtra("IS_TV", false)
                                                putExtra("TITLE", selectedItem.title ?: "")
                                                putExtra("OVERVIEW", selectedItem.overview)
                                                putExtra("POSTER_PATH", selectedItem.posterPath)
                                                putExtra("BACKDROP_PATH", selectedItem.backdropPath)
                                                putExtra("VOTE_AVERAGE", selectedItem.voteAverage)
                                                putExtra("RELEASE_DATE", selectedItem.releaseDate)
                                            }
                                            context.startActivity(intent)
                                        } else {
                                            navController.navigate(
                                                Screen.MobileStreamLinks.createRoute(
                                                    tmdbId = selectedItem.id,
                                                    isTv = false,
                                                    title = selectedItem.title ?: "",
                                                    overview = selectedItem.overview,
                                                    posterPath = selectedItem.posterPath,
                                                    backdropPath = selectedItem.backdropPath,
                                                    voteAverage = selectedItem.voteAverage,
                                                    releaseDate = selectedItem.releaseDate
                                                )
                                            )
                                        }
                                    }
                                    is TvShow -> {
                                        val directUrl = if (defaultProvider != SettingsManager.AUTO) {
                                            StreamLinksViewModel.resolveProviderUrl(
                                                providerName = defaultProvider,
                                                tmdbId = selectedItem.id,
                                                isTv = true,
                                                season = 1,
                                                episode = 1,
                                                timestamp = 0L,
                                                isTvDevice = false
                                            )
                                        } else null
                                        if (directUrl != null) {
                                            val intent = Intent(context, PlayerActivity::class.java).apply {
                                                putExtra("STREAM_URL", directUrl)
                                                putExtra("TMDB_ID", selectedItem.id)
                                                putExtra("IS_TV", true)
                                                putExtra("TITLE", selectedItem.name ?: "")
                                                putExtra("OVERVIEW", selectedItem.overview)
                                                putExtra("POSTER_PATH", selectedItem.posterPath)
                                                putExtra("BACKDROP_PATH", selectedItem.backdropPath)
                                                putExtra("VOTE_AVERAGE", selectedItem.voteAverage)
                                                putExtra("RELEASE_DATE", selectedItem.firstAirDate)
                                                putExtra("SEASON_NUMBER", 1)
                                                putExtra("EPISODE_NUMBER", 1)
                                            }
                                            context.startActivity(intent)
                                        } else {
                                            navController.navigate(
                                                Screen.MobileStreamLinks.createRoute(
                                                    tmdbId = selectedItem.id,
                                                    isTv = true,
                                                    title = selectedItem.name ?: "",
                                                    overview = selectedItem.overview,
                                                    posterPath = selectedItem.posterPath,
                                                    backdropPath = selectedItem.backdropPath,
                                                    voteAverage = selectedItem.voteAverage,
                                                    releaseDate = selectedItem.firstAirDate
                                                )
                                            )
                                        }
                                    }
                                }
                            },
                            onInfoClick = { heroItem ->
                                if (heroItem.isTv) onTvShowClick(heroItem.id) else onMovieClick(heroItem.id)
                            },
                            onAddToListClick = { heroItem ->
                                val contextRef = context
                                if (heroItem.isTv) {
                                        val item = MyListItem(
                                            id = heroItem.id,
                                            title = heroItem.title,
                                            posterPath = heroItem.posterPath,
                                            type = "tv",
                                            voteAverage = heroItem.voteAverage
                                        )
                                        MyListManager.toggleItem(item, contextRef)
                                } else {
                                        val item = MyListItem(
                                            id = heroItem.id,
                                            title = heroItem.title,
                                            posterPath = heroItem.posterPath,
                                            type = "movie",
                                            voteAverage = heroItem.voteAverage
                                        )
                                        MyListManager.toggleItem(item, contextRef)
                                }
                            },
                            isInMyList = isInMyList
                        )
                    }

                    // Continue Watching
                    if (uiState.continueWatching.isNotEmpty()) {
                        item {
                            MobileCategoryRow("Continue Watching", uiState.continueWatching) { historyItem ->
                                if (historyItem.isTv) onTvShowClick(historyItem.id)
                                else onMovieClick(historyItem.id)
                            }
                        }
                    }

                    // Now Playing Movies
                    if (uiState.nowPlayingMovies.isNotEmpty()) {
                        item {
                            MobileCategoryRow("Now Playing", uiState.nowPlayingMovies) { movie ->
                                onMovieClick(movie.id)
                            }
                        }
                    }

                    // Trending TV Shows
                    if (uiState.trendingTvShows.isNotEmpty()) {
                        item {
                            MobileCategoryRow("Trending TV Shows", uiState.trendingTvShows) { tvShow ->
                                onTvShowClick(tvShow.id)
                            }
                        }
                    }
                    // Three catalog rows precede this in-feed placement.
                    item { SectionNativeAd() }

                    // Popular Networks
                    if (uiState.popularNetworks.isNotEmpty()) {
                        item {
                            MobileCategoryRow("Popular Networks", uiState.popularNetworks) { network ->
                                onNavigate("media_list/${network.type}/${network.id}/${Uri.encode(network.name)}")
                            }
                        }
                    }

                    // Popular Companies
                    if (uiState.popularCompanies.isNotEmpty()) {
                        item {
                            MobileCategoryRow("Production Companies", uiState.popularCompanies) { company ->
                                onNavigate("media_list/${company.type}/${company.id}/${Uri.encode(company.name)}")
                            }
                        }
                    }

                    // Popular Movies
                    if (uiState.trendingMovies.isNotEmpty()) {
                        item {
                            MobileCategoryRow("Popular Movies", uiState.trendingMovies) { movie ->
                                onMovieClick(movie.id)
                            }
                        }
                    }

                    if (uiState.trendingMoviesThisWeek.isNotEmpty()) {
                        item {
                            MobileCategoryRow("Movies Trending This Week", uiState.trendingMoviesThisWeek) { movie ->
                                onMovieClick(movie.id)
                            }
                        }
                    }

                    // Top Rated Movies
                    if (uiState.latestMovies.isNotEmpty()) {
                        item {
                            MobileCategoryRow("Top Rated Movies", uiState.latestMovies) { movie ->
                                onMovieClick(movie.id)
                            }
                        }
                    }

                    if (uiState.topTvShows.isNotEmpty()) {
                        item {
                            MobileCategoryRow("Top Rated TV Shows", uiState.topTvShows) { tvShow ->
                                onTvShowClick(tvShow.id)
                            }
                        }
                    }

                    // Oscar Winners
                    item { SectionNativeAd() }

                    // Curated GitHub-backed rows load after the primary TMDB rows.
                    // Keep their space visible while they load so the screen does
                    // not appear to end at Time Travel TV Shows.
                    if (uiState.isSecondaryLoading) {
                        item {
                            Column(modifier = Modifier.padding(vertical = 8.dp)) {
                                repeat(5) { index ->
                                    MobilePosterRowSkeleton(
                                        titleWidth = if (index % 2 == 0) 180.dp else 140.dp,
                                        cardsPerRow = 4
                                    )
                                }
                            }
                        }
                    } else if (uiState.secondaryError != null) {
                        item {
                            Text(
                                text = "Curated recommendations could not be loaded. Primary recommendations are still available.",
                                color = TextPrimary.copy(alpha = 0.72f),
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 20.dp)
                            )
                        }
                    }

                    if (uiState.oscarWinners2026.isNotEmpty()) {
                        item {
                            MobileCategoryRow("2026 Oscar Winners", uiState.oscarWinners2026) { movie ->
                                onMovieClick(movie.id)
                            }
                        }
                    }

                    if (uiState.marvelCinematicUniverse.isNotEmpty()) {
                        item {
                            MobileCategoryRow("Marvel Cinematic Universe", uiState.marvelCinematicUniverse) { movie ->
                                onMovieClick(movie.id)
                            }
                        }
                    }

                    if (uiState.harryPotterCollection.isNotEmpty()) {
                        item {
                            MobileCategoryRow("Harry Potter Collection", uiState.harryPotterCollection) { movie ->
                                onMovieClick(movie.id)
                            }
                        }
                    }

                    if (uiState.animeToWatch.isNotEmpty()) {
                        item {
                            MobileCategoryRow("100 Anime to Watch Before You Die", uiState.animeToWatch) { tvShow ->
                                onTvShowClick(tvShow.id)
                            }
                        }
                    }

                    item { SectionNativeAd() }

                    if (uiState.popularHorror.isNotEmpty()) {
                        item {
                            MobileCategoryRow("Popular Horror", uiState.popularHorror) { movie ->
                                onMovieClick(movie.id)
                            }
                        }
                    }

                    if (uiState.shutUpAndWatch.isNotEmpty()) {
                        item {
                            MobileCategoryRow("Shut Up and Watch", uiState.shutUpAndWatch) { tvShow ->
                                onTvShowClick(tvShow.id)
                            }
                        }
                    }

                    if (uiState.jamesBondCollection.isNotEmpty()) {
                        item {
                            MobileCategoryRow("James Bond Collection", uiState.jamesBondCollection) { movie ->
                                onMovieClick(movie.id)
                            }
                        }
                    }

                    if (uiState.piratesOfTheCaribbean.isNotEmpty()) {
                        item {
                            MobileCategoryRow("Pirates of the Caribbean", uiState.piratesOfTheCaribbean) { movie ->
                                onMovieClick(movie.id)
                            }
                        }
                    }

                    // Time Travel Movies
                    if (uiState.timeTravelMovies.isNotEmpty()) {
                        item {
                            MobileCategoryRow("Time Travel Movies", uiState.timeTravelMovies) { movie ->
                                onMovieClick(movie.id)
                            }
                        }
                    }

                    // Time Travel TV Shows
                    if (uiState.timeTravelTvShows.isNotEmpty()) {
                        item {
                            MobileCategoryRow("Time Travel TV Shows", uiState.timeTravelTvShows) { tvShow ->
                                onTvShowClick(tvShow.id)
                            }
                        }
                    }

                    if (uiState.hallmarkMovies.isNotEmpty()) {
                        item {
                            MobileCategoryRow("Hallmark Movies", uiState.hallmarkMovies) { movie ->
                                onMovieClick(movie.id)
                            }
                        }
                    }

                    if (uiState.trueStoryMovies.isNotEmpty()) {
                        item {
                            MobileCategoryRow("Movies Based on True Stories", uiState.trueStoryMovies) { movie ->
                                onMovieClick(movie.id)
                            }
                        }
                    }

                    if (uiState.bestSitcoms.isNotEmpty()) {
                        item {
                            MobileCategoryRow("Best Sitcoms Ever", uiState.bestSitcoms) { tvShow ->
                                onTvShowClick(tvShow.id)
                            }
                        }
                    }

                    if (uiState.bestClassics.isNotEmpty()) {
                        item {
                            MobileCategoryRow("Best Movie Classics", uiState.bestClassics) { movie ->
                                onMovieClick(movie.id)
                            }
                        }
                    }

                    if (uiState.spyMovies.isNotEmpty()) {
                        item {
                            MobileCategoryRow("CIA & Mossad Spies", uiState.spyMovies) { movie ->
                                onMovieClick(movie.id)
                            }
                        }
                    }

                    if (uiState.stathamMovies.isNotEmpty()) {
                        item {
                            MobileCategoryRow("Jason Statham Movies", uiState.stathamMovies) { movie ->
                                onMovieClick(movie.id)
                            }
                        }
                    }

                    if (uiState.christianMovies.isNotEmpty()) {
                        item {
                            MobileCategoryRow("Christian Movies", uiState.christianMovies) { movie ->
                                onMovieClick(movie.id)
                            }
                        }
                    }

                    if (uiState.bibleMovies.isNotEmpty()) {
                        item {
                            MobileCategoryRow("Movies from the Bible", uiState.bibleMovies) { movie ->
                                onMovieClick(movie.id)
                            }
                        }
                    }

                    if (uiState.christianTvShows.isNotEmpty()) {
                        item {
                            MobileCategoryRow("Christian TV Shows", uiState.christianTvShows) { tvShow ->
                                onTvShowClick(tvShow.id)
                            }
                        }
                    }

                    if (uiState.doctorWhoSpecials.isNotEmpty()) {
                        item {
                            MobileCategoryRow("Doctor Who Specials", uiState.doctorWhoSpecials) { movie ->
                                onMovieClick(movie.id)
                            }
                        }
                    }



                    //Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}
@Composable
fun MobileHeroSection(
    movie: Movie?,
    tvShow: TvShow?,
    carouselItems: List<HeroCarouselItem> = emptyList(),
    onPlayClick: (HeroCarouselItem) -> Unit,
    onInfoClick: (HeroCarouselItem) -> Unit,
    onAddToListClick: (HeroCarouselItem) -> Unit,
    isInMyList: (HeroCarouselItem) -> Boolean,
    modifier: Modifier = Modifier
) {
    val configuration = LocalConfiguration.current
    val heroHeight = (configuration.screenHeightDp * 0.44f).dp.coerceIn(360.dp, 520.dp)
    val fallbackItem = remember(movie, tvShow) {
        when {
            movie != null -> HeroCarouselItem(
                id = movie.id,
                title = movie.title.orEmpty(),
                overview = movie.overview.orEmpty(),
                posterPath = movie.posterPath,
                backdropPath = movie.backdropPath,
                voteAverage = movie.voteAverage,
                year = movie.releaseDate?.take(4).orEmpty(),
                isTv = false
            )
            tvShow != null -> HeroCarouselItem(
                id = tvShow.id,
                title = tvShow.name.orEmpty(),
                overview = tvShow.overview.orEmpty(),
                posterPath = tvShow.posterPath,
                backdropPath = tvShow.backdropPath,
                voteAverage = tvShow.voteAverage,
                year = tvShow.firstAirDate?.take(4).orEmpty(),
                isTv = true
            )
            else -> null
        }
    }
    val items = remember(carouselItems, fallbackItem) {
        carouselItems.ifEmpty { listOfNotNull(fallbackItem) }
    }
    var currentIndex by remember(items) { mutableIntStateOf(0) }
    LaunchedEffect(items) {
        currentIndex = 0
        if (items.size > 1) {
            while (true) {
                kotlinx.coroutines.delay(6_000)
                currentIndex = (currentIndex + 1) % items.size
            }
        }
    }
    val currentItem = items.getOrNull(currentIndex) ?: fallbackItem ?: return
    val backdropPath = currentItem.backdropPath ?: currentItem.posterPath
    val backdropUrl = backdropPath?.let {
        "${TmdbApiService.IMAGE_BASE_URL}${TmdbApiService.BACKDROP_SIZE}$it"
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .height(heroHeight)
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(28.dp))
            .pointerInput(items.size) {
                var totalDrag = 0f
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (items.size > 1 && kotlin.math.abs(totalDrag) > 48f) {
                            currentIndex = if (totalDrag < 0) {
                                (currentIndex + 1) % items.size
                            } else {
                                (currentIndex - 1 + items.size) % items.size
                            }
                        }
                        totalDrag = 0f
                    },
                    onDragCancel = { totalDrag = 0f },
                    onHorizontalDrag = { _, dragAmount ->
                        totalDrag += dragAmount
                    }
                )
            },
        colors = CardDefaults.cardColors(containerColor = CardDark),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
        // Background Image
        if (!backdropPath.isNullOrEmpty()) {
            AsyncImage(
                model = backdropUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(modifier = Modifier.fillMaxSize().background(CardDark))
        }

        // Gradient overlay
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            BackgroundDark.copy(alpha = 0.7f),
                            BackgroundDark
                        )
                    )
                )
        )

        // Content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.Bottom,
            horizontalAlignment = Alignment.Start
        ) {
            Surface(
                color = PrimaryRed.copy(alpha = 0.92f),
                contentColor = TextPrimary,
                shape = androidx.compose.foundation.shape.RoundedCornerShape(50)
            ) {
                Text(
                    text = if (currentItem.isTv) "TV SHOW" else "MOVIE",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = currentItem.title,
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary,
                maxLines = 2,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { onAddToListClick(currentItem) },
                    modifier = Modifier.weight(1f),
                    border = BorderStroke(1.dp, TextPrimary.copy(alpha = 0.72f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = if (isInMyList(currentItem)) Icons.Default.Check else Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("My List", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                }
                Button(
                    onClick = { onPlayClick(currentItem) },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryRed),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Play", style = MaterialTheme.typography.labelLarge)
                }
                FilledTonalButton(
                    onClick = { onInfoClick(currentItem) },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = TextPrimary.copy(alpha = 0.16f),
                        contentColor = TextPrimary
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Info", style = MaterialTheme.typography.labelLarge)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "★ ${String.format("%.1f", currentItem.voteAverage)}",
                    color = TextPrimary,
                    style = MaterialTheme.typography.labelMedium
                )
                if (currentItem.year.isNotBlank()) {
                    Text("•", color = TextPrimary.copy(alpha = 0.65f))
                    Text(currentItem.year, color = TextPrimary, style = MaterialTheme.typography.labelMedium)
                }
            }

            if (items.size > 1) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    items.forEachIndexed { index, _ ->
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 3.dp)
                                .width(if (index == currentIndex) 22.dp else 6.dp)
                                .height(6.dp)
                                .background(
                                    if (index == currentIndex) PrimaryRed else TextPrimary.copy(alpha = 0.58f),
                                    androidx.compose.foundation.shape.RoundedCornerShape(50)
                                )
                        )
                    }
                }
            }
        }
        }
    }
}
@Composable
fun <T> MobileCategoryRow(
    title: String,
    items: List<T>,
    onItemClick: (T) -> Unit
) {
    Column(modifier = Modifier.padding(vertical = 8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(items) { item ->
                when (item) {
                    is Movie -> {
                        MobileMovieCard(movie = item, onClick = { onItemClick(item) })
                    }
                    is TvShow -> {
                        MobileTvShowCard(tvShow = item, onClick = { onItemClick(item) })
                    }
                    is WatchHistoryItem -> {
                        MobileMovieCard(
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
                            onClick = { onItemClick(item) }
                        )
                    }
                    is NetworkItem -> {
                        MobileNetworkCard(networkItem = item, onClick = { onItemClick(item) })
                    }
                }
            }
        }
    }
}
