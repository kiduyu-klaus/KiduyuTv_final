package com.kiduyuk.klausk.kiduyutv.ui.player.directstream

import android.content.Context
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import com.kiduyuk.klausk.kiduyutv.R
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.model.StreamItem
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.model.displayLanguage
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.model.shouldHideFromStreamPicker
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.playback.PlayerEngine
import com.kiduyuk.klausk.kiduyutv.ui.theme.PrimaryRed
import java.util.Locale

private val DialogSurface = Color(0xFF1C1B1F)
private val DialogAccent = Color(0xFFD0BCFF)
private val DialogAccentRed = PrimaryRed
private val DialogTitleColor = Color(0xFFE6E1E5)
private val DialogOptionColor = Color(0xFFCAC4D0)
private val DialogOutline = Color(0xFFCAC4D0)
private val DialogSupporting = Color(0xFF9A9A9A)
private val DialogPillSurface = Color(0xFF2F2D35)
private val ServerSheetSurface = Color(0xFF1C1B1E)
private val ServerBadgeSurface = Color(0xFF222125)
private val ServerDetailColor = Color(0xFFA5A3AA)
private val ServerHandleColor = Color(0xFF706E76)

@Composable
internal fun PlayerDialogHost(
    state: MobileDirectStreamActivity.MobilePlayerState,
    engine: PlayerEngine,
    streams: List<StreamItem>,
    activeStream: StreamItem?,
    serverOptions: List<PlayerServerOption>,
    actions: MobilePlayerActions
) {
    if (state.isAudioDialogVisible) {
        AudioTrackDialog(engine = engine, onDismiss = actions.onDismissDialog)
    }
    if (state.isSubtitleDialogVisible) {
        SubtitleTrackDialog(
            engine = engine,
            onDismiss = actions.onDismissDialog,
            onSearchOnline = {
                actions.onDismissDialog()
                actions.onSearchOnlineSubtitles()
            }
        )
    }
    if (state.isSubtitleResultsVisible) {
        SubtitleResultsDialog(
            choices = state.subtitleChoices,
            onSelect = actions.onSelectSubtitleChoice,
            onDismiss = actions.onDismissDialog
        )
    }
    if (state.isQualityDialogVisible) {
        QualityDialog(
            engine = engine,
            streams = streams,
            activeStream = activeStream,
            onSelect = actions.onSelectStream,
            onDismiss = actions.onDismissDialog
        )
    }
    if (state.isStreamsDialogVisible) {
        StreamsDialog(
            streams = streams,
            activeStream = activeStream,
            serverName = state.serverName,
            onSelect = actions.onSelectStream,
            onDismiss = actions.onDismissDialog
        )
    }
    if (state.isBrightnessDialogVisible) {
        BrightnessDialog(
            initialBrightness = state.brightness,
            onChange = actions.onBrightnessChange,
            onUseSystemBrightness = {
                actions.onUseSystemBrightness()
                actions.onDismissDialog()
            },
            onDismiss = actions.onDismissDialog
        )
    }
    if (state.isCastDialogVisible) {
        CastDialog(onDismiss = actions.onDismissDialog)
    }
    if (state.isServerDialogVisible) {
        ServerDialog(
            options = serverOptions,
            onSelect = actions.onSelectServer,
            onDismiss = actions.onDismissDialog
        )
    }
}

@Composable
private fun DialogScrim(onDismiss: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
    )
}

@Composable
private fun PlayerDialogCard(
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        DialogScrim(onDismiss = onDismiss)
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
                modifier = Modifier
                    .width(302.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(DialogSurface)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .padding(vertical = 22.dp),
                content = content
            )
        }
    }
}

@Composable
private fun DialogTitle(text: String) {
    Text(
        text = text,
        color = DialogTitleColor,
        fontSize = 23.sp,
        lineHeight = 27.sp,
        modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 16.dp)
    )
}

@Composable
private fun DialogSupportingText(text: String) {
    Text(
        text = text,
        color = DialogSupporting,
        fontSize = 13.sp,
        lineHeight = 17.sp,
        modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 12.dp)
    )
}

@Composable
private fun DialogSectionLabel(text: String) {
    Text(
        text = text,
        color = DialogSupporting,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 8.dp)
    )
}

