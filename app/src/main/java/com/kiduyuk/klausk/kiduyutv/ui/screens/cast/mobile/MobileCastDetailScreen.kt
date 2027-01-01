package com.kiduyuk.klausk.kiduyutv.ui.screens.cast.mobile

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileColors
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileGlyph
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileNote
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileRailHeader
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileRoundButton
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileTonalButton
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.initialsOf
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.posterGradient
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.rememberPhoneInterstitialBackClick
import com.kiduyuk.klausk.kiduyutv.viewmodel.MyListItem
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class MobileCastDetailUiState(
    val isLoading: Boolean = true,
    val castMember: CastMember? = null,
    val mediaItems: List<MediaItem> = emptyList(),
    val profileImages: List<ProfileImage> = emptyList(),
    val isSaved: Boolean = false,
    val error: String? = null
)

/**
 * ViewModel for the Mobile Cast Detail screen.
 */
class MobileCastDetailViewModel : ViewModel() {
    private val repository = TmdbRepository()
    private val _uiState = MutableStateFlow(MobileCastDetailUiState())
    val uiState: StateFlow<MobileCastDetailUiState> = _uiState.asStateFlow()

    /**
     * Loads movies and TV shows for a specific cast member.
     */
    fun loadCastDetails(castMember: CastMember) {
        viewModelScope.launch {
            val isSaved = MyListManager.isInList(castMember.id, "cast")
            _uiState.value = MobileCastDetailUiState(isLoading = true, castMember = castMember, isSaved = isSaved)

            try {
                val personDetailsDeferred = async { repository.getPersonDetails(castMember.id) }
                val movieCreditsDeferred = async { repository.getPersonMovieCredits(castMember.id) }
                val tvCreditsDeferred = async { repository.getPersonTvCredits(castMember.id) }
                val personImagesDeferred = async { repository.getPersonImages(castMember.id) }

                val personDetails = personDetailsDeferred.await().getOrNull()
                val movieResult = movieCreditsDeferred.await()
                val tvResult = tvCreditsDeferred.await()
                val personImages = personImagesDeferred.await().getOrNull() ?: emptyList()

                val biography = personDetails?.biography
                val castMemberWithOverview = castMember.copy(overview = biography)

                val movies = movieResult.getOrNull()?.cast ?: emptyList()
                val tvShows = tvResult.getOrNull()?.cast ?: emptyList()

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
 * Phone version of the person page: circular portrait, meta chips, a saved
 * toggle, the biography card with read more, and the filmography grid.
 */
@Composable
fun MobileCastDetailScreen(
    castMember: CastMember,
    onBackClick: () -> Unit,
    onMovieClick: (Int) -> Unit,
    onTvShowClick: (Int) -> Unit,
    onShowImagesClick: (Int, String) -> Unit,
    viewModel: MobileCastDetailViewModel = remember { MobileCastDetailViewModel() }
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val handleBackClick = rememberPhoneInterstitialBackClick(onBackClick)

    val shownCast = uiState.castMember ?: castMember
    // The compact portrait joins the bar once the large one scrolls behind it,
    // and fades back out when it returns.
    var miniVisible by remember { mutableStateOf(false) }
    var barBottomPx by remember { mutableFloatStateOf(0f) }
    val miniAlpha by animateFloatAsState(
        targetValue = if (miniVisible) 1f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "castMiniBarAlpha"
    )

    BackHandler(onBack = handleBackClick)

    LaunchedEffect(castMember) {
        viewModel.loadCastDetails(castMember)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MobileColors.Background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .onGloballyPositioned { barBottomPx = it.boundsInWindow().bottom }
                .padding(start = 12.dp, top = 10.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MobileRoundButton(MobileGlyph.Back, handleBackClick)
            MiniCastBar(
                castMember = shownCast,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .alpha(miniAlpha)
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            when {
                uiState.isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        LottieLoadingView(size = 200.dp)
                    }
                }

                uiState.error != null -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = uiState.error.orEmpty(),
                            color = MobileColors.Text,
                            fontSize = 14.sp
                        )
                    }
                }

                else -> CastProfile(
                    castMember = shownCast,
                    mediaItems = uiState.mediaItems,
                    profileImages = uiState.profileImages,
                    isSaved = uiState.isSaved,
                    onSaveClick = { viewModel.toggleSave(context, uiState.castMember ?: castMember) },
                    onMovieClick = onMovieClick,
                    onTvShowClick = onTvShowClick,
                    onShowImagesClick = onShowImagesClick,
                    onAvatarBottomChanged = { bottomPx ->
                        val visible = bottomPx <= barBottomPx
                        if (visible != miniVisible) miniVisible = visible
                    }
                )
            }
        }
    }
}

