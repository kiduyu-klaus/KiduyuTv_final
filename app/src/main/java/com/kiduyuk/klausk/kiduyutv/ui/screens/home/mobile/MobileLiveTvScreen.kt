package com.kiduyuk.klausk.kiduyutv.ui.screens.home.mobile

import android.content.Context
import android.widget.Toast
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SportsSoccer
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.kiduyuk.klausk.kiduyutv.R
import com.kiduyuk.klausk.kiduyutv.data.model.CountryPlaylist
import com.kiduyuk.klausk.kiduyutv.data.model.IptvChannel
import com.kiduyuk.klausk.kiduyutv.data.model.LiveSportsEvent
import com.kiduyuk.klausk.kiduyutv.data.model.LiveSportsSource
import com.kiduyuk.klausk.kiduyutv.data.model.ScheduleChannel
import com.kiduyuk.klausk.kiduyutv.data.model.ScheduleEvent
import com.kiduyuk.klausk.kiduyutv.data.model.ScrapedChannel
import com.kiduyuk.klausk.kiduyutv.data.model.is18PlusChannel
import com.kiduyuk.klausk.kiduyutv.data.repository.ChannelScraper
import com.kiduyuk.klausk.kiduyutv.ui.components.LottieLoadingView
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileColors
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileRoundButton
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.initialsOf
import com.kiduyuk.klausk.kiduyutv.ui.navigation.Screen
import com.kiduyuk.klausk.kiduyutv.ui.player.iptv.IptvPlayerActivity
import com.kiduyuk.klausk.kiduyutv.ui.player.iptv.SchedulePlayerActivity
import com.kiduyuk.klausk.kiduyutv.util.ScrapedChannelsCache
import com.kiduyuk.klausk.kiduyutv.viewmodel.CategoryItem
import com.kiduyuk.klausk.kiduyutv.viewmodel.LiveSportsUiState
import com.kiduyuk.klausk.kiduyutv.viewmodel.LiveSportsViewModel
import com.kiduyuk.klausk.kiduyutv.viewmodel.LiveTvUiState
import com.kiduyuk.klausk.kiduyutv.viewmodel.LiveTvViewModel
import com.kiduyuk.klausk.kiduyutv.viewmodel.ScheduleUiState
import com.kiduyuk.klausk.kiduyutv.viewmodel.ScheduleViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

private const val TAB_CHANNELS = 0
private const val TAB_SCHEDULE = 1
private const val TAB_DADDYLIVE = 2
private const val TAB_SPORTS = 3
private const val TAB_SAVED = 4

/** Rows per rounded group, matching the mock-up's grouped lists. */
private const val GROUP_SIZE = 6

