package com.kiduyuk.klausk.kiduyutv.ui.player.directstream

import android.content.res.Configuration
import android.util.TypedValue
import android.view.View
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Monitor
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.ui.PlayerView
import com.kiduyuk.klausk.kiduyutv.R
import com.kiduyuk.klausk.kiduyutv.data.model.Episode
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.model.StreamItem
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.playback.PlayerEngine
import com.kiduyuk.klausk.kiduyutv.ui.theme.PrimaryRed
import kotlinx.coroutines.delay

/** Surface colours taken from the player mock. */
private val PlayerSurfaceDark = Color(0xFF161618)
private val PlayerMutedText = Color(0xFFD5D5D8)
private val PlayerTrackGrey = Color(0xFF444444)
private val PlayerTimeGrey = Color(0xFFAAAAAA)
private val PlayerChipSurface = Color(0xFF333333)
private val PlayerPillOutline = Color(0xFF666666)

/** One row of the server sheet. */
internal data class PlayerServerOption(
    val name: String,
    val label: String,
    /** The small grey line: `"Fast & reliable • ready in 721 ms"`. */
    val detail: String,
    val isCurrent: Boolean
)

/** Everything the player chrome can ask the activity to do. */
internal data class MobilePlayerActions(
    val onBack: () -> Unit,
    val onTogglePlayback: () -> Unit,
    val onSeekBack10: () -> Unit,
    val onSeekForward10: () -> Unit,
    val onSeekTo: (Long) -> Unit,
    val onToggleChrome: () -> Unit,
    val onLock: () -> Unit,
    val onUnlock: () -> Unit,
    val onLockHoldStart: () -> Unit,
    val onLockHoldCancel: () -> Unit,
    val onChooseServer: () -> Unit,
    val onSelectServer: (PlayerServerOption) -> Unit,
    val onShowStreams: () -> Unit,
    val onRotate: () -> Unit,
    val onResize: () -> Unit,
    val onShowEpisodes: () -> Unit,
    val onSelectSeason: (Int) -> Unit,
    val onSelectEpisode: (Episode) -> Unit,
    val onPlayFromStart: (Episode) -> Unit,
    val onRetryEpisodes: () -> Unit,
    val onAudio: () -> Unit,
    val onSubtitles: () -> Unit,
    val onQuality: () -> Unit,
    val onBrightness: () -> Unit,
    val onSpeed: () -> Unit,
    val onRetryServer: () -> Unit,
    val onDismissDialog: () -> Unit,
    val onSelectStream: (StreamItem) -> Unit,
    val onSearchOnlineSubtitles: () -> Unit,
    val onSelectSubtitleChoice: (MobileDirectStreamActivity.MobileSubtitleChoice) -> Unit,
    val onBrightnessChange: (Float) -> Unit,
    val onUseSystemBrightness: () -> Unit
)

@OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
internal fun MobilePlayerScreen(
    state: MobileDirectStreamActivity.MobilePlayerState,
    engine: PlayerEngine,
    resizeMode: Int,
    streams: List<StreamItem>,
    activeStream: StreamItem?,
    serverOptions: List<PlayerServerOption>,
    lockHoldProgress: () -> Float,
    actions: MobilePlayerActions
) {
    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        // Captions are part of the picture, so they follow the lock as well.
        PlayerSurface(
            engine = engine,
            resizeMode = resizeMode,
            hideSubtitles = state.isLocked
        )

        if (state.isLoading && !state.isLocked) {
            LoadingScreen(
                message = state.loadingMessage,
                onBack = actions.onBack,
                onTryDifferentServer = actions.onRetryServer
            )
        } else {
            if (!state.isLocked) {
                // Tapping the picture toggles the chrome, like the mock's
                // video button. It stays in place while the chrome is
                // hidden, otherwise a hidden chrome could never come back.
                // The chrome is drawn after this layer, so its own controls
                // still receive their taps first.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = actions.onToggleChrome
                        )
                )
            }
            if (state.isChromeVisible && !state.isLocked) {
                PlayerChrome(
                    state = state,
                    engine = engine,
                    qualityLabel = qualityLabel(activeStream),
                    streamCount = streams.size,
                    actions = actions
                )
            }
            // One buffering indicator at a time: the transport row owns it
            // while the chrome is up, this one covers a bare picture.
            if (state.isBuffering && !state.isLocked && !state.isChromeVisible) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    PlayerSpinner(
                        modifier = Modifier.size(38.dp),
                        color = PrimaryRed,
                        strokeWidth = 4.dp
                    )
                }
            }
            if (state.isLocked) {
                LockedOverlay(
                    progress = lockHoldProgress,
                    onHoldStart = actions.onLockHoldStart,
                    onHoldCancel = actions.onLockHoldCancel,
                    onUnlock = actions.onUnlock
                )
            }
        }
        if (!state.isLocked) {
            PlayerDialogHost(
                state = state,
                engine = engine,
                streams = streams,
                activeStream = activeStream,
                serverOptions = serverOptions,
                actions = actions
            )
        }
    }
}

@OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
private fun PlayerSurface(engine: PlayerEngine, resizeMode: Int, hideSubtitles: Boolean) {
    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { context ->
            PlayerView(context).apply {
                useController = false
                this.resizeMode = resizeMode
                player = engine.player
                setBackgroundColor(android.graphics.Color.BLACK)
                subtitleView?.setFixedTextSize(TypedValue.COMPLEX_UNIT_SP, 19f)
                // 0.24 parked cues a quarter of the way up the picture, which
                // read as mid-screen on a phone; keep them just above the
                // transport bar.
                subtitleView?.setBottomPaddingFraction(0.08f)
            }
        },
        update = { view ->
            view.resizeMode = resizeMode
            view.player = engine.player
            view.subtitleView?.visibility = if (hideSubtitles) View.INVISIBLE else View.VISIBLE
        }
    )
}

@Composable
private fun PlayerChrome(
    state: MobileDirectStreamActivity.MobilePlayerState,
    engine: PlayerEngine,
    qualityLabel: String,
    streamCount: Int,
    actions: MobilePlayerActions
) {
    val isLandscape =
        LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    Column(modifier = Modifier.fillMaxSize()) {
        PlayerTopBar(
            serverName = state.serverName,
            streamCount = streamCount,
            season = state.seasonNumber,
            episode = state.episodeNumber,
            actions = actions
        )
        Spacer(Modifier.weight(1f))
        TransportRow(
            isPlaying = state.isPlaying,
            isBuffering = state.isBuffering,
            actions = actions
        )
        Spacer(Modifier.weight(1f))
        PlayerBottomControls(
            engine = engine,
            speed = state.playbackSpeed,
            qualityLabel = qualityLabel,
            isLandscape = isLandscape,
            actions = actions
        )
    }
}

/**
 * Top bar from the mock: back, server, streams with its count, the season and
 * episode the player is on, then rotate, lock and resize. The episodes pill is
 * only there for episodic media, so films keep the shorter row.
 *
 * The mock's numbers add up to 357 of its 360dp width, so the server pill takes
 * whatever the fixed pills and icons leave instead of a hard width. Long
 * provider names ellipsize rather than pushing the icons off the edge.
 */