@Composable
private fun DialogOption(
    label: String,
    selected: Boolean,
    supporting: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .border(2.dp, if (selected) DialogAccent else DialogOutline, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(DialogAccent)
                )
            }
        }
        Spacer(Modifier.width(24.dp))
        Column {
            Text(
                text = label,
                color = if (selected) DialogTitleColor else DialogOptionColor,
                fontSize = 16.sp,
                lineHeight = 20.sp
            )
            supporting?.let {
                Text(text = it, color = DialogSupporting, fontSize = 12.sp, lineHeight = 16.sp)
            }
        }
    }
}

@Composable
private fun DialogPill(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(DialogPillSurface)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text = text, color = Color.White, fontSize = 14.sp, maxLines = 1)
    }
}

/** Audio variants of the current source, mirroring the mock's "Pick an audio track". */
@Composable
internal fun AudioTrackDialog(engine: PlayerEngine, onDismiss: () -> Unit) {
    val tracks = engine.currentTracks()
    val parameters = engine.currentTrackSelectionParameters()
    val context = LocalContext.current
    val options = remember(tracks) { audioTrackOptions(context, tracks) }
    var selectedKey by remember(tracks) {
        mutableStateOf(
            options.firstOrNull { it.isSelected }?.key ?: options.firstOrNull()?.key.orEmpty()
        )
    }

    PlayerDialogCard(onDismiss = onDismiss) {
        DialogTitle("Pick an audio track")
        options.forEach { option ->
            DialogOption(
                label = option.label,
                selected = option.key == selectedKey,
                supporting = option.supporting
            ) {
                selectedKey = option.key
                val builder = parameters.buildUpon()
                    .clearOverridesOfType(C.TRACK_TYPE_AUDIO)
                    .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, false)
                if (option.group != null) {
                    builder.setOverrideForType(
                        TrackSelectionOverride(option.group.mediaTrackGroup, option.trackIndex)
                    )
                }
                engine.applyTrackSelectionParameters(builder.build())
            }
        }
    }
}

/** Internal caption tracks plus the online subtitle search. */
@Composable
internal fun SubtitleTrackDialog(
    engine: PlayerEngine,
    onDismiss: () -> Unit,
    onSearchOnline: () -> Unit
) {
    val tracks = engine.currentTracks()
    val parameters = engine.currentTrackSelectionParameters()
    val context = LocalContext.current
    val options = remember(tracks) { textTrackOptions(context, tracks) }
    val selectedKey = options.firstOrNull { it.isSelected }?.key ?: TEXT_OFF_KEY
    val listMaxHeight = (LocalConfiguration.current.screenHeightDp * 0.45f).dp

    PlayerDialogCard(onDismiss = onDismiss) {
        DialogTitle("Subtitles")
        if (options.size == 1) {
            DialogSupportingText(stringResource(R.string.mobileplayerdialogs_this_source_ships_no_subtitle_tracks))
        }
        // Providers hand over dozens of languages, so the list scrolls inside a
        // cap that still fits a landscape phone.
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = listMaxHeight)
        ) {
            itemsIndexed(options, key = { _, option -> option.key }) { _, option ->
                DialogOption(
                    label = option.label,
                    selected = option.key == selectedKey,
                    supporting = option.supporting
                ) {
                    val builder = parameters.buildUpon().clearOverridesOfType(C.TRACK_TYPE_TEXT)
                    if (option.key == TEXT_OFF_KEY) {
                        builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                    } else {
                        builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                        option.group?.let { group ->
                            builder.setOverrideForType(
                                TrackSelectionOverride(group.mediaTrackGroup, option.trackIndex)
                            )
                        }
                    }
                    engine.applyTrackSelectionParameters(builder.build())
                    // Picking a track is the whole point of the sheet; leaving it
                    // open hides the picture the viewer just turned captions on for.
                    onDismiss()
                }
            }
        }
        DialogOption(label = stringResource(R.string.mobileplayerdialogs_search_online), selected = false) {
            onSearchOnline()
        }
    }
}

