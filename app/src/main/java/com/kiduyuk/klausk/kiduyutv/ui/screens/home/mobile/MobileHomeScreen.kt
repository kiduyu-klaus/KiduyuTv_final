package com.kiduyuk.klausk.kiduyutv.ui.screens.home.mobile

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.kiduyuk.klausk.kiduyutv.R
import com.kiduyuk.klausk.kiduyutv.data.api.TmdbApiService
import com.kiduyuk.klausk.kiduyutv.data.model.Movie
import com.kiduyuk.klausk.kiduyutv.data.model.TvShow
import com.kiduyuk.klausk.kiduyutv.data.model.WatchHistoryItem
import com.kiduyuk.klausk.kiduyutv.data.repository.MyListManager
import com.kiduyuk.klausk.kiduyutv.ui.components.FeedBannerAd
import com.kiduyuk.klausk.kiduyutv.ui.components.HeroCarouselItem
import com.kiduyuk.klausk.kiduyutv.ui.components.buildHeroCarouselItems
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileCollectionTile
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileColors
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileGlyph
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileGlyphIcon
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileLogoTile
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobilePoster
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobilePosterCard
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileRailHeader
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileRankedCard
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileWideCard
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.asPoster
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.posterGradient
import com.kiduyuk.klausk.kiduyutv.ui.components.shimmer.MobileHomeSkeleton
import com.kiduyuk.klausk.kiduyutv.ui.navigation.Screen
import com.kiduyuk.klausk.kiduyutv.ui.player.webview.PlayerActivity
import com.kiduyuk.klausk.kiduyutv.util.SettingsManager
import com.kiduyuk.klausk.kiduyutv.viewmodel.HomeUiState
import com.kiduyuk.klausk.kiduyutv.viewmodel.HomeViewModel
import com.kiduyuk.klausk.kiduyutv.viewmodel.MyListItem
import com.kiduyuk.klausk.kiduyutv.viewmodel.NetworkItem
import com.kiduyuk.klausk.kiduyutv.viewmodel.StreamLinksViewModel
import kotlinx.coroutines.launch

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

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var chip by remember { mutableStateOf(HomeChip.ForYou) }
    val headerSolid by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 8
        }
    }
    val sections = remember(uiState, chip) {
        homeSections(uiState).filter { it.visibleFor(chip) }
    }
    LaunchedEffect(chip) {
        listState.scrollToItem(0)
    }
    val onItemClick: (Any) -> Unit = { item ->
        when (item) {
            is Movie -> onMovieClick(item.id)
            is TvShow -> onTvShowClick(item.id)
            is WatchHistoryItem -> if (item.isTv) onTvShowClick(item.id) else onMovieClick(item.id)
            is NetworkItem -> onNavigate("media_list/${item.type}/${item.id}/${Uri.encode(item.name)}")
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MobileColors.Background),
        contentAlignment = Alignment.TopCenter
    ) {
        if (uiState.isLoading) {
            MobileHomeSkeleton()
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxHeight()
                    .widthIn(max = 480.dp)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                // Hero Section
                item(key = "hero") {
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

                sections.forEach { section ->
                    when (section) {
                        is HomeSection.Rail -> item(key = section.rail.title) {
                            MobileCategoryRow(
                                title = section.rail.title,
                                items = section.rail.items,
                                onItemClick = onItemClick,
                                onSeeAll = section.rail.category?.let { category ->
                                    { onNavigate("see_all/$category") }
                                }
                            )
                        }

                        is HomeSection.Ad -> item(key = section.key) {
                            FeedBannerAd(modifier = Modifier.padding(vertical = 12.dp))
                        }

                        is HomeSection.TopTen -> item(key = "top10") {
                            MobileTopTenRow(items = section.items, onItemClick = onItemClick)
                        }

                        is HomeSection.Collections -> item(key = "collections") {
                            MobileCollectionsGrid(
                                onExplore = { railTitle ->
                                    val target = sections.indexOfFirst {
                                        it is HomeSection.Rail && it.rail.title == railTitle
                                    }
                                    if (target >= 0) {
                                        scope.launch { listState.animateScrollToItem(target + 1) }
                                    }
                                }
                            )
                        }
                    }
                }

                if (uiState.secondaryError != null) {
                    item(key = "curated-error") {
                        Text(
                            text = stringResource(R.string.mobilehome_screen_curated_recommendations_could_not_be_loaded),
                            color = MobileColors.Muted,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 20.dp)
                        )
                    }
                }
            }
        }

        MobileHomeHeader(
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth(),
            solid = headerSolid,
            chip = chip,
            onChipClick = { chip = it },
            onSearchClick = { onNavigate(Screen.Search.route) },
            onSettingsClick = { onNavigate(Screen.Settings.route) }
        )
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

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(440.dp + statusBarTop)
                .background(posterGradient(currentItem.title))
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
                }
        ) {
            if (!backdropUrl.isNullOrEmpty()) {
                AsyncImage(
                    model = backdropUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color(0x99000000),
                            0.35f to Color.Transparent,
                            0.5f to Color.Transparent,
                            1f to MobileColors.Background
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "FEATURED • ★ " + String.format("%.1f", currentItem.voteAverage),
                    color = Color(0xFFDDDDDD),
                    fontSize = 14.sp
                )
                Text(
                    text = currentItem.title,
                    color = MobileColors.Text,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 37.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = (if (currentItem.isTv) "TV Show" else "Movie") +
                        if (currentItem.year.isNotBlank()) " • ${currentItem.year}" else "",
                    color = Color(0xFFDDDDDD),
                    fontSize = 14.sp
                )
                Row(
                    modifier = Modifier.padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MobileHeroAction(
                        background = MobileColors.Red,
                        onClick = { onPlayClick(currentItem) },
                        modifier = Modifier.weight(1f)
                    ) {
                        MobileGlyphIcon(glyph = MobileGlyph.Play, tint = Color.White, size = 16.dp)
                        Text(
                            text = stringResource(R.string.episodeoverview_screen_play),
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    MobileHeroAction(
                        background = Color(0x22FFFFFF),
                        onClick = { onAddToListClick(currentItem) }
                    ) {
                        MobileGlyphIcon(
                            glyph = if (isInMyList(currentItem)) MobileGlyph.Check else MobileGlyph.Plus,
                            tint = Color.White,
                            size = 16.dp
                        )
                        Text(
                            text = stringResource(R.string.my_list),
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    MobileHeroAction(
                        background = Color(0x22FFFFFF),
                        onClick = { onInfoClick(currentItem) }
                    ) {
                        MobileGlyphIcon(glyph = MobileGlyph.InfoMark, tint = Color.White, size = 16.dp)
                    }
                }
            }
        }

        if (items.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.indices.forEach { index ->
                    val active = index == currentIndex
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 6.dp)
                            .width(if (active) 18.dp else 6.dp)
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(if (active) MobileColors.Red else Color(0xFF555555))
                    )
                }
            }
        }
    }
}