@Composable
private fun PlayerTopBar(
    serverName: String,
    streamCount: Int,
    season: Int?,
    episode: Int?,
    actions: MobilePlayerActions
) {
    val backSize = 32.dp
    val iconSize = 30.dp
    val showStreams = streamCount > 0
    val showEpisodes = season != null && episode != null
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val reserved = HorizontalPadding * 2 +
            backSize + 10.dp +
            (if (showStreams) StreamsPillWidth + 6.dp else 0.dp) +
            (if (showEpisodes) EpisodesPillMinWidth + 4.dp else 0.dp) +
            6.dp + iconSize * 3
        val serverMax = (maxWidth - reserved).coerceAtLeast(48.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = HorizontalPadding, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ChromeIcon(Icons.AutoMirrored.Filled.ArrowBack, "Back", actions.onBack, boxSize = backSize)
            Spacer(Modifier.width(10.dp))
            ServerPill(
                name = serverName,
                onClick = actions.onChooseServer,
                modifier = Modifier.widthIn(min = 48.dp, max = serverMax)
            )
            if (showStreams) {
                Spacer(Modifier.width(6.dp))
                StreamsPill(count = streamCount, onClick = actions.onShowStreams)
            }
            if (showEpisodes && season != null && episode != null) {
                Spacer(Modifier.width(4.dp))
                EpisodesPill(season = season, episode = episode, onClick = actions.onShowEpisodes)
            }
            Spacer(Modifier.weight(1f))
            ChromeIcon(Icons.Default.ScreenRotation, "Rotate", actions.onRotate, boxSize = iconSize, iconSize = 17.dp)
            ChromeIcon(Icons.Default.Lock, "Lock controls", actions.onLock, boxSize = iconSize, iconSize = 17.dp)
            ChromeIcon(Icons.Default.Fullscreen, "Change resize mode", actions.onResize, boxSize = iconSize, iconSize = 17.dp)
        }
    }
}

private val HorizontalPadding = 8.dp
private val StreamsPillWidth = 50.dp
private val EpisodesPillMinWidth = 62.dp