@Composable
internal fun SubtitleResultsDialog(
    choices: List<MobileDirectStreamActivity.MobileSubtitleChoice>,
    onSelect: (MobileDirectStreamActivity.MobileSubtitleChoice) -> Unit,
    onDismiss: () -> Unit
) {
    val listMaxHeight = (LocalConfiguration.current.screenHeightDp * 0.45f).dp
    PlayerDialogCard(onDismiss = onDismiss) {
        DialogTitle("Choose a subtitle")
        if (choices.isEmpty()) {
            DialogSupportingText(stringResource(R.string.mobileplayerdialogs_no_subtitles_were_found_for_this_title))
        }
        // Search results can run into the dozens per provider; without the
        // scroll container the tail of the list was unreachable.
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = listMaxHeight)
        ) {
            itemsIndexed(choices, key = { index, choice -> "$index:${choice.label}" }) { _, choice ->
                DialogOption(label = choice.label, selected = false) {
                    onSelect(choice)
                    onDismiss()
                }
            }
        }
    }
}

/** Source qualities for the active provider, with the playing stream's codecs above them. */
@Composable
internal fun QualityDialog(
    engine: PlayerEngine,
    streams: List<StreamItem>,
    activeStream: StreamItem?,
    onSelect: (StreamItem) -> Unit,
    onDismiss: () -> Unit
) {
    val tracks = engine.currentTracks()
    val videoFormat = remember(tracks) { selectedFormat(tracks, C.TRACK_TYPE_VIDEO) }
    val audioFormat = remember(tracks) { selectedFormat(tracks, C.TRACK_TYPE_AUDIO) }
    val videoDetail = remember(videoFormat) { videoDetailLine(videoFormat) }
    val audioDetail = remember(audioFormat) { audioDetailLine(audioFormat) }
    val options = remember(streams) {
        streams
            .filterNot { it.shouldHideFromStreamPicker() }
            .distinctBy { it.quality.trim().lowercase() }
    }

    PlayerDialogCard(onDismiss = onDismiss) {
        DialogTitle("Quality")
        videoDetail?.let { DialogSupportingText(it) }
        audioDetail?.let { DialogSupportingText(it) }
        options.forEach { stream ->
            DialogOption(
                label = qualityOptionLabel(stream, videoFormat),
                selected = stream.streamId == activeStream?.streamId
            ) {
                onSelect(stream)
                onDismiss()
            }
        }
        if (options.isEmpty()) {
            DialogSupportingText(stringResource(R.string.mobileplayerdialogs_this_source_only_exposes_one_quality))
        }
    }
}

/**
 * Every file the playing provider returned, including the ones this session
 * already wrote off, so a viewer can hop between sources without changing
 * servers. The list opens scrolled to the stream that is on screen now.
 */
@Composable
internal fun StreamsDialog(
    streams: List<StreamItem>,
    activeStream: StreamItem?,
    serverName: String,
    onSelect: (StreamItem) -> Unit,
    onDismiss: () -> Unit
) {
    val listMaxHeight = (LocalConfiguration.current.screenHeightDp * 0.5f).dp
    val activeIndex = streams.indexOfFirst { it.streamId == activeStream?.streamId }
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = activeIndex.coerceAtLeast(0)
    )

    PlayerDialogCard(onDismiss = onDismiss) {
        DialogTitle("Streams")
        DialogSupportingText(
            if (serverName.isBlank()) {
                sourceCountLabel(streams.size)
            } else {
                "$serverName · ${sourceCountLabel(streams.size)}"
            }
        )
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = listMaxHeight)
        ) {
            itemsIndexed(streams, key = { _, stream -> stream.streamId }) { _, stream ->
                StreamRow(
                    stream = stream,
                    isPlaying = stream.streamId == activeStream?.streamId,
                    onClick = {
                        onSelect(stream)
                        onDismiss()
                    }
                )
            }
        }
    }
}

