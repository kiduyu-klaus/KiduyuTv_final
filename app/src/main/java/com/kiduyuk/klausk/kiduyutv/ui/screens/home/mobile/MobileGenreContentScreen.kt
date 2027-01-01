package com.kiduyuk.klausk.kiduyutv.ui.screens.home.mobile

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kiduyuk.klausk.kiduyutv.R
import com.kiduyuk.klausk.kiduyutv.data.model.Movie
import com.kiduyuk.klausk.kiduyutv.data.model.TvShow
import com.kiduyuk.klausk.kiduyutv.data.repository.TmdbRepository
import com.kiduyuk.klausk.kiduyutv.ui.components.LottieLoadingView
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileColors
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobilePosterCard
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobilePrimaryButton
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileScreenHeader
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.asPoster
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.mobileGridColumns
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.rememberPhoneInterstitialBackClick
import kotlinx.coroutines.launch

/**
 * Movies or TV shows of a single genre, paged as the grid scrolls.
 */
@Composable
fun MobileGenreContentScreen(
    mediaType: String,
    genreId: Int,
    genreName: String,
    onBackClick: () -> Unit,
    onMovieClick: (Int) -> Unit,
    onTvShowClick: (Int) -> Unit
) {
    val repository = remember { TmdbRepository() }
    val scope = rememberCoroutineScope()
    val handleBackClick = rememberPhoneInterstitialBackClick(onBackClick)

    BackHandler(onBack = handleBackClick)

    var movies by remember { mutableStateOf<List<Movie>>(emptyList()) }
    var tvShows by remember { mutableStateOf<List<TvShow>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var currentPage by remember { mutableIntStateOf(1) }
    var isLoadingMore by remember { mutableStateOf(false) }
    var hasMorePages by remember { mutableStateOf(true) }

    val configuration = LocalConfiguration.current
    val columns = mobileGridColumns(configuration.screenWidthDp)
    val gridState = rememberLazyGridState()

    suspend fun loadFirstPage() {
        isLoading = true
        error = null
        currentPage = 1
        hasMorePages = true
        if (mediaType == "movie") {
            repository.getMoviesByGenre(genreId, 1)
                .onSuccess { response ->
                    movies = response.results
                    hasMorePages = response.page < response.totalPages
                    isLoading = false
                }
                .onFailure { throwable ->
                    error = throwable.message ?: "Failed to load content"
                    isLoading = false
                }
        } else {
            repository.getTvShowsByGenre(genreId, 1)
                .onSuccess { response ->
                    tvShows = response.results
                    hasMorePages = response.page < response.totalPages
                    isLoading = false
                }
                .onFailure { throwable ->
                    error = throwable.message ?: "Failed to load content"
                    isLoading = false
                }
        }
    }

    LaunchedEffect(mediaType, genreId) {
        loadFirstPage()
    }

    LaunchedEffect(gridState, currentPage, hasMorePages, isLoading) {
        snapshotFlow {
            val layoutInfo = gridState.layoutInfo
            val totalItems = layoutInfo.totalItemsCount
            val visible = layoutInfo.visibleItemsInfo
            if (totalItems == 0 || visible.isEmpty()) return@snapshotFlow false
            val lastVisibleRow = visible.last().index / columns
            val totalRows = (totalItems + columns - 1) / columns
            lastVisibleRow >= totalRows - 2
        }.collect { shouldLoadMore ->
            if (shouldLoadMore && !isLoading && !isLoadingMore && hasMorePages) {
                isLoadingMore = true
                currentPage += 1
                if (mediaType == "movie") {
                    repository.getMoviesByGenre(genreId, currentPage)
                        .onSuccess { response ->
                            movies = movies + response.results
                            hasMorePages = response.page < response.totalPages
                        }
                        .onFailure { hasMorePages = false }
                } else {
                    repository.getTvShowsByGenre(genreId, currentPage)
                        .onSuccess { response ->
                            tvShows = tvShows + response.results
                            hasMorePages = response.page < response.totalPages
                        }
                        .onFailure { hasMorePages = false }
                }
                isLoadingMore = false
            }
        }
    }

    val items: List<Any> = if (mediaType == "movie") movies else tvShows

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MobileColors.Background)
    ) {
        MobileScreenHeader(
            title = genreName,
            onBack = handleBackClick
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

                error != null -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = error.orEmpty(),
                                color = MobileColors.Text,
                                fontSize = 16.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 24.dp)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            MobilePrimaryButton(
                                text = stringResource(R.string.no_streams_retry),
                                onClick = { scope.launch { loadFirstPage() } },
                                modifier = Modifier.padding(horizontal = 24.dp)
                            )
                        }
                    }
                }

                items.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = stringResource(R.string.no_media_for_genre, mediaType, genreName),
                            color = MobileColors.Text,
                            fontSize = 16.sp
                        )
                    }
                }

                else -> {
                    Box(modifier = Modifier.fillMaxSize()) {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(columns),
                            state = gridState,
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            itemsIndexed(items) { index, item ->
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
                                    else -> Box(modifier = Modifier.fillMaxWidth())
                                }
                            }
                        }

                        if (isLoadingMore) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.BottomCenter)
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                LottieLoadingView(size = 40.dp)
                            }
                        }
                    }
                }
            }
        }
    }
}