@Composable
private fun MobileHeroAction(
    background: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit
) {
    Row(
        modifier = modifier
            .height(46.dp)
            .clip(RoundedCornerShape(23.dp))
            .background(background)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        content = content
    )
}

@Composable
fun <T> MobileCategoryRow(
    title: String,
    items: List<T>,
    onItemClick: (T) -> Unit,
    onSeeAll: (() -> Unit)? = null
) {
    if (items.isEmpty()) return
    Column(modifier = Modifier.padding(top = 6.dp)) {
        MobileRailHeader(
            title = title,
            seeAllText = stringResource(R.string.mobilemovies_screen_see_all),
            onSeeAll = onSeeAll
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            itemsIndexed(items) { index, item ->
                when (item) {
                    is Movie -> MobilePosterCard(
                        poster = item.toMobilePoster(),
                        index = index,
                        onClick = { onItemClick(item) },
                        modifier = Modifier.width(124.dp)
                    )

                    is TvShow -> MobilePosterCard(
                        poster = item.toMobilePoster(),
                        index = index,
                        onClick = { onItemClick(item) },
                        modifier = Modifier.width(124.dp)
                    )

                    is WatchHistoryItem -> MobileWideCard(
                        poster = item.toMobilePoster(),
                        progress = item.progressFraction(),
                        onClick = { onItemClick(item) }
                    )

                    is NetworkItem -> MobileLogoTile(
                        name = item.name,
                        logoPath = item.logoPath,
                        onClick = { onItemClick(item) }
                    )
                }
            }
        }
    }
}

