package com.kiduyuk.klausk.kiduyutv.ui.screens.home.mobile

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import com.kiduyuk.klausk.kiduyutv.data.model.TvShow
import com.kiduyuk.klausk.kiduyutv.data.model.WatchHistoryItem
import com.kiduyuk.klausk.kiduyutv.data.repository.MyListManager
import com.kiduyuk.klausk.kiduyutv.data.repository.TmdbRepository
import com.kiduyuk.klausk.kiduyutv.ui.components.FeedBannerAd
import com.kiduyuk.klausk.kiduyutv.ui.components.LottieLoadingView
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileChipRow
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileColors
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileGlyph
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileGlyphIcon
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobilePoster
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileRankedCard
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileRailHeader
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileRailPoster
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileScreenHeader
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileWideCard
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.asPoster
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.backdropUrl
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.launchTvShowPlayback
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.posterUrl
import com.kiduyuk.klausk.kiduyutv.ui.navigation.Screen
import com.kiduyuk.klausk.kiduyutv.viewmodel.HomeViewModel
import com.kiduyuk.klausk.kiduyutv.viewmodel.MyListItem

private const val CHIP_ALL = "All"
private const val CHIP_GENRES = "Genres ▾"

/** A rail of the TV page: a title, its "see all" target and its shows. */
private class TvRail(
    val title: String,
    val category: String,
    val items: List<TvShow>
)

@Composable
fun MobileTvShowsScreen(
    navController: NavController,
    onTvShowClick: (Int) -> Unit,
    onNavigate: (String) -> Unit,
    viewModel: HomeViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val repository = remember { TmdbRepository() }
    val listState = rememberLazyListState()

    var genres by remember { mutableStateOf<List<Genre>>(emptyList()) }

    LaunchedEffect(Unit) {
        viewModel.loadHomeContent(context)
    }
    LaunchedEffect(Unit) {
        genres = repository.getTvGenres().getOrNull().orEmpty()
    }

    val hero = uiState.trendingTvShows.firstOrNull()
    val resume = uiState.continueWatching.firstOrNull { it.isTv && it.id == hero?.id }
    var inList by remember(hero?.id) {
        mutableStateOf(hero?.let { MyListManager.isInList(it.id, "tv") } ?: false)
    }

    val scrolled by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 8
        }
    }
    val headerBackground by animateColorAsState(
        targetValue = if (scrolled) MobileColors.Background else Color.Transparent,
        label = "tvShowsHeaderBackground"
    )

    val chips = remember(genres) {
        listOf(CHIP_ALL, CHIP_GENRES) + genres.take(6).map { it.name }
    }
    val continueWatching = uiState.continueWatching.filter { it.isTv }
    val rails = listOf(
        TvRail(
            title = stringResource(R.string.mobilemovies_screen_trending_now),
            category = "trending_tv",
            items = uiState.trendingTvShows.drop(1)
        ),
        TvRail(
            title = stringResource(R.string.mobiletvshows_screen_best_sitcoms),
            category = "favorite_tv",
            items = uiState.bestSitcoms
        ),
        TvRail(
            title = stringResource(R.string.mobiletvshows_screen_time_travel_tv),
            category = "time_travel_tv",
            items = uiState.timeTravelTvShows
        ),
        TvRail(
            title = stringResource(R.string.mobiletvshows_screen_christian_tv_shows),
            category = "christian_tv",
            items = uiState.christianTvShows
        )
    ).filter { it.items.isNotEmpty() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MobileColors.Background)
    ) {
        if (uiState.isLoading && hero == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                LottieLoadingView(size = 200.dp)
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                item(key = "hero") {
                    TvShowsHero(
                        show = hero,
                        inList = inList,
                        onToggleList = {
                            hero?.let { show ->
                                if (inList) {
                                    MyListManager.removeItem(show.id, "tv", context)
                                    inList = false
                                } else {
                                    MyListManager.addItem(
                                        MyListItem(
                                            id = show.id,
                                            title = show.name.orEmpty(),
                                            posterPath = show.posterPath,
                                            type = "tv",
                                            voteAverage = show.voteAverage
                                        ),
                                        context
                                    )
                                    inList = true
                                }
                            }
                        },
                        onPlay = {
                            hero?.let { show ->
                                val history = resume
                                val hasEpisodeHistory = (history?.seasonNumber ?: 0) > 0 &&
                                    (history?.episodeNumber ?: 0) > 0
                                val season = history?.seasonNumber?.takeIf { it > 0 } ?: 1
                                val episode = history?.episodeNumber?.takeIf { it > 0 } ?: 1
                                val timestamp = if (hasEpisodeHistory) {
                                    history?.playbackPosition ?: 0L
                                } else {
                                    0L
                                }
                                launchTvShowPlayback(context, show, season, episode, timestamp) {
                                    onNavigate(
                                        Screen.MobileStreamLinks.createRoute(
                                            tmdbId = show.id,
                                            isTv = true,
                                            title = show.name ?: "",
                                            overview = show.overview,
                                            posterPath = show.posterPath,
                                            backdropPath = show.backdropPath,
                                            voteAverage = show.voteAverage,
                                            releaseDate = show.firstAirDate,
                                            season = season,
                                            episode = episode,
                                            timestamp = timestamp
                                        )
                                    )
                                }
                            }
                        },
                        onInfo = { hero?.let { onTvShowClick(it.id) } }
                    )
                }

                item(key = "chips") {
                    MobileChipRow(
                        items = chips,
                        selected = CHIP_ALL,
                        onSelect = { chip ->
                            val genre = genres.firstOrNull { it.name == chip }
                            when {
                                chip == CHIP_GENRES -> onNavigate("genres/tv")
                                genre != null ->
                                    onNavigate("genre_content/tv/${genre.id}/${genre.name}")
                            }
                        },
                        modifier = Modifier.padding(top = 12.dp)
                    )
                }

                if (continueWatching.isNotEmpty()) {
                    item(key = "continue_watching") {
                        MobileRailHeader(
                            title = stringResource(R.string.continue_watching),
                            seeAllText = stringResource(R.string.mobilemovies_screen_see_all),
                            onSeeAll = { onNavigate("see_all/continue_watching") }
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            itemsIndexed(continueWatching) { _, history ->
                                MobileWideCard(
                                    poster = history.toPoster(),
                                    progress = history.progressFraction(),
                                    onClick = { onTvShowClick(history.id) }
                                )
                            }
                        }
                    }
                }

                if (uiState.topTvShows.isNotEmpty()) {
                    item(key = "popular_tv") {
                        MobileRailHeader(
                            title = stringResource(R.string.mobiletvshows_screen_popular_tv_shows),
                            seeAllText = stringResource(R.string.mobilemovies_screen_see_all),
                            onSeeAll = { onNavigate("see_all/popular_tv") }
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            itemsIndexed(uiState.topTvShows) { index, show ->
                                MobileRankedCard(
                                    rank = index + 1,
                                    poster = show.asPoster(),
                                    onClick = { onTvShowClick(show.id) }
                                )
                            }
                        }
                    }
                    item(key = "ad-ranked") {
                        FeedBannerAd(modifier = Modifier.padding(vertical = 12.dp))
                    }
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
                            itemsIndexed(rail.items) { index, show ->
                                MobileRailPoster(
                                    poster = show.asPoster(),
                                    index = index,
                                    onClick = { onTvShowClick(show.id) }
                                )
                            }
                        }
                    }
                    if (rail.category == "favorite_tv") {
                        item(key = "ad-${rail.category}") {
                            FeedBannerAd(modifier = Modifier.padding(vertical = 12.dp))
                        }
                    }
                }
            }
        }

        MobileScreenHeader(
            title = stringResource(R.string.tv_shows),
            onSearch = { onNavigate(Screen.Search.route) },
            onSettings = { onNavigate(Screen.Settings.route) },
            background = headerBackground,
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }
}