/** The file list behind the playing source, with the count the mock shows. */
@Composable
private fun StreamsPill(count: Int, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .height(36.dp)
            .widthIn(min = StreamsPillWidth)
            .clip(RoundedCornerShape(18.dp))
            .background(PlayerChipSurface)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.FormatListBulleted,
            contentDescription = stringResource(R.string.mobileplayer_screen_show_all_streams),
            tint = Color.White,
            modifier = Modifier.size(15.dp)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = count.toString(),
            color = Color.White,
            fontSize = 13.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun ServerPill(name: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(18.dp))
            .border(1.dp, PlayerPillOutline, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = name.ifBlank { "Server" },
            color = Color.White,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** "S1 • E2": where the player is, and the way into the season sheet. */
@Composable
private fun EpisodesPill(season: Int, episode: Int, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .height(36.dp)
            .widthIn(min = EpisodesPillMinWidth)
            .clip(RoundedCornerShape(18.dp))
            .border(1.dp, PlayerPillOutline, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = stringResource(
                R.string.mobileplayer_screen_season_episode_pill,
                season,
                episode
            ),
            color = Color.White,
            fontSize = 13.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun TransportRow(
    isPlaying: Boolean,
    isBuffering: Boolean,
    actions: MobilePlayerActions
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        ChromeIcon(
            icon = Icons.Default.Replay10,
            label = stringResource(R.string.mobileplayer_screen_back_10_seconds),
            onClick = actions.onSeekBack10,
            boxSize = 44.dp,
            iconSize = 30.dp
        )
        Spacer(Modifier.width(46.dp))
        if (isBuffering) {
            // A play button while the source fills its buffer invites a tap that
            // does nothing, so the slot reports the wait instead.
            Box(
                modifier = Modifier.size(52.dp),
                contentAlignment = Alignment.Center
            ) {
                PlayerSpinner(
                    modifier = Modifier.size(30.dp),
                    color = PrimaryRed,
                    strokeWidth = 3.dp
                )
            }
        } else {
            ChromeIcon(
                icon = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                label = if (isPlaying) "Pause" else "Play",
                onClick = actions.onTogglePlayback,
                boxSize = 52.dp,
                iconSize = 34.dp
            )
        }
        Spacer(Modifier.width(46.dp))
        ChromeIcon(
            icon = Icons.Default.Forward10,
            label = stringResource(R.string.mobileplayer_screen_forward_10_seconds),
            onClick = actions.onSeekForward10,
            boxSize = 44.dp,
            iconSize = 30.dp
        )
    }
}

@Composable
private fun PlayerBottomControls(
    engine: PlayerEngine,
    speed: Float,
    qualityLabel: String,
    isLandscape: Boolean,
    actions: MobilePlayerActions
) {
    var positionMs by remember { mutableStateOf(0L) }
    var durationMs by remember { mutableStateOf(0L) }
    var dragging by remember { mutableStateOf(false) }
    var dragPositionMs by remember { mutableStateOf(0L) }

    LaunchedEffect(engine) {
        while (true) {
            val player = engine.player
            val duration = player.duration
            durationMs = if (duration != C.TIME_UNSET && duration > 0L) duration else 0L
            if (!dragging) positionMs = player.currentPosition.coerceAtLeast(0L)
            delay(400)
        }
    }

    val displayPositionMs = if (dragging) dragPositionMs else positionMs

    val tracks = engine.currentTracks()
    val videoHeight = remember(tracks) {
        selectedFormat(tracks, C.TRACK_TYPE_VIDEO)?.height?.takeIf { it > 0 }
    }
    val qualityText = remember(qualityLabel, videoHeight) {
        if ((qualityLabel.isBlank() || qualityLabel.equals("Auto", ignoreCase = true)) &&
            videoHeight != null
        ) {
            "Auto · ${videoHeight}p"
        } else {
            qualityLabel.ifBlank { "Auto" }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .padding(bottom = 18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = if (isLandscape) Arrangement.Start else Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isLandscape) {
                // Mock layout: the four controls sit together on the left and
                // the speed chip is pushed to the far right.
                LabeledControl(Icons.Default.ClosedCaption, "Subtitles", actions.onSubtitles)
                Spacer(Modifier.width(22.dp))
                LabeledControl(Icons.Default.VolumeUp, "Audio", actions.onAudio)
                Spacer(Modifier.width(22.dp))
                LabeledControl(Icons.Default.Monitor, qualityText, actions.onQuality)
                Spacer(Modifier.width(22.dp))
                LabeledControl(Icons.Default.Brightness6, "Brightness", actions.onBrightness)
                Spacer(Modifier.weight(1f))
                SpeedControl(speed = speed, onClick = actions.onSpeed)
            } else {
                LabeledControl(Icons.Default.ClosedCaption, "Subtitles", actions.onSubtitles)
                ChromeIcon(Icons.Default.VolumeUp, "Audio track", actions.onAudio, boxSize = 34.dp)
                LabeledControl(Icons.Default.Monitor, qualityText, actions.onQuality)
                ChromeIcon(Icons.Default.Brightness6, "Brightness", actions.onBrightness, boxSize = 34.dp)
                SpeedControl(speed = speed, onClick = actions.onSpeed)
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(formatPlayerTime(displayPositionMs), color = Color.White, fontSize = 12.sp)
            Text(formatPlayerTime(durationMs), color = PlayerTimeGrey, fontSize = 12.sp)
        }
        Spacer(Modifier.height(4.dp))
        PlayerSeekBar(
            positionMs = displayPositionMs,
            durationMs = durationMs,
            onScrubStart = {
                dragging = true
                dragPositionMs = positionMs
            },
            onScrub = { dragPositionMs = it },
            onScrubEnd = {
                dragging = false
                actions.onSeekTo(dragPositionMs)
            }
        )
    }
}

@Composable
private fun PlayerSeekBar(
    positionMs: Long,
    durationMs: Long,
    onScrubStart: () -> Unit,
    onScrub: (Long) -> Unit,
    onScrubEnd: () -> Unit
) {
    val progress = if (durationMs > 0L) {
        (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(28.dp)
            .pointerInput(durationMs) {
                if (durationMs <= 0L) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val width = size.width.toFloat().coerceAtLeast(1f)
                    onScrubStart()
                    onScrub((down.position.x / width * durationMs).toLong().coerceIn(0L, durationMs))
                    var pressed = true
                    while (pressed) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null) {
                            pressed = false
                        } else if (change.pressed) {
                            onScrub(
                                (change.position.x / width * durationMs).toLong()
                                    .coerceIn(0L, durationMs)
                            )
                            change.consume()
                        } else {
                            pressed = false
                        }
                    }
                    onScrubEnd()
                }
            }
    ) {
        val centerY = size.height / 2f
        val trackHeight = 4.dp.toPx()
        val corner = CornerRadius(trackHeight / 2f)
        drawRoundRect(
            color = PlayerTrackGrey,
            topLeft = Offset(0f, centerY - trackHeight / 2f),
            size = Size(size.width, trackHeight),
            cornerRadius = corner
        )
        drawRoundRect(
            color = PrimaryRed,
            topLeft = Offset(0f, centerY - trackHeight / 2f),
            size = Size(size.width * progress, trackHeight),
            cornerRadius = corner
        )
        val thumbCenter = Offset(size.width * progress, centerY)
        drawCircle(color = Color.White, radius = 8.dp.toPx(), center = thumbCenter)
        drawCircle(color = PrimaryRed, radius = 5.5.dp.toPx(), center = thumbCenter)
    }
}

@Composable
private fun ChromeIcon(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    boxSize: Dp = 32.dp,
    iconSize: Dp = 18.dp
) {
    Box(
        modifier = Modifier
            .size(boxSize)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(iconSize))
    }
}

@Composable
private fun LabeledControl(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .height(34.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(17.dp))
        Spacer(Modifier.width(7.dp))
        Text(label, color = Color.White, fontSize = 12.sp, maxLines = 1)
    }
}

