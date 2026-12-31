package com.kiduyuk.klausk.kiduyutv.ui.player.directstream.playback

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.Window
import android.view.WindowManager
import androidx.activity.ComponentDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.launch
import com.kiduyuk.klausk.kiduyutv.R
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.model.StreamItem
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.model.displayLanguage
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.model.shouldHideFromStreamPicker
import com.kiduyuk.klausk.kiduyutv.ui.theme.BackgroundDark
import com.kiduyuk.klausk.kiduyutv.ui.theme.CardDark
import com.kiduyuk.klausk.kiduyutv.ui.theme.DarkRed
import com.kiduyuk.klausk.kiduyutv.ui.theme.TextPrimary
import com.kiduyuk.klausk.kiduyutv.ui.theme.TextSecondary

class StreamSelectionDialog(
    context: Context,
    streams: List<StreamItem>,
    activeIndex: Int? = null,
    private val onStreamSelected: (StreamItem) -> Unit
) : ComponentDialog(context) {

    private val streamsState = mutableStateOf(visibleStreams(streams))
    private val activeIndexState = mutableStateOf(activeIndex)

    init {
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        setContentView(
            ComposeView(context).apply {
                setContent {
                    StreamSelectionContent(
                        streams = streamsState.value,
                        activeIndex = activeIndexState.value,
                        onStreamSelected = ::selectStream,
                        onDismiss = ::dismiss
                    )
                }
            }
        )
        window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            setDimAmount(0.76f)
            setGravity(Gravity.CENTER)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setCanceledOnTouchOutside(true)
    }

    override fun onStart() {
        super.onStart()
        val isCompactScreen = context.resources.configuration.smallestScreenWidthDp < 600
        val maxWidthFraction = if (isCompactScreen) 0.84f else 0.9f
        val preferredWidthDp = if (isCompactScreen) 560 else 720
        val metrics = context.resources.displayMetrics
        val maxWidth = (metrics.widthPixels * maxWidthFraction).toInt()
        val preferredWidth = (preferredWidthDp * metrics.density).toInt()
        window?.setLayout(
            preferredWidth.coerceAtMost(maxWidth),
            WindowManager.LayoutParams.WRAP_CONTENT
        )
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() = dismiss()

    fun updateStreams(
        updated: List<StreamItem>,
        activeIndex: Int? = activeIndexState.value
    ) {
        if (!isShowing) return
        // Hide confirmed failed/unplayable sources while retaining DahmerMovies
        // rows so their browser-based retry flow remains available.
        streamsState.value = visibleStreams(updated)
        activeIndexState.value = activeIndex
    }

    private fun visibleStreams(streams: List<StreamItem>): List<StreamItem> =
        streams.filterNot { it.shouldHideFromStreamPicker() }

    private fun selectStream(stream: StreamItem) {
        activeIndexState.value = streamsState.value.indexOfFirst { it === stream }
            .takeIf { it >= 0 }
        onStreamSelected(stream)
        dismiss()
    }

    @Composable
    private fun StreamSelectionContent(
        streams: List<StreamItem>,
        activeIndex: Int?,
        onStreamSelected: (StreamItem) -> Unit,
        onDismiss: () -> Unit
    ) {
        var selectedLanguage by remember { mutableStateOf(LanguageFilter.ALL) }
        var isGridLayout by remember { mutableStateOf(false) }
        val filteredStreams = remember(streams, selectedLanguage) {
                streams.withIndex().filter { (_, stream) ->
                    val language = stream.displayLanguage()
                    when (selectedLanguage) {
                        LanguageFilter.ALL -> true
                        LanguageFilter.ENGLISH -> language.contains("English")
                        LanguageFilter.HINDI -> language.contains("Hindi")
                    }
            }
        }
        val firstStreamFocusRequester = remember { FocusRequester() }
        val closeFocusRequester = remember { FocusRequester() }
        val filterFocusRequester = remember { FocusRequester() }
        val listState = rememberLazyListState()
        val gridState = rememberLazyGridState()
        val coroutineScope = rememberCoroutineScope()
        // Validation updates create fresh StreamItem lists while this dialog is
        // visible. Keep requesters stable for the same rows so an update does
        // not detach focus from the currently playing stream.
        val streamKeys = remember(filteredStreams) {
            filteredStreams.map { entry -> streamKey(entry.index, entry.value) }
        }
        val streamFocusRequesters = remember(streamKeys) {
            List(filteredStreams.size) { FocusRequester() }
        }
        val playingIndex = filteredStreams.indexOfFirst { it.index == activeIndex }

        LaunchedEffect(playingIndex, isGridLayout, streamFocusRequesters) {
            if (playingIndex >= 0) {
                if (isGridLayout) {
                    gridState.scrollToItem(playingIndex)
                } else {
                    listState.scrollToItem(playingIndex)
                }
                // Let the lazy container compose the target item before
                // requesting focus. A second frame is needed on TV where the
                // focus system runs after the lazy layout pass.
                withFrameNanos { }
                withFrameNanos { }
                streamFocusRequesters.getOrNull(playingIndex)?.requestFocus()
            } else if (filteredStreams.isNotEmpty()) {
                firstStreamFocusRequester.requestFocus()
            } else {
                closeFocusRequester.requestFocus()
            }
        }

        val wrapToFirstStream: () -> Unit = {
            coroutineScope.launch {
                if (isGridLayout) {
                    gridState.scrollToItem(0)
                } else {
                    listState.scrollToItem(0)
                }
                withFrameNanos { }
                withFrameNanos { }
                streamFocusRequesters.firstOrNull()?.requestFocus()
            }
            Unit
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = BackgroundDark,
            shape = RoundedCornerShape(18.dp),
            tonalElevation = 12.dp
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text(
                    text = context.getString(R.string.stream_choose),
                    color = TextPrimary,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = context.getString(R.string.stream_source_count, filteredStreams.size),
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 4.dp)
                )
                Text(
                    text = context.getString(R.string.stream_choose_hint),
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 14.dp)
                )

                Row(
                    modifier = Modifier.padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterButton(
                        text = context.getString(R.string.stream_filter_all),
                        selected = selectedLanguage == LanguageFilter.ALL,
                        modifier = Modifier.focusRequester(filterFocusRequester),
                        onClick = { selectedLanguage = LanguageFilter.ALL }
                    )
                    FilterButton(
                        text = context.getString(R.string.stream_filter_english),
                        selected = selectedLanguage == LanguageFilter.ENGLISH,
                        onClick = { selectedLanguage = LanguageFilter.ENGLISH }
                    )
                    FilterButton(
                        text = context.getString(R.string.stream_filter_hindi),
                        selected = selectedLanguage == LanguageFilter.HINDI,
                        onClick = { selectedLanguage = LanguageFilter.HINDI }
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    FilterButton(
                        text = if (isGridLayout) "List" else "Grid",
                        selected = false,
                        onClick = { isGridLayout = !isGridLayout }
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(360.dp)
                        .padding(top = 14.dp)
                ) {
                    if (filteredStreams.isEmpty()) {
                        Text(
                            text = stringResource(R.string.streamselection_dialog_no_streams_available),
                            color = TextSecondary,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    } else if (isGridLayout) {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            state = gridState,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            itemsIndexed(
                                items = filteredStreams,
                                key = { index, entry -> streamKey(index, entry.value) }
                            ) { index, entry ->
                                StreamCard(
                                    stream = entry.value,
                                    active = entry.index == activeIndex,
                                    focusRequester = streamFocusRequesters[index],
                                    firstFocusRequester = if (index == 0) firstStreamFocusRequester else null,
                                    wrapToFirst = if (index == filteredStreams.lastIndex) wrapToFirstStream else null,
                                    onClick = { onStreamSelected(entry.value) }
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            itemsIndexed(
                                items = filteredStreams,
                                key = { index, entry -> streamKey(index, entry.value) }
                            ) { index, entry ->
                                StreamCard(
                                    stream = entry.value,
                                    active = entry.index == activeIndex,
                                    focusRequester = streamFocusRequesters[index],
                                    firstFocusRequester = if (index == 0) firstStreamFocusRequester else null,
                                    wrapToFirst = if (index == filteredStreams.lastIndex) wrapToFirstStream else null,
                                    onClick = { onStreamSelected(entry.value) }
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.End)
                        .padding(top = 16.dp)
                        .focusRequester(closeFocusRequester)
                        .focusProperties { up = firstStreamFocusRequester },
                    colors = ButtonDefaults.buttonColors(containerColor = CardDark)
                ) {
                    Text(text = context.getString(R.string.track_close), color = TextPrimary)
                }
            }
        }
    }

    @Composable
    private fun FilterButton(
        text: String,
        selected: Boolean,
        modifier: Modifier = Modifier,
        onClick: () -> Unit
    ) {
        var focused by remember { mutableStateOf(false) }
        Text(
            text = text,
            color = TextPrimary,
            fontWeight = FontWeight.Bold,
            modifier = modifier
                .background(
                    if (selected || focused) DarkRed else CardDark,
                    RoundedCornerShape(8.dp)
                )
                .onFocusChanged { focused = it.isFocused }
                .focusable()
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 10.dp)
        )
    }

    @Composable
    private fun StreamCard(
        stream: StreamItem,
        active: Boolean,
        focusRequester: FocusRequester,
        firstFocusRequester: FocusRequester?,
        wrapToFirst: (() -> Unit)?,
        onClick: () -> Unit
    ) {
        var focused by remember { mutableStateOf(false) }
        val host = runCatching { Uri.parse(stream.url).host }.getOrNull().orEmpty()
        val location = if (host.equals("video-downloads.googleusercontent.com", ignoreCase = true)) {
            stream.url
        } else {
            host
        }
        val title = stream.name.ifBlank { stream.title.ifBlank { "Stream" } }
        val provider = stream.provider.ifBlank { title }
        val isVidsrc = stream.provider.equals("vidsrc", ignoreCase = true)
        val metadata = listOf(provider, stream.quality, stream.type.uppercase(), location)
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
        val status = when {
            isVidsrc || (stream.isValid && !stream.isFailed) -> context.getString(R.string.stream_ok)
            stream.isChecking -> context.getString(R.string.stream_checking)
            !stream.hasBeenValidated -> context.getString(R.string.stream_checking)
            !stream.isFailed -> context.getString(R.string.stream_unverified)
            else -> stream.httpStatusCode?.let { "HTTP $it" }
                ?: context.getString(R.string.stream_failed)
        }
        val statusColor = when {
            isVidsrc || (stream.isValid && !stream.isFailed) -> ComposeColor(0xFF2E7D32)
            stream.isChecking -> ComposeColor(0xFF8A6D1D)
            !stream.hasBeenValidated -> ComposeColor(0xFF8A6D1D)
            !stream.isFailed -> ComposeColor(0xFF6B7280)
            else -> ComposeColor(0xFF9B2C2C)
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester)
                .then(if (firstFocusRequester != null) Modifier.focusRequester(firstFocusRequester) else Modifier)
                .onFocusChanged { focused = it.isFocused }
                .onPreviewKeyEvent { event ->
                    if (wrapToFirst != null &&
                        event.type == KeyEventType.KeyDown &&
                        event.key == Key.DirectionDown
                    ) {
                        wrapToFirst()
                        true
                    } else {
                        false
                    }
                }
                .focusable()
                .clickable(onClick = onClick)
                .border(
                    width = if (focused || active) 2.dp else 1.dp,
                    color = if (focused) MaterialTheme.colorScheme.primary else if (active) DarkRed else ComposeColor.Transparent,
                    shape = RoundedCornerShape(12.dp)
                ),
            colors = CardDefaults.cardColors(containerColor = if (focused) CardDark.copy(alpha = 0.95f) else CardDark),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .background(DarkRed, RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = provider.firstOrNull()?.uppercaseChar()?.toString() ?: "S",
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column(modifier = Modifier.padding(start = 10.dp).weight(1f)) {
                        Text(
                            text = title,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = metadata.joinToString("  •  "),
                            color = TextSecondary,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (active) {
                            Text(
                                text = stringResource(R.string.streamselection_dialog_playing),
                                color = ComposeColor(0xFFE53935),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = status,
                            color = TextPrimary,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier
                                .background(statusColor, RoundedCornerShape(6.dp))
                                .padding(horizontal = 7.dp, vertical = 4.dp)
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = context.getString(
                            R.string.stream_language_label,
                            stream.displayLanguage()
                        ),
                        color = TextSecondary,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.weight(1f)
                    )
                    if (stream.subtitles.isNotEmpty()) {
                        Text(
                            text = context.getString(R.string.stream_with_srt),
                            color = TextPrimary,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .background(ComposeColor(0xFF1565C0), RoundedCornerShape(6.dp))
                                .padding(horizontal = 7.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }

    private enum class LanguageFilter { ALL, ENGLISH, HINDI }

    private fun streamKey(index: Int, stream: StreamItem): String {
        // The URL is not unique: separate provider rows can legitimately point
        // to the same resource. Use the model identity so LazyColumn/Grid and
        // the active "Playing" badge always refer to the clicked row.
        return stream.streamId
    }

}
