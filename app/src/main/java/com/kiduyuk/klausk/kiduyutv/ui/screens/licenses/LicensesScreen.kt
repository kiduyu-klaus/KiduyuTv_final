package com.kiduyuk.klausk.kiduyutv.ui.screens.licenses

import android.content.Context
import android.content.Intent
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.kiduyuk.klausk.kiduyutv.R
import com.kiduyuk.klausk.kiduyutv.ui.theme.PrimaryRed
import com.kiduyuk.klausk.kiduyutv.ui.theme.TextPrimary
import com.kiduyuk.klausk.kiduyutv.ui.theme.TextSecondary
import com.kiduyuk.klausk.kiduyutv.ui.theme.TextTertiary

private val PageBackground = Color(0xFF0A0A0A)
private val CardSurface = Color(0xFF151515)
private val LinkGreen = Color(0xFF4ADE80)
private val Hairline = Color(0x14FFFFFF)

private const val APP_REPOSITORY_URL = "https://github.com/kiduyu-klaus/KiduyuTv_final"

/**
 * One attributed component: the app itself, a data source, a service or a library.
 *
 * [icon] is null for the entries that read better as plain text, which is how the
 * app's own licence and the playback stack are presented.
 */
private data class LicenseEntry(
    val title: String,
    val body: String,
    val url: String? = null,
    val icon: ImageVector? = null,
    val iconTint: Color = Color.White,
    val iconBackground: Color = Color(0xFF1F1F1F)
)

private data class LicenseSection(val title: String, val entries: List<LicenseEntry>)

/**
 * Licences and attributions for the app, everything it talks to, and the libraries
 * it ships. Shared by the TV and phone settings screens; [isTv] scales the type and
 * the focus affordances for a ten-foot layout.
 */
@Composable
fun LicensesScreen(
    onBackClick: () -> Unit,
    isTv: Boolean = false
) {
    val context = LocalContext.current
    val sections = remember(context) { buildSections(context) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(PageBackground),
        contentPadding = PaddingValues(
            start = if (isTv) 48.dp else 20.dp,
            end = if (isTv) 48.dp else 20.dp,
            top = if (isTv) 40.dp else 24.dp,
            bottom = 40.dp
        )
    ) {
        item(key = "header") {
            Header(onBackClick = onBackClick, isTv = isTv)
        }
        sections.forEach { section ->
            item(key = "section-${section.title}") {
                SectionHeader(title = section.title, isTv = isTv)
            }
            items(
                items = section.entries,
                key = { entry -> "${section.title}-${entry.title}" }
            ) { entry ->
                LicenseCard(entry = entry, isTv = isTv)
            }
            item(key = "section-end-${section.title}") {
                Spacer(modifier = Modifier.height(if (isTv) 8.dp else 4.dp))
            }
        }
    }
}

