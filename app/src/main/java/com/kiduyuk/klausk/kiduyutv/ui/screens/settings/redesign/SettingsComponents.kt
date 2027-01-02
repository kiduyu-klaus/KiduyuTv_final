package com.kiduyuk.klausk.kiduyutv.ui.screens.settings.redesign

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import coil.compose.AsyncImage

/** Sticky page header: optional round back button, then the title. */
@Composable
internal fun SettingsHeader(
    title: String,
    onBack: (() -> Unit)?,
    backDescription: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (onBack != null) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(SettingsColors.Card)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                IconBack(backDescription)
            }
        }
        Text(
            text = title,
            color = SettingsColors.Text,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.4).sp
        )
    }
}

@Composable
private fun IconBack(description: String) {
    androidx.compose.material3.Icon(
        painter = androidx.compose.ui.res.painterResource(SetIcon.Back.res),
        contentDescription = description,
        tint = SettingsColors.Text,
        modifier = Modifier.size(21.dp)
    )
}

/** Uppercase group label above a card. */
@Composable
internal fun SettingsSectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        color = SettingsColors.Muted,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.9.sp,
        modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 20.dp, bottom = 8.dp)
    )
}

/** Card container: 20dp corners, 12dp gap below, optional hero gradient. */
@Composable
internal fun SettingsCard(
    modifier: Modifier = Modifier,
    heroGradient: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
            .clip(RoundedCornerShape(20.dp))
            .then(
                if (heroGradient) {
                    Modifier.background(
                        Brush.linearGradient(
                            listOf(SettingsColors.HeroStart, SettingsColors.Card)
                        )
                    )
                } else {
                    Modifier.background(SettingsColors.Card)
                }
            ),
        content = content
    )
}

/**
 * One settings row. Rows with a switch toggle on tap anywhere, rows with [onClick]
 * navigate, and rows with neither are inert, matching the prototype's behaviour.
 */
@Composable
internal fun SettingsRow(
    title: String,
    subtitle: String? = null,
    icon: SetIcon? = null,
    iconTint: Color = SettingsColors.Text,
    value: String? = null,
    switchValue: Boolean? = null,
    onSwitchChange: ((Boolean) -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    danger: Boolean = false,
    showChevron: Boolean = true,
    topDivider: Boolean = true,
    trailing: (@Composable () -> Unit)? = null
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        if (topDivider) {
            HorizontalDivider(color = SettingsColors.Divider, thickness = 1.dp)
        }
        val interaction = remember { MutableInteractionSource() }
        val actionModifier: Modifier = when {
            switchValue != null && onSwitchChange != null && enabled ->
                Modifier.toggleable(
                    value = switchValue,
                    interactionSource = interaction,
                    indication = null,
                    role = Role.Switch,
                    onValueChange = onSwitchChange
                )
            onClick != null ->
                Modifier.clickable(
                    enabled = enabled,
                    interactionSource = interaction,
                    indication = null,
                    onClick = onClick
                )
            else -> Modifier
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(actionModifier)
                .alpha(if (enabled) 1f else 0.38f)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            if (icon != null) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(SettingsColors.Surface),
                    contentAlignment = Alignment.Center
                ) {
                    LineIcon(icon, tint = if (danger) SettingsColors.SoftRed else iconTint)
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = if (danger) SettingsColors.SoftRed else SettingsColors.Text,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        color = SettingsColors.Muted,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(top = 1.dp)
                    )
                }
            }
            when {
                switchValue != null -> SettingsSwitch(
                    checked = switchValue,
                    enabled = enabled,
                    onCheckedChange = null
                )
                trailing != null -> trailing()
                value != null -> Text(
                    text = value,
                    color = SettingsColors.Muted,
                    fontSize = 13.sp,
                    maxLines = 1
                )
                showChevron -> LineIcon(SetIcon.Go, tint = SettingsColors.Muted)
            }
        }
    }
}