/** Portrait and name that sit next to the back button once the hero scrolls away. */
@Composable
private fun MiniCastBar(
    castMember: CastMember,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(MobileColors.Surface2),
            contentAlignment = Alignment.Center
        ) {
            val url = profileImageUrl(castMember)
            if (url != null) {
                AsyncImage(
                    model = url,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(
                    text = initialsOf(castMember.name),
                    color = MobileColors.Text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Text(
            text = castMember.name,
            color = MobileColors.Text,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
    }
}

private fun profileImageUrl(castMember: CastMember): String? =
    castMember.profilePath?.let { path -> "${TmdbApiService.IMAGE_BASE_URL}h632$path" }

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CastProfile(
    castMember: CastMember,
    mediaItems: List<MediaItem>,
    profileImages: List<ProfileImage>,
    isSaved: Boolean,
    onSaveClick: () -> Unit,
    onMovieClick: (Int) -> Unit,
    onTvShowClick: (Int) -> Unit,
    onShowImagesClick: (Int, String) -> Unit,
    onAvatarBottomChanged: (Float) -> Unit
) {
    val configuration = LocalConfiguration.current
    val screenWidth = configuration.screenWidthDp.dp
    val horizontalPadding = 16.dp
    val cardSpacing = 10.dp
    val columns = 3
    val availableWidth = screenWidth - (horizontalPadding * 2)
    val cardWidth = (availableWidth - (cardSpacing * (columns - 1))) / columns
    val cardHeight = cardWidth * 1.5f
    val visualRowCount = (mediaItems.size + columns - 1) / columns

    var bioOpen by remember(castMember.id) { mutableStateOf(false) }

    val profileUrl = profileImageUrl(castMember)
    val biography = castMember.overview.orEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(144.dp)
                    .clip(CircleShape)
                    .background(MobileColors.Surface2)
                    .onGloballyPositioned { onAvatarBottomChanged(it.boundsInWindow().bottom) },
                contentAlignment = Alignment.Center
            ) {
                if (profileUrl != null) {
                    AsyncImage(
                        model = profileUrl,
                        contentDescription = stringResource(R.string.cast_row_profile_of, castMember.name),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = initialsOf(castMember.name),
                        color = MobileColors.Text,
                        fontSize = 40.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = castMember.name,
                color = MobileColors.Text,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 33.sp,
                textAlign = TextAlign.Center
            )

            if (!castMember.knownForDepartment.isNullOrBlank() || mediaItems.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!castMember.knownForDepartment.isNullOrBlank()) {
                        MetaChip(
                            text = stringResource(
                                R.string.cast_detail_known_for,
                                castMember.knownForDepartment.orEmpty()
                            )
                        )
                    }
                    if (mediaItems.isNotEmpty()) {
                        MetaChip(text = stringResource(R.string.cast_detail_credits, mediaItems.size))
                    }
                    if (!castMember.character.isNullOrBlank()) {
                        MetaChip(text = castMember.character.orEmpty())
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            SavedButton(isSaved = isSaved, onClick = onSaveClick)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 20.dp, start = horizontalPadding, end = horizontalPadding)
                .clip(RoundedCornerShape(28.dp))
                .background(MobileColors.Surface1)
                .padding(20.dp)
        ) {
            Text(
                text = stringResource(R.string.mobilecastdetail_screen_biography),
                color = MobileColors.Text,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = biography,
                color = MobileColors.Body,
                fontSize = 14.sp,
                lineHeight = 22.sp,
                maxLines = if (bioOpen) Int.MAX_VALUE else 4,
                overflow = TextOverflow.Ellipsis
            )
            if (biography.length > 180) {
                Box(
                    modifier = Modifier
                        .height(40.dp)
                        .clickable { bioOpen = !bioOpen },
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = if (bioOpen) {
                            stringResource(R.string.movies2_show_less)
                        } else {
                            stringResource(R.string.movies2_read_more)
                        },
                        color = MobileColors.Soft,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            if (profileImages.isNotEmpty()) {
                MobileTonalButton(
                    text = stringResource(R.string.mobilecastdetail_screen_show_cast_images),
                    onClick = { onShowImagesClick(castMember.id, castMember.name) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                )
            }
        }

        MobileRailHeader(
            title = stringResource(R.string.mobilecastdetail_screen_filmography)
        )

        if (mediaItems.isEmpty()) {
            MobileNote(text = stringResource(R.string.mobilecastdetail_screen_no_credits_found))
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                contentPadding = PaddingValues(horizontal = horizontalPadding, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(cardSpacing),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height((cardHeight + 40.dp) * visualRowCount + 16.dp)
            ) {
                itemsIndexed(mediaItems) { index, mediaItem ->
                    FilmographyTile(
                        mediaItem = mediaItem,
                        index = index,
                        onClick = {
                            if (mediaItem is MediaItem.MovieItem) {
                                onMovieClick(mediaItem.id)
                            } else {
                                onTvShowClick(mediaItem.id)
                            }
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
private fun MetaChip(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .border(1.dp, MobileColors.Line, RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(text, color = MobileColors.Body, fontSize = 13.sp)
    }
}

@Composable
private fun SavedButton(isSaved: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(if (isSaved) MobileColors.Surface2 else MobileColors.Red)
            .clickable(onClick = onClick)
            .padding(horizontal = 28.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (isSaved) {
                "✓ " + stringResource(R.string.movies2_saved)
            } else {
                "＋ " + stringResource(R.string.movies2_save_to_list)
            },
            color = MobileColors.Text,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun FilmographyTile(
    mediaItem: MediaItem,
    index: Int,
    onClick: () -> Unit
) {
    val posterUrl = mediaItem.posterPath?.let { "${TmdbApiService.IMAGE_BASE_URL}${TmdbApiService.POSTER_SIZE}$it" }
    Column(modifier = Modifier.clickable(onClick = onClick)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(14.dp))
                .background(posterGradient(mediaItem.title, index))
        ) {
            if (posterUrl != null) {
                AsyncImage(
                    model = posterUrl,
                    contentDescription = mediaItem.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MobileColors.Red)
                    .padding(horizontal = 6.dp, vertical = 1.dp)
            ) {
                Text(
                    text = if (mediaItem is MediaItem.MovieItem) {
                        stringResource(R.string.movies2_movie_badge)
                    } else {
                        stringResource(R.string.movies2_tv_badge)
                    },
                    color = MobileColors.Text,
                    fontSize = 11.sp
                )
            }
            if (mediaItem.voteAverage > 0.0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MobileColors.RatingPill)
                        .padding(horizontal = 6.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = String.format("%.1f", mediaItem.voteAverage),
                        color = MobileColors.Text,
                        fontSize = 12.sp
                    )
                }
            }
        }
        Text(
            text = mediaItem.title,
            color = MobileColors.Text,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp)
        )
    }
}
