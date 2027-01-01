package com.kiduyuk.klausk.kiduyutv.ui.screens.detail.mobile

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import coil.compose.AsyncImage
import com.kiduyuk.klausk.kiduyutv.R
import com.kiduyuk.klausk.kiduyutv.data.model.Video
import com.kiduyuk.klausk.kiduyutv.data.repository.TmdbRepository
import com.kiduyuk.klausk.kiduyutv.ui.components.LottieLoadingView
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileChip
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileColors
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileHeaderDivider
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileNote
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileSubHeader
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.rememberPhoneInterstitialBackClick
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private val mobilePreferredVideoTypes = listOf(
    "Trailer",
    "Teaser",
    "Clip",
    "Behind the Scenes",
    "Bloopers",
    "Featurette"
)

class MobileVideosViewModel : ViewModel() {
    private val repository = TmdbRepository()

    private val _uiState = MutableStateFlow(MobileVideosUiState())
    val uiState: StateFlow<MobileVideosUiState> = _uiState.asStateFlow()

    fun loadVideos(mediaId: Int, isTv: Boolean) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)

            val result = if (isTv) {
                repository.getTvShowVideos(mediaId)
            } else {
                repository.getMovieVideos(mediaId)
            }

            result
                .onSuccess { videos ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        videos = videos.filter {
                            it.site.equals("YouTube", ignoreCase = true) && it.key.isNotBlank()
                        }
                    )
                }
                .onFailure { throwable ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = throwable.message
                    )
                }
        }
    }
}

data class MobileVideosUiState(
    val isLoading: Boolean = true,
    val videos: List<Video> = emptyList(),
    val error: String? = null
)

@Composable
fun MobileVideosScreen(
    mediaId: Int,
    isTv: Boolean,
    title: String,
    onBackClick: () -> Unit,
    onVideoClick: (Video) -> Unit,
    viewModel: MobileVideosViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val handleBackClick = rememberPhoneInterstitialBackClick(onBackClick)

    BackHandler(onBack = handleBackClick)

    LaunchedEffect(mediaId, isTv) {
        viewModel.loadVideos(mediaId, isTv)
    }

    val videosByType = remember(uiState.videos) {
        uiState.videos.groupBy { video -> video.type.ifBlank { "Other" } }
    }
    val availableTypes = remember(videosByType) {
        val knownTypes = mobilePreferredVideoTypes.filter { type ->
            videosByType.keys.any { it.equals(type, ignoreCase = true) }
        }
        val extraTypes = videosByType.keys
            .filterNot { type ->
                mobilePreferredVideoTypes.any { it.equals(type, ignoreCase = true) }
            }
            .sorted()
        knownTypes + extraTypes
    }
    var selectedType by remember(availableTypes) {
        mutableStateOf(availableTypes.firstOrNull().orEmpty())
    }
    val selectedVideos = videosByType.entries
        .firstOrNull { it.key.equals(selectedType, ignoreCase = true) }
        ?.value
        .orEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MobileColors.Background)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            MobileSubHeader(
                title = stringResource(R.string.moviedetail_screen_videos),
                subtitle = title,
                onBack = handleBackClick
            )
            val chipsScrollState = rememberScrollState()
            if (availableTypes.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(chipsScrollState)
                        .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    availableTypes.forEach { type ->
                        val count = videosByType.entries
                            .firstOrNull { it.key.equals(type, ignoreCase = true) }
                            ?.value
                            ?.size
                            ?: 0
                        MobileChip(
                            text = if (count > 0) "$type · $count" else type,
                            selected = type == selectedType,
                            onClick = { selectedType = type }
                        )
                    }
                }
            }
            MobileHeaderDivider()
            Spacer(modifier = Modifier.height(14.dp))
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
                        Text(
                            text = uiState.error.orEmpty(),
                            color = MobileColors.Text,
                            fontSize = 14.sp
                        )
                    }
                }

                uiState.videos.isEmpty() -> {
                    MobileNote(text = stringResource(R.string.mobilevideos_screen_no_videos_found))
                }

                selectedVideos.isEmpty() -> {
                    MobileNote(
                        text = stringResource(R.string.movies2_no_videos_in_tab, selectedType.lowercase())
                    )
                }

                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        itemsIndexed(selectedVideos) { index, video ->
                            VideoRow(
                                video = video,
                                featured = index == 0,
                                type = selectedType,
                                onClick = { onVideoClick(video) }
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Featured first video is a full-width card, the rest keep the 132dp thumbnail. */
@Composable
private fun VideoRow(
    video: Video,
    featured: Boolean,
    type: String,
    onClick: () -> Unit
) {
    val thumbnail = "https://img.youtube.com/vi/${video.key}/hqdefault.jpg"
    val container = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp)

    if (featured) {
        Column(
            modifier = container
                .clip(RoundedCornerShape(18.dp))
                .background(MobileColors.Surface1)
                .clickable(onClick = onClick)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(Brush.linearGradient(listOf(Color(0xFF5A1018), Color(0xFF16213C))))
            ) {
                AsyncImage(
                    model = thumbnail,
                    contentDescription = video.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(58.dp)
                        .clip(CircleShape)
                        .background(MobileColors.Red),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "▶", color = Color.White, fontSize = 20.sp)
                }
            }
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                Text(
                    text = video.name,
                    color = MobileColors.Text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(text = type, color = MobileColors.Muted, fontSize = 12.sp)
            }
        }
    } else {
        Row(
            modifier = container
                .clip(RoundedCornerShape(18.dp))
                .background(MobileColors.Surface1)
                .clickable(onClick = onClick)
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(132.dp)
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF5A1018), Color(0xFF16213C)))),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = thumbnail,
                    contentDescription = video.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(MobileColors.Red),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "▶", color = Color.White, fontSize = 13.sp)
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = video.name,
                    color = MobileColors.Text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(text = type, color = MobileColors.Muted, fontSize = 12.sp)
            }
        }
    }
}