/** 48x28 switch with a 22dp thumb, red when on. */
@Composable
internal fun SettingsSwitch(
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: ((Boolean) -> Unit)?
) {
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 23.dp else 3.dp,
        animationSpec = tween(200),
        label = "settingsSwitchThumb"
    )
    val trackColor by animateColorAsState(
        targetValue = if (checked) SettingsColors.Red else SettingsColors.SwitchOff,
        animationSpec = tween(200),
        label = "settingsSwitchTrack"
    )
    Box(
        modifier = Modifier
            .size(width = 48.dp, height = 28.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(trackColor)
            .then(
                if (onCheckedChange != null) {
                    Modifier.clickable(enabled = enabled) { onCheckedChange(!checked) }
                } else {
                    Modifier
                }
            )
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset, y = 3.dp)
                .size(22.dp)
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}

/** Search field from the redesign: card-coloured pill with a leading magnifier. */
@Composable
internal fun SettingsSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    imeAction: ImeAction = ImeAction.Search,
    onImeAction: (() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 14.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(SettingsColors.Card)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        LineIcon(SetIcon.Search, tint = SettingsColors.Muted)
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(color = SettingsColors.Text, fontSize = 15.sp),
            cursorBrush = SolidColor(SettingsColors.Red),
            keyboardOptions = KeyboardOptions(imeAction = imeAction),
            keyboardActions = KeyboardActions(onAny = { onImeAction?.invoke() }),
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 13.dp),
            decorationBox = { innerTextField ->
                Box {
                    if (value.isEmpty()) {
                        Text(placeholder, color = SettingsColors.Muted, fontSize = 15.sp)
                    }
                    innerTextField()
                }
            }
        )
    }
}

/**
 * Chip row with the selected chip inverted like the design. The row scrolls by
 * default; [wrap] lays the chips out on several lines instead, which keeps a
 * long set such as the profile tabs fully visible without a hidden scroll.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SettingsChips(
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    wrap: Boolean = false
) {
    if (wrap) {
        FlowRow(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { option ->
                SettingsChip(
                    label = option,
                    selected = option == selected,
                    onClick = { onSelect(option) }
                )
            }
        }
    } else {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { option ->
                SettingsChip(
                    label = option,
                    selected = option == selected,
                    onClick = { onSelect(option) }
                )
            }
        }
    }
}

@Composable
private fun SettingsChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (selected) SettingsColors.Text else SettingsColors.Surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            color = if (selected) Color.Black else SettingsColors.Text,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

/** Amber notice with an optional action pill. */
@Composable
internal fun SettingsBanner(
    title: String,
    subtitle: String,
    actionLabel: String?,
    onAction: (() -> Unit)?
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(SettingsColors.BannerBackground)
            .border(1.dp, SettingsColors.BannerBorder, RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = SettingsColors.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = SettingsColors.BannerBody, fontSize = 12.5.sp)
        }
        if (actionLabel != null && onAction != null) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(SettingsColors.Amber)
                    .clickable(onClick = onAction)
                    .padding(horizontal = 13.dp, vertical = 7.dp)
            ) {
                Text(
                    text = actionLabel,
                    color = SettingsColors.BannerInk,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/** Full-width button: [SettingsButtonStyle.Primary] is the red call to action. */
internal enum class SettingsButtonStyle { Surface, Primary, Ghost }

@Composable
internal fun SettingsButton(
    text: String,
    onClick: () -> Unit,
    style: SettingsButtonStyle = SettingsButtonStyle.Surface,
    enabled: Boolean = true
) {
    val background = when (style) {
        SettingsButtonStyle.Surface -> SettingsColors.Surface
        SettingsButtonStyle.Primary -> SettingsColors.Red
        SettingsButtonStyle.Ghost -> Color.Transparent
    }
    val contentColor = when (style) {
        SettingsButtonStyle.Ghost -> SettingsColors.SoftRed
        else -> SettingsColors.Text
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(background)
            .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier.alpha(0.38f))
            .padding(vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = contentColor,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
    }
}

/** Bottom sheet with the 40x4 handle and 28dp top corners. */
@Composable
internal fun SettingsSheet(
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val screenHeight = LocalConfiguration.current.screenHeightDp.dp
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(SettingsColors.Scrim)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                ),
            contentAlignment = Alignment.BottomCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = screenHeight * 0.88f)
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(SettingsColors.Sheet)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .imePadding()
                    .navigationBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, bottom = 20.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp, bottom = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 40.dp, height = 4.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(SettingsColors.Handle)
                    )
                }
                content()
            }
        }
    }
}

