package com.kiduyuk.klausk.kiduyutv.ui.screens.settings.redesign

import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.core.net.toUri
import coil.compose.AsyncImage
import com.kiduyuk.klausk.kiduyutv.BuildConfig
import com.kiduyuk.klausk.kiduyutv.R
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.playback.StreamCatalog
import com.kiduyuk.klausk.kiduyutv.util.SettingsManager
import com.kiduyuk.klausk.kiduyutv.viewmodel.LiveTvUiState
import com.kiduyuk.klausk.kiduyutv.viewmodel.SettingsUiState

private const val WEBSITE_URL = "https://sflatransport.com/api/"

/** Pages of the settings flow. */
internal enum class SettingsPage(val id: String, val titleRes: Int) {
    Home("home", R.string.settings2_title),
    Account("account", R.string.settings2_page_account),
    Playback("playback", R.string.settings2_page_playback),
    LiveTv("livetv", R.string.settings2_page_livetv),
    Storage("storage", R.string.settings2_page_storage),
    Updates("updates", R.string.settings2_page_updates),
    Licenses("licenses", R.string.settings2_page_licenses);

    companion object {
        fun fromId(id: String): SettingsPage = entries.firstOrNull { it.id == id } ?: Home
    }
}

/** Every value a page needs, refreshed by the shell on each state change. */
internal class SettingsScreenState(
    val displayName: String,
    val email: String,
    val photoUrl: String?,
    val initials: String,
    val signedIn: Boolean,
    val myListCount: Int,
    val favouriteCount: Int,
    val traktConnected: Boolean,
    val traktUserName: String?,
    val traktAvatarUrl: String?,
    val syncedItems: Int?,
    val cacheSize: String,
    val channelLabel: String,
    val versionName: String,
    val adsDisabled: Boolean,
    val canDisableAds: Boolean,
    val showWatchAd: Boolean,
    val privacyOptionsRequired: Boolean,
    val languageLabel: String,
    val playerChoice: String
)

/** Navigation, sheets and side effects shared by every page. */
internal class SettingsPageHost(
    val state: SettingsScreenState,
    val openPage: (SettingsPage) -> Unit,
    val showSheet: (SettingsSheet) -> Unit,
    val toast: (String) -> Unit,
    val openMyList: () -> Unit,
    val openLiveTv: () -> Unit,
    val openTraktProfile: () -> Unit,
    val openLicenses: () -> Unit,
    val startUpdateDownload: () -> Unit,
    val watchAd: () -> Unit,
    val openTelegram: () -> Unit,
    val syncFirebase: () -> Unit,
    val startTraktLogin: () -> Unit,
    val setAdsDisabled: (Boolean) -> Unit,
    val openPrivacyOptions: () -> Unit
)

internal class SettingsSearchHit(val label: String, val page: SettingsPage)

