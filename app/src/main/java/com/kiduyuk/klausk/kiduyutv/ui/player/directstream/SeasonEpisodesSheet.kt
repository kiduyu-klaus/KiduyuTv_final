package com.kiduyuk.klausk.kiduyutv.ui.player.directstream

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.kiduyuk.klausk.kiduyutv.R
import com.kiduyuk.klausk.kiduyutv.data.api.TmdbApiService
import com.kiduyuk.klausk.kiduyutv.data.model.Episode
import com.kiduyuk.klausk.kiduyutv.ui.theme.PrimaryRed
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.roundToInt

private val SheetSurface = Color(0xFF1C1B1E)
private val SheetDivider = Color(0xFF2C2B30)
private val SheetHandleGrey = Color(0xFF706E76)
private val SeasonChipOutline = Color(0xFF4A494E)
private val SeasonChipLabel = Color(0xFFAAA8AF)
private val EpisodeRowCurrent = Color(0xFF363539)
private val EpisodeTitleCurrent = Color(0xFFE0183A)
private val EpisodeMetaGrey = Color(0xFF77757C)
private val EpisodeDescriptionGrey = Color(0xFFA5A3AA)
private val ThumbnailPlaceholder = Color(0xFF111111)
private val SheetScrim = Color(0x66000000)
private val BadgeScrim = Color(0xAA000000)

/** Drag distance that always closes the sheet, in dp. */
private const val DISMISS_DISTANCE_DP = 133f

/** Shorter drags close only when they were also fast, like the mock. */
private const val FLUSH_DISTANCE_DP = 33f
private const val FLUSH_VELOCITY_DP = 900f

/**
 * Seasons and episodes sheet from `series-player.html`: the season chips scroll
 * sideways, the episodes run below a divider, and the current episode is picked
 * out by a filled row and a red title.
 *
 * Dragging the handle, or pulling the list down while it sits at the top, moves
 * the sheet; a short drag springs back and anything past [DISMISS_DISTANCE_DP]
 * closes it. The sheet slides in from the bottom edge.
 */
