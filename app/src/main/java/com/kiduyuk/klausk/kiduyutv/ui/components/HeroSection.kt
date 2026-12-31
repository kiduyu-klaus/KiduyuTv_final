package com.kiduyuk.klausk.kiduyutv.ui.components

import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.kiduyuk.klausk.kiduyutv.R
import com.kiduyuk.klausk.kiduyutv.data.api.TmdbApiService
import com.kiduyuk.klausk.kiduyutv.data.model.Movie
import com.kiduyuk.klausk.kiduyutv.data.model.TvShow
import com.kiduyuk.klausk.kiduyutv.ui.theme.BackgroundDark
import com.kiduyuk.klausk.kiduyutv.ui.theme.DarkRed
import com.kiduyuk.klausk.kiduyutv.ui.theme.PrimaryRed
import com.kiduyuk.klausk.kiduyutv.ui.theme.TextPrimary
import com.kiduyuk.klausk.kiduyutv.ui.theme.TextSecondary
import kotlinx.coroutines.delay

data class HeroCarouselItem(
    val id: Int,
    val title: String,
    val overview: String,
    val posterPath: String?,
    val backdropPath: String?,
    val voteAverage: Double,
    val year: String,
    val isTv: Boolean
)

fun buildHeroCarouselItems(
    movies: List<Movie>,
    tvShows: List<TvShow>,
    maxItems: Int = 10
): List<HeroCarouselItem> {
    return (movies.map { movie ->
        HeroCarouselItem(
            id = movie.id,
            title = movie.title.orEmpty(),
            overview = movie.overview.orEmpty(),
            posterPath = movie.posterPath,
            backdropPath = movie.backdropPath,
            voteAverage = movie.voteAverage,
            year = movie.releaseDate?.take(4).orEmpty(),
            isTv = false
        )
    } + tvShows.map { tvShow ->
        HeroCarouselItem(
            id = tvShow.id,
            title = tvShow.name.orEmpty(),
            overview = tvShow.overview.orEmpty(),
            posterPath = tvShow.posterPath,
            backdropPath = tvShow.backdropPath,
            voteAverage = tvShow.voteAverage,
            year = tvShow.firstAirDate?.take(4).orEmpty(),
            isTv = true
        )
    }).filter { it.title.isNotBlank() }
        .distinctBy { it.isTv to it.id }
        .take(maxItems)
}

