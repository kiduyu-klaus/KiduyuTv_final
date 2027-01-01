package com.kiduyuk.klausk.kiduyutv.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kiduyuk.klausk.kiduyutv.R
import com.kiduyuk.klausk.kiduyutv.util.GitHubReleaseMetadata

private val DialogSurface = Color(0xFF261E21)
private val DialogChip = Color(0xFF32282C)
private val DialogAccent = Color(0xFFFF5A63)
private val DialogDanger = Color(0xFFE50914)
private val DialogText = Color(0xFFF7EEF0)
private val DialogMuted = Color(0xFFC3B3B7)
private val DialogNotesBackground = Color(0x66000000)

/**
 * The latest GitHub release, presented the way SplashActivity announces an
 * update: app icon, release title, version/author/time, then the notes with one
 * tappable chip per commit.
 *
 * Settings only reports, so the single action is closing the dialog. A failed
 * fetch keeps [metadata] null and offers a retry instead.
 */
@Composable
fun ReleaseDetailsDialog(
    metadata: GitHubReleaseMetadata?,
    installedVersion: String,
    isLoading: Boolean,
    isTv: Boolean,
    onDismiss: () -> Unit,
    onRetry: () -> Unit,
    onOpenCommit: (String) -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val screen = LocalConfiguration.current
        val dialogWidth = if (isTv) {
            (screen.screenWidthDp * 0.72f).dp.coerceAtMost(700.dp)
        } else {
            (screen.screenWidthDp * 0.94f).dp
        }
        // A TV window is only a few hundred dp tall at 2x density, so the size
        // needs a dp cap on top of the fraction.
        val dialogMaxHeight = if (isTv) {
            (screen.screenHeightDp * 0.74f).dp.coerceAtMost(400.dp)
        } else {
            660.dp
        }

        Surface(
            modifier = Modifier
                .width(dialogWidth)
                .heightIn(max = dialogMaxHeight),
            shape = RoundedCornerShape(if (isTv) 24.dp else 28.dp),
            color = DialogSurface,
            tonalElevation = 8.dp
        ) {
            if (metadata != null) {
                val notes = metadata.notes.ifBlank {
                    if (metadata.commits.isEmpty()) {
                        stringResource(R.string.release_details_no_notes)
                    } else {
                        ""
                    }
                }
                if (isTv) {
                    Row(
                        Modifier.padding(20.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Column(
                            Modifier.weight(2f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ReleaseHeader(metadata, compact = true)
                            ReleaseChips(metadata, installedVersion, compact = true)
                            Spacer(Modifier.weight(1f))
                            ReleaseCloseButton(onDismiss, compact = true)
                        }
                        ReleaseNotes(
                            metadata = metadata,
                            notes = notes,
                            modifier = Modifier.weight(3f),
                            compact = true,
                            onOpenCommit = onOpenCommit
                        )
                    }
                } else {
                    Column(
                        Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        ReleaseHeader(metadata, compact = false)
                        ReleaseChips(metadata, installedVersion, compact = false)
                        ReleaseNotes(
                            metadata = metadata,
                            notes = notes,
                            modifier = Modifier.weight(1f, fill = false),
                            compact = false,
                            onOpenCommit = onOpenCommit
                        )
                        ReleaseCloseButton(onDismiss, compact = false)
                    }
                }
            } else {
                ReleaseStatus(
                    isLoading = isLoading,
                    onRetry = onRetry,
                    onDismiss = onDismiss,
                    compact = isTv
                )
            }
        }
    }
}

@Composable
private fun ReleaseHeader(metadata: GitHubReleaseMetadata, compact: Boolean) {
    val subtitle = listOf(
        versionLabel(metadata.tag),
        metadata.author,
        formatReleaseTime(metadata.publishedAt)
    ).filter { it.isNotBlank() }.joinToString(" • ")

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 12.dp)
    ) {
        Image(
            painter = painterResource(R.mipmap.ic_launcher11),
            contentDescription = stringResource(R.string.app_name),
            modifier = Modifier
                .size(if (compact) 44.dp else 52.dp)
                .clip(RoundedCornerShape(14.dp))
        )
        Column(Modifier.weight(1f)) {
            Text(
                text = metadata.title.ifBlank {
                    stringResource(R.string.mobilesettings_screen_what_s_new)
                },
                color = DialogText,
                fontSize = if (compact) 17.sp else 20.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    color = DialogMuted,
                    fontSize = if (compact) 11.sp else 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ReleaseChips(
    metadata: GitHubReleaseMetadata,
    installedVersion: String,
    compact: Boolean
) {
    val version = versionLabel(metadata.tag)
    val installed = installedVersion.substringBefore("-").ifBlank { installedVersion }

    if (compact) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            if (version.isNotBlank()) {
                ReleaseChip(Icons.Default.Tag, version, Modifier.weight(1f), compact = true)
            }
            ReleaseChip(
                Icons.Default.Build,
                stringResource(R.string.release_details_installed, installed),
                Modifier.weight(1f),
                compact = true
            )
        }
        return
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
    ) {
        if (version.isNotBlank()) ReleaseChip(Icons.Default.Tag, version)
        ReleaseChip(
            Icons.Default.Build,
            stringResource(R.string.release_details_installed, installed)
        )
        ReleaseChip(
            Icons.Default.Person,
            metadata.author.ifBlank { stringResource(R.string.release_details_unknown) }
        )
        ReleaseChip(
            Icons.Default.AccessTime,
            formatReleaseTime(metadata.publishedAt)
                .ifBlank { stringResource(R.string.release_details_unknown) }
        )
    }
}

@Composable
private fun ReleaseChip(
    icon: ImageVector,
    text: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Surface(color = DialogChip, shape = RoundedCornerShape(10.dp), modifier = modifier) {
        if (compact) {
            Row(
                Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(icon, null, tint = DialogAccent, modifier = Modifier.size(13.dp))
                Text(
                    text,
                    color = DialogText,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .widthIn(min = 78.dp, max = 116.dp)
                    .padding(horizontal = 8.dp, vertical = 7.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(icon, null, tint = DialogAccent, modifier = Modifier.size(24.dp))
                Text(
                    text,
                    color = DialogText,
                    fontSize = 9.sp,
                    lineHeight = 11.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ReleaseNotes(
    metadata: GitHubReleaseMetadata,
    notes: String,
    modifier: Modifier,
    compact: Boolean,
    onOpenCommit: (String) -> Unit
) {
    Column(
        modifier
            .clip(RoundedCornerShape(18.dp))
            .background(DialogNotesBackground)
            .verticalScroll(rememberScrollState())
            .focusable()
            .padding(if (compact) 12.dp else 14.dp)
    ) {
        Text(
            text = stringResource(
                R.string.update_tag_release_notes,
                metadata.tag.ifBlank { stringResource(R.string.update_tag_latest) }
            ),
            color = DialogMuted,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
        if (notes.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = notes,
                color = DialogText,
                fontSize = if (compact) 13.sp else 14.sp,
                lineHeight = if (compact) 19.sp else 21.sp
            )
        }
        metadata.commits.forEach { commit ->
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                Text("•", color = DialogText, fontSize = 15.sp)
                CommitChip(commit.sha, commit.url.isNotBlank()) { onOpenCommit(commit.url) }
                Text(
                    text = if (commit.author.isBlank()) {
                        commit.message
                    } else {
                        "${commit.message} @${commit.author}"
                    },
                    color = DialogText,
                    fontSize = if (compact) 13.sp else 14.sp,
                    lineHeight = if (compact) 19.sp else 21.sp,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun CommitChip(sha: String, enabled: Boolean, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Surface(
        color = if (focused) DialogDanger else DialogChip,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
            .focusable()
            .onFocusChanged { focused = it.isFocused }
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Text(
            text = sha.ifBlank { "commit" },
            color = DialogText,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun ReleaseCloseButton(onDismiss: () -> Unit, compact: Boolean) {
    Button(
        onClick = onDismiss,
        colors = ButtonDefaults.buttonColors(
            containerColor = DialogDanger,
            contentColor = Color.White
        ),
        shape = RoundedCornerShape(50),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(if (compact) 42.dp else 48.dp)
    ) {
        Icon(
            Icons.Default.Check,
            null,
            modifier = Modifier.size(if (compact) 16.dp else 18.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = stringResource(R.string.track_close),
            maxLines = 1,
            fontSize = if (compact) 13.sp else 14.sp
        )
    }
}

@Composable
private fun ReleaseStatus(
    isLoading: Boolean,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    compact: Boolean
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                color = DialogAccent,
                strokeWidth = 3.dp,
                modifier = Modifier.size(28.dp)
            )
        }
        Text(
            text = stringResource(
                if (isLoading) {
                    R.string.mobilesettings_screen_loading_release_notes
                } else {
                    R.string.release_details_error
                }
            ),
            color = DialogMuted,
            fontSize = if (compact) 13.sp else 14.sp,
            textAlign = TextAlign.Center
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (!isLoading) {
                TextButton(onClick = onRetry) {
                    Text(stringResource(R.string.no_streams_retry), color = DialogAccent)
                }
            }
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.track_close), color = DialogAccent)
            }
        }
    }
}

/** Release tags arrive as `v1.1.1011`; keep a single leading `v`. */
private fun versionLabel(tag: String): String = when {
    tag.isBlank() -> ""
    tag.startsWith("v", ignoreCase = true) -> tag
    else -> "v$tag"
}

/** "2027-01-01 05:32:39 UTC" from the ISO-8601 stamp GitHub publishes. */
private fun formatReleaseTime(raw: String): String = raw
    .replace("T", " ")
    .replace(Regex("\\.\\d+Z$"), " UTC")
    .replace("Z", " UTC")
    .trim()
