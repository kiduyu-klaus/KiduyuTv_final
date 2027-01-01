package com.kiduyuk.klausk.kiduyutv.ui.screens.cast.mobile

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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.kiduyuk.klausk.kiduyutv.R
import com.kiduyuk.klausk.kiduyutv.data.api.TmdbApiService
import com.kiduyuk.klausk.kiduyutv.data.model.ProfileImage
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
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch

private const val PAGE_SIZE = 24

class MobileCastImagesViewModel : ViewModel() {
    private val repository = TmdbRepository()

    private val _uiState = MutableStateFlow(MobileCastImagesUiState())
    val uiState: StateFlow<MobileCastImagesUiState> = _uiState.asStateFlow()

    fun loadCastImages(personId: Int) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            repository.getPersonImages(personId)
                .onSuccess { images ->
                    _uiState.value = _uiState.value.copy(isLoading = false, images = images)
                }
                .onFailure { throwable ->
                    _uiState.value = _uiState.value.copy(isLoading = false, error = throwable.message)
                }
        }
    }
}

data class MobileCastImagesUiState(
    val isLoading: Boolean = true,
    val images: List<ProfileImage> = emptyList(),
    val error: String? = null
)

/**
 * Phone gallery of a person's photos: the first shot spans the row, the rest
 * follow in two columns, with the same 24-at-a-time reveal as the mock-up.
 */
@Composable
fun MobileCastImagesScreen(
    castId: Int,
    castName: String,
    onBackClick: () -> Unit,
    onImageClick: (initialIndex: Int, imageUrls: List<String>) -> Unit,
    viewModel: MobileCastImagesViewModel = remember { MobileCastImagesViewModel() }
) {
    val uiState by viewModel.uiState.collectAsState()
    val handleBackClick = rememberPhoneInterstitialBackClick(onBackClick)
    var shown by remember(castId) { mutableIntStateOf(PAGE_SIZE) }

    BackHandler(onBack = handleBackClick)

    LaunchedEffect(castId) {
        viewModel.loadCastImages(castId)
    }

    val imageUrls = uiState.images.map { "${TmdbApiService.IMAGE_BASE_URL}original${it.filePath}" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MobileColors.Background)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            MobileSubHeader(
                title = stringResource(R.string.movies2_person_images),
                subtitle = stringResource(R.string.movies2_images_count, castName, uiState.images.size),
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
                    MobileNote(text = stringResource(R.string.movies2_no_cast_images))
                }

                else -> {
                    val visible = uiState.images.take(shown)
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item(span = { GridItemSpan(2) }) {
                            GalleryShot(
                                url = visible.firstOrNull()?.filePath
                                    ?.let { "${TmdbApiService.IMAGE_BASE_URL}w500$it" },
                                index = 0,
                                aspectRatio = 4f / 5f,
                                cornerRadius = 28.dp,
                                onClick = { onImageClick(0, imageUrls) }
                            )
                        }
                        itemsIndexed(visible.drop(1)) { index, image ->
                            GalleryShot(
                                url = image.filePath?.let { "${TmdbApiService.IMAGE_BASE_URL}w500$it" },
                                index = index + 1,
                                aspectRatio = 2f / 3f,
                                cornerRadius = 20.dp,
                                onClick = { onImageClick(index + 1, imageUrls) }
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
internal fun GalleryShot(
    url: String?,
    index: Int,
    aspectRatio: Float,
    cornerRadius: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(aspectRatio)
            .clip(RoundedCornerShape(cornerRadius))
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
                color = androidx.compose.ui.graphics.Color(0x88FFFFFF),
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
