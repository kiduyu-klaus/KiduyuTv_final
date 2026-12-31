package com.kiduyuk.klausk.kiduyutv.ui.screens.cast.tv

import android.content.Context
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import coil.compose.AsyncImage
import com.kiduyuk.klausk.kiduyutv.R
import com.kiduyuk.klausk.kiduyutv.data.api.TmdbApiService
import com.kiduyuk.klausk.kiduyutv.data.model.CastMember
import com.kiduyuk.klausk.kiduyutv.data.model.MediaItem
import com.kiduyuk.klausk.kiduyutv.data.model.ProfileImage
import com.kiduyuk.klausk.kiduyutv.data.repository.MyListManager
import com.kiduyuk.klausk.kiduyutv.data.repository.TmdbRepository
import com.kiduyuk.klausk.kiduyutv.ui.components.LottieLoadingView
import com.kiduyuk.klausk.kiduyutv.ui.components.SectionNativeAd
import com.kiduyuk.klausk.kiduyutv.ui.theme.BackgroundDark
import com.kiduyuk.klausk.kiduyutv.ui.theme.CardDark
import com.kiduyuk.klausk.kiduyutv.ui.theme.FocusBorder
import com.kiduyuk.klausk.kiduyutv.ui.theme.PrimaryRed
import com.kiduyuk.klausk.kiduyutv.ui.theme.Purple40
import com.kiduyuk.klausk.kiduyutv.ui.theme.SurfaceDark
import com.kiduyuk.klausk.kiduyutv.ui.theme.TextPrimary
import com.kiduyuk.klausk.kiduyutv.ui.theme.TextSecondary
import com.kiduyuk.klausk.kiduyutv.viewmodel.MyListItem
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * UI State for the Cast Detail screen.
 */
data class CastDetailUiState(
    val isLoading: Boolean = true,
    val castMember: CastMember? = null,
    val mediaItems: List<MediaItem> = emptyList(),
    val profileImages: List<ProfileImage> = emptyList(),
    val isSaved: Boolean = false,
    val error: String? = null
)

/**
 * ViewModel for the Cast Detail screen.
 * Fetches and manages movies and TV shows for a specific cast member.
 */
class CastDetailViewModel : ViewModel() {

    private val repository = TmdbRepository()

    private val _uiState = MutableStateFlow(CastDetailUiState())
    val uiState: StateFlow<CastDetailUiState> = _uiState.asStateFlow()