/** Chips of the home header. `group == null` shows every row. */
private enum class HomeChip(val label: String, val group: HomeGroup?) {
    ForYou("For You", null),
    Movies("Movies", HomeGroup.MOVIES),
    Tv("TV", HomeGroup.TV),
    Anime("Anime", HomeGroup.ANIME),
    Faith("Faith", HomeGroup.FAITH),
    Collections("Collections", HomeGroup.COLLECTIONS)
}

private enum class HomeGroup { MOVIES, TV, ANIME, FAITH, COLLECTIONS }

private data class HomeRailSpec(
    val title: String,
    val category: String?,
    val groups: Set<HomeGroup>,
    val items: List<Any>
)

private sealed interface HomeSection {
    fun visibleFor(chip: HomeChip): Boolean

    data class Rail(val rail: HomeRailSpec) : HomeSection {
        override fun visibleFor(chip: HomeChip): Boolean =
            chip.group == null || rail.groups.contains(chip.group)
    }

    data class Ad(val key: String) : HomeSection {
        override fun visibleFor(chip: HomeChip): Boolean = chip == HomeChip.ForYou
    }

    data class TopTen(val items: List<Any>) : HomeSection {
        override fun visibleFor(chip: HomeChip): Boolean = chip == HomeChip.ForYou
    }

    data object Collections : HomeSection {
        override fun visibleFor(chip: HomeChip): Boolean =
            chip == HomeChip.ForYou || chip == HomeChip.Collections
    }
}