@Composable
private fun StreamRow(stream: StreamItem, isPlaying: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = streamRowLabel(stream),
                color = if (isPlaying) DialogTitleColor else DialogOptionColor,
                fontSize = 15.sp,
                lineHeight = 19.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            streamRowDetail(stream).takeIf { it.isNotBlank() }?.let { detail ->
                Text(
                    text = detail,
                    color = DialogSupporting,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (isPlaying) {
            Spacer(Modifier.width(10.dp))
            StreamBadge(text = "PLAYING", color = DialogAccent)
        } else if (stream.isFailed) {
            Spacer(Modifier.width(10.dp))
            StreamBadge(text = "FAILED", color = DialogAccentRed)
        }
    }
}

@Composable
private fun StreamBadge(text: String, color: Color) {
    Text(
        text = text,
        color = color,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.8.sp,
        modifier = Modifier
            .clip(RoundedCornerShape(9.dp))
            .background(color.copy(alpha = 0.16f))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    )
}

/** `"4 sources"` / `"1 source"` for the dialog header. */
private fun sourceCountLabel(count: Int): String =
    if (count == 1) "1 source" else "$count sources"

/** `"1080p · Vidfast vRapid"`, or just the quality when the file has no name. */
private fun streamRowLabel(stream: StreamItem): String {
    val quality = stream.quality.trim().ifBlank { "Auto" }
    val name = stream.name.trim().ifBlank { stream.title.trim() }
    return if (name.isBlank() || name.equals(quality, ignoreCase = true)) {
        quality
    } else {
        "$quality · $name"
    }
}

/** `"cdn.example.com · HLS · English"`: the host that serves this file and what it carries. */
private fun streamRowDetail(stream: StreamItem): String {
    val host = runCatching { Uri.parse(stream.url).host }.getOrNull().orEmpty()
    val kind = stream.type.trim().uppercase(Locale.ROOT).takeIf { it.isNotBlank() }
    val language = stream.displayLanguage().takeIf { !it.equals("Original", ignoreCase = true) }
    return listOfNotNull(host.takeIf { it.isNotBlank() }, kind, language).joinToString(" · ")
}

@Composable
internal fun BrightnessDialog(
    initialBrightness: Float,
    onChange: (Float) -> Unit,
    onUseSystemBrightness: () -> Unit,
    onDismiss: () -> Unit
) {
    var value by remember {
        mutableStateOf(if (initialBrightness in 0f..1f) initialBrightness else 0.5f)
    }

    PlayerDialogCard(onDismiss = onDismiss) {
        DialogTitle("Brightness")
        DialogSlider(
            value = value,
            onChange = {
                value = it
                onChange(it)
            }
        )
        Spacer(Modifier.height(20.dp))
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.End
        ) {
            DialogPill(text = stringResource(R.string.phonesignin_activity_ok), onClick = onDismiss)
        }
        Spacer(Modifier.height(12.dp))
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            DialogPill(text = stringResource(R.string.mobileplayerdialogs_use_system_brightness), onClick = onUseSystemBrightness)
        }
    }
}

@Composable
internal fun CastDialog(onDismiss: () -> Unit) {
    PlayerDialogCard(onDismiss = onDismiss) {
        DialogTitle("Cast to…")
        DialogSectionLabel("OTHER TVs & DEVICES")
        DialogSupportingText(
            "Casting needs the Google Cast SDK, which this build does not ship. " +
                "Use your TV's own casting app to mirror the screen instead."
        )
        DialogSupportingText(
            "Heads-up: Casting might be unstable at times. A VPN can also block " +
                "casting, turn it off if casting fails."
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.End
        ) {
            DialogPill(text = stringResource(R.string.track_close), onClick = onDismiss)
        }
    }
}

@Composable
private fun DialogSlider(value: Float, onChange: (Float) -> Unit) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .height(30.dp)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val width = size.width.toFloat().coerceAtLeast(1f)
                    onChange((down.position.x / width).coerceIn(0f, 1f))
                    var pressed = true
                    while (pressed) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null) {
                            pressed = false
                        } else if (change.pressed) {
                            onChange((change.position.x / width).coerceIn(0f, 1f))
                            change.consume()
                        } else {
                            pressed = false
                        }
                    }
                }
            }
    ) {
        val centerY = size.height / 2f
        val trackHeight = 2.dp.toPx()
        val corner = CornerRadius(trackHeight / 2f)
        drawRoundRect(
            color = Color(0xFF4A4750),
            topLeft = Offset(0f, centerY - trackHeight / 2f),
            size = Size(size.width, trackHeight),
            cornerRadius = corner
        )
        drawRoundRect(
            color = DialogAccent,
            topLeft = Offset(0f, centerY - trackHeight / 2f),
            size = Size(size.width * value.coerceIn(0f, 1f), trackHeight),
            cornerRadius = corner
        )
        drawCircle(
            color = DialogAccent,
            radius = 6.dp.toPx(),
            center = Offset(size.width * value.coerceIn(0f, 1f), centerY)
        )
    }
}