    /**
     * Loads movies and TV shows for a specific cast member.
     * Also fetches person details to get the biography/overview.
     * @param castMember The cast member to load credits for.
     */
    fun loadCastDetails(castMember: CastMember) {
        viewModelScope.launch {
            val isSaved = MyListManager.isInList(castMember.id, "cast")
            _uiState.value = CastDetailUiState(isLoading = true, castMember = castMember, isSaved = isSaved)

            try {
                // Fetch person details, movie credits, TV credits, and images in parallel using async
                val personDetailsDeferred = async { repository.getPersonDetails(castMember.id) }
                val movieCreditsDeferred = async { repository.getPersonMovieCredits(castMember.id) }
                val tvCreditsDeferred = async { repository.getPersonTvCredits(castMember.id) }
                val personImagesDeferred = async { repository.getPersonImages(castMember.id) }

                // Wait for all requests to complete
                val personDetails = personDetailsDeferred.await().getOrNull()
                val movieResult = movieCreditsDeferred.await()
                val tvResult = tvCreditsDeferred.await()
                val personImages = personImagesDeferred.await().getOrNull() ?: emptyList()

                // Get biography/overview from person details
                val biography = personDetails?.biography

                // Create updated cast member with overview
                val castMemberWithOverview = castMember.copy(overview = biography)

                val movies = movieResult.getOrNull()?.cast ?: emptyList()
                val tvShows = tvResult.getOrNull()?.cast ?: emptyList()

                // Convert to MediaItem and combine
                val movieItems = movies.map { movie ->
                    MediaItem.MovieItem(
                        id = movie.id,
                        title = movie.title ?: "",
                        posterPath = movie.posterPath,
                        backdropPath = movie.backdropPath,
                        voteAverage = movie.voteAverage,
                        releaseDate = movie.releaseDate,
                        overview = movie.overview,
                        popularity = movie.popularity
                    )
                }

                val tvShowItems = tvShows.map { tv ->
                    MediaItem.TvShowItem(
                        id = tv.id,
                        title = tv.name ?: "",
                        posterPath = tv.posterPath,
                        backdropPath = tv.backdropPath,
                        voteAverage = tv.voteAverage,
                        releaseDate = tv.firstAirDate,
                        overview = tv.overview,
                        popularity = tv.popularity
                    )
                }

                // Combine, deduplicate by (mediaType, id), and sort by rating
                // (highest first). TMDB can legitimately return the same
                // production more than once for a person (e.g. multiple roles
                // in the same title, or appearing in both the cast and crew
                // arrays), so we collapse those duplicates here so the
                // filmography grid does not render the same card twice.
                val combinedMedia = (movieItems + tvShowItems)
                    .distinctBy { it.id to it.mediaType }
                    .sortedByDescending { it.voteAverage ?: 0.0 }

                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    castMember = castMemberWithOverview,
                    mediaItems = combinedMedia,
                    profileImages = personImages
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    castMember = castMember,
                    error = e.message ?: "Failed to load cast details"
                )
            }
        }
    }

    /**
     * Toggles the current cast member in/out of My List.
     */
    fun toggleSave(context: Context, castMember: CastMember) {
        val isSaved = MyListManager.isInList(castMember.id, "cast")
        if (isSaved) {
            MyListManager.removeItem(castMember.id, "cast", context)
            _uiState.value = _uiState.value.copy(isSaved = false)
        } else {
            MyListManager.addItem(
                MyListItem(
                    id = castMember.id,
                    title = castMember.name,
                    posterPath = castMember.profilePath,
                    type = "cast",
                    character = castMember.character,
                    knownForDepartment = castMember.knownForDepartment
                ),
                context
            )
            _uiState.value = _uiState.value.copy(isSaved = true)
        }
    }
}

/**
 * Composable function for displaying the cast member detail screen.
 * Shows all movies and TV shows the cast member has appeared in.
 *
 * @param castMember The cast member to display.
 * @param onBackClick Lambda to be invoked when the back button is clicked.
 * @param onMovieClick Lambda to be invoked when a movie is clicked.
 * @param onTvShowClick Lambda to be invoked when a TV show is clicked.
 * @param viewModel The [CastDetailViewModel] instance providing data for the screen.
 */
@Composable
fun CastDetailScreen(
    castMember: CastMember,
    onBackClick: () -> Unit,
    onMovieClick: (Int) -> Unit,
    onTvShowClick: (Int) -> Unit,
    onShowImagesClick: (Int, String) -> Unit,
    viewModel: CastDetailViewModel = remember { CastDetailViewModel() }
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(castMember) {
        viewModel.loadCastDetails(castMember)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundDark)
    ) {
        if (uiState.isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                LottieLoadingView(size = 300.dp)
            }
        } else if (uiState.error != null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = uiState.error ?: "An error occurred",
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextPrimary
                )
            }
        } else {
            CastDetailContent(
                castMember = uiState.castMember ?: castMember,
                mediaItems = uiState.mediaItems,
                profileImages = uiState.profileImages,
                isSaved = uiState.isSaved,
                onSaveClick = { viewModel.toggleSave(context, uiState.castMember ?: castMember) },
                onBackClick = onBackClick,
                onMovieClick = onMovieClick,
                onTvShowClick = onTvShowClick,
                onShowImagesClick = onShowImagesClick
            )
        }
    }
}

/**
 * Content composable for the cast detail screen.
 * Uses a single Box with header at top (fixed with profile + overview) and scrollable grid below.
 */