/** The curated rows, in the order the mock-up stacks them. */
private fun homeSections(state: HomeUiState): List<HomeSection> = buildList {
    add(
        HomeSection.Rail(
            HomeRailSpec(
                "Continue Watching",
                "continue_watching",
                setOf(HomeGroup.MOVIES, HomeGroup.TV),
                state.continueWatching
            )
        )
    )
    add(HomeSection.TopTen((state.trendingMovies + state.trendingTvShows).sortedByDescending { it.rating() }.take(10)))
    add(HomeSection.Rail(HomeRailSpec("Now Playing", "now_playing", setOf(HomeGroup.MOVIES), state.nowPlayingMovies)))
    add(HomeSection.Ad("ad-one"))
    add(HomeSection.Rail(HomeRailSpec("Trending TV Shows", "trending_tv", setOf(HomeGroup.TV), state.trendingTvShows)))
    add(HomeSection.Rail(HomeRailSpec("Popular Networks", "networks", emptySet(), state.popularNetworks)))
    add(HomeSection.Rail(HomeRailSpec("Production Companies", "companies", emptySet(), state.popularCompanies)))
    add(HomeSection.Collections)
    add(HomeSection.Rail(HomeRailSpec("Popular Movies", "trending_movies", setOf(HomeGroup.MOVIES), state.trendingMovies)))
    add(HomeSection.Ad("ad-two"))
    add(HomeSection.Rail(HomeRailSpec("Movies Trending This Week", "latest_movies", setOf(HomeGroup.MOVIES), state.trendingMoviesThisWeek)))
    add(HomeSection.Rail(HomeRailSpec("Top Rated Movies", "box_office", setOf(HomeGroup.MOVIES), state.latestMovies)))
    add(HomeSection.Rail(HomeRailSpec("Top Rated TV Shows", "popular_tv", setOf(HomeGroup.TV), state.topTvShows)))
    add(HomeSection.Rail(HomeRailSpec("2026 Oscar Winners", "oscar_winners", setOf(HomeGroup.MOVIES), state.oscarWinners2026)))
    add(HomeSection.Rail(HomeRailSpec("Marvel Cinematic Universe", null, setOf(HomeGroup.MOVIES, HomeGroup.COLLECTIONS), state.marvelCinematicUniverse)))
    add(HomeSection.Rail(HomeRailSpec("Harry Potter Collection", null, setOf(HomeGroup.MOVIES, HomeGroup.COLLECTIONS), state.harryPotterCollection)))
    add(HomeSection.Rail(HomeRailSpec("100 Anime to Watch Before You Die", null, setOf(HomeGroup.TV, HomeGroup.ANIME), state.animeToWatch)))
    add(HomeSection.Rail(HomeRailSpec("Popular Horror", null, setOf(HomeGroup.MOVIES), state.popularHorror)))
    add(HomeSection.Rail(HomeRailSpec("Shut Up and Watch", null, setOf(HomeGroup.TV), state.shutUpAndWatch)))
    add(HomeSection.Rail(HomeRailSpec("James Bond Collection", null, setOf(HomeGroup.MOVIES, HomeGroup.COLLECTIONS), state.jamesBondCollection)))
    add(HomeSection.Rail(HomeRailSpec("Pirates of the Caribbean", null, setOf(HomeGroup.MOVIES, HomeGroup.COLLECTIONS), state.piratesOfTheCaribbean)))
    add(HomeSection.Rail(HomeRailSpec("Time Travel Movies", "time_travel_movies", setOf(HomeGroup.MOVIES, HomeGroup.COLLECTIONS), state.timeTravelMovies)))
    add(HomeSection.Rail(HomeRailSpec("Time Travel TV Shows", "time_travel_tv", setOf(HomeGroup.TV, HomeGroup.COLLECTIONS), state.timeTravelTvShows)))
    add(HomeSection.Rail(HomeRailSpec("Hallmark Movies", "hallmark", setOf(HomeGroup.MOVIES), state.hallmarkMovies)))
    add(HomeSection.Rail(HomeRailSpec("Movies Based on True Stories", "true_story", setOf(HomeGroup.MOVIES), state.trueStoryMovies)))
    add(HomeSection.Rail(HomeRailSpec("Best Sitcoms Ever", "favorite_tv", setOf(HomeGroup.TV), state.bestSitcoms)))
    add(HomeSection.Rail(HomeRailSpec("Best Movie Classics", "classics", setOf(HomeGroup.MOVIES), state.bestClassics)))
    add(HomeSection.Rail(HomeRailSpec("CIA & Mossad Spies", "spy_movies", setOf(HomeGroup.MOVIES), state.spyMovies)))
    add(HomeSection.Rail(HomeRailSpec("Jason Statham Movies", "statham_movies", setOf(HomeGroup.MOVIES), state.stathamMovies)))
    add(HomeSection.Rail(HomeRailSpec("Christian Movies", "christian_movies", setOf(HomeGroup.MOVIES, HomeGroup.FAITH), state.christianMovies)))
    add(HomeSection.Rail(HomeRailSpec("Movies from the Bible", "bible_movies", setOf(HomeGroup.MOVIES, HomeGroup.FAITH), state.bibleMovies)))
    add(HomeSection.Rail(HomeRailSpec("Christian TV Shows", "christian_tv", setOf(HomeGroup.TV, HomeGroup.FAITH), state.christianTvShows)))
    add(HomeSection.Rail(HomeRailSpec("Doctor Who Specials", null, setOf(HomeGroup.MOVIES, HomeGroup.COLLECTIONS), state.doctorWhoSpecials)))
}