private const val TEXT_OFF_KEY = "off"

private data class TrackOption(
    val key: String,
    val label: String,
    val supporting: String? = null,
    val group: Tracks.Group? = null,
    val trackIndex: Int = -1,
    val isSelected: Boolean = false
)

private fun audioTrackOptions(context: Context, tracks: Tracks): List<TrackOption> {
    val options = mutableListOf(
        TrackOption(
            key = "auto",
            label = context.getString(R.string.track_option_auto),
            supporting = context.getString(R.string.track_option_auto_supporting)
        )
    )
    tracks.groups.forEachIndexed { groupIndex, group ->
        if (group.type != C.TRACK_TYPE_AUDIO) return@forEachIndexed
        for (index in 0 until group.length) {
            val format = group.getTrackFormat(index)
            options += TrackOption(
                key = "audio:$groupIndex:$index",
                label = audioOptionLabel(context, format, index),
                group = group,
                trackIndex = index,
                isSelected = group.isTrackSelected(index)
            )
        }
    }
    return options
}

private fun textTrackOptions(context: Context, tracks: Tracks): List<TrackOption> {
    val options = mutableListOf(
        TrackOption(
            key = TEXT_OFF_KEY,
            label = context.getString(R.string.track_option_off),
            supporting = context.getString(R.string.track_option_off_supporting)
        )
    )
    tracks.groups.forEachIndexed { groupIndex, group ->
        if (group.type != C.TRACK_TYPE_TEXT) return@forEachIndexed
        for (index in 0 until group.length) {
            val format = group.getTrackFormat(index)
            options += TrackOption(
                key = "text:$groupIndex:$index",
                label = languageLabel(format, context.getString(R.string.subtitle_track_index, index + 1)),
                supporting = listOfNotNull(
                    codecLabel(format).takeIf { it.isNotBlank() },
                    format.label?.takeIf { it.isNotBlank() }
                ).joinToString(" · ").takeIf { it.isNotBlank() },
                group = group,
                trackIndex = index,
                isSelected = group.isTrackSelected(index)
            )
        }
    }
    return options
}

private fun audioOptionLabel(context: Context, format: Format, index: Int): String {
    val language = languageLabel(format, context.getString(R.string.audio_track_index, index + 1))
    return listOfNotNull(
        language,
        codecLabel(format).takeIf { it.isNotBlank() },
        channelLabel(format.channelCount).takeIf { it.isNotBlank() }
    ).joinToString(" · ")
}

internal fun selectedFormat(tracks: Tracks, type: Int): Format? {
    val group = tracks.groups.firstOrNull { it.type == type } ?: return null
    val index = (0 until group.length).firstOrNull { group.isTrackSelected(it) } ?: return null
    return group.getTrackFormat(index)
}

private fun videoDetailLine(format: Format?): String? {
    if (format == null) return null
    val resolution = if (format.width > 0 && format.height > 0) {
        "${format.width}×${format.height}"
    } else {
        null
    }
    val bitrate = format.bitrate.takeIf { it > 0 }?.let { "${(it / 100_000) / 10.0} Mb/s" }
    return listOfNotNull(
        codecLabel(format).takeIf { it.isNotBlank() },
        resolution,
        bitrate
    ).joinToString(" · ").takeIf { it.isNotBlank() }
}

private fun audioDetailLine(format: Format?): String? {
    if (format == null) return null
    return listOfNotNull(
        codecLabel(format).takeIf { it.isNotBlank() },
        channelLabel(format.channelCount).takeIf { it.isNotBlank() }
    ).joinToString(" · ").takeIf { it.isNotBlank() }
}

private fun qualityOptionLabel(stream: StreamItem, videoFormat: Format?): String {
    val quality = stream.quality.trim()
    if (quality.isBlank() || quality.equals("auto", ignoreCase = true)) {
        val height = videoFormat?.height?.takeIf { it > 0 }
        return if (height != null) "Auto (${height}p)" else "Auto"
    }
    return quality
}

