package com.kiduyuk.klausk.kiduyutv.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kiduyuk.klausk.kiduyutv.R
import com.kiduyuk.klausk.kiduyutv.ui.theme.PrimaryRed
import com.kiduyuk.klausk.kiduyutv.ui.theme.TextPrimary
import com.kiduyuk.klausk.kiduyutv.ui.theme.TextSecondary
import com.kiduyuk.klausk.kiduyutv.util.SettingsManager

private val DialogSurface = Color(0xFF262626)
private val DialogBorder = Color(0xFF3D3D3D)
private val DialogButton = Color(0xFF3A3A3A)
private val DialogButtonFocused = Color(0xFF4A4A4A)
private val DialogHighlight = Color(0x33FFFFFF)

/**
 * Release channel picker. Selecting a channel applies immediately and closes the
 * dialog, which is why the only button is Cancel.
 */
@Composable
fun UpdateChannelDialog(
    selectedChannel: String,
    isTv: Boolean,
    onChannelSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val screen = LocalConfiguration.current
        val dialogWidth = if (isTv) {
            (screen.screenWidthDp * 0.5f).dp.coerceAtMost(520.dp)
        } else {
            (screen.screenWidthDp * 0.9f).dp
        }
        val selectedFocusRequester = remember { FocusRequester() }

        Surface(
            modifier = Modifier
                .width(dialogWidth)
                .heightIn(max = if (isTv) 420.dp else 560.dp),
            shape = RoundedCornerShape(if (isTv) 24.dp else 28.dp),
            color = DialogSurface,
            border = BorderStroke(1.dp, DialogBorder),
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier.padding(if (isTv) 20.dp else 24.dp),
                verticalArrangement = Arrangement.spacedBy(if (isTv) 6.dp else 10.dp)
            ) {
                Text(
                    text = stringResource(R.string.update_channel),
                    color = TextPrimary,
                    fontSize = if (isTv) 20.sp else 22.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = if (isTv) 6.dp else 10.dp)
                )

                ChannelOption(
                    title = stringResource(R.string.update_channel_stable),
                    description = stringResource(R.string.update_channel_stable_description),
                    selected = selectedChannel != SettingsManager.CHANNEL_BETA,
                    isTv = isTv,
                    focusRequester = if (selectedChannel != SettingsManager.CHANNEL_BETA) {
                        selectedFocusRequester
                    } else {
                        null
                    },
                    onClick = { onChannelSelected(SettingsManager.CHANNEL_STABLE) }
                )

                ChannelOption(
                    title = stringResource(R.string.update_channel_beta),
                    description = stringResource(R.string.update_channel_beta_description),
                    selected = selectedChannel == SettingsManager.CHANNEL_BETA,
                    isTv = isTv,
                    focusRequester = if (selectedChannel == SettingsManager.CHANNEL_BETA) {
                        selectedFocusRequester
                    } else {
                        null
                    },
                    onClick = { onChannelSelected(SettingsManager.CHANNEL_BETA) }
                )

                Spacer(modifier = Modifier.height(if (isTv) 6.dp else 12.dp))

                val cancelInteraction = remember { MutableInteractionSource() }
                val cancelFocused by cancelInteraction.collectIsFocusedAsState()

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isTv) 48.dp else 56.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(if (cancelFocused) DialogButtonFocused else DialogButton)
                        .border(
                            width = if (cancelFocused) 2.dp else 0.dp,
                            color = if (cancelFocused) PrimaryRed else Color.Transparent,
                            shape = RoundedCornerShape(28.dp)
                        )
                        .clickable(
                            interactionSource = cancelInteraction,
                            indication = null,
                            onClick = onDismiss
                        )
                        .focusable(interactionSource = cancelInteraction),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.medialistfilters_cancel),
                        color = TextPrimary,
                        fontSize = if (isTv) 16.sp else 17.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        if (isTv) {
            LaunchedEffect(Unit) {
                runCatching { selectedFocusRequester.requestFocus() }
            }
        }
    }
}

@Composable
private fun ChannelOption(
    title: String,
    description: String,
    selected: Boolean,
    isTv: Boolean,
    focusRequester: FocusRequester?,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val isFocused by interaction.collectIsFocusedAsState()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (isFocused) DialogHighlight else Color.Transparent)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .then(
                if (focusRequester != null) {
                    Modifier.focusRequester(focusRequester)
                } else {
                    Modifier
                }
            )
            .focusable(interactionSource = interaction)
            .padding(horizontal = 8.dp, vertical = if (isTv) 8.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioRing(selected = selected, isTv = isTv)
        Spacer(modifier = Modifier.width(if (isTv) 14.dp else 16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = TextPrimary,
                fontSize = if (isTv) 16.sp else 17.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = description,
                color = TextSecondary,
                fontSize = if (isTv) 13.sp else 15.sp,
                lineHeight = if (isTv) 18.sp else 21.sp
            )
        }
    }
}

@Composable
private fun RadioRing(selected: Boolean, isTv: Boolean) {
    val ringSize = if (isTv) 24.dp else 26.dp
    Box(
        modifier = Modifier
            .size(ringSize)
            .clip(CircleShape)
            .border(
                width = 2.dp,
                color = if (selected) PrimaryRed else TextSecondary.copy(alpha = 0.6f),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .size(ringSize / 2)
                    .clip(CircleShape)
                    .background(PrimaryRed)
            )
        }
    }
}
