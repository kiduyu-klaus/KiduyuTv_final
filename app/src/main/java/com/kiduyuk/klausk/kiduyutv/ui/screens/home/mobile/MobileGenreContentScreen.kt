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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kiduyuk.klausk.kiduyutv.R
import com.kiduyuk.klausk.kiduyutv.data.model.Movie
import com.kiduyuk.klausk.kiduyutv.data.model.TvShow
import com.kiduyuk.klausk.kiduyutv.data.repository.TmdbRepository
import com.kiduyuk.klausk.kiduyutv.ui.components.LottieLoadingView
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.MobileMovieCard
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.MobileTvShowCard
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.rememberPhoneInterstitialBackClick
import com.kiduyuk.klausk.kiduyutv.ui.theme.BackgroundDark
import com.kiduyuk.klausk.kiduyutv.ui.theme.TextPrimary
import kotlinx.coroutines.launch

/**
 * Mobile-optimized screen that displays movies or TV shows filtered by a specific genre.
 * Fetches content from TMDB API based on the selected genre.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MobileGenreContentScreen(
    mediaType: String,
    genreId: Int,
    genreName: String,
    onBackClick: () -> Unit,
    onMovieClick: (Int) -> Unit,
    onTvShowClick: (Int) -> Unit
) {
    val context = LocalContext.current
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

    // Get screen configuration to calculate responsive grid
    val configuration = LocalConfiguration.current
    val screenWidth = configuration.screenWidthDp.dp
    val horizontalPadding = 16.dp
    val spacing = 10.dp
    val availableWidth = screenWidth - (horizontalPadding * 2)
    val minCardWidth = 120.dp
    val actualColumns = maxOf(3, minOf(5, ((availableWidth + spacing) / (minCardWidth + spacing)).toInt()))
    val calculatedCardWidth = (availableWidth - (spacing * (actualColumns - 1))) / actualColumns
    val calculatedCardHeight = calculatedCardWidth * 1.5f

    // Remember grid state for scroll detection
    val gridState = rememberLazyGridState()

    // Load initial content
    LaunchedEffect(mediaType, genreId) {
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
                .onFailure { e ->
                    error = e.message ?: "Failed to load content"
                    isLoading = false
                }
        } else {
            repository.getTvShowsByGenre(genreId, 1)
                .onSuccess { response ->
                    tvShows = response.results
                    hasMorePages = response.page < response.totalPages
                    isLoading = false
                }
                .onFailure { e ->
                    error = e.message ?: "Failed to load content"
                    isLoading = false
                }
        }
    }

    // Detect when user scrolls to the end and trigger pagination
    LaunchedEffect(gridState, currentPage, hasMorePages) {
        snapshotFlow {
            val layoutInfo = gridState.layoutInfo
            val totalItemsNumber = layoutInfo.totalItemsCount
            val visibleItemsInfo = layoutInfo.visibleItemsInfo
            
            if (totalItemsNumber == 0 || visibleItemsInfo.isEmpty()) return@snapshotFlow false
            
            val lastVisibleItemIndex = visibleItemsInfo.last().index
            val lastVisibleRowIndex = lastVisibleItemIndex / actualColumns
            val totalRows = (totalItemsNumber + actualColumns - 1) / actualColumns
            
            // Trigger when we reach 2 rows before the end
            lastVisibleRowIndex >= (totalRows - 2) && totalItemsNumber > 0
        }.collect { shouldLoadMore ->
            if (shouldLoadMore && !isLoading && !isLoadingMore && hasMorePages) {
                isLoadingMore = true
                currentPage++

                if (mediaType == "movie") {
                    repository.getMoviesByGenre(genreId, currentPage)
                        .onSuccess { response ->
                            movies = movies + response.results
                            hasMorePages = response.page < response.totalPages
                            isLoadingMore = false
                        }
                        .onFailure {
                            isLoadingMore = false
                        }
                } else {
                    repository.getTvShowsByGenre(genreId, currentPage)
                        .onSuccess { response ->
                            tvShows = tvShows + response.results
                            hasMorePages = response.page < response.totalPages
                            isLoadingMore = false
                        }
                        .onFailure {
                            isLoadingMore = false
                        }
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = genreName,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        maxLines = 1
                    )
                },
                navigationIcon = {
                    IconButton(onClick = handleBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.medialist_screen_back),
                            tint = TextPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = BackgroundDark
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BackgroundDark)
                .padding(innerPadding)
        ) {
            when {
                isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        LottieLoadingView(size = 150.dp)
                    }
                }

                error != null -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = error!!,
                                color = TextPrimary,
                                fontSize = 16.sp
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = {
                                    isLoading = true
                                    error = null
                                    scope.launch {
                                        if (mediaType == "movie") {
                                            repository.getMoviesByGenre(genreId, 1)
                                                .onSuccess { response ->
                                                    movies = response.results
                                                    hasMorePages = response.page < response.totalPages
                                                    isLoading = false
                                                }
                                                .onFailure { e ->
                                                    error = e.message ?: "Failed to load content"
                                                    isLoading = false
                                                }
                                        } else {
                                            repository.getTvShowsByGenre(genreId, 1)
                                                .onSuccess { response ->
                                                    tvShows = response.results
                                                    hasMorePages = response.page < response.totalPages
                                                    isLoading = false
                                                }
                                                .onFailure { e ->
                                                    error = e.message ?: "Failed to load content"
                                                    isLoading = false
                                                }
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary
                                )
                            ) {
                                Text(stringResource(R.string.no_streams_retry))
                            }
                        }
                    }
                }

                else -> {
                    val items = if (mediaType == "movie") {
                        @Suppress("UNCHECKED_CAST")
                        (movies as List<Any>)
                    } else {
                        @Suppress("UNCHECKED_CAST")
                        (tvShows as List<Any>)
                    }

                    if (items.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.no_media_for_genre, mediaType, genreName),
                                color = TextPrimary,
                                fontSize = 16.sp
                            )
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(actualColumns),
                            state = gridState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = horizontalPadding,
                                end = horizontalPadding,
                                top = 8.dp,
                                bottom = 80.dp
                            ),
                            horizontalArrangement = Arrangement.spacedBy(spacing),
                            verticalArrangement = Arrangement.spacedBy(spacing)
                        ) {
                            items(items) { item ->
                                when (item) {
                                    is Movie -> {
                                        MobileMovieCard(
                                            movie = item,
                                            onClick = { onMovieClick(item.id) },
                                            modifier = Modifier
                                                .width(calculatedCardWidth)
                                                .height(calculatedCardHeight)
                                        )
                                    }
                                    is TvShow -> {
                                        MobileTvShowCard(
                                            tvShow = item,
                                            onClick = { onTvShowClick(item.id) },
                                            modifier = Modifier
                                                .width(calculatedCardWidth)
                                                .height(calculatedCardHeight)
                                        )
                                    }
                                }
                            }
                        }

                        // Loading more indicator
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
