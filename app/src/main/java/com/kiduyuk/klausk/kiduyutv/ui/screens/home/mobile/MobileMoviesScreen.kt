package com.kiduyuk.klausk.kiduyutv.ui.screens.home.mobile

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateTopPadding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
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
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.kiduyuk.klausk.kiduyutv.R
import com.kiduyuk.klausk.kiduyutv.data.model.Genre
import com.kiduyuk.klausk.kiduyutv.data.model.Movie
import com.kiduyuk.klausk.kiduyutv.data.repository.MyListManager
import com.kiduyuk.klausk.kiduyutv.data.repository.TmdbRepository
import com.kiduyuk.klausk.kiduyutv.ui.components.FeedBannerAd
import com.kiduyuk.klausk.kiduyutv.ui.components.LottieLoadingView
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileChipRow
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileColors
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileGlyph
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileGlyphIcon
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileRailHeader
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileRailPoster
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileScreenHeader
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileSearchBar
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.asPoster
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.backdropUrl
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.launchMoviePlayback
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.posterUrl
import com.kiduyuk.klausk.kiduyutv.ui.navigation.Screen
import com.kiduyuk.klausk.kiduyutv.viewmodel.HomeViewModel
import com.kiduyuk.klausk.kiduyutv.viewmodel.MyListItem

private const val CHIP_ALL_GENRES = "All genres ›"

/** A rail of the movies page: a title, a "see all" target and its posters. */
private class MoviesRail(
    val title: String,
    val category: String,
    val items: List<Movie>
)

/** Rails that keep an in-feed banner right below them. */
private val AD_AFTER_CATEGORIES = setOf("oscar_winners", "true_story")

