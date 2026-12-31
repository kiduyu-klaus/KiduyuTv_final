package com.kiduyuk.klausk.kiduyutv.ui.screens.company_network_list.mobile

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kiduyuk.klausk.kiduyutv.R
import com.kiduyuk.klausk.kiduyutv.ui.components.LottieLoadingView
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.MobileMovieCard
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.MobileTvShowCard
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.rememberPhoneInterstitialBackClick
import com.kiduyuk.klausk.kiduyutv.ui.components.shimmer.MobileMediaListSkeleton
import com.kiduyuk.klausk.kiduyutv.ui.theme.BackgroundDark
import com.kiduyuk.klausk.kiduyutv.ui.theme.PrimaryRed
import com.kiduyuk.klausk.kiduyutv.ui.theme.SurfaceDark
import com.kiduyuk.klausk.kiduyutv.ui.theme.TextPrimary
import com.kiduyuk.klausk.kiduyutv.ui.theme.TextSecondary
import com.kiduyuk.klausk.kiduyutv.viewmodel.MediaListViewModel
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * Mobile-optimized screen that displays the movies and TV shows of a company or
 * network, with search, media type, genre and year filters, and a sort order.
 *
 * A network can only be searched for TV shows, because TMDB has no
 * movies-by-network endpoint; the movies toggle is not offered there.
 *
 * @param type The type of list to show ("company" or "network").
 * @param id The TMDB ID of the company or network.
 * @param name The name of the company or network to display as title.
 * @param onBackClick Callback for back button.
 * @param onMovieClick Callback when a movie is clicked.
 * @param onTvShowClick Callback when a TV show is clicked.
 * @param viewModel The MediaListViewModel instance.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MobileMediaListScreen(
    type: String,
    id: Int,
    name: String,
    onBackClick: () -> Unit,
    onMovieClick: (Int) -> Unit,
    onTvShowClick: (Int) -> Unit,
    viewModel: MediaListViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val handleBackClick = rememberPhoneInterstitialBackClick(onBackClick)

    // Filter state survives configuration changes and returning from a detail screen.
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showMovies by rememberSaveable { mutableStateOf(type == "company") }
    var showSeries by rememberSaveable { mutableStateOf(true) }
    var genreId by rememberSaveable { mutableStateOf<Int?>(null) }
    var yearIndex by rememberSaveable { mutableIntStateOf(0) }
    var sortIndex by rememberSaveable { mutableIntStateOf(0) }
    var sortDialogVisible by remember { mutableStateOf(false) }

    BackHandler(onBack = handleBackClick)

    LaunchedEffect(type, id, name) {
        viewModel.loadCollection(type, id, name)
    }

    val selectedGenre = MEDIA_GENRES.firstOrNull { it.id == genreId }
    val selectedYear = YEAR_RANGES[yearIndex.coerceIn(0, YEAR_RANGES.lastIndex)]
    val sorts = MediaSort.values()
    val selectedSort = sorts[sortIndex.coerceIn(0, sorts.lastIndex)]

    val moviesEnabled = uiState.moviesAvailable && showMovies
    val seriesEnabled = uiState.showsAvailable && showSeries

    val entries = filterAndSortMedia(
        movies = uiState.movies,
        tvShows = uiState.tvShows,
        query = searchQuery,
        showMovies = moviesEnabled,
        showSeries = seriesEnabled,
        genre = selectedGenre,
        year = selectedYear,
        sort = selectedSort
    )
    val rows = entries.chunked(3)
    val filtersNarrow = searchQuery.isNotBlank() ||
        selectedGenre != null ||
        yearIndex != 0 ||
        !moviesEnabled ||
        !seriesEnabled

    // Pagination follows the filtered rows, so a filter that matches little keeps
    // pulling pages while the user is near the end of what is loaded.
    LaunchedEffect(listState, rows.size, uiState.isLoading) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index }
            .distinctUntilChanged()
            .collect { lastVisibleRowIndex ->
                if (lastVisibleRowIndex == null) return@collect
                if (lastVisibleRowIndex >= rows.size - 2) viewModel.loadMoreCollection()
            }
    }

    val movieCount = entries.count { it is MediaEntry.Film }
    val seriesCount = entries.count { it is MediaEntry.Series }
    val countText = buildList {
        if (moviesEnabled) add(if (movieCount == 1) "1 movie" else "$movieCount movies")
        if (seriesEnabled) add(if (seriesCount == 1) "1 series" else "$seriesCount series")
    }.joinToString(" · ")

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = uiState.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        if (countText.isNotEmpty()) {
                            Text(
                                text = countText,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }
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
                actions = {
                    Button(
                        onClick = { viewModel.toggleSave(context, type, id, name) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (uiState.isSaved) MaterialTheme.colorScheme.secondary else SurfaceDark
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.padding(end = 4.dp)
                    ) {
                        Icon(
                            imageVector = if (uiState.isSaved) Icons.Default.Check else Icons.Default.Add,
                            contentDescription = if (uiState.isSaved) "Saved" else "Save",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (uiState.isSaved) "Saved" else "Save",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    IconButton(onClick = { sortDialogVisible = true }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Sort,
                            contentDescription = stringResource(R.string.mobilemedialist_screen_sort),
                            tint = TextPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = BackgroundDark,
                    titleContentColor = TextPrimary
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(BackgroundDark)
                .padding(innerPadding)
        ) {
            SearchPill(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                hint = if (uiState.title.isBlank()) {
                    "Search..."
                } else {
                    "Search in ${uiState.title}..."
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            )

            MediaFilterBar(
                moviesAvailable = uiState.moviesAvailable,
                showsAvailable = uiState.showsAvailable,
                showMovies = moviesEnabled,
                showSeries = seriesEnabled,
                selectedGenre = selectedGenre,
                selectedYear = selectedYear,
                onToggleMovies = { showMovies = !showMovies },
                onToggleSeries = { showSeries = !showSeries },
                onGenreSelected = { genreId = it?.id },
                onYearSelected = { selected ->
                    yearIndex = YEAR_RANGES.indexOf(selected).coerceAtLeast(0)
                }
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 6.dp)
            ) {
                when {
                    uiState.isLoading && uiState.movies.isEmpty() && uiState.tvShows.isEmpty() -> {
                        MobileMediaListSkeleton()
                    }

                    uiState.error != null && uiState.movies.isEmpty() && uiState.tvShows.isEmpty() -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = stringResource(R.string.mobilemedialist_screen_error_loading_content),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = uiState.error ?: "Unknown error",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }

                    entries.isEmpty() -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (filtersNarrow) {
                                    "No titles match this filter"
                                } else {
                                    "No content found"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = TextSecondary
                            )
                        }
                    }

                    else -> {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 8.dp,
                                end = 8.dp,
                                top = 2.dp,
                                bottom = 16.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(rows) { rowEntries ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    rowEntries.forEach { entry ->
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(0.67f)
                                        ) {
                                            when (entry) {
                                                is MediaEntry.Film -> MobileMovieCard(
                                                    movie = entry.movie,
                                                    onClick = { onMovieClick(entry.movie.id) },
                                                    modifier = Modifier.fillMaxSize()
                                                )

                                                is MediaEntry.Series -> MobileTvShowCard(
                                                    tvShow = entry.tvShow,
                                                    onClick = { onTvShowClick(entry.tvShow.id) },
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                        }
                                    }

                                    repeat(3 - rowEntries.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }

                            if (uiState.isLoadingMore) {
                                item {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        LottieLoadingView(size = 80.dp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (sortDialogVisible) {
        MediaSortDialog(
            current = selectedSort,
            onSelect = { sortIndex = sorts.indexOf(it).coerceAtLeast(0) },
            onDismiss = { sortDialogVisible = false }
        )
    }
}

/**
 * Search field styled after the collection mock: a 40dp pill with the coloured
 * magnifier glyph, the mock's #2E2E2E hairline and "Search in <title>..." hint.
 */
@Composable
private fun SearchPill(
    query: String,
    onQueryChange: (String) -> Unit,
    hint: String,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(50)
    BasicTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier.height(40.dp),
        textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
        singleLine = true,
        cursorBrush = SolidColor(PrimaryRed),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        decorationBox = { innerTextField ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .background(SurfaceDark, shape)
                    .border(BorderStroke(1.dp, Color(0xFF2E2E2E)), shape)
                    .padding(start = 16.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "\uD83D\uDD0D", fontSize = 14.sp)
                Spacer(Modifier.width(7.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(
                            text = hint,
                            color = TextSecondary,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    innerTextField()
                }
                if (query.isNotEmpty()) {
                    IconButton(
                        onClick = { onQueryChange("") },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = stringResource(R.string.mobilemedialist_screen_clear_search),
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    )
}