@Composable
private fun Header(onBackClick: () -> Unit, isTv: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = if (isTv) 24.dp else 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBackClick,
            modifier = Modifier.size(if (isTv) 56.dp else 44.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.licenses_back),
                tint = TextPrimary,
                modifier = Modifier.size(if (isTv) 32.dp else 26.dp)
            )
        }
        Spacer(modifier = Modifier.width(if (isTv) 16.dp else 10.dp))
        Text(
            text = stringResource(R.string.licenses_title),
            color = TextPrimary,
            fontSize = if (isTv) 46.sp else 34.sp,
            lineHeight = if (isTv) 52.sp else 38.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
private fun SectionHeader(title: String, isTv: Boolean) {
    Text(
        text = title.uppercase(),
        color = TextTertiary,
        fontSize = if (isTv) 16.sp else 12.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = if (isTv) 2.sp else 1.4.sp,
        modifier = Modifier.padding(
            top = if (isTv) 36.dp else 28.dp,
            bottom = if (isTv) 16.dp else 12.dp
        )
    )
}

@Composable
private fun LicenseCard(entry: LicenseEntry, isTv: Boolean) {
    val context = LocalContext.current
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val shape = RoundedCornerShape(if (isTv) 16.dp else 12.dp)
    val url = entry.url

    val base = Modifier
        .fillMaxWidth()
        .padding(bottom = if (isTv) 12.dp else 8.dp)
        .clip(shape)
        .background(CardSurface)
        .border(
            width = if (isFocused && isTv) 2.dp else 1.dp,
            color = if (isFocused && isTv) PrimaryRed else Hairline,
            shape = shape
        )
    // Only entries with a destination take focus, so the d-pad does not stop on
    // rows that cannot be activated.
    val cardModifier = if (url == null) {
        base
    } else {
        base
            .clickable(interactionSource = interactionSource, indication = null) {
                openUrl(context, url)
            }
            .focusable(interactionSource = interactionSource)
    }

    Row(
        modifier = cardModifier.padding(if (isTv) 20.dp else 16.dp),
        verticalAlignment = Alignment.Top
    ) {
        entry.icon?.let { icon ->
            IconTile(icon = icon, tint = entry.iconTint, background = entry.iconBackground, isTv = isTv)
            Spacer(modifier = Modifier.width(if (isTv) 16.dp else 14.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.title,
                color = TextPrimary,
                fontSize = if (isTv) 24.sp else 18.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(if (isTv) 6.dp else 4.dp))
            Text(
                text = entry.body,
                color = TextSecondary,
                fontSize = if (isTv) 18.sp else 14.sp,
                lineHeight = if (isTv) 26.sp else 20.sp
            )
            if (url != null) {
                Spacer(modifier = Modifier.height(if (isTv) 10.dp else 8.dp))
                Text(
                    text = url,
                    color = LinkGreen,
                    fontSize = if (isTv) 16.sp else 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (url != null) {
            Spacer(modifier = Modifier.width(if (isTv) 12.dp else 8.dp))
            Icon(
                imageVector = Icons.Filled.OpenInNew,
                contentDescription = stringResource(R.string.licenses_open_link),
                tint = TextTertiary,
                modifier = Modifier.size(if (isTv) 24.dp else 18.dp)
            )
        }
    }
}

@Composable
private fun IconTile(icon: ImageVector, tint: Color, background: Color, isTv: Boolean) {
    Row(
        modifier = Modifier
            .size(if (isTv) 56.dp else 44.dp)
            .clip(RoundedCornerShape(if (isTv) 14.dp else 10.dp))
            .background(background),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(if (isTv) 30.dp else 24.dp)
        )
    }
}

private fun openUrl(context: Context, url: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
    }
}

private fun buildSections(context: Context): List<LicenseSection> {
    fun text(@StringRes id: Int) = context.getString(id)
    return listOf(
        LicenseSection(
            title = text(R.string.licenses_section_app_license),
            entries = listOf(
                LicenseEntry(
                    title = "KiduyuTV",
                    body = text(R.string.licenses_app_license_body),
                    url = APP_REPOSITORY_URL
                )
            )
        ),
        LicenseSection(
            title = text(R.string.licenses_section_data_services),
            entries = listOf(
                LicenseEntry(
                    title = "The Movie Database (TMDB)",
                    body = text(R.string.licenses_tmdb_body),
                    url = "https://www.themoviedb.org",
                    icon = Icons.Filled.Movie,
                    iconBackground = Color(0xFF0D253F)
                ),
                LicenseEntry(
                    title = "Trakt",
                    body = text(R.string.licenses_trakt_body),
                    url = "https://trakt.tv",
                    icon = Icons.Filled.CheckCircle,
                    iconTint = Color(0xFFFF5A5F),
                    iconBackground = Color(0xFF3A0E10)
                ),
                LicenseEntry(
                    title = "OpenSubtitles",
                    body = text(R.string.licenses_opensubtitles_body),
                    url = "https://www.opensubtitles.com",
                    icon = Icons.Filled.Subtitles,
                    iconBackground = Color(0xFF14243D)
                ),
                LicenseEntry(
                    title = "SubDL",
                    body = text(R.string.licenses_subdl_body),
                    url = "https://subdl.com",
                    icon = Icons.Filled.ClosedCaption,
                    iconBackground = Color(0xFF26201A)
                ),
                LicenseEntry(
                    title = "Firebase",
                    body = text(R.string.licenses_firebase_body),
                    url = "https://firebase.google.com",
                    icon = Icons.Filled.LocalFireDepartment,
                    iconTint = Color(0xFFFFCA28),
                    iconBackground = Color(0xFF2B1F05)
                ),
                LicenseEntry(
                    title = "GitHub",
                    body = text(R.string.licenses_github_body),
                    url = "https://github.com",
                    icon = Icons.Filled.Code,
                    iconBackground = Color(0xFF24292E)
                ),
                LicenseEntry(
                    title = "World IP TV",
                    body = text(R.string.licenses_world_iptv_body),
                    url = "https://github.com/Kkbrothers8795/world_ip_tv",
                    icon = Icons.Filled.LiveTv,
                    iconBackground = Color(0xFF10263A)
                ),
                LicenseEntry(
                    title = text(R.string.licenses_country_flags_title),
                    body = text(R.string.licenses_country_flags_body),
                    url = "https://github.com/hampusborgos/country-flags",
                    icon = Icons.Filled.Flag,
                    iconBackground = Color(0xFF1B2A1B)
                ),
                LicenseEntry(
                    title = "EasyList, EasyPrivacy & Fanboy",
                    body = text(R.string.licenses_easylist_body),
                    url = "https://easylist.to",
                    icon = Icons.Filled.Block,
                    iconTint = Color(0xFFFF8A80),
                    iconBackground = Color(0xFF2A1616)
                ),
                LicenseEntry(
                    title = text(R.string.licenses_stream_sources_title),
                    body = text(R.string.licenses_stream_sources_body),
                    icon = Icons.Filled.PlayCircle,
                    iconBackground = Color(0xFF1A2634)
                ),
                LicenseEntry(
                    title = "Unity Ads",
                    body = text(R.string.licenses_unity_ads_body),
                    url = "https://unity.com/legal/game-player-and-app-user-privacy-policy",
                    icon = Icons.Filled.Campaign,
                    iconBackground = Color(0xFF262626)
                ),
                LicenseEntry(
                    title = "Google AdMob",
                    body = text(R.string.licenses_admob_body),
                    url = "https://policies.google.com/technologies/ads",
                    icon = Icons.Filled.MonetizationOn,
                    iconTint = Color(0xFF81C784),
                    iconBackground = Color(0xFF10233F)
                ),
                LicenseEntry(
                    title = "Start.io",
                    body = text(R.string.licenses_startio_body),
                    url = "https://www.start.io/policy/privacy-policy/",
                    icon = Icons.Filled.PlayArrow,
                    iconBackground = Color(0xFF2A2410)
                ),
                LicenseEntry(
                    title = "InMobi",
                    body = text(R.string.licenses_inmobi_body),
                    url = "https://www.inmobi.com/privacy-policy",
                    icon = Icons.Filled.Smartphone,
                    iconBackground = Color(0xFF1A2430)
                ),
                LicenseEntry(
                    title = "Wortise",
                    body = text(R.string.licenses_wortise_body),
                    url = "https://wortise.com",
                    icon = Icons.Filled.Public,
                    iconBackground = Color(0xFF202020)
                )
            )
        ),
        LicenseSection(
            title = text(R.string.licenses_section_playback),
            entries = listOf(
                LicenseEntry(
                    title = "AndroidX Media3 ExoPlayer 1.5.1",
                    body = text(R.string.licenses_media3_body),
                    url = "https://www.apache.org/licenses/LICENSE-2.0"
                ),
                LicenseEntry(
                    title = "Jetpack Compose & AndroidX",
                    body = text(R.string.licenses_compose_body),
                    url = "https://www.apache.org/licenses/LICENSE-2.0"
                ),
                LicenseEntry(
                    title = "Kotlin",
                    body = text(R.string.licenses_kotlin_body),
                    url = "https://www.apache.org/licenses/LICENSE-2.0"
                ),
                LicenseEntry(
                    title = "OkHttp, Retrofit, Gson & Coil",
                    body = text(R.string.licenses_networking_body),
                    url = "https://www.apache.org/licenses/LICENSE-2.0"
                )
            )
        )
    )
}