@RequiresApi(Build.VERSION_CODES.HONEYCOMB_MR2)
@Composable
private fun CastDetailContent(
    castMember: CastMember,
    mediaItems: List<MediaItem>,
    profileImages: List<ProfileImage>,
    isSaved: Boolean,
    onSaveClick: () -> Unit,
    onBackClick: () -> Unit,
    onMovieClick: (Int) -> Unit,
    onTvShowClick: (Int) -> Unit,
    onShowImagesClick: (Int, String) -> Unit
) {
    val configuration = LocalConfiguration.current
    val screenHeight = configuration.screenHeightDp.dp
    val screenWidth = configuration.screenWidthDp.dp
    val headerHeight = if (!castMember.overview.isNullOrBlank()) {
        screenHeight * 0.48f
    } else {
        screenHeight * 0.35f
    }

    // Dialog state for biography
    var showBiographyDialog by remember { mutableStateOf(false) }

    // Responsive grid calculation
    val horizontalPadding = 16.dp
    val spacing = 12.dp
    val availableWidth = screenWidth - (horizontalPadding * 2)
    val minCardWidth = 100.dp
    val actualColumns = maxOf(4, minOf(8, ((availableWidth + spacing) / (minCardWidth + spacing)).toInt()))
    val calculatedCardWidth = (availableWidth - (spacing * (actualColumns - 1))) / actualColumns
    val calculatedCardHeight = calculatedCardWidth * 1.8f

    val profileUrl = castMember.profilePath?.let { path ->
        "${TmdbApiService.IMAGE_BASE_URL}h632$path"
    }

    // Biography dialog
    if (showBiographyDialog && !castMember.overview.isNullOrBlank()) {
        BiographyDialog(
            name = castMember.name,
            biography = castMember.overview!!,
            onDismiss = { showBiographyDialog = false }
        )
    }

    // Single Box containing header (fixed) and scrollable content
    Box(modifier = Modifier.fillMaxSize()) {
        // Fixed header section at the top with profile and overview
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(headerHeight)
        ) {
            // Backdrop image (blurred)
            if (profileUrl != null) {
                AsyncImage(
                    model = profileUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .blur(30.dp)
                        .graphicsLayer { alpha = 0.6f }
                )
            }

            // Gradient overlay
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                BackgroundDark.copy(alpha = 0.8f),
                                BackgroundDark
                            )
                        )
                    )
            )

            // Back button
            IconButton(
                onClick = onBackClick,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.medialist_screen_back),
                    tint = TextPrimary,
                    modifier = Modifier.size(28.dp)
                )
            }

            // Header content: Profile on left, info and overview on right
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 30.dp, start = 16.dp, end = 16.dp, bottom = 7.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Left side: Profile image
                Box(
                    modifier = Modifier
                        .width(100.dp)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(90.dp)
                            .clip(RoundedCornerShape(45.dp))
                            .background(Color(0xFF333333)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (profileUrl != null) {
                            AsyncImage(
                                model = profileUrl,
                                contentDescription = stringResource(R.string.cast_row_profile_of, castMember.name),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(45.dp))
                            )
                        } else {
                            Text(
                                text = castMember.name.take(1).uppercase(),
                                style = MaterialTheme.typography.displayMedium,
                                color = TextPrimary
                            )
                        }
                    }
                }

                // Right side: Name, info, and overview
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Name and Save/Cast Images Row
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = castMember.name,
                            style = MaterialTheme.typography.headlineLarge,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Save Button
                            Button(
                                onClick = onSaveClick,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isSaved) MaterialTheme.colorScheme.secondary else SurfaceDark
                                ),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = if (isSaved) Icons.Default.Check else Icons.Default.Add,
                                    contentDescription = if (isSaved) "Saved" else "Save to My List",
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(text = if (isSaved) "Saved" else "Save to List")
                            }

                            // Show Cast Images Button
                            if (profileImages.isNotEmpty()) {
                                Button(
                                    onClick = { onShowImagesClick(castMember.id, castMember.name) },
                                    colors = ButtonDefaults.buttonColors(containerColor = SurfaceDark),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                                ) {
                                    Text(stringResource(R.string.mobilecastdetail_screen_show_cast_images))
                                }
                            }
                        }
                    }

                    // Known for department
                    if (!castMember.knownForDepartment.isNullOrBlank()) {
                        Text(
                            text = stringResource(R.string.cast_detail_known_for, castMember.knownForDepartment),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }

                    // Credits count
                    Text(
                        text = stringResource(R.string.cast_detail_credits, mediaItems.size),
                        style = MaterialTheme.typography.bodyMedium,
                        color = PrimaryRed,
                        fontSize = 11.sp
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    // Biography section (focusable and clickable)
                    if (!castMember.overview.isNullOrBlank()) {
                        FocusableBiographySection(
                            biography = castMember.overview!!,
                            onClick = { showBiographyDialog = true }
                        )
                    }
                }
            }
        }

        // Scrollable content starting below the header
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = headerHeight)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = horizontalPadding)
        ) {
            // Section title
            Text(
                text = stringResource(R.string.mobilecastdetail_screen_filmography),
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                fontSize = 18.sp,
                modifier = Modifier.padding(vertical = 12.dp)
            )

            // Grid of all media items (movies and TV shows mixed)
            if (mediaItems.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.mobilecastdetail_screen_no_credits_found),
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextSecondary
                    )
                }
            } else {
                // Create rows of items for the grid
                val rows = mediaItems.chunked(actualColumns)

                Column(
                    verticalArrangement = Arrangement.spacedBy(spacing)
                ) {
                    rows.forEachIndexed { rowIndex, rowItems ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(spacing),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            rowItems.forEach { mediaItem ->
                                when (mediaItem) {
                                    is MediaItem.MovieItem -> {
                                        MediaGridCard(
                                            mediaItem = mediaItem,
                                            cardWidth = calculatedCardWidth,
                                            cardHeight = calculatedCardHeight,
                                            onClick = { onMovieClick(mediaItem.id) }
                                        )
                                    }
                                    is MediaItem.TvShowItem -> {
                                        MediaGridCard(
                                            mediaItem = mediaItem,
                                            cardWidth = calculatedCardWidth,
                                            cardHeight = calculatedCardHeight,
                                            onClick = { onTvShowClick(mediaItem.id) }
                                        )
                                    }
                                }
                            }
                            // Fill remaining space in row with spacers if needed
                            repeat(actualColumns - rowItems.size) {
                                Spacer(modifier = Modifier.width(calculatedCardWidth))
                            }
                        }

                        // Keep ads predictable: one after every ten visual rows, or
                        // at the bottom when the entire filmography is shorter.
                        if ((rowIndex + 1) % 10 == 0 || (rows.size < 10 && rowIndex == rows.lastIndex)) {
                            SectionNativeAd()
                        }
                    }
                }
            }

            // Bottom spacing for better scrolling experience
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