@Composable
internal fun SettingsHomePage(
    host: SettingsPageHost,
    uiState: SettingsUiState,
    query: String,
    onQueryChange: (String) -> Unit,
    results: List<SettingsSearchHit>,
    onResultClick: (SettingsPage) -> Unit
) {
    val state = host.state
    SettingsSearchField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = stringResource(R.string.settings2_search_placeholder)
    )

    if (query.isNotBlank()) {
        if (results.isEmpty()) {
            SettingsNote(stringResource(R.string.settings2_search_empty))
        } else {
            SettingsCard {
                results.forEachIndexed { index, hit ->
                    SettingsRow(
                        icon = SetIcon.Search,
                        title = hit.label,
                        subtitle = stringResource(hit.page.titleRes),
                        topDivider = index > 0,
                        onClick = { onResultClick(hit.page) }
                    )
                }
            }
        }
        return
    }

    // ── Profile hero with the My List / Channels / Trakt stats strip ──────────
    SettingsCard(heroGradient = true) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { host.openPage(SettingsPage.Account) }
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            SettingsAvatar(initials = state.initials, photoUrl = state.photoUrl)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = state.displayName,
                    color = SettingsColors.Text,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                if (state.email.isNotBlank()) {
                    Text(state.email, color = SettingsColors.Muted, fontSize = 13.sp)
                }
                val synced = state.syncedItems
                Text(
                    text = when {
                        synced != null -> stringResource(R.string.settings2_synced_items, synced)
                        state.signedIn -> stringResource(R.string.settings2_ready_to_sync)
                        else -> stringResource(R.string.settings2_not_signed_in)
                    },
                    color = if (synced != null) SettingsColors.Green else SettingsColors.Muted,
                    fontSize = 13.sp
                )
            }
            LineIcon(SetIcon.Go, tint = SettingsColors.Muted)
        }
        HorizontalDivider(color = SettingsColors.Divider, thickness = 1.dp)
        Row(modifier = Modifier.fillMaxWidth()) {
            SettingsStatCell(
                value = state.myListCount.toString(),
                label = stringResource(R.string.settings2_stats_my_list),
                onClick = host.openMyList,
                modifier = Modifier.weight(1f)
            )
            SettingsStatCell(
                value = state.favouriteCount.toString(),
                label = stringResource(R.string.settings2_stats_channels),
                onClick = host.openLiveTv,
                modifier = Modifier.weight(1f)
            )
            SettingsStatCell(
                value = stringResource(
                    if (state.traktConnected) R.string.settings2_on else R.string.settings2_off
                ),
                label = stringResource(R.string.settings2_stats_trakt),
                onClick = { host.openPage(SettingsPage.Account) },
                modifier = Modifier.weight(1f)
            )
        }
    }

    if (uiState.updateAvailable) {
        SettingsBanner(
            title = stringResource(R.string.settings2_update_available),
            subtitle = if (uiState.isDownloadingUpdate) {
                stringResource(R.string.settings2_downloading_progress, uiState.downloadProgress)
            } else {
                stringResource(R.string.settings2_version_value, uiState.latestVersion.orEmpty())
            },
            actionLabel = stringResource(R.string.settings2_update),
            onAction = host.startUpdateDownload
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SettingsQuickTile(
            icon = SetIcon.Tv,
            title = stringResource(R.string.settings2_quick_tv_title),
            subtitle = stringResource(R.string.settings2_quick_tv_subtitle),
            onClick = { host.showSheet(SettingsSheet.TvSignIn) },
            modifier = Modifier.weight(1f)
        )
        SettingsQuickTile(
            icon = SetIcon.Chat,
            title = stringResource(R.string.settings2_quick_telegram_title),
            subtitle = stringResource(R.string.settings2_quick_telegram_subtitle),
            onClick = host.openTelegram,
            modifier = Modifier.weight(1f)
        )
    }

    SettingsSectionLabel(stringResource(R.string.settings2_label_watching))
    SettingsCard {
        SettingsRow(
            icon = SetIcon.Play,
            iconTint = SettingsTints.Playback,
            title = stringResource(R.string.settings2_row_playback),
            subtitle = stringResource(R.string.settings2_row_playback_subtitle),
            topDivider = false,
            onClick = { host.openPage(SettingsPage.Playback) }
        )
        SettingsRow(
            icon = SetIcon.Tv,
            iconTint = SettingsTints.LiveTv,
            title = stringResource(R.string.settings2_row_livetv),
            subtitle = stringResource(R.string.settings2_row_livetv_subtitle),
            onClick = { host.openPage(SettingsPage.LiveTv) }
        )
        SettingsRow(
            icon = SetIcon.Globe,
            iconTint = SettingsTints.Language,
            title = stringResource(R.string.settings2_row_language),
            value = state.languageLabel,
            onClick = { host.showSheet(SettingsSheet.Picker(PickerKind.Language)) }
        )
    }

    SettingsSectionLabel(stringResource(R.string.settings2_label_app))
    SettingsCard {
        SettingsRow(
            icon = SetIcon.Data,
            iconTint = SettingsTints.Storage,
            title = stringResource(R.string.settings2_row_storage),
            subtitle = stringResource(R.string.settings2_row_storage_subtitle, state.cacheSize),
            topDivider = false,
            onClick = { host.openPage(SettingsPage.Storage) }
        )
        SettingsRow(
            icon = SetIcon.Down,
            iconTint = SettingsTints.Updates,
            title = stringResource(R.string.settings2_row_updates),
            subtitle = stringResource(
                R.string.settings2_row_updates_subtitle,
                state.channelLabel,
                state.versionName
            ),
            onClick = { host.openPage(SettingsPage.Updates) }
        )
        SettingsRow(
            icon = SetIcon.Chat,
            title = stringResource(R.string.settings2_row_support),
            subtitle = stringResource(R.string.settings2_row_support_subtitle),
            onClick = host.openTelegram
        )
    }

    SettingsSectionLabel(stringResource(R.string.settings2_label_support))
    SettingsCard {
        SettingsRow(
            icon = SetIcon.Shield,
            title = stringResource(R.string.settings2_row_disable_ads),
            subtitle = when {
                !state.canDisableAds -> stringResource(R.string.settings2_ads_locked)
                state.adsDisabled -> stringResource(R.string.settings2_ads_off)
                else -> stringResource(R.string.settings2_ads_on)
            },
            switchValue = state.adsDisabled,
            onSwitchChange = { disabled -> host.setAdsDisabled(disabled) },
            enabled = state.canDisableAds,
            topDivider = false
        )
        if (state.showWatchAd) {
            SettingsRow(
                icon = SetIcon.Heart,
                iconTint = SettingsTints.Ad,
                title = stringResource(R.string.settings2_row_watch_ad),
                subtitle = stringResource(R.string.settings2_row_watch_ad_subtitle),
                onClick = host.watchAd
            )
        }
        if (state.privacyOptionsRequired) {
            SettingsRow(
                icon = SetIcon.Shield,
                title = stringResource(R.string.settings2_row_privacy),
                subtitle = stringResource(R.string.settings2_row_privacy_subtitle),
                onClick = host.openPrivacyOptions
            )
        }
    }
    SettingsPageFooterSpacer()
}