/**
 * Hero of the page: the leading trending show on its backdrop, with the
 * trending badge, rating and the play / list / info controls of the mock-up.
 */
@Composable
private fun TvShowsHero(
    show: TvShow?,
    inList: Boolean,
    onToggleList: () -> Unit,
    onPlay: () -> Unit,
    onInfo: () -> Unit
) {
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(430.dp + topInset)
    ) {
        val artwork = backdropUrl(show?.backdropPath) ?: posterUrl(show?.posterPath)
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
                        0.45f to Color.Transparent,
                        1.0f to MobileColors.Background
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.Bottom
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(MobileColors.NavIndicator)
                        .padding(horizontal = 9.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = stringResource(R.string.mobilemovies_screen_trending_now).uppercase(),
                        color = MobileColors.Soft,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                val rating = show?.voteAverage ?: 0.0
                if (rating > 0.0) {
                    Text(
                        text = "★ " + String.format("%.1f", rating),
                        color = MobileColors.Gold,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = show?.name.orEmpty(),
                color = MobileColors.Text,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 34.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HeroButton(
                    label = stringResource(R.string.movies2_play),
                    modifier = Modifier.weight(1f),
                    background = MobileColors.Red,
                    leading = { MobileGlyphIcon(MobileGlyph.Play, MobileColors.Text, size = 16.dp) },
                    onClick = onPlay
                )
                HeroButton(
                    label = stringResource(R.string.my_list),
                    modifier = Modifier.weight(1f),
                    background = MobileColors.GlassLight,
                    leading = {
                        MobileGlyphIcon(
                            glyph = if (inList) MobileGlyph.Check else MobileGlyph.Plus,
                            tint = MobileColors.Text,
                            size = 16.dp
                        )
                    },
                    onClick = onToggleList
                )
                Box(
                    modifier = Modifier
                        .width(48.dp)
                        .height(48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(MobileColors.GlassDark)
                        .clickable(onClick = onInfo),
                    contentAlignment = Alignment.Center
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        MobileGlyphIcon(MobileGlyph.InfoDisc, MobileColors.Text, size = 20.dp)
                        MobileGlyphIcon(MobileGlyph.InfoMark, MobileColors.PlayMark, size = 20.dp)
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroButton(
    label: String,
    modifier: Modifier = Modifier,
    background: Color,
    leading: @Composable () -> Unit,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(background)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        leading()
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            color = MobileColors.Text,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun WatchHistoryItem.toPoster(): MobilePoster = MobilePoster(
    id = id,
    title = title,
    posterPath = posterPath,
    rating = voteAverage,
    isMovie = !isTv,
    backdropPath = backdropPath
)

private fun WatchHistoryItem.progressFraction(): Float =
    if (durationMs > 0L) (playbackPosition.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
