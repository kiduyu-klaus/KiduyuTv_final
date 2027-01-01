package com.kiduyuk.klausk.kiduyutv.ui.screens.settings.redesign

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kiduyuk.klausk.kiduyutv.R

private const val APACHE_LICENSE_URL = "https://www.apache.org/licenses/LICENSE-2.0"
private const val APP_REPOSITORY_URL = "https://github.com/kiduyu-klaus/KiduyuTv_final"

private class LicenseRow(
    val title: String,
    val body: String,
    val url: String?,
    val icon: SetIcon,
    val pngRes: Int? = null
)

/**
 * Licences page of the redesign: a proprietary-software note, then one card for the
 * data and services the app talks to and one for the playback stack. Every row with
 * a URL opens it.
 */
@Composable
fun SettingsLicensesPage(onBackClick: () -> Unit) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SettingsColors.Background)
            .statusBarsPadding()
    ) {
        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
            SettingsHeader(
                title = stringResource(R.string.settings2_page_licenses),
                onBack = onBackClick,
                backDescription = stringResource(R.string.licenses_back)
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .navigationBarsPadding()
        ) {
        SettingsNote(stringResource(R.string.licenses_app_license_body), center = false)

        SettingsSectionLabel(stringResource(R.string.settings2_label_data_services))
        SettingsCard {
            val services = listOf(
                LicenseRow(
                    title = "KiduyuTV",
                    body = stringResource(R.string.licenses_app_license_body),
                    url = APP_REPOSITORY_URL,
                    icon = SetIcon.Doc
                ),
                LicenseRow(
                    title = "The Movie Database (TMDB)",
                    body = stringResource(R.string.licenses_tmdb_body),
                    url = "https://www.themoviedb.org",
                    icon = SetIcon.Doc,
                    pngRes = R.drawable.tmdb
                ),
                LicenseRow(
                    title = "Trakt",
                    body = stringResource(R.string.licenses_trakt_body),
                    url = "https://trakt.tv",
                    icon = SetIcon.Doc,
                    pngRes = R.drawable.trakt
                ),
                LicenseRow(
                    title = "OpenSubtitles",
                    body = stringResource(R.string.licenses_opensubtitles_body),
                    url = "https://www.opensubtitles.com",
                    icon = SetIcon.Doc
                ),
                LicenseRow(
                    title = "SubDL",
                    body = stringResource(R.string.licenses_subdl_body),
                    url = "https://subdl.com",
                    icon = SetIcon.Doc
                ),
                LicenseRow(
                    title = "Firebase",
                    body = stringResource(R.string.licenses_firebase_body),
                    url = "https://firebase.google.com",
                    icon = SetIcon.Doc,
                    pngRes = R.drawable.firebase
                ),
                LicenseRow(
                    title = "GitHub",
                    body = stringResource(R.string.licenses_github_body),
                    url = "https://github.com",
                    icon = SetIcon.Doc,
                    pngRes = R.drawable.github_light
                ),
                LicenseRow(
                    title = "World IP TV",
                    body = stringResource(R.string.licenses_world_iptv_body),
                    url = "https://github.com/Kkbrothers8795/world_ip_tv",
                    icon = SetIcon.Tv
                ),
                LicenseRow(
                    title = stringResource(R.string.licenses_country_flags_title),
                    body = stringResource(R.string.licenses_country_flags_body),
                    url = "https://github.com/hampusborgos/country-flags",
                    icon = SetIcon.Globe
                ),
                LicenseRow(
                    title = "EasyList, EasyPrivacy & Fanboy",
                    body = stringResource(R.string.licenses_easylist_body),
                    url = "https://easylist.to",
                    icon = SetIcon.Shield
                ),
                LicenseRow(
                    title = stringResource(R.string.licenses_stream_sources_title),
                    body = stringResource(R.string.licenses_stream_sources_body),
                    url = null,
                    icon = SetIcon.Play
                )
            )
            services.forEachIndexed { index, row ->
                LicenseEntryRow(row = row, topDivider = index > 0, onClick = { row.url?.let { openUrl(context, it) } })
            }
        }

        SettingsSectionLabel(stringResource(R.string.settings2_label_ads))
        SettingsCard {
            val adNetworks = listOf(
                LicenseRow(
                    title = "Unity Ads",
                    body = stringResource(R.string.licenses_unity_ads_body),
                    url = "https://unity.com/legal/game-player-and-app-user-privacy-policy",
                    icon = SetIcon.Doc,
                    pngRes = R.drawable.unity
                ),
                LicenseRow(
                    title = "Google AdMob",
                    body = stringResource(R.string.licenses_admob_body),
                    url = "https://policies.google.com/technologies/ads",
                    icon = SetIcon.Doc,
                    pngRes = R.drawable.google_admob
                ),
                LicenseRow(
                    title = "Start.io",
                    body = stringResource(R.string.licenses_startio_body),
                    url = "https://www.start.io/policy/privacy-policy/",
                    icon = SetIcon.Doc,
                    pngRes = R.drawable.start_io
                ),
                LicenseRow(
                    title = "InMobi",
                    body = stringResource(R.string.licenses_inmobi_body),
                    url = "https://www.inmobi.com/privacy-policy",
                    icon = SetIcon.Doc,
                    pngRes = R.drawable.inmobi
                ),
                LicenseRow(
                    title = "Wortise",
                    body = stringResource(R.string.licenses_wortise_body),
                    url = "https://wortise.com",
                    icon = SetIcon.Doc,
                    pngRes = R.drawable.wortise
                )
            )
            adNetworks.forEachIndexed { index, row ->
                LicenseEntryRow(row = row, topDivider = index > 0, onClick = { row.url?.let { openUrl(context, it) } })
            }
        }

        SettingsSectionLabel(stringResource(R.string.settings2_label_playback_license))
        SettingsCard {
            val libraries = listOf(
                LicenseRow(
                    title = "AndroidX Media3 ExoPlayer 1.5.1",
                    body = stringResource(R.string.licenses_media3_body),
                    url = APACHE_LICENSE_URL,
                    icon = SetIcon.Doc,
                    pngRes = R.drawable.android_jetpack
                ),
                LicenseRow(
                    title = "Jetpack Compose & AndroidX",
                    body = stringResource(R.string.licenses_compose_body),
                    url = APACHE_LICENSE_URL,
                    icon = SetIcon.Doc,
                    pngRes = R.drawable.jetpack_compose
                ),
                LicenseRow(
                    title = "Kotlin",
                    body = stringResource(R.string.licenses_kotlin_body),
                    url = APACHE_LICENSE_URL,
                    icon = SetIcon.Doc,
                    pngRes = R.drawable.kotlin
                ),
                LicenseRow(
                    title = "OkHttp, Retrofit, Gson & Coil",
                    body = stringResource(R.string.licenses_networking_body),
                    url = APACHE_LICENSE_URL,
                    icon = SetIcon.Doc
                )
            )
            libraries.forEachIndexed { index, row ->
                LicenseEntryRow(row = row, topDivider = index > 0, onClick = { row.url?.let { openUrl(context, it) } })
            }
        }
        SettingsPageFooterSpacer()
        }
    }
}

/** Attribution row with a 68dp logo tile and a trailing external-link glyph. */
@Composable
private fun LicenseEntryRow(
    row: LicenseRow,
    topDivider: Boolean,
    onClick: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        if (topDivider) {
            HorizontalDivider(color = SettingsColors.Divider, thickness = 1.dp)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = row.url != null, onClick = onClick)
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            Box(
                modifier = Modifier
                    .widthIn(min = 68.dp)
                    .heightIn(min = 38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(SettingsColors.Surface),
                contentAlignment = Alignment.Center
            ) {
                if (row.pngRes != null) {
                    Image(
                        painter = painterResource(row.pngRes),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .widthIn(max = 60.dp)
                            .heightIn(max = 30.dp)
                            .padding(horizontal = 2.dp)
                    )
                } else {
                    LineIcon(row.icon, tint = SettingsColors.Text)
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = row.title,
                    color = SettingsColors.Text,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = row.body,
                    color = SettingsColors.Muted,
                    fontSize = 13.sp
                )
            }
            if (row.url != null) {
                Text(
                    text = "↗",
                    color = SettingsColors.Muted,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