/** Sticky bar of the mock-up: logo, wordmark, search and settings, then the chips. */
@Composable
private fun MobileHomeHeader(
    modifier: Modifier = Modifier,
    solid: Boolean,
    chip: HomeChip,
    onChipClick: (HomeChip) -> Unit,
    onSearchClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(if (solid) MobileColors.Background else Color.Transparent)
            .statusBarsPadding()
            .padding(top = 12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Image(
                painter = painterResource(R.mipmap.ic_launcher11),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(9.dp))
            )
            Text(
                text = stringResource(R.string.app_name),
                color = MobileColors.Text,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                modifier = Modifier.weight(1f)
            )
            HeaderRoundButton(MobileGlyph.Search, solid, onSearchClick)
            HeaderRoundButton(MobileGlyph.Gear, solid, onSettingsClick)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HomeChip.entries.forEach { entry ->
                val selected = entry == chip
                Box(
                    modifier = Modifier
                        .height(36.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            when {
                                selected -> MobileColors.Text
                                solid -> MobileColors.Surface1
                                else -> Color(0x77000000)
                            }
                        )
                        .clickable { onChipClick(entry) }
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = entry.label,
                        color = when {
                            selected -> Color.Black
                            solid -> MobileColors.Muted
                            else -> Color.White
                        },
                        fontSize = 14.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun HeaderRoundButton(glyph: MobileGlyph, solid: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(if (solid) MobileColors.Surface1 else Color(0x77000000))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        MobileGlyphIcon(
            glyph = glyph,
            tint = if (solid) MobileColors.Text else Color.White,
            size = 20.dp
        )
    }
}

/** Top 10 by rating: rank numeral plus poster, as the mock-up ranks them. */
@Composable
private fun MobileTopTenRow(items: List<Any>, onItemClick: (Any) -> Unit) {
    if (items.isEmpty()) return
    Column(modifier = Modifier.padding(top = 6.dp)) {
        MobileRailHeader(title = "Top 10 by Rating")
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            itemsIndexed(items) { index, item ->
                MobileRankedCard(
                    rank = index + 1,
                    poster = item.toMobilePoster(),
                    onClick = { onItemClick(item) }
                )
            }
        }
    }
}

/** Two-column grid of collection shortcuts; each one jumps to its row. */
@Composable
private fun MobileCollectionsGrid(onExplore: (String) -> Unit) {
    Column(modifier = Modifier.padding(top = 6.dp)) {
        MobileRailHeader(title = "Collections")
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            HOME_COLLECTIONS.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { (label, railTitle) ->
                        MobileCollectionTile(
                            name = label,
                            onClick = { onExplore(railTitle) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

private val HOME_COLLECTIONS = listOf(
    "Marvel Cinematic Universe" to "Marvel Cinematic Universe",
    "Harry Potter" to "Harry Potter Collection",
    "James Bond" to "James Bond Collection",
    "Pirates of the Caribbean" to "Pirates of the Caribbean",
    "Time Travel Movies" to "Time Travel Movies",
    "Time Travel TV Shows" to "Time Travel TV Shows",
    "Doctor Who Specials" to "Doctor Who Specials"
)

private fun Any.rating(): Double = when (this) {
    is Movie -> voteAverage
    is TvShow -> voteAverage
    else -> 0.0
}

private fun Any.toMobilePoster(): MobilePoster = when (this) {
    is Movie -> asPoster()
    is TvShow -> asPoster()
    is WatchHistoryItem -> MobilePoster(
        id = id,
        title = title,
        posterPath = posterPath,
        rating = voteAverage,
        isMovie = !isTv,
        backdropPath = backdropPath
    )
    else -> MobilePoster(0, "", null, 0.0, true)
}

private fun WatchHistoryItem.progressFraction(): Float =
    if (durationMs > 0L) (playbackPosition.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