@Composable
internal fun SeasonEpisodesSheet(
    seasons: List<Int>,
    selectedSeason: Int,
    episodes: List<Episode>,
    currentSeason: Int?,
    currentEpisode: Int?,
    isLoading: Boolean,
    hasError: Boolean,
    onSelectSeason: (Int) -> Unit,
    onSelectEpisode: (Episode) -> Unit,
    onPlayFromStart: (Episode) -> Unit,
    onTryAnotherServer: () -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    val density = LocalDensity.current
    val screenHeightDp = LocalConfiguration.current.screenHeightDp
    val sheetHeightPx = with(density) { screenHeightDp.dp.toPx() }
    val dismissPx = with(density) { DISMISS_DISTANCE_DP.dp.toPx() }
    val flushPx = with(density) { FLUSH_DISTANCE_DP.dp.toPx() }
    val flushVelocity = with(density) { FLUSH_VELOCITY_DP.dp.toPx() }
    val offsetY = remember { Animatable(sheetHeightPx) }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    suspend fun slideOut() {
        offsetY.animateTo(sheetHeightPx, tween(220))
        onDismiss()
    }

    suspend fun settle(velocity: Float) {
        val dismiss = offsetY.value > dismissPx ||
            (offsetY.value > flushPx && velocity > flushVelocity)
        if (dismiss) slideOut() else offsetY.animateTo(0f, tween(180))
    }

    LaunchedEffect(Unit) {
        offsetY.animateTo(0f, tween(220))
    }

    // Land on the episode that is playing, the way the mock opens on it.
    LaunchedEffect(episodes, selectedSeason, currentEpisode) {
        if (episodes.isEmpty() || currentSeason == null || currentEpisode == null) return@LaunchedEffect
        if (selectedSeason != currentSeason) return@LaunchedEffect
        val index = episodes.indexOfFirst { it.episodeNumber == currentEpisode }
        if (index >= 0) listState.scrollToItem(index)
    }

    val handleDrag = rememberDraggableState { delta ->
        scope.launch { offsetY.snapTo((offsetY.value + delta).coerceAtLeast(0f)) }
    }

    // Downward scroll the episode list cannot use means it is at the top, which
    // is exactly when a pull should start moving the sheet.
    val listDrag = object : NestedScrollConnection {
        override fun onPostScroll(
            consumed: Offset,
            available: Offset,
            source: NestedScrollSource
        ): Offset {
            if (source != NestedScrollSource.UserInput || available.y <= 0f) return Offset.Zero
            scope.launch { offsetY.snapTo((offsetY.value + available.y).coerceAtLeast(0f)) }
            return Offset(0f, available.y)
        }

        override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
            if (offsetY.value > 0f) settle(available.y)
            return Velocity.Zero
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(SheetScrim)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { scope.launch { slideOut() } }
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxSize()
                .padding(top = 36.dp)
                .offset { IntOffset(0, offsetY.value.roundToInt()) }
                .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                .background(SheetSurface)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(30.dp)
                    .draggable(
                        state = handleDrag,
                        orientation = Orientation.Vertical,
                        onDragStopped = { velocity -> settle(velocity) }
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { scope.launch { slideOut() } }
                    )
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(top = 14.dp)
                        .width(40.dp)
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(SheetHandleGrey)
                )
            }
            SeasonChips(
                seasons = seasons,
                selectedSeason = selectedSeason,
                onSelectSeason = onSelectSeason
            )
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(SheetDivider)
            )
            Spacer(Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .nestedScroll(listDrag)
            ) {
                when {
                    isLoading -> SheetMessage {
                        CircularProgressIndicator(color = PrimaryRed, strokeWidth = 3.dp)
                    }
                    hasError -> SheetMessage {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = stringResource(R.string.season_episodes_error),
                                color = EpisodeDescriptionGrey,
                                fontSize = 14.sp
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = stringResource(R.string.no_streams_retry),
                                color = PrimaryRed,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(18.dp))
                                    .border(1.dp, PrimaryRed, RoundedCornerShape(18.dp))
                                    .clickable(onClick = onRetry)
                                    .padding(horizontal = 18.dp, vertical = 8.dp)
                            )
                        }
                    }
                    episodes.isEmpty() -> SheetMessage {
                        Text(
                            text = stringResource(
                                R.string.season_episodes_empty,
                                selectedSeason
                            ),
                            color = EpisodeDescriptionGrey,
                            fontSize = 14.sp
                        )
                    }
                    else -> LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 12.dp)
                    ) {
                        itemsIndexed(episodes, key = { _, episode -> episode.id }) { _, episode ->
                            val isCurrent = episode.seasonNumber == currentSeason &&
                                episode.episodeNumber == currentEpisode
                            EpisodeRow(
                                episode = episode,
                                isCurrent = isCurrent,
                                onSelect = { onSelectEpisode(episode) },
                                onPlayFromStart = { onPlayFromStart(episode) },
                                onTryAnotherServer = onTryAnotherServer
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SeasonChips(
    seasons: List<Int>,
    selectedSeason: Int,
    onSelectSeason: (Int) -> Unit
) {
    val chipState = rememberLazyListState()
    // Shows with a dozen seasons would otherwise open with the current chip
    // scrolled off to the right.
    LaunchedEffect(seasons, selectedSeason) {
        val index = seasons.indexOf(selectedSeason)
        if (index >= 0) chipState.animateScrollToItem(index)
    }
    LazyRow(
        state = chipState,
        modifier = Modifier
            .fillMaxWidth()
            .height(35.dp),
        contentPadding = PaddingValues(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        items(seasons, key = { it }) { number ->
            val selected = number == selectedSeason
            Box(
                modifier = Modifier
                    .width(90.dp)
                    .height(35.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (selected) PrimaryRed else Color.Transparent)
                    .border(
                        width = 1.dp,
                        color = if (selected) PrimaryRed else SeasonChipOutline,
                        shape = RoundedCornerShape(18.dp)
                    )
                    .clickable { onSelectSeason(number) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.season_number, number),
                    color = if (selected) Color.White else SeasonChipLabel,
                    fontSize = 13.7.sp,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun SheetMessage(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun EpisodeRow(
    episode: Episode,
    isCurrent: Boolean,
    onSelect: () -> Unit,
    onPlayFromStart: () -> Unit,
    onTryAnotherServer: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(146.7.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (isCurrent) EpisodeRowCurrent else Color.Transparent)
            .clickable(onClick = onSelect)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 14.dp, top = 14.dp, end = 16.dp, bottom = 14.dp)
        ) {
            EpisodeThumbnail(episode)
            Spacer(Modifier.width(14.3.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = episode.name,
                    color = if (isCurrent) EpisodeTitleCurrent else Color.White,
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = episodeMeta(episode),
                    color = EpisodeMetaGrey,
                    fontSize = 11.7.sp,
                    lineHeight = 17.3.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 1.dp)
                )
                if (!episode.overview.isNullOrBlank()) {
                    Text(
                        text = episode.overview,
                        color = EpisodeDescriptionGrey,
                        fontSize = 12.7.sp,
                        lineHeight = 18.3.sp,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 5.dp)
                    )
                }
            }
            Box {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = stringResource(R.string.season_episodes_actions),
                    tint = EpisodeMetaGrey,
                    modifier = Modifier
                        .size(20.dp)
                        .clickable { menuOpen = true }
                )
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.season_episodes_play_from_start)) },
                        onClick = {
                            menuOpen = false
                            onPlayFromStart()
                        }
                    )
                    if (isCurrent) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.season_episodes_try_other_server)) },
                            onClick = {
                                menuOpen = false
                                onTryAnotherServer()
                            }
                        )
                    }
                }
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
                .height(1.dp)
                .background(SheetDivider)
        )
    }
}

@Composable
private fun EpisodeThumbnail(episode: Episode) {
    Box(
        modifier = Modifier
            .width(112.dp)
            .height(63.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(ThumbnailPlaceholder)
    ) {
        if (!episode.stillPath.isNullOrBlank()) {
            AsyncImage(
                model = "${TmdbApiService.IMAGE_BASE_URL}${TmdbApiService.STILL_SIZE}${episode.stillPath}",
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(4.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(BadgeScrim)
                .padding(horizontal = 6.dp, vertical = 1.dp)
        ) {
            Text(
                text = stringResource(R.string.season_episodes_episode_badge, episode.episodeNumber),
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun episodeMeta(episode: Episode): String {
    val date = formatAirDate(episode.airDate)
    val runtime = episode.runtime ?: 0
    val minutes = if (runtime > 0) {
        stringResource(R.string.season_episodes_minutes, runtime)
    } else {
        null
    }
    return when {
        date != null && minutes != null ->
            stringResource(R.string.season_episodes_meta, date, minutes)
        date != null -> date
        minutes != null -> minutes
        else -> ""
    }
}

/** "15 Jul 2016": TMDB sends `yyyy-MM-dd`, the sheet shows it the day-first way. */
private fun formatAirDate(raw: String?): String? {
    if (raw.isNullOrBlank()) return null
    val parsed = runCatching {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(raw)
    }.getOrNull() ?: return null
    return SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(parsed)
}
