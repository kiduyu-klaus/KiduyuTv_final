package com.kiduyuk.klausk.kiduyutv.ui.screens.detail.mobile

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import coil.compose.AsyncImage
import com.kiduyuk.klausk.kiduyutv.R
import com.kiduyuk.klausk.kiduyutv.data.api.TmdbApiService
import com.kiduyuk.klausk.kiduyutv.data.model.MovieImage
import com.kiduyuk.klausk.kiduyutv.data.repository.TmdbRepository
import com.kiduyuk.klausk.kiduyutv.ui.components.LottieLoadingView
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileColors
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileHeaderDivider
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileNote
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileSubHeader
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileTonalButton
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.shotGradient
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.rememberPhoneInterstitialBackClick
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val PAGE_SIZE = 24

class MobileImagesViewModel : ViewModel() {
    private val repository = TmdbRepository()

    private val _uiState = MutableStateFlow(MobileImagesUiState())
    val uiState: StateFlow<MobileImagesUiState> = _uiState.asStateFlow()

    fun loadImages(
        mediaId: Int,
        isTv: Boolean,
        seasonNumber: Int? = null,
        episodeNumber: Int? = null
    ) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)

            val result = if (isTv && seasonNumber != null && episodeNumber != null) {
                repository.getEpisodeImages(mediaId, seasonNumber, episodeNumber)
            } else if (isTv) {
                repository.getTvShowImages(mediaId)
            } else {
                repository.getMovieImages(mediaId)
            }

            result
                .onSuccess { images ->
                    _uiState.value = _uiState.value.copy(isLoading = false, images = images)
                }
                .onFailure { throwable ->
                    _uiState.value = _uiState.value.copy(isLoading = false, error = throwable.message)
                }
        }
    }
}

data class MobileImagesUiState(
    val isLoading: Boolean = true,
    val images: List<MovieImage> = emptyList(),
    val error: String? = null
)

/**
 * Poster sheet of a movie or show. TMDB returns the whole set at once, so the
 * 24-at-a-time reveal of the mock-up is a local page size, not a request.
 */
@Composable
fun MobileImagesScreen(
    mediaId: Int,
    title: String,
    isTv: Boolean,
    seasonNumber: Int? = null,
    episodeNumber: Int? = null,
    onBackClick: () -> Unit,
    onImageClick: (initialIndex: Int, imageUrls: List<String>) -> Unit,
    viewModel: MobileImagesViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val handleBackClick = rememberPhoneInterstitialBackClick(onBackClick)
    var shown by remember(mediaId, isTv, seasonNumber, episodeNumber) { mutableIntStateOf(PAGE_SIZE) }

    BackHandler(onBack = handleBackClick)

    LaunchedEffect(mediaId, isTv, seasonNumber, episodeNumber) {
        viewModel.loadImages(mediaId, isTv, seasonNumber, episodeNumber)
    }

    val imageUrls = uiState.images.map { "${TmdbApiService.IMAGE_BASE_URL}original${it.filePath}" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MobileColors.Background)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            MobileSubHeader(
                title = stringResource(R.string.movies2_posters),
                subtitle = stringResource(R.string.movies2_images_count, title, uiState.images.size),
                onBack = handleBackClick
            )
            MobileHeaderDivider()
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            when {
                uiState.isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        LottieLoadingView(size = 180.dp)
                    }
                }

                uiState.error != null -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(uiState.error.orEmpty(), color = MobileColors.Text, fontSize = 14.sp)
                    }
                }

                uiState.images.isEmpty() -> {
                    MobileNote(text = stringResource(R.string.movies2_no_posters))
                }

                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        itemsIndexed(uiState.images.take(shown)) { index, image ->
                            ShotTile(
                                url = image.filePath?.let { "${TmdbApiService.IMAGE_BASE_URL}w500$it" },
                                index = index,
                                onClick = { onImageClick(index, imageUrls) }
                            )
                        }
                        if (shown < uiState.images.size) {
                            item(span = { GridItemSpan(2) }) {
                                MobileTonalButton(
                                    text = stringResource(R.string.movies2_load_more),
                                    onClick = { shown += PAGE_SIZE },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShotTile(
    url: String?,
    index: Int,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(2f / 3f)
            .clip(RoundedCornerShape(16.dp))
            .background(shotGradient(index))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (url != null) {
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = "${index + 1}",
                color = Color(0x88FFFFFF),
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