/**
 * Focusable biography section that shows 3 lines and opens dialog on click.
 */
@Composable
private fun FocusableBiographySection(
    biography: String,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val focusRequester = remember { FocusRequester() }

    Column(
        modifier = Modifier
            .focusRequester(focusRequester)
            .onFocusChanged { }
            .then(
                if (isFocused) {
                    Modifier.border(
                        2.dp,
                        FocusBorder,
                        RoundedCornerShape(8.dp)
                    )
                } else Modifier
            )
            .clip(RoundedCornerShape(8.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                onClick()
            }
            .background(
                if (isFocused) CardDark.copy(alpha = 0.8f) else Color.Transparent,
                RoundedCornerShape(8.dp)
            )
            .padding(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.mobilecastdetail_screen_biography),
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary,
                fontSize = 12.sp
            )
            if (isFocused) {
                Text(
                    text = stringResource(R.string.castdetail_screen_click_for_more),
                    style = MaterialTheme.typography.labelSmall,
                    color = PrimaryRed,
                    fontSize = 10.sp
                )
            }
        }
        Text(
            text = biography,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            fontSize = 11.sp,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Biography dialog showing full biography text.
 * Sized to fill most of the screen so the user can comfortably read
 * the complete biography without an inconveniently small scroll area.
 */
@Composable
private fun BiographyDialog(
    name: String,
    biography: String,
    onDismiss: () -> Unit
) {
    val scrollState = rememberScrollState()
    val focusRequester = remember { FocusRequester() }
    val closeFocusRequester = remember { FocusRequester() }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    LaunchedEffect(scrollState.value, scrollState.maxValue) {
        if (scrollState.maxValue > 0 && scrollState.value >= scrollState.maxValue) {
            closeFocusRequester.requestFocus()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Surface(
            color = CardDark,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.9f)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Title
                Text(
                    text = stringResource(R.string.cast_detail_biography_of, name),
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 12.dp)
                )

                // Scrollable biography body — shows the COMPLETE text
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 24.dp)
                        .focusable()
                        .focusRequester(focusRequester)
                        .onPreviewKeyEvent { event ->
                            if (event.type != KeyEventType.KeyDown) {
                                return@onPreviewKeyEvent false
                            }

                            val scrollDelta = when (event.key) {
                                Key.DirectionUp -> -240
                                Key.DirectionDown -> 240
                                else -> null
                            }

                            if (scrollDelta != null) {
                                coroutineScope.launch {
                                    val target = (scrollState.value + scrollDelta)
                                        .coerceIn(0, scrollState.maxValue)
                                    scrollState.animateScrollTo(target)
                                }
                                true
                            } else {
                                false
                            }
                        }
                        .verticalScroll(scrollState)
                ) {
                    Text(
                        text = biography,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }

                // Close button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.focusRequester(closeFocusRequester)
                    ) {
                        Text(
                            text = stringResource(R.string.track_close),
                            color = PrimaryRed,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

/**
 * Card for grid display showing both movies and TV shows with type badge.
 */
@Composable
private fun MediaGridCard(
    mediaItem: MediaItem,
    cardWidth: Dp,
    cardHeight: Dp,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    val posterUrl = mediaItem.posterPath?.let { path ->
        "${TmdbApiService.IMAGE_BASE_URL}${TmdbApiService.POSTER_SIZE}$path"
    }

    val isMovie = mediaItem is MediaItem.MovieItem

    Box(
        modifier = Modifier
            .width(cardWidth)
            .height(cardHeight)
            .then(
                if (isFocused) {
                    Modifier.border(
                        3.dp,
                        FocusBorder,
                        RoundedCornerShape(8.dp)
                    )
                } else Modifier
            )
            .clip(RoundedCornerShape(8.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                onClick()
            }
    ) {
        // Poster Image
        if (mediaItem.posterPath != null) {
            AsyncImage(
                model = posterUrl,
                contentDescription = mediaItem.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CardDark),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = mediaItem.title.take(1).uppercase(),
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
            }
        }

        // Rating badge
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(6.dp)
                .background(
                    Color.Black.copy(alpha = 0.7f),
                    RoundedCornerShape(4.dp)
                )
                .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Text(
                text = String.format("%.1f", mediaItem.voteAverage),
                style = MaterialTheme.typography.labelSmall,
                color = TextPrimary
            )
        }

        // Type badge (Movie or TV)
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(6.dp)
                .background(
                    if (isMovie) PrimaryRed.copy(alpha = 0.9f) else Purple40.copy(alpha = 0.9f),
                    RoundedCornerShape(4.dp)
                )
                .padding(horizontal = 4.dp, vertical = 2.dp)
        ) {
            Text(
                text = if (isMovie) "Movie" else "TV",
                style = MaterialTheme.typography.labelSmall,
                color = TextPrimary,
                fontSize = 8.sp
            )
        }
    }
}