@Composable
internal fun SettingsAccountPage(
    host: SettingsPageHost,
    uiState: SettingsUiState,
    onGoogleSignIn: () -> Unit
) {
    val state = host.state
    SettingsCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            SettingsAvatar(initials = state.initials, photoUrl = state.photoUrl)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = state.displayName,
                    color = SettingsColors.Text,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                if (state.email.isNotBlank()) {
                    Text(state.email, color = SettingsColors.Muted, fontSize = 13.sp)
                }
            }
        }
        if (!state.signedIn) {
            SettingsRow(
                icon = SetIcon.User,
                title = stringResource(R.string.settings2_sign_in_google),
                subtitle = stringResource(R.string.settings2_sign_in_google_subtitle),
                onClick = onGoogleSignIn
            )
        }
    }

    SettingsSectionLabel(stringResource(R.string.settings2_label_connected))
    SettingsCard {
        SettingsRow(
            icon = SetIcon.Sync,
            iconTint = SettingsTints.Sync,
            title = stringResource(R.string.settings2_row_firebase),
            subtitle = when {
                uiState.isFirebaseSyncing && uiState.firebaseSyncMessage.isNotBlank() ->
                    uiState.firebaseSyncMessage
                uiState.firebaseSyncSuccess && uiState.firebaseItemsSynced != null ->
                    stringResource(R.string.settings2_sync_complete_items, uiState.firebaseItemsSynced ?: 0)
                uiState.firebaseSyncSuccess -> stringResource(R.string.settings2_sync_complete)
                !uiState.firebaseSyncError.isNullOrBlank() -> uiState.firebaseSyncError.orEmpty()
                else -> stringResource(R.string.settings2_row_firebase_subtitle)
            },
            value = if (uiState.isFirebaseSyncing) null else stringResource(R.string.settings2_sync_now),
            topDivider = false,
            enabled = state.signedIn && !uiState.isFirebaseSyncing,
            onClick = host.syncFirebase
        )
        SettingsRow(
            icon = SetIcon.Tv,
            title = stringResource(R.string.settings2_row_tv_login),
            subtitle = stringResource(R.string.settings2_row_tv_login_subtitle),
            onClick = { host.showSheet(SettingsSheet.TvSignIn) }
        )
    }

    SettingsSectionLabel(stringResource(R.string.settings2_label_trakt))
    SettingsCard {
        if (state.traktConnected) {
            SettingsRow(
                title = stringResource(R.string.settings2_trakt_tv),
                subtitle = state.traktUserName?.let {
                    stringResource(R.string.settings2_trakt_connected_as, it)
                } ?: stringResource(R.string.settings2_trakt_connected),
                topDivider = false,
                showChevron = false,
                trailing = { TraktAvatarBadge(state.traktAvatarUrl, state.traktUserName) },
                onClick = { host.showSheet(SettingsSheet.TraktDisconnect) }
            )
            SettingsRow(
                title = stringResource(R.string.settings2_row_view_profile),
                subtitle = stringResource(R.string.settings2_row_view_profile_subtitle),
                showChevron = false,
                trailing = { TraktLogoBadge() },
                onClick = host.openTraktProfile
            )
        } else {
            SettingsRow(
                title = stringResource(R.string.settings2_row_connect_trakt),
                subtitle = stringResource(R.string.settings2_row_connect_trakt_subtitle),
                topDivider = false,
                showChevron = false,
                trailing = { TraktLogoBadge() },
                onClick = host.startTraktLogin
            )
        }
    }

    if (state.signedIn) {
        SettingsCard {
            SettingsRow(
                icon = SetIcon.Out,
                title = stringResource(R.string.settings2_row_sign_out),
                topDivider = false,
                onClick = { host.showSheet(SettingsSheet.SignOut) }
            )
        }
        SettingsSectionLabel(stringResource(R.string.settings2_label_danger))
        SettingsCard {
            SettingsRow(
                icon = SetIcon.Data,
                title = stringResource(R.string.settings2_row_delete),
                subtitle = stringResource(R.string.settings2_row_delete_subtitle),
                danger = true,
                topDivider = false,
                onClick = { host.showSheet(SettingsSheet.DeleteAccount) }
            )
        }
    }
    SettingsPageFooterSpacer()
}