@Composable
fun MobileLiveTvScreen(
    onNavigate: (String) -> Unit = {},
    viewModel: LiveTvViewModel = viewModel(),
    scheduleViewModel: ScheduleViewModel = viewModel(),
    sportsViewModel: LiveSportsViewModel = viewModel()
) {
    val context = LocalContext.current
    val daddyLiveScope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsState()
    val scheduleUiState by scheduleViewModel.uiState.collectAsState()
    val ppvUiState by sportsViewModel.ppvUiState.collectAsState()
    val timstUiState by sportsViewModel.timstUiState.collectAsState()

    var scrapedChannels by remember { mutableStateOf<List<IptvChannel>>(emptyList()) }
    var scrapedChannelsLoading by remember { mutableStateOf(false) }
    var scrapedChannelsError by remember { mutableStateOf<String?>(null) }
    var selectedTab by remember { mutableIntStateOf(TAB_CHANNELS) }
    var selectedSportsTab by remember { mutableIntStateOf(0) }
    var selectedSavedTab by remember { mutableIntStateOf(0) }
    var favoriteChannelToConfirm by remember { mutableStateOf<IptvChannel?>(null) }
    var scrapedChannelToConfirm by remember { mutableStateOf<IptvChannel?>(null) }
    var liveSportsToConfirm by remember { mutableStateOf<LiveSportsEvent?>(null) }
    val countryListState = rememberLazyListState()

    val visibleScrapedChannels = remember(scrapedChannels, uiState.hide18PlusChannels) {
        if (uiState.hide18PlusChannels) {
            scrapedChannels.filterNot(IptvChannel::is18PlusChannel)
        } else {
            scrapedChannels
        }
    }
    // DaddyLive channels the viewer saved live in the ViewModel, mirroring TV, so
    // they survive rotation and stay in sync with the My Channels badge.
    val savedScrapedChannels by viewModel.scrapedChannels.collectAsState()
    val favoriteLiveSports by viewModel.favoriteLiveSports.collectAsState()
    val visibleSavedScrapedChannels = remember(savedScrapedChannels, uiState.hide18PlusChannels) {
        if (uiState.hide18PlusChannels) {
            savedScrapedChannels.filterNot(IptvChannel::is18PlusChannel)
        } else {
            savedScrapedChannels
        }
    }
    val savedFavoriteChannels by viewModel.favoriteChannels.collectAsState()
    val favoriteChannels = remember(savedFavoriteChannels, uiState.hide18PlusChannels) {
        if (uiState.hide18PlusChannels) {
            savedFavoriteChannels.filterNot(IptvChannel::is18PlusChannel)
        } else {
            savedFavoriteChannels
        }
    }
    val savedCount = favoriteChannels.size + visibleSavedScrapedChannels.size + favoriteLiveSports.size

    // Initialize both data sources once; tabs then render their own loading states.
    LaunchedEffect(Unit) {
        viewModel.initialize(context)
        viewModel.loadPlaylist()
        scheduleViewModel.initialize(context)
    }

    // Load cached DaddyLive channels when its tab is opened without blocking Live TV.
    // The schedule is fetched on first visit only, like TV, so opening the app does
    // not scrape the schedule the viewer may never look at.
    LaunchedEffect(selectedTab) {
        if (selectedTab == TAB_SCHEDULE && scheduleUiState.scheduleDays.isEmpty()) {
            scheduleViewModel.loadSchedule()
        }
        if (selectedTab == TAB_DADDYLIVE && scrapedChannels.isEmpty() && !scrapedChannelsLoading) {
            scrapedChannelsLoading = true
            val cached = ScrapedChannelsCache.loadChannels(context)
                .filter { it.watchPageUrl.startsWith("https://thedaddy.li/") }
            scrapedChannels = cached.map { it.toMobileIptvChannel() }
            scrapedChannelsError = if (scrapedChannels.isEmpty()) {
                context.getString(R.string.mobilelivetv_screen_no_cached_daddylive)
            } else {
                null
            }
            scrapedChannelsLoading = false
        }
    }

    LaunchedEffect(selectedTab, selectedSportsTab) {
        if (selectedTab == TAB_SPORTS) {
            sportsViewModel.load(LiveSportsSource.entries[selectedSportsTab])
        }
    }

    val playIptvChannel: (IptvChannel) -> Unit = remember(context, uiState) {
        { channel ->
            context.startActivity(
                IptvPlayerActivity.createIntent(
                    context,
                    channel.name,
                    channel.url,
                    channel.logo,
                    channel.tvgId,
                    channel.tvgName,
                    channel.group,
                    playlistChannels = viewModel.getAllChannels()
                )
            )
        }
    }
    val playSportsEvent: (LiveSportsEvent) -> Unit = remember(context) {
        { event ->
            context.startActivity(
                SchedulePlayerActivity.createIntent(
                    context = context,
                    channelId = "",
                    channelName = event.name,
                    eventTitle = event.name,
                    iframeUrls = event.playbackUrls,
                    iframeNames = event.playbackNames
                )
            )
        }
    }
    val toggleFavorite: (IptvChannel) -> Unit = { channel ->
        if (viewModel.isFavorite(channel)) {
            viewModel.removeFavorite(channel)
            Toast.makeText(
                context,
                context.getString(R.string.mobilelivetv_screen_removed_from_favorites),
                Toast.LENGTH_SHORT
            ).show()
        } else {
            viewModel.addFavorite(channel)
            Toast.makeText(
                context,
                context.getString(R.string.iptvplayer_activity_added_to_favorites),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MobileColors.Background)
    ) {
        LiveTvHeader(onSettingsClick = { onNavigate(Screen.Settings.route) })
        LiveTvTabs(
            selectedTab = selectedTab,
            savedCount = savedCount,
            onSelect = { selectedTab = it }
        )

        when (selectedTab) {
            TAB_CHANNELS -> ChannelsPane(
                state = uiState,
                listState = countryListState,
                onQueryChange = viewModel::updateSearchQuery,
                onCountryClick = { country -> country.countryCode?.let(viewModel::selectCountry) },
                onPlaylistClick = viewModel::selectCountryPlaylist,
                onBackToCountries = viewModel::clearCategorySelection,
                onChannelPlay = playIptvChannel,
                onChannelLongClick = { favoriteChannelToConfirm = it },
                isFavorite = viewModel::isFavorite,
                onToggleFavorite = toggleFavorite,
                onRetry = { viewModel.loadPlaylist(forceRefresh = true) }
            )

            TAB_SCHEDULE -> SchedulePane(
                state = scheduleUiState,
                onToggleEvent = scheduleViewModel::toggleEventExpansion,
                onChannelPlay = { channel, event ->
                    context.startActivity(
                        SchedulePlayerActivity.createIntent(
                            context = context,
                            channelId = channel.id,
                            channelName = channel.name,
                            eventTitle = event.title
                        )
                    )
                },
                onRetry = { scheduleViewModel.loadSchedule(forceRefresh = true) }
            )

            TAB_DADDYLIVE -> DaddyLivePane(
                channels = visibleScrapedChannels,
                isLoading = scrapedChannelsLoading,
                error = scrapedChannelsError,
                isSaved = viewModel::isScrapedChannel,
                onScrape = {
                    daddyLiveScope.launch {
                        scrapedChannelsLoading = true
                        scrapedChannelsError = null
                        // Stream URLs are resolved by the player at click time, so the
                        // scrape only collects watch pages.
                        val result = ChannelScraper.fetchChannels(fetchStreamUrls = false)
                        val scraped = result.getOrNull()
                        if (scraped != null) {
                            ScrapedChannelsCache.saveChannels(context, scraped)
                            scrapedChannels = scraped.map { it.toMobileIptvChannel() }
                            scrapedChannelsError = if (scrapedChannels.isEmpty()) {
                                context.getString(R.string.mobilelivetv_screen_no_daddylive_found_retry)
                            } else null
                        } else {
                            val cachedChannels = ScrapedChannelsCache.loadChannels(context)
                                .filter { it.watchPageUrl.startsWith("https://thedaddy.li/") }
                            scrapedChannels = cachedChannels.map { it.toMobileIptvChannel() }
                            scrapedChannelsError = if (scrapedChannels.isEmpty()) {
                                result.exceptionOrNull()?.message
                                    ?: context.getString(R.string.mobilelivetv_screen_unable_to_scrape)
                            } else {
                                null
                            }
                        }
                        scrapedChannelsLoading = false
                    }
                },
                onPlay = { channel ->
                    playScrapedChannelIntent(context, channel)?.let { context.startActivity(it) }
                },
                onLongClick = { scrapedChannelToConfirm = it }
            )

            TAB_SPORTS -> {
                val source = LiveSportsSource.entries[selectedSportsTab]
                SportsPane(
                    source = source,
                    state = if (source == LiveSportsSource.PPV) ppvUiState else timstUiState,
                    onSourceChange = { selectedSportsTab = it.ordinal },
                    onPlay = playSportsEvent,
                    onLongClick = { liveSportsToConfirm = it },
                    onRetry = { sportsViewModel.load(source, forceRefresh = true) },
                    isSaved = viewModel::isFavoriteLiveSport
                )
            }

            TAB_SAVED -> {
                LaunchedEffect(Unit) { viewModel.syncFavoriteChannelsWithFirebase() }
                SavedPane(
                    tab = selectedSavedTab,
                    onTabChange = { selectedSavedTab = it },
                    iptvChannels = favoriteChannels,
                    daddyLiveChannels = visibleSavedScrapedChannels,
                    sports = favoriteLiveSports,
                    onPlayIptv = playIptvChannel,
                    onRemoveIptv = toggleFavorite,
                    onPlayDaddyLive = { channel ->
                        playScrapedChannelIntent(context, channel)?.let { context.startActivity(it) }
                    },
                    onPlaySport = playSportsEvent
                )
            }
        }
    }

    favoriteChannelToConfirm?.let { channelToConfirm ->
        AlertDialog(
            onDismissRequest = { favoriteChannelToConfirm = null },
            title = { Text(text = context.getString(R.string.mobilelivetv_screen_add_to_favorites)) },
            text = { Text(text = stringResource(R.string.live_tv_add_to_favorites, channelToConfirm.name)) },
            confirmButton = {
                TextButton(onClick = {
                    if (viewModel.isFavorite(channelToConfirm)) {
                        Toast.makeText(
                            context,
                            context.getString(R.string.mobilelivetv_screen_already_in_favorites),
                            Toast.LENGTH_SHORT
                        ).show()
                    } else {
                        viewModel.addFavorite(channelToConfirm)
                        Toast.makeText(
                            context,
                            context.getString(R.string.iptvplayer_activity_added_to_favorites),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    favoriteChannelToConfirm = null
                }) {
                    Text(context.getString(R.string.iptvplayer_activity_add))
                }
            },
            dismissButton = {
                TextButton(onClick = { favoriteChannelToConfirm = null }) {
                    Text(context.getString(R.string.medialistfilters_cancel))
                }
            }
        )
    }

    scrapedChannelToConfirm?.let { channelToConfirm ->
        AlertDialog(
            onDismissRequest = { scrapedChannelToConfirm = null },
            title = { Text(text = context.getString(R.string.mobilelivetv_screen_add_to_my_scraped_channels)) },
            text = { Text(text = stringResource(R.string.live_tv_add_to_my_channels, channelToConfirm.name)) },
            confirmButton = {
                TextButton(onClick = {
                    if (viewModel.isScrapedChannel(channelToConfirm)) {
                        Toast.makeText(
                            context,
                            context.getString(R.string.mobilelivetv_screen_already_in_my_scraped_channels),
                            Toast.LENGTH_SHORT
                        ).show()
                    } else {
                        viewModel.addScrapedChannel(channelToConfirm)
                        Toast.makeText(
                            context,
                            context.getString(R.string.mobilelivetv_screen_added_to_my_scraped_channels),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    scrapedChannelToConfirm = null
                }) {
                    Text(context.getString(R.string.iptvplayer_activity_add))
                }
            },
            dismissButton = {
                TextButton(onClick = { scrapedChannelToConfirm = null }) {
                    Text(context.getString(R.string.medialistfilters_cancel))
                }
            }
        )
    }

    liveSportsToConfirm?.let { eventToConfirm ->
        AlertDialog(
            onDismissRequest = { liveSportsToConfirm = null },
            title = { Text(context.getString(R.string.mobilelivetv_screen_add_to_my_live_sports)) },
            text = { Text(stringResource(R.string.live_tv_add_to_my_channels, eventToConfirm.name)) },
            confirmButton = {
                TextButton(onClick = {
                    if (viewModel.isFavoriteLiveSport(eventToConfirm)) {
                        Toast.makeText(
                            context,
                            context.getString(R.string.mobilelivetv_screen_already_in_my_live_sports),
                            Toast.LENGTH_SHORT
                        ).show()
                    } else {
                        viewModel.addFavoriteLiveSport(eventToConfirm)
                        Toast.makeText(
                            context,
                            context.getString(R.string.mobilelivetv_screen_added_to_my_live_sports),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    liveSportsToConfirm = null
                }) { Text(context.getString(R.string.iptvplayer_activity_add)) }
            },
            dismissButton = {
                TextButton(onClick = { liveSportsToConfirm = null }) {
                    Text(context.getString(R.string.medialistfilters_cancel))
                }
            }
        )
    }
}

/** Logo, page title and the settings action, as the mock-up draws the bar. */
@Composable
private fun LiveTvHeader(onSettingsClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Image(
            painter = painterResource(R.mipmap.ic_launcher11),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
        )
        Text(
            text = stringResource(R.string.mobilelivetv_screen_live_tv),
            color = MobileColors.Text,
            fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        MobileRoundButton(Icons.Outlined.Settings, onSettingsClick, background = MobileColors.Surface1)
    }
}

/** Scrollable pill tabs of the five Live TV destinations. */
@Composable
private fun LiveTvTabs(selectedTab: Int, savedCount: Int, onSelect: (Int) -> Unit) {
    val tabs = listOf(
        Triple(Icons.Outlined.Tv, stringResource(R.string.mobilelivetv_screen_tab_channels), TAB_CHANNELS),
        Triple(Icons.Outlined.CalendarToday, stringResource(R.string.mobilelivetv_screen_tab_schedule), TAB_SCHEDULE),
        Triple(Icons.Outlined.PlayCircle, stringResource(R.string.mobilelivetv_screen_tab_daddylive), TAB_DADDYLIVE),
        Triple(Icons.Outlined.SportsSoccer, stringResource(R.string.mobilelivetv_screen_tab_sports), TAB_SPORTS),
        Triple(Icons.Filled.StarBorder, stringResource(R.string.mobilelivetv_screen_tab_saved), TAB_SAVED)
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        tabs.forEach { (icon, label, index) ->
            val text = if (index == TAB_SAVED && savedCount > 0) {
                stringResource(R.string.mobilelivetv_screen_tab_saved_count, savedCount)
            } else {
                label
            }
            LivePillTab(icon = icon, label = text, selected = selectedTab == index) {
                onSelect(index)
            }
        }
    }
}

@Composable
private fun LivePillTab(icon: ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .height(40.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(if (selected) MobileColors.Tint else MobileColors.Surface1)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) MobileColors.Soft else MobileColors.Muted,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            color = if (selected) MobileColors.Soft else MobileColors.Muted,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
private fun LiveSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .height(52.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(MobileColors.Surface2)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = Icons.Outlined.Search,
            contentDescription = null,
            tint = MobileColors.Muted,
            modifier = Modifier.size(20.dp)
        )
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    color = MobileColors.Muted,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(color = MobileColors.Text, fontSize = 15.sp),
                cursorBrush = SolidColor(MobileColors.Text),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (value.isNotEmpty()) {
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = stringResource(R.string.mobilemedialist_screen_clear_search),
                tint = MobileColors.Muted,
                modifier = Modifier
                    .size(20.dp)
                    .clickable { onValueChange("") }
            )
        }
    }
}

@Composable
private fun LiveSectionLabel(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
            .padding(top = 16.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            color = MobileColors.Muted,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (actionLabel != null && onAction != null) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onAction)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = null,
                    tint = MobileColors.Soft,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = actionLabel,
                    color = MobileColors.Soft,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

/** Rounded container whose 3dp gaps separate the rows, like the mock-up groups. */
@Composable
private fun LiveGroup(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp)),
        verticalArrangement = Arrangement.spacedBy(3.dp),
        content = content
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LiveRow(
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    content: @Composable RowScope.() -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MobileColors.Surface1)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .heightIn(min = 68.dp)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        content = content
    )
}

@Composable
private fun PlayFab(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MobileColors.Red)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Filled.PlayArrow,
            contentDescription = stringResource(R.string.episodeoverview_screen_play),
            tint = Color.White,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun StarIcon(saved: Boolean, onClick: (() -> Unit)?) {
    val base = Modifier.size(36.dp)
    Box(
        modifier = if (onClick != null) base.clip(CircleShape).clickable(onClick = onClick) else base,
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (saved) Icons.Filled.Star else Icons.Filled.StarBorder,
            contentDescription = null,
            tint = if (saved) MobileColors.Gold else MobileColors.Muted,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun ChannelTile(channel: IptvChannel) {
    Box(
        modifier = Modifier
            .size(width = 52.dp, height = 44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(tileColor(channel.name)),
        contentAlignment = Alignment.Center
    ) {
        if (!channel.logo.isNullOrBlank()) {
            AsyncImage(
                model = channel.logo,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp)
            )
        } else {
            Text(
                text = initialsOf(channel.name),
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun CountryRow(category: CategoryItem, onClick: () -> Unit) {
    val fallbackFlagUrl = category.countryCode?.let { code ->
        "https://cdn.jsdelivr.net/gh/hampusborgos/country-flags@main/svg/$code.svg"
    }
    var flagUrl by remember(category.countryCode, category.flagUrl) {
        mutableStateOf(category.flagUrl)
    }
    LiveRow(onClick = onClick) {
        Box(modifier = Modifier.width(40.dp), contentAlignment = Alignment.Center) {
            if (!flagUrl.isNullOrBlank()) {
                AsyncImage(
                    model = flagUrl,
                    contentDescription = stringResource(R.string.live_tv_country_flag, category.name),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(28.dp),
                    onError = {
                        if (!fallbackFlagUrl.isNullOrBlank() && flagUrl != fallbackFlagUrl) {
                            flagUrl = fallbackFlagUrl
                        }
                    }
                )
            } else {
                Text(
                    text = category.countryCode?.take(2)?.uppercase().orEmpty(),
                    color = MobileColors.Text,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = category.name,
                color = MobileColors.Text,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (category.channelCount > 0) {
                Text(
                    text = playlistCountLabel(category.channelCount),
                    color = MobileColors.Muted,
                    fontSize = 12.sp,
                    maxLines = 1
                )
            }
        }
        Icon(
            imageVector = Icons.Outlined.ChevronRight,
            contentDescription = null,
            tint = MobileColors.Muted,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun PlaylistRow(playlist: CountryPlaylist, onClick: () -> Unit) {
    LiveRow(onClick = onClick) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = playlist.displayName,
                color = MobileColors.Text,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.Outlined.ChevronRight,
            contentDescription = null,
            tint = MobileColors.Muted,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun ChannelRow(
    channel: IptvChannel,
    saved: Boolean,
    onPlay: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    onStar: (() -> Unit)? = null
) {
    LiveRow(onClick = onPlay, onLongClick = onLongClick) {
        ChannelTile(channel)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = channel.name,
                color = MobileColors.Text,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!channel.group.isNullOrBlank()) {
                Text(
                    text = channel.group,
                    color = MobileColors.Muted,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        StarIcon(saved = saved, onClick = onStar)
        PlayFab(onClick = onPlay)
    }
}

@Composable
private fun SavedSportRow(event: LiveSportsEvent, onClick: () -> Unit) {
    LiveRow(onClick = onClick) {
        Box(
            modifier = Modifier
                .size(width = 52.dp, height = 44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(tileColor(event.name)),
            contentAlignment = Alignment.Center
        ) {
            if (event.posterUrl.isNotBlank()) {
                AsyncImage(
                    model = event.posterUrl,
                    contentDescription = stringResource(R.string.live_sports_poster_for, event.name),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(text = sportEmoji(event), fontSize = 20.sp)
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = event.name,
                color = MobileColors.Text,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = event.source.tabLabel,
                color = MobileColors.Muted,
                fontSize = 12.sp,
                maxLines = 1
            )
        }
        PlayFab(onClick = onClick)
    }
}

@Composable
private fun ScheduleDateCard(title: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(MobileColors.Tint)
            .padding(horizontal = 18.dp, vertical = 16.dp)
    ) {
        Text(
            text = title,
            color = MobileColors.Text,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 22.sp
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.mobilelivetv_screen_schedule_time_note),
            color = MobileColors.Soft,
            fontSize = 12.sp
        )
    }
}

@Composable
private fun ScheduleEventBlock(
    event: ScheduleEvent,
    expanded: Boolean,
    onToggle: () -> Unit,
    onPlay: (ScheduleChannel) -> Unit
) {
    val rotation by animateFloatAsState(if (expanded) 180f else 0f, label = "scheduleChevron")
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (expanded) MobileColors.Surface2 else MobileColors.Surface1)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(modifier = Modifier.width(58.dp)) {
                Text(
                    text = event.displayTime.ifBlank { event.time },
                    color = MobileColors.Soft,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                if (event.time.isNotBlank() && event.time != event.displayTime) {
                    Text(
                        text = event.time,
                        color = MobileColors.Muted,
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = event.title,
                    color = MobileColors.Text,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (event.channels.isEmpty()) {
                        stringResource(R.string.mobilelivetv_screen_no_streams_listed)
                    } else {
                        stringResource(R.string.mobilelivetv_screen_streams_count, event.channels.size)
                    },
                    color = MobileColors.Muted,
                    fontSize = 12.sp
                )
            }
            Icon(
                imageVector = Icons.Filled.ExpandMore,
                contentDescription = null,
                tint = MobileColors.Muted,
                modifier = Modifier
                    .size(22.dp)
                    .rotate(rotation)
            )
        }
        if (expanded) {
            event.channels.forEach { channel ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 8.dp, end = 8.dp, bottom = 8.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MobileColors.Background)
                        .padding(start = 16.dp, top = 8.dp, end = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = channel.name,
                        color = MobileColors.Text,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    PlayFab(onClick = { onPlay(channel) })
                }
            }
        }
    }
}

@Composable
private fun LiveSegmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(MobileColors.Surface1)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEachIndexed { index, label ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .clip(RoundedCornerShape(20.dp))
                    .background(if (index == selected) MobileColors.Tint else Color.Transparent)
                    .clickable { onSelect(index) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    color = if (index == selected) MobileColors.Soft else MobileColors.Muted,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SportsEventCard(
    event: LiveSportsEvent,
    saved: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val hue = ((event.name.hashCode() % 360) + 360) % 360
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(MobileColors.Surface1)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
        ) {
            if (event.posterUrl.isNotBlank()) {
                AsyncImage(
                    model = event.posterUrl,
                    contentDescription = stringResource(R.string.live_sports_poster_for, event.name),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color.hsl(hue.toFloat(), 0.75f, 0.35f),
                                    Color.hsl(((hue + 140) % 360).toFloat(), 0.65f, 0.28f)
                                )
                            )
                        )
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(14.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (event.isLive) MobileColors.Red else Color(0x99000000))
                    .padding(horizontal = 11.dp, vertical = 5.dp)
            ) {
                Text(
                    text = if (event.isLive) "LIVE" else "UPCOMING",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
            }
            if (saved) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(14.dp)
                        .clip(CircleShape)
                        .background(Color(0x99000000))
                        .padding(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        tint = MobileColors.Gold,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            // Artwork already carries the fixture, so the generated badge only
            // stands in when the source gave us no poster.
            if (event.posterUrl.isBlank()) {
                val teams = teamsOf(event.name)
                if (teams != null) {
                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        TeamBadge(teams.first)
                        Text(
                            text = "VS",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.padding(horizontal = 2.dp)
                        )
                        TeamBadge(teams.second)
                    }
                } else {
                    Text(
                        text = sportEmoji(event),
                        fontSize = 64.sp,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = event.league.ifBlank { event.category },
                    color = MobileColors.Muted,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = event.name,
                    color = MobileColors.Text,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 21.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = sportsStatusLabel(event),
                    color = MobileColors.Muted,
                    fontSize = 12.sp,
                    maxLines = 1
                )
            }
            PlayFab(onClick = onClick)
        }
    }
}

@Composable
private fun TeamBadge(team: String) {
    Box(
        modifier = Modifier
            .size(72.dp)
            .clip(CircleShape)
            .background(Color.White),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = teamCode(team),
            color = Color(0xFF14121A),
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
private fun LiveEmptyState(
    icon: ImageVector,
    title: String,
    hint: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MobileColors.Muted,
            modifier = Modifier.size(40.dp)
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = title,
            color = MobileColors.Text,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
        if (!hint.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = hint,
                color = MobileColors.Muted,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )
        }
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(16.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(MobileColors.Red)
                    .clickable(onClick = onAction)
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Text(
                    text = actionLabel,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun LoadingBox(message: String? = null) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        LottieLoadingView(size = 200.dp)
        if (!message.isNullOrBlank()) {
            Text(text = message, color = MobileColors.Muted, fontSize = 13.sp)
        }
    }
}

private fun tileColor(name: String): Color {
    val hue = ((name.hashCode() % 360) + 360) % 360
    return Color.hsl(hue.toFloat(), 0.35f, 0.28f)
}

private fun playlistCountLabel(count: Int): String =
    if (count == 1) "1 playlist" else "$count playlists"

private fun teamsOf(name: String): Pair<String, String>? {
    listOf(" vs. ", " vs ", " v ", " VS ").forEach { separator ->
        val parts = name.split(separator)
        if (parts.size == 2) {
            val home = parts[0].trim()
            val away = parts[1].trim()
            if (home.isNotEmpty() && away.isNotEmpty()) return home to away
        }
    }
    return null
}

private fun teamCode(team: String): String =
    team.split(' ')
        .filter { it.isNotBlank() && it.first().isLetter() }
        .take(3)
        .map { it.first().uppercaseChar() }
        .joinToString("")
        .ifBlank { team.take(3).uppercase() }

private fun sportEmoji(event: LiveSportsEvent): String {
    val haystack = "${event.category} ${event.league} ${event.name}".lowercase()
    return when {
        "tennis" in haystack -> "🎾"
        "basket" in haystack || "nba" in haystack -> "🏀"
        "cricket" in haystack -> "🏏"
        "box" in haystack || "ufc" in haystack || "mma" in haystack -> "🥊"
        "golf" in haystack -> "⛳"
        "motor" in haystack || "racing" in haystack || "nascar" in haystack ||
            "shootout" in haystack || "f1" in haystack -> "🏁"
        "football" in haystack || "soccer" in haystack || "premier" in haystack ||
            "liga" in haystack || "serie" in haystack -> "⚽"
        else -> "🏆"
    }
}

private fun sportsStatusLabel(event: LiveSportsEvent): String = when {
    event.playbackUrls.isEmpty() -> "No stream available"
    event.isLive -> "Live now · ${event.playbackUrls.size} server${if (event.playbackUrls.size == 1) "" else "s"}"
    event.startsAtMillis != null ->
        SimpleDateFormat("EEE, h:mm a", Locale.getDefault()).format(Date(event.startsAtMillis))
    else -> "Upcoming"
}

private fun ScrapedChannel.toMobileIptvChannel() = IptvChannel(
    name = name,
    logo = thumbnailUrl,
    // DaddyLive is scraped as a directory of watch pages. Keeping this source URL
    // avoids representing a channel as an empty stream while server discovery is
    // intentionally deferred to SchedulePlayerActivity at click time.
    url = watchPageUrl,
    group = category ?: "DaddyLive",
    tvgId = id,
    tvgName = name
)

/**
 * Mirrors the TV path: pass only the numeric channel ID so the player resolves the
 * watch page's current servers at click time. Handing it a baked stream URL instead
 * would make SchedulePlayerActivity skip resolution and play a stale source.
 */
private fun playScrapedChannelIntent(
    context: Context,
    channel: IptvChannel
): android.content.Intent? {
    val scrapedChannelId = channel.tvgId?.takeIf { id -> id.all(Char::isDigit) }
    if (scrapedChannelId == null) {
        Toast.makeText(
            context,
            context.getString(R.string.mobilelivetv_screen_this_daddylive_channel_has_no_valid),
            Toast.LENGTH_SHORT
        ).show()
        return null
    }
    return SchedulePlayerActivity.createIntent(
        context = context,
        channelId = scrapedChannelId,
        channelName = channel.name,
        eventTitle = channel.name
    )
}

/** Country directory, playlist picker and channel list of the first tab. */
@Composable
private fun ChannelsPane(
    state: LiveTvUiState,
    listState: LazyListState,
    onQueryChange: (String) -> Unit,
    onCountryClick: (CategoryItem) -> Unit,
    onPlaylistClick: (CountryPlaylist) -> Unit,
    onBackToCountries: () -> Unit,
    onChannelPlay: (IptvChannel) -> Unit,
    onChannelLongClick: (IptvChannel) -> Unit,
    isFavorite: (IptvChannel) -> Boolean,
    onToggleFavorite: (IptvChannel) -> Unit,
    onRetry: () -> Unit
) {
    if (state.isLoading && state.categories.isEmpty()) {
        LoadingBox()
        return
    }
    if (state.error != null && state.categories.isEmpty()) {
        LiveEmptyState(
            icon = Icons.Outlined.Tv,
            title = state.error.orEmpty(),
            actionLabel = stringResource(R.string.no_streams_retry),
            onAction = onRetry
        )
        return
    }

    val query = state.searchQuery
    val isCountryDirectory = state.selectedCategory == null && state.playlistChoices.isEmpty()
    val matchingCountries = remember(state.categories, query) {
        if (query.isBlank()) {
            emptyList()
        } else {
            state.categories.filter { country ->
                country.name.contains(query, ignoreCase = true) ||
                    country.countryCode?.contains(query, ignoreCase = true) == true
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LiveSearchField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = stringResource(
                if (isCountryDirectory) {
                    R.string.mobilelivetv_screen_search_countries
                } else {
                    R.string.mobilelivetv_screen_search_channels
                }
            )
        )

        when {
            query.isNotBlank() && isCountryDirectory -> {
                LiveSectionLabel(stringResource(R.string.mobilelivetv_screen_countries_title))
                if (matchingCountries.isEmpty()) {
                    LiveEmptyState(
                        icon = Icons.Outlined.Search,
                        title = stringResource(R.string.no_countries_match, query)
                    )
                } else {
                    LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
                        items(matchingCountries.chunked(GROUP_SIZE)) { chunk ->
                            GroupBlock {
                                chunk.forEach { country ->
                                    CountryRow(country) { onCountryClick(country) }
                                }
                            }
                        }
                    }
                }
            }

            query.isNotBlank() -> {
                LiveSectionLabel(stringResource(R.string.mobilelivetv_screen_tab_channels))
                if (state.searchResults.isEmpty()) {
                    LiveEmptyState(
                        icon = Icons.Outlined.Search,
                        title = stringResource(R.string.no_channels_match, query)
                    )
                } else {
                    ChannelList(
                        channels = state.searchResults,
                        isFavorite = isFavorite,
                        onPlay = onChannelPlay,
                        onLongClick = onChannelLongClick,
                        onToggleFavorite = onToggleFavorite
                    )
                }
            }

            state.playlistChoices.isNotEmpty() -> {
                BackRow(
                    label = stringResource(R.string.mobilelivetv_screen_countries_title),
                    trailing = null,
                    onClick = onBackToCountries
                )
                LiveSectionLabel(stringResource(R.string.mobilelivetv_screen_choose_a_playlist))
                LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
                    items(state.playlistChoices.chunked(GROUP_SIZE)) { chunk ->
                        GroupBlock {
                            chunk.forEach { playlist ->
                                PlaylistRow(playlist) { onPlaylistClick(playlist) }
                            }
                        }
                    }
                }
            }

            state.selectedCategory == null -> {
                LaunchedEffect(state.categories, state.lastSelectedCountryCode) {
                    val target = state.lastSelectedCountryCode
                        ?.let { code ->
                            state.categories.indexOfFirst {
                                it.countryCode.equals(code, ignoreCase = true)
                            }
                        }
                        ?.takeIf { it >= 0 }
                        ?: 0
                    if (state.categories.isNotEmpty()) {
                        listState.scrollToItem(target / GROUP_SIZE)
                    }
                }
                LiveSectionLabel(stringResource(R.string.mobilelivetv_screen_all_countries))
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    items(state.categories.chunked(GROUP_SIZE)) { chunk ->
                        GroupBlock {
                            chunk.forEach { country ->
                                CountryRow(country) { onCountryClick(country) }
                            }
                        }
                    }
                }
            }

            else -> {
                BackRow(
                    label = stringResource(R.string.mobilelivetv_screen_countries_title),
                    trailing = stringResource(R.string.live_tv_channels_count, state.channels.size),
                    onClick = onBackToCountries
                )
                ChannelList(
                    channels = state.channels,
                    isFavorite = isFavorite,
                    onPlay = onChannelPlay,
                    onLongClick = onChannelLongClick,
                    onToggleFavorite = onToggleFavorite
                )
            }
        }
    }
}

@Composable
private fun GroupBlock(content: @Composable ColumnScope.() -> Unit) {
    Column(modifier = Modifier.padding(bottom = 12.dp)) {
        LiveGroup(content = content)
    }
}

@Composable
private fun ChannelList(
    channels: List<IptvChannel>,
    isFavorite: (IptvChannel) -> Boolean,
    onPlay: (IptvChannel) -> Unit,
    onLongClick: (IptvChannel) -> Unit,
    onToggleFavorite: (IptvChannel) -> Unit
) {
    LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
        items(channels.chunked(GROUP_SIZE)) { chunk ->
            GroupBlock {
                chunk.forEach { channel ->
                    ChannelRow(
                        channel = channel,
                        saved = isFavorite(channel),
                        onPlay = { onPlay(channel) },
                        onLongClick = { onLongClick(channel) },
                        onStar = { onToggleFavorite(channel) }
                    )
                }
            }
        }
    }
}

@Composable
private fun BackRow(label: String, trailing: String?, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = 18.dp, end = 20.dp, top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = Icons.Outlined.ChevronLeft,
            contentDescription = null,
            tint = MobileColors.Soft,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            color = MobileColors.Soft,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f)
        )
        if (trailing != null) {
            Text(text = trailing, color = MobileColors.Muted, fontSize = 12.sp)
        }
    }
}

/** Schedule days, each with a date card and expandable events per category. */
@Composable
private fun SchedulePane(
    state: ScheduleUiState,
    onToggleEvent: (String) -> Unit,
    onChannelPlay: (ScheduleChannel, ScheduleEvent) -> Unit,
    onRetry: () -> Unit
) {
    when {
        state.isLoading && state.scheduleDays.isEmpty() -> LoadingBox()

        state.error != null && state.scheduleDays.isEmpty() -> LiveEmptyState(
            icon = Icons.Outlined.CalendarToday,
            title = state.error.orEmpty(),
            actionLabel = stringResource(R.string.no_streams_retry),
            onAction = onRetry
        )

        state.scheduleDays.isEmpty() -> LiveEmptyState(
            icon = Icons.Outlined.CalendarToday,
            title = stringResource(R.string.mobilelivetv_screen_no_schedule_is_available_right_now),
            actionLabel = stringResource(R.string.mobilelivetv_screen_refresh),
            onAction = onRetry
        )

        else -> LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp)
        ) {
            state.scheduleDays.forEach { day ->
                item(key = "date_${day.date}") {
                    ScheduleDateCard(day.dateTitle)
                }
                day.categories.forEach { category ->
                    item(key = "category_${day.date}_${category.name}") {
                        LiveSectionLabel(category.name)
                        LiveGroup {
                            category.events.forEach { event ->
                                ScheduleEventBlock(
                                    event = event,
                                    expanded = event.id in state.expandedEventIds,
                                    onToggle = { onToggleEvent(event.id) },
                                    onPlay = { channel -> onChannelPlay(channel, event) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** DaddyLive directory with its own search and a scrape action. */
@Composable
private fun DaddyLivePane(
    channels: List<IptvChannel>,
    isLoading: Boolean,
    error: String?,
    isSaved: (IptvChannel) -> Boolean,
    onScrape: () -> Unit,
    onPlay: (IptvChannel) -> Unit,
    onLongClick: (IptvChannel) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filteredChannels = remember(channels, query) {
        if (query.isBlank()) {
            channels
        } else {
            channels.filter { it.name.contains(query, ignoreCase = true) }
        }
    }

    when {
        isLoading -> LoadingBox(
            message = stringResource(R.string.mobilelivetv_screen_loading_daddylive_channels)
        )

        error != null -> LiveEmptyState(
            icon = Icons.Outlined.PlayCircle,
            title = error,
            actionLabel = stringResource(R.string.mobilelivetv_screen_scrape_channels),
            onAction = onScrape
        )

        else -> Column(modifier = Modifier.fillMaxSize()) {
            LiveSearchField(
                value = query,
                onValueChange = { query = it },
                placeholder = stringResource(R.string.mobilelivetv_screen_search_daddylive_channels)
            )
            LiveSectionLabel(
                title = stringResource(R.string.mobilelivetv_screen_tab_channels),
                actionLabel = stringResource(R.string.mobilelivetv_screen_refresh),
                onAction = onScrape
            )
            if (filteredChannels.isEmpty()) {
                LiveEmptyState(
                    icon = Icons.Outlined.Search,
                    title = stringResource(R.string.mobilelivetv_screen_no_daddylive_channels_found)
                )
            } else {
                LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
                    items(filteredChannels.chunked(GROUP_SIZE)) { chunk ->
                        GroupBlock {
                            chunk.forEach { channel ->
                                ChannelRow(
                                    channel = channel,
                                    saved = isSaved(channel),
                                    onPlay = { onPlay(channel) },
                                    onLongClick = { onLongClick(channel) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** PPV and TIMST feeds as event cards with their league, status and play action. */
@Composable
private fun SportsPane(
    source: LiveSportsSource,
    state: LiveSportsUiState,
    onSourceChange: (LiveSportsSource) -> Unit,
    onPlay: (LiveSportsEvent) -> Unit,
    onLongClick: (LiveSportsEvent) -> Unit,
    onRetry: () -> Unit,
    isSaved: (LiveSportsEvent) -> Boolean
) {
    Column(modifier = Modifier.fillMaxSize()) {
        LiveSegmented(
            options = LiveSportsSource.entries.map { it.tabLabel },
            selected = source.ordinal,
            onSelect = { onSourceChange(LiveSportsSource.entries[it]) }
        )
        Spacer(modifier = Modifier.height(12.dp))

        when {
            state.isLoading && state.events.isEmpty() -> LoadingBox()

            state.error != null && state.events.isEmpty() -> LiveEmptyState(
                icon = Icons.Outlined.SportsSoccer,
                title = state.error.orEmpty(),
                actionLabel = stringResource(R.string.no_streams_retry),
                onAction = onRetry
            )

            state.events.isEmpty() -> LiveEmptyState(
                icon = Icons.Outlined.SportsSoccer,
                title = stringResource(R.string.live_sports_no_events_for_tab, source.tabLabel)
            )

            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(state.events, key = { it.id }) { event ->
                    SportsEventCard(
                        event = event,
                        saved = isSaved(event),
                        onClick = { onPlay(event) },
                        onLongClick = { onLongClick(event) }
                    )
                }
            }
        }
    }
}

/** Saved IPTV channels, DaddyLive channels and sports events. */
@Composable
private fun SavedPane(
    tab: Int,
    onTabChange: (Int) -> Unit,
    iptvChannels: List<IptvChannel>,
    daddyLiveChannels: List<IptvChannel>,
    sports: List<LiveSportsEvent>,
    onPlayIptv: (IptvChannel) -> Unit,
    onRemoveIptv: (IptvChannel) -> Unit,
    onPlayDaddyLive: (IptvChannel) -> Unit,
    onPlaySport: (LiveSportsEvent) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        LiveSegmented(
            options = listOf(
                stringResource(R.string.mobilelivetv_screen_saved_iptv, iptvChannels.size),
                stringResource(R.string.mobilelivetv_screen_saved_daddylive_count, daddyLiveChannels.size),
                stringResource(R.string.mobilelivetv_screen_saved_sports_count, sports.size)
            ),
            selected = tab,
            onSelect = onTabChange
        )
        Spacer(modifier = Modifier.height(12.dp))

        when (tab) {
            0 -> if (iptvChannels.isEmpty()) {
                LiveEmptyState(
                    icon = Icons.Filled.StarBorder,
                    title = stringResource(R.string.mobilelivetv_screen_nothing_saved),
                    hint = stringResource(R.string.mobilelivetv_screen_long_press_an_item_to_add_it_here)
                )
            } else {
                SavedChannelList(
                    channels = iptvChannels,
                    onPlay = onPlayIptv,
                    onStar = onRemoveIptv
                )
            }

            1 -> if (daddyLiveChannels.isEmpty()) {
                LiveEmptyState(
                    icon = Icons.Filled.StarBorder,
                    title = stringResource(R.string.mobilelivetv_screen_nothing_saved),
                    hint = stringResource(R.string.mobilelivetv_screen_long_press_an_item_to_add_it_here)
                )
            } else {
                SavedChannelList(
                    channels = daddyLiveChannels,
                    onPlay = onPlayDaddyLive,
                    onStar = null
                )
            }

            else -> if (sports.isEmpty()) {
                LiveEmptyState(
                    icon = Icons.Outlined.SportsSoccer,
                    title = stringResource(R.string.mobilelivetv_screen_no_saved_sports),
                    hint = stringResource(R.string.mobilelivetv_screen_no_saved_sports_hint)
                )
            } else {
                LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
                    items(sports.chunked(GROUP_SIZE)) { chunk ->
                        GroupBlock {
                            chunk.forEach { event ->
                                SavedSportRow(event) { onPlaySport(event) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SavedChannelList(
    channels: List<IptvChannel>,
    onPlay: (IptvChannel) -> Unit,
    onStar: ((IptvChannel) -> Unit)?
) {
    LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
        items(channels.chunked(GROUP_SIZE)) { chunk ->
            GroupBlock {
                chunk.forEach { channel ->
                    ChannelRow(
                        channel = channel,
                        saved = true,
                        onPlay = { onPlay(channel) },
                        onStar = onStar?.let { action -> { action(channel) } }
                    )
                }
            }
        }
    }
}