@Composable
internal fun SettingsSheetTitle(text: String) {
    Text(
        text = text,
        color = SettingsColors.Text,
        fontSize = 20.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(bottom = 4.dp)
    )
}

@Composable
internal fun SettingsNote(text: String, center: Boolean = false) {
    Text(
        text = text,
        color = SettingsColors.Muted,
        fontSize = 13.sp,
        textAlign = if (center) TextAlign.Center else TextAlign.Start,
        modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 12.dp)
    )
}

/** One selectable option inside a picker sheet. */
@Composable
internal fun SettingsOption(
    title: String,
    subtitle: String?,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 6.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) SettingsColors.SelectedOption else Color.Transparent)
            .border(
                width = 1.dp,
                color = if (selected) SettingsColors.SelectedOptionBorder else Color.Transparent,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = SettingsColors.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, color = SettingsColors.Muted, fontSize = 12.5.sp)
            }
        }
        Text(
            text = "✓",
            color = SettingsColors.SoftRed,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.alpha(if (selected) 1f else 0f)
        )
    }
}

/** Scrollable option list used by every picker. */
@Composable
internal fun SettingsOptionList(
    modifier: Modifier = Modifier,
    maxHeight: Int = 420,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = maxHeight.dp)
            .verticalScroll(rememberScrollState())
            .padding(top = 4.dp),
        content = content
    )
}

/** Light-on-dark toast pinned above the navigation bar. */
@Composable
internal fun SettingsToast(text: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        Box(
            modifier = Modifier
                .padding(start = 16.dp, end = 16.dp, bottom = 24.dp)
                .navigationBarsPadding()
                .clip(RoundedCornerShape(14.dp))
                .background(SettingsColors.Text)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Text(
                text = text,
                color = SettingsColors.ToastInk,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

/** Half-width shortcut tile from the Home page. */
@Composable
internal fun SettingsQuickTile(
    icon: SetIcon,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(SettingsColors.Card)
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        LineIcon(icon, tint = SettingsColors.Text)
        Text(title, color = SettingsColors.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Text(subtitle, color = SettingsColors.Muted, fontSize = 12.sp)
    }
}

/** One cell of the three-column stats strip. */
@Composable
internal fun SettingsStatCell(
    value: String,
    label: String,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 4.dp, vertical = 11.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, color = SettingsColors.Text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text(label, color = SettingsColors.Muted, fontSize = 12.sp)
    }
}

/** Gradient initials avatar used by the Home and Account cards. */
@Composable
internal fun SettingsAvatar(
    initials: String,
    size: Int = 52,
    fontSize: Int = 17,
    surface: Boolean = false,
    photoUrl: String? = null
) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(CircleShape)
            .then(
                if (surface) {
                    Modifier.background(SettingsColors.Surface)
                } else {
                    Modifier.background(
                        Brush.linearGradient(
                            listOf(SettingsColors.AvatarStart, SettingsColors.AvatarEnd)
                        )
                    )
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        if (!photoUrl.isNullOrBlank()) {
            AsyncImage(
                model = photoUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = initials,
                color = SettingsColors.Text,
                fontSize = fontSize.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

/** Keyboard-friendly text field used by the sheets that need typed input. */
@Composable
internal fun SettingsTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Done
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SettingsColors.Card)
            .padding(horizontal = 14.dp, vertical = 13.dp)
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(color = SettingsColors.Text, fontSize = 15.sp),
            cursorBrush = SolidColor(SettingsColors.Red),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
            decorationBox = { inner ->
                Box {
                    if (value.isEmpty()) {
                        Text(placeholder, color = SettingsColors.Muted, fontSize = 15.sp)
                    }
                    inner()
                }
            }
        )
    }
}

/** Dashed placeholder block, used while the Trakt WebView is not ready. */
@Composable
internal fun SettingsDashedPlaceholder(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .border(1.dp, SettingsColors.Divider, RoundedCornerShape(20.dp))
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content
    )
}

/** Space between the last card and the bottom edge of a scrolling page. */
@Composable
internal fun SettingsPageFooterSpacer() {
    Spacer(modifier = Modifier.height(28.dp))
}