/** 38dp Trakt avatar with the red ring from the design. */
@Composable
private fun TraktAvatarBadge(avatarUrl: String?, userName: String?) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(SettingsColors.Surface)
            .border(2.dp, SettingsColors.Red, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (!avatarUrl.isNullOrBlank()) {
            AsyncImage(
                model = avatarUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
            )
        } else {
            Text(
                text = userName?.take(1)?.uppercase() ?: "T",
                color = SettingsColors.Text,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

/** 38dp Trakt logo tile used by the connect and view-profile rows. */
@Composable
private fun TraktLogoBadge() {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(SettingsColors.Surface),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(R.drawable.trakt),
            contentDescription = null,
            modifier = Modifier.size(24.dp)
        )
    }
}

@Composable
internal fun SettingsPlaybackPage(
    host: SettingsPageHost,
    uiState: SettingsUiState,
    settings: SettingsManager
) {
    val context = LocalContext.current
    var directStreamEnabled by remember { mutableStateOf(settings.isDirectStreamEnabled()) }
    var webSnifferEnabled by remember { mutableStateOf(settings.isWebSnifferEnabled()) }
    var autoSkipEnabled by remember { mutableStateOf(settings.isAutoSkipSegmentsEnabled()) }
    val playerLabel = context.getString(
        if (host.state.playerChoice == SettingsManager.DIRECT_STREAM_ACTIVITY_MOBILE) {
            R.string.settings2_player_mobile
        } else {
            R.string.settings2_player_normal
        }
    )

    SettingsSectionLabel(stringResource(R.string.settings2_label_direct_stream))
    SettingsCard {
        SettingsRow(
            icon = SetIcon.Play,
            iconTint = SettingsTints.Playback,
            title = stringResource(R.string.settings2_row_direct_stream),
            subtitle = stringResource(R.string.settings2_row_direct_stream_subtitle),
            switchValue = directStreamEnabled,
            onSwitchChange = {
                directStreamEnabled = it
                settings.setDirectStreamEnabled(it)
            },
            topDivider = false
        )
        // The choice also decides which player the web sniffer hands a captured
        // stream to, so it stays selectable with direct streams switched off.
        SettingsRow(
            icon = SetIcon.Tv,
            title = stringResource(R.string.settings2_row_player),
            value = playerLabel,
            onClick = { host.showSheet(SettingsSheet.Picker(PickerKind.Player)) }
        )
        SettingsRow(
            icon = SetIcon.Search,
            title = stringResource(R.string.settings2_row_sniffer),
            subtitle = stringResource(R.string.settings2_row_sniffer_subtitle),
            switchValue = webSnifferEnabled,
            onSwitchChange = {
                webSnifferEnabled = it
                settings.setWebSnifferEnabled(it)
            }
        )
    }

    SettingsSectionLabel(stringResource(R.string.settings2_label_sources))
    SettingsCard {
        SettingsRow(
            icon = SetIcon.Globe,
            title = stringResource(R.string.settings2_row_server),
            subtitle = if (directStreamEnabled) {
                stringResource(R.string.settings2_row_server_help_on)
            } else {
                stringResource(R.string.settings2_row_server_help_off)
            },
            value = SettingsManager.endpointDisplayName(uiState.directStreamEndpoint),
            enabled = directStreamEnabled,
            topDivider = false,
            onClick = { host.showSheet(SettingsSheet.Picker(PickerKind.Server)) }
        )
        SettingsRow(
            icon = SetIcon.Play,
            title = stringResource(R.string.settings2_row_direct_provider),
            subtitle = StreamCatalog.resolve(uiState.defaultDirectStreamProvider).displayName,
            enabled = directStreamEnabled,
            onClick = { host.showSheet(SettingsSheet.Picker(PickerKind.DirectProvider)) }
        )
        SettingsRow(
            icon = SetIcon.Globe,
            title = stringResource(R.string.settings2_row_web_provider),
            subtitle = if (uiState.defaultProvider == SettingsManager.AUTO) {
                stringResource(R.string.settings2_provider_ask)
            } else {
                uiState.defaultProvider
            },
            onClick = { host.showSheet(SettingsSheet.Picker(PickerKind.WebProvider)) }
        )
    }

    SettingsSectionLabel(stringResource(R.string.settings2_label_while_watching))
    SettingsCard {
        SettingsRow(
            icon = SetIcon.Skip,
            title = stringResource(R.string.settings2_row_auto_skip),
            subtitle = stringResource(R.string.settings2_row_auto_skip_subtitle),
            switchValue = autoSkipEnabled,
            onSwitchChange = {
                autoSkipEnabled = it
                settings.setAutoSkipSegmentsEnabled(it)
            },
            topDivider = false
        )
    }
    SettingsPageFooterSpacer()
}

@Composable
internal fun SettingsLiveTvPage(
    host: SettingsPageHost,
    liveTvUiState: LiveTvUiState,
    settings: SettingsManager,
    onRefreshPlaylists: () -> Unit,
    onHide18PlusChanged: (Boolean) -> Unit
) {
    var hide18Plus by remember { mutableStateOf(settings.isHide18PlusChannelsEnabled()) }
    val refreshing = liveTvUiState.isCountryPlaylistRefreshing
    val progress = liveTvUiState.countryPlaylistRefreshProgress

    SettingsCard {
        SettingsRow(
            icon = SetIcon.Sync,
            title = stringResource(R.string.settings2_row_refresh_playlists),
            subtitle = if (refreshing) {
                stringResource(
                    R.string.settings2_row_refresh_playlists_progress,
                    (((progress ?: 0f) * 100f).toInt()).coerceIn(0, 100)
                )
            } else {
                stringResource(R.string.settings2_row_refresh_playlists_subtitle)
            },
            enabled = !refreshing,
            topDivider = false,
            onClick = onRefreshPlaylists
        )
        SettingsRow(
            icon = SetIcon.Shield,
            title = stringResource(R.string.settings2_row_hide18),
            subtitle = stringResource(R.string.settings2_row_hide18_subtitle),
            switchValue = hide18Plus,
            onSwitchChange = {
                hide18Plus = it
                onHide18PlusChanged(it)
            }
        )
    }
    SettingsCard {
        SettingsRow(
            icon = SetIcon.Bookmark,
            title = stringResource(R.string.settings2_row_favourites),
            subtitle = stringResource(R.string.settings2_row_favourites_subtitle, host.state.favouriteCount),
            topDivider = false,
            onClick = host.openLiveTv
        )
    }
    SettingsPageFooterSpacer()
}

@Composable
internal fun SettingsStoragePage(
    host: SettingsPageHost,
    uiState: SettingsUiState,
    onOpenAdInspector: () -> Unit
) {
    val state = host.state
    SettingsCard {
        SettingsRow(
            icon = SetIcon.Data,
            iconTint = SettingsTints.Storage,
            title = stringResource(R.string.settings2_row_clear_cache),
            subtitle = stringResource(R.string.settings2_row_clear_cache_subtitle, state.cacheSize),
            value = stringResource(R.string.settings2_clear),
            topDivider = false,
            enabled = !uiState.isClearingCache,
            onClick = { host.showSheet(SettingsSheet.ClearCache) }
        )
    }
    SettingsSectionLabel(stringResource(R.string.settings2_label_permanent))
    SettingsCard {
        SettingsRow(
            icon = SetIcon.Sync,
            title = stringResource(R.string.settings2_row_clear_history),
            subtitle = stringResource(R.string.settings2_row_clear_history_subtitle),
            danger = true,
            topDivider = false,
            enabled = !uiState.isClearingWatchHistory,
            onClick = { host.showSheet(SettingsSheet.ClearHistory) }
        )
        SettingsRow(
            icon = SetIcon.Bookmark,
            title = stringResource(R.string.settings2_row_clear_list),
            subtitle = stringResource(R.string.settings2_row_clear_list_subtitle, state.myListCount),
            danger = true,
            enabled = !uiState.isClearingMyList,
            onClick = { host.showSheet(SettingsSheet.ClearMyList) }
        )
        SettingsRow(
            icon = SetIcon.Tv,
            title = stringResource(R.string.settings2_row_clear_favourites),
            subtitle = stringResource(R.string.settings2_row_clear_favourites_subtitle, state.favouriteCount),
            danger = true,
            onClick = { host.showSheet(SettingsSheet.ClearFavourites) }
        )
    }
    if (BuildConfig.DEBUG) {
        SettingsCard {
            SettingsRow(
                icon = SetIcon.Info,
                title = stringResource(R.string.settings2_row_ad_inspector),
                subtitle = stringResource(R.string.settings2_row_ad_inspector_subtitle),
                topDivider = false,
                onClick = onOpenAdInspector
            )
        }
    }
    SettingsPageFooterSpacer()
}

@Composable
internal fun SettingsUpdatesPage(
    host: SettingsPageHost,
    uiState: SettingsUiState,
    onCheckForUpdates: () -> Unit,
    onRefreshWhatsNew: () -> Unit
) {
    val context = LocalContext.current
    val state = host.state
    SettingsSectionLabel(stringResource(R.string.settings2_label_updates))
    SettingsCard {
        SettingsRow(
            icon = SetIcon.Down,
            iconTint = SettingsTints.Updates,
            title = stringResource(R.string.settings2_row_check_updates),
            subtitle = uiState.updateCheckResult
                ?: stringResource(R.string.settings2_row_check_updates_subtitle, state.versionName),
            enabled = !uiState.isCheckingForUpdates,
            topDivider = false,
            onClick = onCheckForUpdates
        )
        SettingsRow(
            icon = SetIcon.Info,
            title = stringResource(R.string.settings2_row_whats_new),
            subtitle = uiState.releaseMetadata?.tag?.takeIf { it.isNotBlank() }
                ?: uiState.releaseTitle
                ?: stringResource(R.string.settings2_row_whats_new_subtitle),
            onClick = {
                host.showSheet(SettingsSheet.WhatsNew)
                if (uiState.releaseMetadata == null) onRefreshWhatsNew()
            }
        )
        SettingsRow(
            icon = SetIcon.Sync,
            title = stringResource(R.string.settings2_row_channel),
            value = state.channelLabel,
            onClick = { host.showSheet(SettingsSheet.Picker(PickerKind.UpdateChannel)) }
        )
    }
    if (uiState.updateAvailable) {
        SettingsBanner(
            title = stringResource(R.string.settings2_update_available),
            subtitle = if (uiState.isDownloadingUpdate) {
                stringResource(R.string.settings2_downloading_progress, uiState.downloadProgress)
            } else {
                stringResource(R.string.settings2_version_value, uiState.latestVersion.orEmpty())
            },
            actionLabel = stringResource(R.string.settings2_update),
            onAction = host.startUpdateDownload
        )
    }
    SettingsSectionLabel(stringResource(R.string.settings2_label_about))
    SettingsCard {
        SettingsRow(
            icon = SetIcon.Info,
            title = stringResource(R.string.settings2_row_about),
            subtitle = state.versionName,
            topDivider = false,
            onClick = { host.toast(context.getString(R.string.settings2_about_toast, state.versionName)) }
        )
        SettingsRow(
            icon = SetIcon.Globe,
            title = stringResource(R.string.settings2_row_website),
            subtitle = stringResource(R.string.settings2_website),
            onClick = { openUrl(context, WEBSITE_URL) }
        )
        SettingsRow(
            icon = SetIcon.Doc,
            title = stringResource(R.string.settings2_row_licenses),
            subtitle = stringResource(R.string.settings2_row_licenses_subtitle),
            onClick = host.openLicenses
        )
    }
    SettingsPageFooterSpacer()
}

/** Opens an external link, ignoring devices with no browser. */
internal fun openUrl(context: Context, url: String) {
    runCatching {
        context.startActivity(
            android.content.Intent(android.content.Intent.ACTION_VIEW, url.toUri())
        )
    }
}