@Composable
fun HeroSection(
    movie: Movie?,
    tvShow: TvShow?,
    modifier: Modifier = Modifier,
    carouselItems: List<HeroCarouselItem> = emptyList(),
    onInfoClick: (HeroCarouselItem) -> Unit = {},
    onPlayClick: (HeroCarouselItem) -> Unit = {}
) {
    val configuration = LocalConfiguration.current
    val heroHeight = (configuration.screenHeightDp * 0.55f).dp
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
                delay(6_000)
                currentIndex = (currentIndex + 1) % items.size
            }
        }
    }
    val currentItem = items.getOrNull(currentIndex) ?: fallbackItem ?: return
    val backdropPath = currentItem.backdropPath ?: currentItem.posterPath
    val backdropUrl = backdropPath?.let {
        "${TmdbApiService.IMAGE_BASE_URL}${TmdbApiService.BACKDROP_SIZE}$it"
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp)
            .height(heroHeight)
            .clip(RoundedCornerShape(28.dp))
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
            .focusable()
            .onPreviewKeyEvent { event ->
                if (items.size < 2 || event.type != androidx.compose.ui.input.key.KeyEventType.KeyDown) {
                    false
                } else when (event.key) {
                    androidx.compose.ui.input.key.Key.DirectionLeft -> {
                        currentIndex = (currentIndex - 1 + items.size) % items.size
                        true
                    }
                    androidx.compose.ui.input.key.Key.DirectionRight -> {
                        currentIndex = (currentIndex + 1) % items.size
                        true
                    }
                    else -> false
                }
            },
        colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = BackgroundDark),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        shape = RoundedCornerShape(28.dp)
    ) {

        Box(modifier = Modifier.fillMaxSize()) {

        // 🔹 Background Image (safe for preview)
        if (!backdropPath.isNullOrEmpty()) {
            AsyncImage(
                model = backdropUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(10.dp),
                onError = { Log.w("HeroSection", "Unable to load hero image for ${currentItem.title}") }
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.DarkGray)
            )
        }

        // 🔹 Gradient overlay
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            BackgroundDark.copy(alpha = 0.5f),
                            BackgroundDark
                        )
                    )
                )
        )

        // 🔹 Content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.Bottom,
            horizontalAlignment = Alignment.Start
        ) {

            Surface(
                color = DarkRed.copy(alpha = 0.92f),
                contentColor = TextPrimary,
                shape = RoundedCornerShape(50)
            ) {
                Text(
                    text = if (currentItem.isTv) "TV SHOW" else "MOVIE",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = currentItem.title,
                style = MaterialTheme.typography.displaySmall,
                color = TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("★ ${String.format("%.1f", currentItem.voteAverage)}", color = TextPrimary, style = MaterialTheme.typography.labelLarge)
                if (currentItem.year.isNotBlank()) {
                    Text("•", color = TextPrimary.copy(alpha = 0.7f))
                    Text(currentItem.year, color = TextPrimary, style = MaterialTheme.typography.labelLarge)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = currentItem.overview,
                color = TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 600.dp),
                style = MaterialTheme.typography.bodyLarge
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                // Play button — add focus
                val playInteraction = remember { MutableInteractionSource() }
                val playFocused by playInteraction.collectIsFocusedAsState()

                Button(
                    onClick = { onPlayClick(currentItem) },
                    interactionSource = playInteraction,
                    modifier = Modifier.widthIn(min = 132.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (playFocused) DarkRed else PrimaryRed
                    ),
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp)
                ) {
                    Icon(Icons.Default.PlayArrow, null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.episodeoverview_screen_play), style = MaterialTheme.typography.labelLarge)
                }

                // Info button — add focus
                val infoInteraction = remember { MutableInteractionSource() }
                val infoFocused by infoInteraction.collectIsFocusedAsState()

                OutlinedButton(
                    onClick = { onInfoClick(currentItem) },
                    interactionSource = infoInteraction,
                    modifier = Modifier.widthIn(min = 132.dp),
                    border = BorderStroke(1.dp, if (infoFocused) PrimaryRed else TextPrimary.copy(alpha = 0.72f)),
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (infoFocused) PrimaryRed.copy(alpha = 0.18f) else Color.Transparent,
                        contentColor = TextPrimary
                    )
                ) {
                    Icon(Icons.Default.Info, null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.hero_section_more_info), style = MaterialTheme.typography.labelLarge)
                }
            }

            if (items.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 18.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    items.forEachIndexed { index, _ ->
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .width(if (index == currentIndex) 28.dp else 8.dp)
                                .height(8.dp)
                                .background(
                                    if (index == currentIndex) PrimaryRed else TextPrimary.copy(alpha = 0.55f),
                                    RoundedCornerShape(50)
                                )
                        )
                    }
                }
            }
        }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF000000)
@Composable
fun HeroSectionMoviePreview() {
    val sampleMovie = Movie(
        id = 1,
        title = "Lucky Luke",
        overview = "Lucky Luke, the lone gunslinger, must team up with Louise, a fearless young woman searching for her missing mother. Together, they face the dangers of the Wild West, ally with old enemies like the Daltons or Billy the Kid - and learn to trust each other.",
        posterPath = "/path/to/poster.jpg",
        backdropPath = "/path/to/backdrop.jpg",
        voteAverage = 6.7,
        releaseDate = "2026-01-01",
        genreIds = listOf(28, 35, 80),
        popularity = 100.0
    )
    HeroSection(movie = sampleMovie, tvShow = null)
}

@Preview(showBackground = true, backgroundColor = 0xFF000000)
@Composable
fun HeroSectionTvShowPreview() {
    val sampleTvShow = TvShow(
        id = 2,
        name = "The Mandalorian",
        overview = "The travels of a lone bounty hunter in the outer reaches of the galaxy, far from the authority of the New Republic.",
        posterPath = "/path/to/poster.jpg",
        backdropPath = "/path/to/backdrop.jpg",
        voteAverage = 8.5,
        firstAirDate = "2019-11-12",
        genreIds = listOf(10765, 10759),
        popularity = 200.0
    )
    HeroSection(movie = null, tvShow = sampleTvShow)
}