@Composable
private fun SpeedControl(speed: Float, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .height(34.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(speedLabel(speed), color = Color.White, fontSize = 13.sp, maxLines = 1)
    }
}

@Composable
private fun LoadingScreen(message: String, onBack: () -> Unit, onTryDifferentServer: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        Box(modifier = Modifier.align(Alignment.TopStart).padding(start = 12.dp, top = 18.dp)) {
            ChromeIcon(Icons.AutoMirrored.Filled.ArrowBack, "Back", onBack)
        }
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .padding(horizontal = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            PlayerSpinner(modifier = Modifier.size(40.dp), color = PrimaryRed, strokeWidth = 4.dp)
            Spacer(Modifier.height(20.dp))
            Text(
                text = message.ifBlank { "Finding a server…" },
                color = Color.White,
                fontSize = 15.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(26.dp))
            LoadingTipCard()
            Spacer(Modifier.height(22.dp))
            TryDifferentServerButton(onClick = onTryDifferentServer)
        }
    }
}

@Composable
private fun LoadingTipCard() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(PlayerSurfaceDark)
            .padding(horizontal = 17.dp, vertical = 16.dp)
    ) {
        Box(
            modifier = Modifier.size(17.dp).clip(CircleShape).background(Color(0xFFBBBBBB)),
            contentAlignment = Alignment.Center
        ) {
            Text("!", color = PlayerSurfaceDark, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = stringResource(R.string.mobileplayer_screen_looking_for_best_server),
            color = PlayerMutedText,
            fontSize = 13.sp,
            lineHeight = 17.sp
        )
    }
}

@Composable
private fun TryDifferentServerButton(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .height(40.dp)
            .clip(RoundedCornerShape(20.dp))
            .border(1.dp, Color(0xFF555555), RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Default.Tv, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(9.dp))
        Text(stringResource(R.string.mobileplayer_screen_try_different_server), color = Color.White, fontSize = 13.sp, maxLines = 1)
    }
}

/**
 * Blocks the whole player and only yields to a deliberate press-and-hold on the
 * lock circle. Everything behind it, including captions, stays hidden.
 */