private fun codecLabel(format: Format): String {
    val mime = format.sampleMimeType.orEmpty()
    val codecs = format.codecs.orEmpty()
    val haystack = "$mime $codecs"
    return when {
        haystack.contains("avc", ignoreCase = true) -> "H.264"
        haystack.contains("hevc", ignoreCase = true) -> "HEVC"
        haystack.contains("hvc1", ignoreCase = true) -> "HEVC"
        haystack.contains("av01", ignoreCase = true) -> "AV1"
        haystack.contains("vp9", ignoreCase = true) -> "VP9"
        haystack.contains("opus", ignoreCase = true) -> "Opus"
        haystack.contains("ec-3", ignoreCase = true) -> "E-AC3"
        haystack.contains("eac3", ignoreCase = true) -> "E-AC3"
        haystack.contains("ac-3", ignoreCase = true) -> "AC3"
        haystack.contains("ac3", ignoreCase = true) -> "AC3"
        haystack.contains("aac", ignoreCase = true) -> "AAC"
        haystack.contains("mp4a", ignoreCase = true) -> "AAC"
        mime.isNotBlank() -> mime.substringAfter('/').uppercase(Locale.ROOT)
        else -> ""
    }
}

private fun channelLabel(count: Int): String = when {
    count <= 0 -> ""
    count == 1 -> "1.0"
    count == 2 -> "2.0"
    count == 6 -> "5.1"
    count == 8 -> "7.1"
    else -> "${count}ch"
}

private fun languageLabel(format: Format, fallback: String): String {
    val label = format.label?.trim().orEmpty()
    if (label.isNotBlank()) return label
    val language = format.language?.trim().orEmpty()
    if (language.isBlank() || language.equals("und", ignoreCase = true)) return fallback
    val display = runCatching { Locale.forLanguageTag(language).displayLanguage }.getOrNull()
    return display?.takeIf { it.isNotBlank() } ?: language.uppercase(Locale.ROOT)
}

/**
 * Server picker from the mock: a sheet anchored near the top with a drag handle
 * and one numbered row per enabled provider for this media category. Metrics
 * follow `server-dialog.html` at 3x: 36dp top, 22dp corners, 65dp rows, a 34dp
 * badge and a 12.7sp description line.
 */
@Composable
internal fun ServerDialog(
    options: List<PlayerServerOption>,
    onSelect: (PlayerServerOption) -> Unit,
    onDismiss: () -> Unit
) {
    val screenHeight = LocalConfiguration.current.screenHeightDp.dp
    // The mock caps the list at 500dp and shrinks it to the viewport on short
    // screens, so the sheet never runs past the bottom edge.
    val listCap = (screenHeight - 143.dp).coerceIn(200.dp, 500.dp)
    Box(modifier = Modifier.fillMaxSize()) {
        DialogScrim(onDismiss = onDismiss)
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(top = 36.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(ServerSheetSurface)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .padding(top = 14.dp, bottom = 10.dp)
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(40.dp)
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(ServerHandleColor)
            )
            Spacer(Modifier.height(18.dp))
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = listCap)
            ) {
                itemsIndexed(options, key = { _, option -> option.name }) { index, option ->
                    ServerRow(
                        number = index + 1,
                        option = option,
                        onClick = { onSelect(option) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ServerRow(number: Int, option: PlayerServerOption, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 65.dp)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 20.dp)
                .size(34.dp)
                .clip(CircleShape)
                .background(if (option.isCurrent) DialogAccentRed else ServerBadgeSurface),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = number.toString(),
                color = Color.White,
                fontSize = 13.7.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .padding(
                    start = 68.3.dp,
                    end = if (option.isCurrent) 43.3.dp else 13.3.dp,
                    top = 12.7.dp,
                    bottom = 11.7.dp
                )
        ) {
            Text(
                text = option.label,
                color = Color.White,
                fontSize = 16.3.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = option.detail,
                color = ServerDetailColor,
                fontSize = 12.7.sp,
                lineHeight = 16.7.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 1.3.dp)
            )
        }
        if (option.isCurrent) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = stringResource(R.string.streamselection_dialog_playing),
                tint = DialogAccentRed,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 11.7.dp)
                    .size(20.dp)
            )
        }
    }
}
