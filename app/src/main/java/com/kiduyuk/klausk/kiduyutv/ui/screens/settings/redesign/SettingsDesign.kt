package com.kiduyuk.klausk.kiduyutv.ui.screens.settings.redesign

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kiduyuk.klausk.kiduyutv.R

/**
 * Colours of the KiduyuTV settings redesign. The app ships a single dark theme,
 * so these are constants instead of a Material colour scheme.
 */
internal object SettingsColors {
    val Background = Color(0xFF0D0D10)
    val Card = Color(0xFF17171C)
    val Surface = Color(0xFF202027)
    val Divider = Color(0xFF2A2A33)
    val Text = Color(0xFFF4F4F6)
    val Muted = Color(0xFF9B9BA7)
    val Red = Color(0xFFE50914)
    val SoftRed = Color(0xFFFF5A62)
    val Green = Color(0xFF35D07F)
    val Amber = Color(0xFFFFBD31)
    val Sheet = Color(0xFF1B1B21)
    val Scrim = Color(0xAA000000)
    val ToastInk = Color(0xFF111111)
    val SwitchOff = Color(0xFF44444F)
    val SelectedOption = Color(0x1AE50914)
    val SelectedOptionBorder = Color(0x66E50914)
    val BannerBorder = Color(0xFF5B4616)
    val BannerBackground = Color(0xFF241D0D)
    val BannerBody = Color(0xFFCDBB8C)
    val BannerInk = Color(0xFF1B1400)
    val HeroStart = Color(0xFF2B1217)
    val AvatarStart = Color(0xFFFFBD31)
    val AvatarEnd = Color(0xFFE50914)
    val Handle = Color(0xFF55555F)
    val TraktGreen = Color(0xFF35D07F)
}

/** Per-row icon tints taken from the redesign. */
internal object SettingsTints {
    val Playback = Color(0xFFFF5A62)
    val LiveTv = Color(0xFF9366F4)
    val Language = Color(0xFF4EA8FF)
    val Storage = Color(0xFFFFBD31)
    val Updates = Color(0xFF35D07F)
    val Ad = Color(0xFFFF679A)
    val Sync = Color(0xFFFFBD31)
    val Link = Color(0xFF4EA8FF)
}

/** Line icons from the design's icon set, each a stroked 24dp VectorDrawable. */
internal enum class SetIcon(@DrawableRes val res: Int) {
    Back(R.drawable.ic_set_back),
    Go(R.drawable.ic_set_go),
    Search(R.drawable.ic_set_search),
    Play(R.drawable.ic_set_play),
    Tv(R.drawable.ic_set_tv),
    Sync(R.drawable.ic_set_sync),
    Data(R.drawable.ic_set_data),
    Globe(R.drawable.ic_set_globe),
    Info(R.drawable.ic_set_info),
    Chat(R.drawable.ic_set_chat),
    Heart(R.drawable.ic_set_heart),
    Shield(R.drawable.ic_set_shield),
    Bookmark(R.drawable.ic_set_bm),
    Down(R.drawable.ic_set_down),
    User(R.drawable.ic_set_user),
    Skip(R.drawable.ic_set_skip),
    Doc(R.drawable.ic_set_doc),
    Out(R.drawable.ic_set_out)
}

@Composable
internal fun LineIcon(
    icon: SetIcon,
    tint: Color = SettingsColors.Text,
    size: Dp = 21.dp
) {
    Icon(
        painter = painterResource(icon.res),
        contentDescription = null,
        tint = tint,
        modifier = Modifier.size(size)
    )
}

/** Poster placeholder gradient: `hsl(h 35% 30%)` towards the card colour, as in the design. */
internal fun posterGradientStart(index: Int): Color {
    val hues = listOf(260f, 20f, 130f, 205f, 320f, 45f, 95f, 175f)
    return Color.hsl(hues[index % hues.size], 0.35f, 0.30f)
}