@Composable
private fun LockedOverlay(
    progress: () -> Float,
    onHoldStart: () -> Unit,
    onHoldCancel: () -> Unit,
    onUnlock: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .swallowAllTouches()
    ) {
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            LockCircle(
                progress = progress,
                onHoldStart = onHoldStart,
                onHoldCancel = onHoldCancel,
                onUnlock = onUnlock
            )
            Spacer(Modifier.height(13.dp))
            Box(
                modifier = Modifier
                    .width(280.dp)
                    .clip(RoundedCornerShape(17.dp))
                    .background(Color.Black.copy(alpha = 0.5f))
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text(
                    text = stringResource(R.string.mobileplayer_screen_screen_locked_press_and_hold_the_lock_icon),
                    color = Color.White,
                    fontSize = 13.sp,
                    lineHeight = 17.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun LockCircle(
    progress: () -> Float,
    onHoldStart: () -> Unit,
    onHoldCancel: () -> Unit,
    onUnlock: () -> Unit
) {
    val ringProgress = progress()
    val lockedDescription = stringResource(R.string.mobileplayer_screen_screen_locked)
    val unlockLabel = stringResource(R.string.mobileplayer_screen_unlock_controls)
    Box(
        modifier = Modifier
            .size(83.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.28f))
            .holdToUnlockGesture(onHoldStart = onHoldStart, onHoldCancel = onHoldCancel)
            .semantics(mergeDescendants = true) {
                contentDescription = lockedDescription
                customActions = listOf(
                    CustomAccessibilityAction(label = unlockLabel) {
                        onUnlock()
                        true
                    }
                )
                onClick(label = unlockLabel) {
                    onUnlock()
                    true
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 4.dp.toPx()
            val radius = (size.minDimension - stroke) / 2f
            drawCircle(
                color = Color.White.copy(alpha = 0.25f),
                radius = radius,
                style = Stroke(width = stroke)
            )
            if (ringProgress > 0f) {
                drawArc(
                    color = Color.White,
                    startAngle = -90f,
                    sweepAngle = 360f * ringProgress.coerceIn(0f, 1f),
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                    topLeft = Offset(stroke / 2f, stroke / 2f),
                    size = Size(size.width - stroke, size.height - stroke)
                )
            }
        }
        Icon(
            Icons.Default.Lock,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(26.dp)
        )
    }
}

/** Swallows every touch so nothing behind the overlay reacts to taps or swipes. */
private fun Modifier.swallowAllTouches(): Modifier = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent()
            event.changes.forEach { it.consume() }
        }
    }
}

/**
 * Starts the unlock ring on touch down inside the circle and cancels it when the
 * finger lifts, slides outside the circle, or the gesture is interrupted.
 */
private fun Modifier.holdToUnlockGesture(
    onHoldStart: () -> Unit,
    onHoldCancel: () -> Unit
): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        val down = awaitFirstDown()
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = minOf(size.width, size.height) / 2f
        if ((down.position - center).getDistance() > radius) return@awaitEachGesture
        down.consume()
        onHoldStart()
        var keepHolding = true
        while (keepHolding) {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull { it.id == down.id }
            if (change == null || !change.pressed) {
                keepHolding = false
            } else if ((change.position - center).getDistance() > radius) {
                keepHolding = false
            } else {
                change.consume()
            }
        }
        onHoldCancel()
    }
}

@Composable
private fun PlayerSpinner(modifier: Modifier, color: Color, strokeWidth: Dp) {
    val transition = rememberInfiniteTransition(label = "player-spinner")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "player-spinner-angle"
    )
    Canvas(modifier) {
        rotate(angle) {
            drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = 270f,
                useCenter = false,
                style = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
            )
        }
    }
}

private fun qualityLabel(activeStream: StreamItem?): String {
    val quality = activeStream?.quality?.trim().orEmpty()
    return if (quality.isBlank()) "Auto" else quality
}

private fun speedLabel(speed: Float): String {
    val text = if (speed == speed.toInt().toFloat()) {
        speed.toInt().toString()
    } else {
        speed.toString().trimEnd('0').trimEnd('.')
    }
    return "$text×"
}

private fun formatPlayerTime(milliseconds: Long): String {
    val totalSeconds = (milliseconds.coerceAtLeast(0L)) / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%d:%02d".format(minutes, seconds)
    }
}