@Composable
fun MobileMoviesScreen(
    navController: NavController,
    onMovieClick: (Int) -> Unit,
    onNavigate: (String) -> Unit,
    viewModel: HomeViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val repository = remember { TmdbRepository() }
    val listState = rememberLazyListState()

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var genres by remember { mutableStateOf<List<Genre>>(emptyList()) }
    var selectedChip by rememberSaveable { mutableStateOf(CHIP_ALL_GENRES) }

    LaunchedEffect(Unit) {
        viewModel.loadHomeContent(context)
    }
    LaunchedEffect(Unit) {
        genres = repository.getMovieGenres().getOrNull().orEmpty()
    }

    val trending = uiState.trendingMovies.firstOrNull()
    var inList by remember(trending?.id) {
        mutableStateOf(trending?.let { MyListManager.isInList(it.id, "movie") } ?: false)
    }

    val scrolled by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 8
        }
    }
    val headerBackground by animateColorAsState(
        targetValue = if (scrolled) MobileColors.Background else Color.Transparent,
        label = "moviesHeaderBackground"
    )

    val chips = remember(genres) { listOf(CHIP_ALL_GENRES) + genres.take(8).map { it.name } }

    val continueWatchingMovies = uiState.continueWatching.filter { !it.isTv }.map { history ->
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
    val rails = listOf(
        MoviesRail(stringResource(R.string.continue_watching), "continue_watching", continueWatchingMovies),
        MoviesRail(stringResource(R.string.mobilemovies_screen_trending_now), "trending_movies", uiState.trendingMovies),
        MoviesRail(
            stringResource(R.string.mobilemovies_screen_latest_releases),
            "latest_movies",
            uiState.trendingMoviesThisWeek.ifEmpty { uiState.latestMovies }
        ),
        MoviesRail(stringResource(R.string.mobilemovies_screen_oscar_winners_2026), "oscar_winners", uiState.oscarWinners2026),
        MoviesRail(stringResource(R.string.mobilemovies_screen_now_playing), "now_playing", uiState.nowPlayingMovies),
        MoviesRail(stringResource(R.string.mobilemovies_screen_hallmark_movies), "hallmark", uiState.hallmarkMovies),
        MoviesRail(stringResource(R.string.mobilemovies_screen_based_on_true_stories), "true_story", uiState.trueStoryMovies),
        MoviesRail(stringResource(R.string.mobilemovies_screen_classic_cinema), "classics", uiState.bestClassics),
        MoviesRail(stringResource(R.string.mobilemovies_screen_spy_espionage), "spy_movies", uiState.spyMovies),
        MoviesRail(stringResource(R.string.mobilemovies_screen_jason_statham_action), "statham_movies", uiState.stathamMovies),
        MoviesRail(stringResource(R.string.mobilemovies_screen_time_travel_adventures), "time_travel_movies", uiState.timeTravelMovies),
        MoviesRail(stringResource(R.string.mobilemovies_screen_christian_movies), "christian_movies", uiState.christianMovies),
        MoviesRail(stringResource(R.string.mobilemovies_screen_movies_from_the_bible), "bible_movies", uiState.bibleMovies),
        MoviesRail(stringResource(R.string.mobilemovies_screen_doctor_who_specials), "doctor_who_specials", uiState.doctorWhoSpecials),
        MoviesRail(stringResource(R.string.mobilemovies_screen_top_rated), "box_office", uiState.latestMovies)
    ).filter { it.items.isNotEmpty() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MobileColors.Background)
    ) {
        if (uiState.isLoading && trending == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                LottieLoadingView(size = 150.dp)
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                item(key = "hero") {
                    MoviesHero(
                        movie = trending,
                        chips = chips,
                        selectedChip = selectedChip,
                        onChipClick = { chip ->
                            selectedChip = chip
                            val genre = genres.firstOrNull { it.name == chip }
                            if (genre != null) {
                                onNavigate("genre_content/movie/${genre.id}/${genre.name}")
                            } else {
                                onNavigate("genres/movie")
                            }
                        },
                        searchQuery = searchQuery,
                        onSearchQueryChange = { searchQuery = it },
                        onSearchSubmit = {
                            if (searchQuery.isNotBlank()) {
                                onNavigate(Screen.MobileSearch.createRoute(searchQuery))
                            }
                        },
                        inList = inList,
                        onToggleList = {
                            val movie = trending
                            if (movie != null) {
                                if (inList) {
                                    MyListManager.removeItem(movie.id, "movie", context)
                                    inList = false
                                } else {
                                    MyListManager.addItem(
                                        MyListItem(
                                            id = movie.id,
                                            title = movie.title.orEmpty(),
                                            posterPath = movie.posterPath,
                                            type = "movie",
                                            voteAverage = movie.voteAverage
                                        ),
                                        context
                                    )
                                    inList = true
                                }
                            }
                        },
                        onPlay = {
                            val movie = trending
                            if (movie != null) {
                                launchMoviePlayback(context, movie) {
                                    onNavigate(
                                        Screen.MobileStreamLinks.createRoute(
                                            tmdbId = movie.id,
                                            isTv = false,
                                            title = movie.title ?: "",
                                            overview = movie.overview,
                                            posterPath = movie.posterPath,
                                            backdropPath = movie.backdropPath,
                                            voteAverage = movie.voteAverage,
                                            releaseDate = movie.releaseDate
                                        )
                                    )
                                }
                            }
                        },
                        onInfo = { trending?.let { onMovieClick(it.id) } }
                    )
                }

                rails.forEach { rail ->
                    item(key = rail.category) {
                        MobileRailHeader(
                            title = rail.title,
                            seeAllText = stringResource(R.string.mobilemovies_screen_see_all),
                            onSeeAll = { onNavigate("see_all/${rail.category}") }
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            itemsIndexed(rail.items) { index, movie ->
                                MobileRailPoster(
                                    poster = movie.asPoster(),
                                    index = index,
                                    onClick = { onMovieClick(movie.id) }
                                )
                            }
                        }
                    }
                    if (rail.category in AD_AFTER_CATEGORIES) {
                        item(key = "ad-${rail.category}") {
                            FeedBannerAd(modifier = Modifier.padding(vertical = 12.dp))
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(headerBackground)
        ) {
            MobileScreenHeader(
                title = stringResource(R.string.movies),
                onSettings = { onNavigate(Screen.Settings.route) },
                modifier = Modifier.statusBarsPadding()
            )
        }
    }
}

/**
 * Hero of the page: the trending title sits on its backdrop with the search
 * field and the genre chips floating above it, as in the reference mock-up.
 */
@Composable
private fun MoviesHero(
    movie: Movie?,
    chips: List<String>,
    selectedChip: String,
    onChipClick: (String) -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onSearchSubmit: () -> Unit,
    inList: Boolean,
    onToggleList: () -> Unit,
    onPlay: () -> Unit,
    onInfo: () -> Unit
) {
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(420.dp + topInset)
    ) {
        val artwork = backdropUrl(movie?.backdropPath) ?: posterUrl(movie?.posterPath)
        if (artwork != null) {
            AsyncImage(
                model = artwork,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.linearGradient(listOf(Color(0xFF6B1118), Color(0xFF16213C))))
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color(0x66000000),
                        0.3f to Color.Transparent,
                        0.55f to Color.Transparent,
                        1.0f to MobileColors.Background
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            Spacer(modifier = Modifier.height(64.dp))
            MobileSearchBar(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                onSubmit = { onSearchSubmit() },
                placeholder = stringResource(R.string.movies2_search_movies),
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            MobileChipRow(
                items = chips,
                selected = selectedChip,
                onSelect = onChipClick
            )
            Spacer(modifier = Modifier.weight(1f))

            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp)) {
                if (movie != null && movie.voteAverage > 0.0) {
                    Text(
                        text = stringResource(R.string.movies2_trending_rating, String.format("%.1f", movie.voteAverage)),
                        color = MobileColors.Gold,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
                Text(
                    text = movie?.title.orEmpty(),
                    color = MobileColors.Text,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 29.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HeroPill(
                        label = stringResource(R.string.my_list),
                        modifier = Modifier.weight(1f),
                        outlined = true,
                        leading = {
                            MobileGlyphIcon(
                                glyph = if (inList) MobileGlyph.Check else MobileGlyph.Plus,
                                tint = MobileColors.Text,
                                size = 16.dp
                            )
                        },
                        onClick = onToggleList
                    )
                    HeroPill(
                        label = stringResource(R.string.movies2_play),
                        modifier = Modifier.weight(1f),
                        background = MobileColors.Red,
                        leading = {
                            MobileGlyphIcon(MobileGlyph.Play, MobileColors.Text, size = 16.dp)
                        },
                        onClick = onPlay
                    )
                    HeroPill(
                        label = stringResource(R.string.info),
                        modifier = Modifier.weight(1f),
                        background = Color(0x4DFFFFFF),
                        leading = {
                            Box(contentAlignment = Alignment.Center) {
                                MobileGlyphIcon(MobileGlyph.InfoDisc, MobileColors.Text, size = 16.dp)
                                MobileGlyphIcon(MobileGlyph.InfoMark, MobileColors.PlayMark, size = 16.dp)
                            }
                        },
                        onClick = onInfo
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroPill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    background: Color = Color.Transparent,
    outlined: Boolean = false,
    leading: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(background)
            .then(
                if (outlined) {
                    Modifier.border(1.dp, Color(0xB3FFFFFF), RoundedCornerShape(20.dp))
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (leading != null) {
            leading()
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = label,
            color = MobileColors.Text,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
