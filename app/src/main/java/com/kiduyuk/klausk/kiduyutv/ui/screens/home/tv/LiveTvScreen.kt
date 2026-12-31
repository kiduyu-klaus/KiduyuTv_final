@file:OptIn(ExperimentalFoundationApi::class)
package com.kiduyuk.klausk.kiduyutv.ui.screens.home.tv

import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.kiduyuk.klausk.kiduyutv.R
import com.kiduyuk.klausk.kiduyutv.data.model.CountryPlaylist
import com.kiduyuk.klausk.kiduyutv.data.model.CountryPlaylistCategory
import com.kiduyuk.klausk.kiduyutv.data.model.IptvChannel
import com.kiduyuk.klausk.kiduyutv.data.model.LiveSportsEvent
import com.kiduyuk.klausk.kiduyutv.data.model.ScheduleCategory
import com.kiduyuk.klausk.kiduyutv.data.model.ScheduleChannel
import com.kiduyuk.klausk.kiduyutv.data.model.ScheduleDay
import com.kiduyuk.klausk.kiduyutv.data.model.ScheduleEvent
import com.kiduyuk.klausk.kiduyutv.data.model.ScrapedChannel
import com.kiduyuk.klausk.kiduyutv.data.model.is18PlusChannel
import com.kiduyuk.klausk.kiduyutv.data.repository.ChannelScraper
import com.kiduyuk.klausk.kiduyutv.ui.components.LiveSportsTabContent
import com.kiduyuk.klausk.kiduyutv.ui.components.LottieLoadingView
import com.kiduyuk.klausk.kiduyutv.ui.components.TopBar
import com.kiduyuk.klausk.kiduyutv.ui.player.iptv.SchedulePlayerActivity
import com.kiduyuk.klausk.kiduyutv.ui.theme.BackgroundDark
import com.kiduyuk.klausk.kiduyutv.ui.theme.CardDark
import com.kiduyuk.klausk.kiduyutv.ui.theme.DarkRed
import com.kiduyuk.klausk.kiduyutv.ui.theme.PrimaryRed
import com.kiduyuk.klausk.kiduyutv.ui.theme.TextPrimary
import com.kiduyuk.klausk.kiduyutv.ui.theme.TextSecondary
import com.kiduyuk.klausk.kiduyutv.util.ScrapedChannelsCache
import com.kiduyuk.klausk.kiduyutv.util.SettingsManager
import com.kiduyuk.klausk.kiduyutv.viewmodel.LiveTvViewModel
import com.kiduyuk.klausk.kiduyutv.viewmodel.ScheduleUiState
import com.kiduyuk.klausk.kiduyutv.viewmodel.ScheduleViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val SPORTS_CHANNEL_NAME_REGEX = Regex("\\bsports?\\b", RegexOption.IGNORE_CASE)

/** Keeps the scraper's order while moving sport/sports channels to the front. */
private fun List<IptvChannel>.sportsChannelsFirst(): List<IptvChannel> {
    val (sportsChannels, otherChannels) = partition { channel ->
        SPORTS_CHANNEL_NAME_REGEX.containsMatchIn(channel.name)
    }
    return sportsChannels + otherChannels
}

/**
 * Composable function for the Live TV screen.
 * Displays categories, channels, and search functionality for IPTV playlist.
 * Now merged with Schedule view.
 *
 * @param onChannelPlay Callback when a channel is selected for playback
 * @param onNavigate Lambda to handle navigation between top-level screens
 * @param onSearchClick Lambda to navigate to the search screen
 * @param onSettingsClick Lambda to navigate to the settings screen
 * @param initialTab Index of the tab to show initially (0 for Live TV, 1 for Schedule, 2 for Daddylive)
 * @param viewModel The [LiveTvViewModel] instance
 * @param scheduleViewModel The [ScheduleViewModel] instance
 */
@Composable
@OptIn(ExperimentalFoundationApi::class)
fun LiveTvScreen(
    onChannelPlay: (IptvChannel, List<IptvChannel>) -> Unit,
    onNavigate: (String) -> Unit = {},
    onSearchClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    onNotificationClick: (id: Int, type: String) -> Unit = { _, _ -> },
    initialTab: Int = 0,
    viewModel: LiveTvViewModel = viewModel(),
    scheduleViewModel: ScheduleViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val favoriteChannels by viewModel.favoriteChannels.collectAsState()
    val savedScrapedChannels by viewModel.scrapedChannels.collectAsState()
    val favoriteLiveSports by viewModel.favoriteLiveSports.collectAsState()
    val scheduleUiState by scheduleViewModel.uiState.collectAsState()
    val context = LocalContext.current
    val daddyliveScope = rememberCoroutineScope()
    var favoriteChannelToConfirm by remember { mutableStateOf<IptvChannel?>(null) }
    var scrapedChannelToConfirm by remember { mutableStateOf<IptvChannel?>(null) }
    var liveSportsToConfirm by remember { mutableStateOf<LiveSportsEvent?>(null) }
    var daddyliveChannels by remember { mutableStateOf<List<IptvChannel>>(emptyList()) }
    var daddyliveIsLoading by remember { mutableStateOf(false) }
    var daddyliveError by remember { mutableStateOf<String?>(null) }
    var daddyliveHasLoaded by remember { mutableStateOf(false) }
    var daddyliveSearchQuery by remember { mutableStateOf("") }
    val visibleFavoriteChannels = remember(favoriteChannels, uiState.hide18PlusChannels) {
        if (uiState.hide18PlusChannels) {
            favoriteChannels.filterNot(IptvChannel::is18PlusChannel)
        } else {
            favoriteChannels
        }
    }
    val visibleSavedScrapedChannels = remember(savedScrapedChannels, uiState.hide18PlusChannels) {
        if (uiState.hide18PlusChannels) {
            savedScrapedChannels.filterNot(IptvChannel::is18PlusChannel)
        } else {
            savedScrapedChannels
        }
    }
    val visibleDaddyliveChannels = remember(daddyliveChannels, uiState.hide18PlusChannels) {
        val visibleChannels = if (uiState.hide18PlusChannels) {
            daddyliveChannels.filterNot(IptvChannel::is18PlusChannel)
        } else {
            daddyliveChannels
        }
        visibleChannels.sportsChannelsFirst()
    }
    val filteredDaddyliveChannels = remember(
        visibleDaddyliveChannels,
        daddyliveSearchQuery
    ) {
        val query = daddyliveSearchQuery.trim()
        if (query.isEmpty()) {
            visibleDaddyliveChannels
        } else {
            visibleDaddyliveChannels.filter { channel ->
                channel.name.contains(query, ignoreCase = true) ||
                    channel.tvgName?.contains(query, ignoreCase = true) == true ||
                    channel.tvgId?.contains(query, ignoreCase = true) == true
            }
        }
    }

    fun loadDaddyliveChannels() {
        if (daddyliveIsLoading) return

        daddyliveScope.launch {
            daddyliveIsLoading = true
            daddyliveError = null

            val result = ChannelScraper.fetchChannels(fetchStreamUrls = false)
            val scrapedChannels = result.getOrNull()
            if (scrapedChannels != null) {
                ScrapedChannelsCache.saveChannels(context, scrapedChannels)
                daddyliveChannels = scrapedChannels.map { it.toIptvChannel() }
                daddyliveHasLoaded = true
                if (daddyliveChannels.isEmpty()) {
                    daddyliveError = "No Daddylive channels were found. Please try again."
                }
            } else {
                val cachedChannels = ScrapedChannelsCache.loadChannels(context)
                    .filter { it.watchPageUrl.startsWith("https://thedaddy.li/") }
                daddyliveChannels = cachedChannels.map { it.toIptvChannel() }
                daddyliveHasLoaded = true
                daddyliveError = if (daddyliveChannels.isEmpty()) {
                    result.exceptionOrNull()?.message ?: "Unable to load Daddylive channels."
                } else {
                    null
                }
            }
            daddyliveIsLoading = false
        }
    }

    fun playScrapedChannel(channel: IptvChannel) {
        val scrapedChannelId = channel.tvgId?.takeIf { id -> id.all(Char::isDigit) }
        if (scrapedChannelId == null) {
            Toast.makeText(
                context,
                "This DaddyLive channel has no valid playback ID.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        // Resolve the watch page at playback time so its current six servers are used.
        context.startActivity(
            SchedulePlayerActivity.createIntent(
                context = context,
                channelId = scrapedChannelId,
                channelName = channel.name,
                eventTitle = channel.name
            )
        )
    }

    // Initialize ViewModels with context
    LaunchedEffect(Unit) {
        viewModel.initialize(context)
        viewModel.loadPlaylist()
        scheduleViewModel.initialize(context)
    }

    // Handle channel selection for playback
    LaunchedEffect(uiState.selectedChannel) {
        uiState.selectedChannel?.let { channel ->
            onChannelPlay(channel, viewModel.getAllChannels())
            viewModel.clearSelectedChannel()
        }
    }

    // Track selected tab
    var selectedTabIndex by remember { mutableIntStateOf(initialTab) }
    // Covers the short handoff between clicking Schedule and the ViewModel
    // publishing isLoading=true, so the loading dialog is never missed.
    var isScheduleTabOpening by remember { mutableStateOf(false) }

    // Fetch schedules only once the user opens this tab, avoiding unnecessary
    // scraping while they are browsing Live TV or DaddyLive.
    LaunchedEffect(selectedTabIndex) {
        if (selectedTabIndex == 1 &&
            scheduleUiState.scheduleDays.isEmpty() &&
            scheduleUiState.error == null &&
            !scheduleUiState.isLoading
        ) {
            scheduleViewModel.loadSchedule()
        }
        if (selectedTabIndex == 2 && !daddyliveHasLoaded) {
            loadDaddyliveChannels()
        }
    }

    LaunchedEffect(selectedTabIndex, scheduleUiState.isLoading) {
        if (selectedTabIndex == 1 && scheduleUiState.isLoading) {
            isScheduleTabOpening = false
        }
    }

    val tabs = listOf(
        TabItem("Live TV", Icons.Default.Tv),
        TabItem("Schedule", Icons.Default.CalendarToday),
        TabItem("Daddylive", Icons.Default.PlayCircle),
        TabItem("Live Sports", Icons.Default.SportsSoccer),
        TabItem(
            "My Channels (${visibleFavoriteChannels.size + visibleSavedScrapedChannels.size + favoriteLiveSports.size})",
            Icons.Default.List
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundDark)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
        ) {
            // Combined Top Bar with Navigation and Tabs
            LiveTvTopBar(
                selectedRoute = "live_tv",
                onNavItemClick = onNavigate,
                onSearchClick = onSearchClick,
                onSettingsClick = onSettingsClick,
                onNotificationClick = onNotificationClick,
                tabs = tabs,
                selectedTabIndex = selectedTabIndex,
                onTabSelected = { tabIndex ->
                    if (tabIndex == 1 &&
                        scheduleUiState.scheduleDays.isEmpty() &&
                        scheduleUiState.error == null &&
                        !scheduleUiState.isLoading
                    ) {
                        isScheduleTabOpening = true
                    }
                    selectedTabIndex = tabIndex
                }
            )

            Spacer(modifier = Modifier.height(8.dp))

            when (selectedTabIndex) {
                0 -> { // Live TV Tab
                    LiveTvTabContent(
                        uiState = uiState,
                        viewModel = viewModel,
                        onChannelLongPress = { channel -> favoriteChannelToConfirm = channel }
                    )
                }
                1 -> { // Schedule Tab
                    ScheduleTabContent(
                        uiState = scheduleUiState,
                        viewModel = scheduleViewModel,
                        onChannelClick = { channel, event ->
                            // Use channel ID to launch SchedulePlayerActivity
                            // The player will fetch ChannelWatchPage and playerOptions
                            val intent = SchedulePlayerActivity.createIntent(
                                context = context,
                                channelId = channel.id,
                                channelName = channel.name,
                                eventTitle = event.title
                            )
                            context.startActivity(intent)
                        }
                    )
                }
                2 -> { // Daddylive Tab
                    DaddyLiveTabContent(
                        channels = filteredDaddyliveChannels,
                        searchQuery = daddyliveSearchQuery,
                        onSearchQueryChange = { daddyliveSearchQuery = it },
                        onClearSearch = { daddyliveSearchQuery = "" },
                        isLoading = daddyliveIsLoading,
                        error = daddyliveError,
                        onScrape = { loadDaddyliveChannels() },
                        onChannelClick = ::playScrapedChannel,
                        onChannelLongClick = { channel -> scrapedChannelToConfirm = channel }
                    )
                }
                3 -> LiveSportsTabContent(onEventClick = { event ->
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
                }, onEventLongClick = { event -> liveSportsToConfirm = event })
                4 -> { // My Channels (favorited)
                    // Trigger two-way sync when user views My Channels tab
                    LaunchedEffect(Unit) {
                        viewModel.syncFavoriteChannelsWithFirebase()
                    }
                    FavoriteChannelsTabContent(
                        iptvChannels = visibleFavoriteChannels,
                        scrapedChannels = visibleSavedScrapedChannels,
                        liveSports = favoriteLiveSports,
                        onIptvChannelClick = { channel -> viewModel.selectChannel(channel) },
                        onScrapedChannelClick = ::playScrapedChannel,
                        onLiveSportsClick = { event ->
                            context.startActivity(SchedulePlayerActivity.createIntent(
                                context = context,
                                channelId = "",
                                channelName = event.name,
                                eventTitle = event.name,
                                iframeUrls = event.playbackUrls,
                                iframeNames = event.playbackNames
                            ))
                        }
                    )
                }
            }
        }

        if (favoriteChannelToConfirm != null) {
            val channelToConfirm = favoriteChannelToConfirm!!
            AlertDialog(
                onDismissRequest = { favoriteChannelToConfirm = null },
                title = { Text(text = context.getString(R.string.mobilelivetv_screen_add_to_favorites)) },
                text = { Text(text = stringResource(R.string.live_tv_add_to_favorites, channelToConfirm.name)) },
                confirmButton = {
                    TextButton(onClick = {
                        if (viewModel.isFavorite(channelToConfirm)) {
                            Toast.makeText(context, context.getString(R.string.mobilelivetv_screen_already_in_favorites), Toast.LENGTH_SHORT).show()
                        } else {
                            viewModel.addFavorite(channelToConfirm)
                            Toast.makeText(context, context.getString(R.string.iptvplayer_activity_added_to_favorites), Toast.LENGTH_SHORT).show()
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

        if (scrapedChannelToConfirm != null) {
            val channelToConfirm = scrapedChannelToConfirm!!
            AlertDialog(
                onDismissRequest = { scrapedChannelToConfirm = null },
                title = { Text(text = context.getString(R.string.mobilelivetv_screen_add_to_my_scraped_channels)) },
                text = {
                    Text(
                        text = stringResource(R.string.live_tv_add_to_my_channels, channelToConfirm.name)
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        if (viewModel.isScrapedChannel(channelToConfirm)) {
                            Toast.makeText(context, context.getString(R.string.mobilelivetv_screen_already_in_my_scraped_channels), Toast.LENGTH_SHORT).show()
                        } else {
                            viewModel.addScrapedChannel(channelToConfirm)
                            Toast.makeText(context, context.getString(R.string.mobilelivetv_screen_added_to_my_scraped_channels), Toast.LENGTH_SHORT).show()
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

        if (liveSportsToConfirm != null) {
            val eventToConfirm = liveSportsToConfirm!!
            AlertDialog(
                onDismissRequest = { liveSportsToConfirm = null },
                title = { Text(context.getString(R.string.mobilelivetv_screen_add_to_my_live_sports)) },
                text = { Text(stringResource(R.string.live_tv_add_to_my_channels, eventToConfirm.name)) },
                confirmButton = {
                    TextButton(onClick = {
                        if (viewModel.isFavoriteLiveSport(eventToConfirm)) {
                            Toast.makeText(context, context.getString(R.string.mobilelivetv_screen_already_in_my_live_sports), Toast.LENGTH_SHORT).show()
                        } else {
                            viewModel.addFavoriteLiveSport(eventToConfirm)
                            Toast.makeText(context, context.getString(R.string.mobilelivetv_screen_added_to_my_live_sports), Toast.LENGTH_SHORT).show()
                        }
                        liveSportsToConfirm = null
                    }) { Text(context.getString(R.string.iptvplayer_activity_add)) }
                },
                dismissButton = {
                    TextButton(onClick = { liveSportsToConfirm = null }) { Text(context.getString(R.string.medialistfilters_cancel)) }
                }
            )
        }

        // Schedule error snackbar
        if (selectedTabIndex == 1 && scheduleUiState.error != null) {
            Snackbar(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(16.dp),
                action = {
                    TextButton(onClick = { scheduleViewModel.loadSchedule(forceRefresh = true) }) {
                        Text(context.getString(R.string.no_streams_retry), color = PrimaryRed)
                    }
                }
            ) {
                Text(scheduleUiState.error!!)
            }
        }

        // Schedule fetching can involve scraping the remote listing. Keep the user on
        // the selected tab and make that wait explicit instead of showing an empty view.
        if (selectedTabIndex == 1 && (isScheduleTabOpening || scheduleUiState.isLoading)) {
            ScheduleLoadingDialog()
        }
    }
}

@Composable
private fun ScheduleLoadingDialog() {
    AlertDialog(
        onDismissRequest = {},
        title = {
            Text(
                text = stringResource(R.string.livetv_screen_loading_schedule),
                color = TextPrimary,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 4.dp)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(36.dp),
                    color = PrimaryRed,
                    trackColor = CardDark
                )
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    text = stringResource(R.string.livetv_screen_fetching_the_latest_events_and_available),
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        },
        confirmButton = {},
        containerColor = CardDark,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary
    )
}

/**
 * Top bar with navigation items and internal tabs
 */
@Composable
private fun LiveTvTopBar(
    selectedRoute: String,
    onNavItemClick: (String) -> Unit,
    onSearchClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onNotificationClick: (Int, String) -> Unit,
    tabs: List<TabItem>,
    selectedTabIndex: Int,
    onTabSelected: (Int) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().background(CardDark.copy(alpha = 0.5f))) {
        // Original TopBar for navigation
        TopBar(
            selectedRoute = selectedRoute,
            onNavItemClick = onNavItemClick,
            onSearchClick = onSearchClick,
            onSettingsClick = onSettingsClick,
            onNotificationClick = onNotificationClick
        )

        // Tab row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.Start,
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEachIndexed { index, tab ->
                val isSelected = index == selectedTabIndex
                val interactionSource = remember { MutableInteractionSource() }
                val isFocused by interactionSource.collectIsFocusedAsState()

                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = { onTabSelected(index) }
                        )
                        .border(
                            width = if (isFocused) 2.dp else 0.dp,
                            color = if (isFocused) Color.White else Color.Transparent,
                            shape = RoundedCornerShape(8.dp)
                        ),
                    color = if (isSelected) PrimaryRed else if (isFocused) DarkRed else Color.Transparent,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.title,
                            tint = if (isSelected || isFocused) Color.White else TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = tab.title,
                            color = if (isSelected || isFocused) Color.White else TextSecondary,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 14.sp
                        )
                    }
                }

                if (index < tabs.size - 1) {
                    Spacer(modifier = Modifier.width(16.dp))
                }
            }
        }
    }
}

/**
 * Live TV specific content (extracted from original LiveTvScreen)
 */
@Composable
private fun DaddyLiveTabContent(
    channels: List<IptvChannel>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onClearSearch: () -> Unit,
    isLoading: Boolean,
    error: String?,
    onScrape: () -> Unit,
    onChannelClick: (IptvChannel) -> Unit,
    onChannelLongClick: (IptvChannel) -> Unit
) {
    val firstChannelFocusRequester = remember { FocusRequester() }
    val daddyLiveSearchFocusRequester = remember { FocusRequester() }
    val gridState = rememberLazyGridState()
    var isDaddyLiveSearchVisible by remember { mutableStateOf(false) }

    when {
        isLoading -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 48.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                LottieLoadingView(size = 300.dp)
                Text(
                    text = stringResource(R.string.mobilelivetv_screen_loading_daddylive_channels),
                    color = TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(16.dp))
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = PrimaryRed,
                    trackColor = CardDark
                )
            }
        }

        error != null -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(text = error, color = TextSecondary, fontSize = 16.sp)
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onScrape,
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryRed)
                ) {
                    Text(stringResource(R.string.mobilelivetv_screen_scrape_channels))
                }
            }
        }

        else -> {
            // Filtering creates a new channel list for every character typed.  Keeping
            // this keyed to that list steals focus from the text field after the first
            // character on TV and dismisses the on-screen keyboard.  Request initial
            // grid focus only when the DaddyLive content first enters composition.
            LaunchedEffect(Unit) {
                if (channels.isNotEmpty()) firstChannelFocusRequester.requestFocus()
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.livetv_screen_daddylive),
                        color = TextPrimary,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                    // Keep the editable field out of the initial D-pad focus chain.
                    // On TV, merely focusing an editable field invokes the keyboard;
                    // the explicit button matches the country Live TV search flow.
                    SearchButton(
                        label = if (isDaddyLiveSearchVisible) "Close Search" else "Search Channels",
                        onClick = {
                            isDaddyLiveSearchVisible = !isDaddyLiveSearchVisible
                            if (!isDaddyLiveSearchVisible) onClearSearch()
                        }
                    )
                }
                if (isDaddyLiveSearchVisible) {
                    DaddyLiveSearchField(
                        query = searchQuery,
                        onQueryChange = onSearchQueryChange,
                        onClear = onClearSearch,
                        focusRequester = daddyLiveSearchFocusRequester
                    )
                    // This is intentionally the only automatic request for input
                    // focus: it occurs after the user activates Search Channels.
                    LaunchedEffect(isDaddyLiveSearchVisible) {
                        daddyLiveSearchFocusRequester.requestFocus()
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }
                Text(
                    text = if (searchQuery.isBlank()) {
                        "${channels.size} scraped channels"
                    } else {
                        "${channels.size} matching channels"
                    },
                    color = TextSecondary,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Fixed(4),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    itemsIndexed(
                        items = channels,
                        key = { index, channel -> "daddylive_${channel.id}_$index" }
                    ) { index, channel ->
                        ChannelCard(
                            channel = channel,
                            modifier = if (index == 0) {
                                Modifier.focusRequester(firstChannelFocusRequester)
                            } else {
                                Modifier
                            },
                            onClick = { onChannelClick(channel) },
                            onLongClick = { onChannelLongClick(channel) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DaddyLiveSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit,
    focusRequester: FocusRequester
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(CardDark)
            .border(
                width = if (isFocused) 2.dp else 0.dp,
                color = if (isFocused) PrimaryRed else Color.Transparent,
                shape = RoundedCornerShape(12.dp)
            )
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = stringResource(R.string.livetv_screen_search_daddylive_channels),
                tint = if (isFocused) PrimaryRed else TextSecondary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                textStyle = TextStyle(color = Color.White, fontSize = 16.sp),
                cursorBrush = SolidColor(PrimaryRed),
                singleLine = true,
                interactionSource = interactionSource,
                // Fire TV renders the keyboard submit key as "Next".  Request it
                // explicitly, while still handling Search for regular Android IMEs
                // that expose a search action for this field.
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(
                    // Channel results filter as the user types, so submitting must
                    // not move focus to the grid (which would close the TV keyboard).
                    // Some IMEs send Search despite the requested Next action.
                    onNext = { focusRequester.requestFocus() },
                    onSearch = { focusRequester.requestFocus() },
                    onGo = { focusRequester.requestFocus() },
                    onDone = { focusRequester.requestFocus() }
                ),
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester),
                decorationBox = { innerTextField ->
                    if (query.isEmpty()) {
                        Text(
                            text = stringResource(R.string.mobilelivetv_screen_search_daddylive_channels),
                            color = TextSecondary,
                            fontSize = 16.sp
                        )
                    }
                    innerTextField()
                }
            )
            if (query.isNotEmpty()) {
                IconButton(onClick = onClear) {
                    Icon(
                        imageVector = Icons.Default.Clear,
                        contentDescription = stringResource(R.string.livetv_screen_clear_daddylive_search),
                        tint = TextSecondary
                    )
                }
            }
        }
    }
}

private fun ScrapedChannel.toIptvChannel() = IptvChannel(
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

@Composable
private fun LiveTvTabContent(
    uiState: com.kiduyuk.klausk.kiduyutv.viewmodel.LiveTvUiState,
    viewModel: LiveTvViewModel,
    onChannelLongPress: (IptvChannel) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        when {
            // Loading state
            uiState.isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    LottieLoadingView(size = 300.dp)
                }
            }

            // Error state
            uiState.error != null -> {
                ErrorContent(
                    errorMessage = uiState.error!!,
                    onRetry = { viewModel.loadPlaylist(forceRefresh = true) }
                )
            }

            // Search mode
            uiState.isSearchActive -> {
                SearchContent(
                    searchQuery = uiState.searchQuery,
                    searchResults = uiState.searchResults,
                    onSearchQueryChange = { viewModel.updateSearchQuery(it) },
                    onChannelClick = { viewModel.selectChannel(it) },
                    onCloseSearch = { viewModel.deactivateSearch() },
                    onBackClick = { viewModel.deactivateSearch() }
                )
            }

            // Regional playlist selector for countries with multiple files.
            uiState.playlistChoices.isNotEmpty() -> {
                CountryPlaylistChoicesContent(
                    country = uiState.selectedCountry,
                    playlists = uiState.playlistChoices,
                    onPlaylistClick = viewModel::selectCountryPlaylist,
                    onBackClick = viewModel::clearCategorySelection
                )
            }

            // Countries are the Live TV categories. Each card uses the
            // matching country flag and may lead to a regional playlist list.
            uiState.selectedCategory == null -> {
                CountryCategoriesContent(
                    countries = uiState.countryCategories,
                    lastSelectedCountryCode = uiState.lastSelectedCountryCode,
                    onCountryClick = { country ->
                        viewModel.selectCountry(country.countryCode)
                    },
                    totalPlaylists = uiState.countryCategories.sumOf { it.playlists.size }
                )
            }

            // Channels view
            else -> {
                ChannelsContent(
                    categoryName = uiState.selectedCategory!!,
                    channels = uiState.channels,
                    onChannelClick = { channel ->
                        viewModel.selectChannel(channel)
                    },
                    onBackClick = { viewModel.clearCategorySelection() },
                    onChannelLongPress = onChannelLongPress
                )
            }
        }
    }
}

/**
 * Tab item data class
 */
private data class TabItem(
    val title: String,
    val icon: ImageVector
)

/**
 * Favorites tab showing user's saved IPTV channels.
 */
@Composable
private fun FavoriteChannelsTabContent(
    iptvChannels: List<IptvChannel>,
    scrapedChannels: List<IptvChannel>,
    liveSports: List<LiveSportsEvent>,
    onIptvChannelClick: (IptvChannel) -> Unit,
    onScrapedChannelClick: (IptvChannel) -> Unit,
    onLiveSportsClick: (LiveSportsEvent) -> Unit
) {
    var selectedTabIndex by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        "IPTV (${iptvChannels.size})",
        "Scraped (${scrapedChannels.size})",
        "Live Sports (${liveSports.size})"
    )
    val displayedChannels = when (selectedTabIndex) {
        0 -> iptvChannels
        else -> scrapedChannels
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScrollableTabRow(
            selectedTabIndex = selectedTabIndex,
            containerColor = Color.Transparent,
            contentColor = PrimaryRed,
            edgePadding = 16.dp,
            divider = {},
            indicator = { positions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(positions[selectedTabIndex]),
                    color = PrimaryRed
                )
            }
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTabIndex == index,
                    onClick = { selectedTabIndex = index },
                    text = {
                        Text(
                            text = title,
                            color = if (selectedTabIndex == index) TextPrimary else TextSecondary
                        )
                    }
                )
            }
        }

        if (selectedTabIndex == 2) {
            if (liveSports.isEmpty()) {
                Column(Modifier.fillMaxSize().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Icon(Icons.Default.SportsSoccer, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(64.dp))
                    Spacer(Modifier.height(16.dp))
                    Text(stringResource(R.string.livetv_screen_no_live_sports_favorites_yet), color = TextPrimary)
                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(R.string.livetv_screen_long_press_a_live_sports_event_to_add_it), color = TextSecondary)
                }
            } else {
                LazyVerticalGrid(columns = GridCells.Fixed(4), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp)) {
                    itemsIndexed(liveSports, key = { index, event -> "live_sports_${event.source}_${event.id}_$index" }) { _, event ->
                        LiveSportsFavoriteCard(event = event, onClick = { onLiveSportsClick(event) })
                    }
                }
            }
        } else if (displayedChannels.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Default.List, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(64.dp))
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = if (selectedTabIndex == 0) "No IPTV channels yet" else "No scraped channels yet",
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (selectedTabIndex == 0) {
                        "Long-press an IPTV channel to add it here."
                    } else {
                        "Long-press a DaddyLive channel to add it here."
                    },
                    color = TextSecondary
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                itemsIndexed(displayedChannels, key = { index, channel -> "${channel.id}_$index" }) { _, channel ->
                    ChannelCard(channel = channel, onClick = {
                        if (selectedTabIndex == 0) onIptvChannelClick(channel) else onScrapedChannelClick(channel)
                    })
                }
            }
        }
    }
}

@Composable
private fun LiveSportsFavoriteCard(event: LiveSportsEvent, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = CardDark)
    ) {
        if (event.posterUrl.isNotBlank()) {
            AsyncImage(
                model = event.posterUrl,
                contentDescription = event.name,
                modifier = Modifier.fillMaxWidth().height(130.dp),
                contentScale = ContentScale.Crop
            )
        }
        Column(Modifier.padding(12.dp)) {
            Text(event.name, color = TextPrimary, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(event.source.tabLabel, color = TextSecondary, style = MaterialTheme.typography.labelSmall)
        }
    }
}

/**
 * Header for channels tab with search functionality
 */
@Composable
private fun ChannelsHeader(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    totalChannels: Int,
    filteredCount: Int
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        // Title row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = stringResource(R.string.livetv_screen_live_channels),
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (searchQuery.isNotBlank()) {
                        "$filteredCount of $totalChannels channels"
                    } else {
                        "$totalChannels channels available"
                    },
                    color = TextSecondary,
                    fontSize = 14.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Search field
        ChannelsSearchField(
            query = searchQuery,
            onQueryChange = onSearchQueryChange,
            onClear = { onSearchQueryChange("") }
        )
    }
}

/**
 * Search input field for channels
 */
@Composable
private fun ChannelsSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(CardDark)
            .border(
                width = if (isFocused) 2.dp else 0.dp,
                color = if (isFocused) PrimaryRed else Color.Transparent,
                shape = RoundedCornerShape(12.dp)
            )
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = stringResource(R.string.search),
                tint = if (isFocused) PrimaryRed else TextSecondary,
                modifier = Modifier.size(24.dp)
            )

            Spacer(modifier = Modifier.width(12.dp))

            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                textStyle = TextStyle(
                    color = Color.White,
                    fontSize = 16.sp
                ),
                cursorBrush = SolidColor(PrimaryRed),
                singleLine = true,
                interactionSource = interactionSource,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester),
                decorationBox = { innerTextField ->
                    if (query.isEmpty()) {
                        Text(
                            text = stringResource(R.string.livetv_screen_search_channels),
                            color = TextSecondary,
                            fontSize = 16.sp
                        )
                    }
                    innerTextField()
                }
            )

            if (query.isNotEmpty()) {
                IconButton(onClick = onClear) {
                    Icon(
                        imageVector = Icons.Default.Clear,
                        contentDescription = stringResource(R.string.mobilesearch_screen_clear),
                        tint = TextSecondary
                    )
                }
            }
        }
    }
}

/**
 * Grid displaying scraped channels
 */
/**
 * Empty state view for channels
 */
@Composable
private fun EmptyChannelsView(
    searchQuery: String,
    onClearSearch: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.SearchOff,
            contentDescription = null,
            tint = TextSecondary,
            modifier = Modifier.size(64.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.livetv_screen_no_channels_found),
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = if (searchQuery.isNotBlank()) {
                "No channels matching \"$searchQuery\""
            } else {
                "Unable to load channels from server"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
        Spacer(modifier = Modifier.height(24.dp))

        if (searchQuery.isNotBlank()) {
            val interactionSource = remember { MutableInteractionSource() }
            val isFocused by interactionSource.collectIsFocusedAsState()

            Button(
                onClick = onClearSearch,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isFocused) Color.White else PrimaryRed,
                    contentColor = if (isFocused) PrimaryRed else Color.White
                ),
                modifier = Modifier.focusable(interactionSource = interactionSource)
            ) {
                Icon(Icons.Default.Clear, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.livetv_screen_clear_search))
            }
        }
    }
}

// --- Schedule components below ---

/**
 * Schedule tab content - shows upcoming events
 */
@Composable
private fun ScheduleTabContent(
    uiState: ScheduleUiState,
    viewModel: ScheduleViewModel,
    onChannelClick: (ScheduleChannel, ScheduleEvent) -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        when {
            uiState.isLoading ||
                (uiState.scheduleDays.isEmpty() && uiState.error == null) -> {
                LottieLoadingView(
                    modifier = Modifier
                        .fillMaxSize()
                        .align(Alignment.Center),
                    size = 300.dp
                )
            }
            uiState.scheduleDays.isEmpty() -> {
                EmptyScheduleView(
                    onRetry = { viewModel.loadSchedule(forceRefresh = true) }
                )
            }
            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Show each day
                    items(uiState.scheduleDays, key = { it.date }) { scheduleDay ->
                        ScheduleDayCard(
                            scheduleDay = scheduleDay,
                            expandedEventIds = uiState.expandedEventIds,
                            onEventClick = { eventId -> viewModel.toggleEventExpansion(eventId) },
                            onChannelClick = { channel, event -> onChannelClick(channel, event) }
                        )
                    }

                    // Bottom padding
                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }

        // Refresh indicator
        if (uiState.isRefreshing) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
                color = PrimaryRed
            )
        }
    }
}

/**
 * Empty state view for schedule
 */
@Composable
private fun EmptyScheduleView(
    onRetry: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.EventBusy,
            contentDescription = null,
            tint = TextSecondary,
            modifier = Modifier.size(64.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.livetv_screen_no_schedule_available),
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.livetv_screen_unable_to_load_the_schedule_please_check),
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
        Spacer(modifier = Modifier.height(24.dp))

        val interactionSource = remember { MutableInteractionSource() }
        val isFocused by interactionSource.collectIsFocusedAsState()

        Button(
            onClick = onRetry,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isFocused) Color.White else PrimaryRed,
                contentColor = if (isFocused) PrimaryRed else Color.White
            ),
            modifier = Modifier.focusable(interactionSource = interactionSource)
        ) {
            Icon(Icons.Default.Refresh, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.no_streams_retry))
        }
    }
}

/**
 * Card showing a single schedule day with categories and events
 */
@Composable
private fun ScheduleDayCard(
    scheduleDay: ScheduleDay,
    expandedEventIds: Set<String>,
    onEventClick: (String) -> Unit,
    onChannelClick: (ScheduleChannel, ScheduleEvent) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CardDark),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Day title
            Text(
                text = scheduleDay.dateTitle,
                style = MaterialTheme.typography.titleMedium,
                color = PrimaryRed,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            // Categories
            scheduleDay.categories.forEach { category ->
                CategorySection(
                    category = category,
                    expandedEventIds = expandedEventIds,
                    onEventClick = onEventClick,
                    onChannelClick = onChannelClick
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

/**
 * Section showing a category with its events
 */
@Composable
private fun CategorySection(
    category: ScheduleCategory,
    expandedEventIds: Set<String>,
    onEventClick: (String) -> Unit,
    onChannelClick: (ScheduleChannel, ScheduleEvent) -> Unit
) {
    Column {
        // Category header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(DarkRed.copy(alpha = 0.3f))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = category.name,
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = stringResource(R.string.live_tv_events_count, category.events.size),
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }

        // Events
        category.events.forEach { event ->
            EventItem(
                event = event,
                isExpanded = expandedEventIds.contains(event.id),
                onClick = { onEventClick(event.id) },
                onChannelClick = { channel -> onChannelClick(channel, event) }
            )
        }
    }
}

/**
 * Individual event item that can be expanded to show channels.
 * Always shows available channels section when event has channels,
 * making it focusable for TV D-pad navigation even with a single channel.
 */
@Composable
private fun EventItem(
    event: ScheduleEvent,
    isExpanded: Boolean,
    onClick: () -> Unit,
    onChannelClick: (ScheduleChannel) -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    // Focus requesters for channel navigation
    val firstChannelFocusRequester = remember { FocusRequester() }

    // Request focus on the first available channel when event is expanded.
    LaunchedEffect(isExpanded, event.channels.size) {
        if (isExpanded && event.channels.isNotEmpty()) {
            runCatching {
                firstChannelFocusRequester.requestFocus()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    ) {
        // Header row owns the expand/collapse click+focus target. This is
        // intentionally its own clickable/focusable surface, separate from
        // the channel chips below — nesting the chips inside this same
        // clickable region was causing D-pad presses on a chip to be
        // captured by this row's onClick (toggleEventExpansion) instead of
        // the chip's own onClick (open SchedulePlayerActivity).
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .focusable(interactionSource = interactionSource)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                ),
            color = if (isFocused) DarkRed.copy(alpha = 0.5f) else if (isExpanded) PrimaryRed.copy(alpha = 0.1f) else Color.Transparent,
            shape = RoundedCornerShape(8.dp),
            border = if (isFocused) BorderStroke(1.dp, Color.White) else null
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
            ) {
                // Time badge
                Surface(
                    color = if (isExpanded) PrimaryRed else DarkRed,
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = event.displayTime,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                // Event title
                Text(
                    text = event.title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary,
                    fontWeight = if (isExpanded) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                // Expand icon with channel count badge
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (event.channels.size >= 1) {
                        Surface(
                            color = if (isExpanded) PrimaryRed else DarkRed,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = "${event.channels.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Icon(
                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (isExpanded) "Collapse" else "Expand",
                        tint = TextSecondary
                    )
                }
            }
        }

        // Expanded channels section - always shown when event has channels
        // and is expanded. Lives OUTSIDE the header's clickable Surface
        // above so a chip's own click/focus is never nested inside (and
        // therefore never capturable by) the toggle row's click target.
        AnimatedVisibility(
            visible = isExpanded && event.channels.isNotEmpty(),
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(modifier = Modifier.padding(top = 12.dp, start = 12.dp, end = 12.dp)) {
                Row(
                    modifier = Modifier.padding(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Tv,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.livetv_screen_available_channels),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary,
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Channel chips - use LazyRow for better focus management
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(count = event.channels.size, key = { index -> event.channels[index].id }) { index ->
                        val channel = event.channels[index]
                        ChannelChip(
                            channel = channel,
                            isFirst = index == 0,
                            focusRequester = if (index == 0) firstChannelFocusRequester else null,
                            onClick = { onChannelClick(channel) }
                        )
                    }
                }
            }
        }
    }
}

/**
 * Clickable channel chip that supports D-pad focus and OK/Enter selection.
 */
@Composable
private fun ChannelChip(
    channel: ScheduleChannel,
    isFirst: Boolean = false,
    focusRequester: FocusRequester? = null,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    Surface(
        modifier = Modifier
            .then(
                if (focusRequester != null) {
                    Modifier.focusRequester(focusRequester)
                } else {
                    Modifier
                }
            )
            // Note: clickable() already handles DPAD_CENTER/ENTER for focused,
            // focusable components on TV. A separate onPreviewKeyEvent handler
            // used to call onClick() a second time for the same key event,
            // double-firing startActivity(). The resulting race between the
            // two launches was what made focus appear to jump to the home
            // logo in the top bar after clicking a channel.
            .focusable(interactionSource = interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        color = if (isFocused) Color.White else PrimaryRed,
        shape = RoundedCornerShape(16.dp),
        border = if (isFocused) BorderStroke(2.dp, PrimaryRed) else null
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.PlayCircle,
                contentDescription = null,
                tint = if (isFocused) PrimaryRed else Color.White,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = channel.name,
                style = MaterialTheme.typography.labelMedium,
                color = if (isFocused) PrimaryRed else Color.White,
                fontWeight = if (isFocused) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}

/**
 * Content displaying all available categories.
 */
@Composable
private fun CountryCategoriesContent(
    countries: List<CountryPlaylistCategory>,
    lastSelectedCountryCode: String?,
    onCountryClick: (CountryPlaylistCategory) -> Unit,
    totalPlaylists: Int
) {
    // Focus requester for D-pad navigation
    val firstFocusRequester = remember { FocusRequester() }
    val countrySearchFocusRequester = remember { FocusRequester() }
    val gridState = rememberLazyGridState()
    var isCountrySearchVisible by remember { mutableStateOf(false) }
    var countrySearchQuery by remember { mutableStateOf("") }
    val filteredCountries = remember(countries, countrySearchQuery) {
        if (countrySearchQuery.isBlank()) {
            countries
        } else {
            countries.filter { country ->
                country.displayName.contains(countrySearchQuery, ignoreCase = true) ||
                    country.countryCode.contains(countrySearchQuery, ignoreCase = true)
            }
        }
    }

    // Restore the last country after returning from its playlist picker. This must
    // not be keyed to filteredCountries: that list changes with every typed
    // character and would move focus off the search field on TV, dismissing its
    // on-screen keyboard.
    LaunchedEffect(countries, lastSelectedCountryCode) {
        if (countries.isNotEmpty()) {
            val targetIndex = lastSelectedCountryCode
                ?.let { code -> countries.indexOfFirst { it.countryCode.equals(code, ignoreCase = true) } }
                ?.takeIf { it >= 0 }
                ?: 0
            gridState.scrollToItem(targetIndex)
            firstFocusRequester.requestFocus()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        // Header row for the country directory.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = stringResource(R.string.livetv_screen_live_tv_by_country),
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.live_tv_countries_playlists, countries.size, totalPlaylists),
                    color = TextSecondary,
                    fontSize = 14.sp
                )
            }
            SearchButton(
                label = stringResource(R.string.livetv_screen_search_countries),
                onClick = {
                    isCountrySearchVisible = !isCountrySearchVisible
                    if (!isCountrySearchVisible) countrySearchQuery = ""
                }
            )
        }

        if (isCountrySearchVisible) {
            SearchInputField(
                query = countrySearchQuery,
                onQueryChange = { countrySearchQuery = it },
                onClear = { countrySearchQuery = "" },
                onImeAction = { },
                focusRequester = countrySearchFocusRequester
            )
            LaunchedEffect(isCountrySearchVisible) {
                countrySearchFocusRequester.requestFocus()
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        if (filteredCountries.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (countrySearchQuery.isBlank()) {
                        "No country playlists available"
                    } else {
                        "No countries match \"$countrySearchQuery\""
                    },
                    color = TextSecondary,
                    fontSize = 16.sp
                )
            }
        } else {
            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Fixed(4),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
            ) {
                itemsIndexed(filteredCountries, key = { _, country -> country.countryCode }) { index, country ->
                    val targetCountryCode = lastSelectedCountryCode
                        ?.takeIf { code -> filteredCountries.any { it.countryCode.equals(code, ignoreCase = true) } }
                    val isRestoreTarget = country.countryCode.equals(targetCountryCode, ignoreCase = true)
                    val modifier = if ((targetCountryCode == null && index == 0) || isRestoreTarget) {
                        Modifier.focusRequester(firstFocusRequester)
                    } else {
                        Modifier
                    }
                    CountryCategoryCard(
                        country = country,
                        modifier = modifier,
                        onClick = { onCountryClick(country) }
                    )
                }
            }
        }
    }
}

/**
 * Search button component for TV navigation.
 */
@Composable
private fun SearchButton(
    label: String = "Search Channels",
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (isFocused) PrimaryRed else DarkRed)
            .border(
                width = if (isFocused) 2.dp else 0.dp,
                color = if (isFocused) Color.White else Color.Transparent,
                shape = RoundedCornerShape(8.dp)
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = stringResource(R.string.search),
                tint = Color.White
            )
            Text(
                text = label,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

/**
 * Content displaying search interface and results.
 */
@Composable
private fun SearchContent(
    searchQuery: String,
    searchResults: List<IptvChannel>,
    onSearchQueryChange: (String) -> Unit,
    onChannelClick: (IptvChannel) -> Unit,
    onCloseSearch: () -> Unit,
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val backFocusRequester = remember { FocusRequester() }
    val searchFocusRequester = remember { FocusRequester() }
    val firstSearchResultFocusRequester = remember { FocusRequester() }
    val gridState = rememberLazyGridState()
    val focusManager = LocalFocusManager.current
    val coroutineScope = rememberCoroutineScope()
    val isFireTv = remember(context) { isFireTVDevice(context) }
    val currentImeAction = if (isFireTv) ImeAction.Next else ImeAction.Search

    // Request focus on search field when screen opens
    LaunchedEffect(Unit) {
        searchFocusRequester.requestFocus()
    }

    // Intentionally no auto-focus while the user is typing. Moving focus to
    // the results grid mid-typing pulls Compose focus off the text field,
    // which dismisses the on-screen keyboard after a single character.
    // Focus only moves to the first result when the user explicitly submits
    // the search (see handleImeAction below), so they can type the whole
    // word and press Search/Next/Go on the remote.

    // Handle IME action submission (Search / Next / Go / Done — see
    // SearchInputField, which binds all of these since some platforms,
    // like Fire TV's stock keyboard, hardcode the action button rather
    // than respecting ImeAction.Search).
    val handleImeAction: (String) -> Unit = { query ->
        if (query.isNotBlank()) {
            // Query is already applied via onValueChange as the user types;
            // submitting just dismisses the keyboard and moves focus to
            // the first result.
            focusManager.clearFocus()
            if (searchResults.isNotEmpty()) {
                coroutineScope.launch {
                    // Small delay to ensure the grid has laid out its first
                    // cell and is ready to accept focus.
                    delay(100)
                    try {
                        firstSearchResultFocusRequester.requestFocus()
                    } catch (e: Exception) {
                        // Focus requester not yet attached to a composed
                        // node; nothing else to do for this submission.
                    }
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {
                    // Only re-focus the search field when the user clicks
                    // the empty area BEFORE results have appeared. Once
                    // results are visible the first result owns focus and
                    // stealing it back breaks D-pad navigation.
                    if (searchResults.isEmpty()) {
                        searchFocusRequester.requestFocus()
                    }
                }
            )
    ) {
        // Back button and search header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 16.dp)
        ) {
            val backInteractionSource = remember { MutableInteractionSource() }
            val isBackFocused by backInteractionSource.collectIsFocusedAsState()

            Box(
                modifier = Modifier
                    .focusRequester(backFocusRequester)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isBackFocused) PrimaryRed else DarkRed)
                    .border(
                        width = if (isBackFocused) 2.dp else 0.dp,
                        color = if (isBackFocused) Color.White else Color.Transparent,
                        shape = RoundedCornerShape(8.dp)
                    )
                    .clickable(
                        interactionSource = backInteractionSource,
                        indication = null,
                        onClick = {
                            focusManager.clearFocus()
                            onBackClick()
                        }
                    )
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    text = stringResource(R.string.livetv_screen_u2190_back),
                    color = Color.White,
                    fontSize = 14.sp
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Text(
                text = stringResource(R.string.livetv_screen_search_channels_2),
                color = Color.White,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // Search input field
        SearchInputField(
            query = searchQuery,
            onQueryChange = onSearchQueryChange,
            onClear = {
                onSearchQueryChange("")
                // Keep focus after clearing
                searchFocusRequester.requestFocus()
            },
            onImeAction = handleImeAction,
            focusRequester = searchFocusRequester,
            imeAction = currentImeAction
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Search results count
        if (searchQuery.isNotBlank()) {
            Text(
                text = stringResource(R.string.live_tv_channels_found, searchResults.size),
                color = TextSecondary,
                fontSize = 14.sp,
                modifier = Modifier.padding(bottom = 16.dp)
            )
        }

        // Results grid or empty state
        if (searchResults.isEmpty() && searchQuery.isNotBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.live_tv_no_channels_for_query, searchQuery),
                        color = TextSecondary,
                        fontSize = 16.sp
                    )
                    Text(
                        text = stringResource(R.string.livetv_screen_try_a_different_search_term),
                        color = TextSecondary.copy(alpha = 0.7f),
                        fontSize = 14.sp
                    )
                }
            }
        } else if (searchResults.isNotEmpty()) {
            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Fixed(4),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
            ) {
                itemsIndexed(searchResults, key = { index, channel -> "${channel.id}_$index" }) { index, channel ->
                    val modifier = if (index == 0) {
                        Modifier
                            .focusRequester(firstSearchResultFocusRequester)
                            .focusable()
                    } else {
                        Modifier
                    }

                    ChannelCard(
                        channel = channel,
                        modifier = modifier,
                        onClick = { onChannelClick(channel) }
                    )
                }
            }
        }
    }
}

/**
 * Check if the device is an Amazon Fire TV or Fire Stick.
 * Uses two methods for maximum compatibility:
 * 1. Checks for amazon.hardware.fire_tv system feature
 * 2. Falls back to checking if Build.MODEL starts with "AFT"
 */
private fun isFireTVDevice(context: Context): Boolean {
    val isFireTvHardware = context.packageManager.hasSystemFeature("amazon.hardware.fire_tv")
    val isFireTvModel = Build.MODEL.startsWith("AFT", ignoreCase = true)
    return isFireTvHardware || isFireTvModel
}

/**
 * Search input field with TV navigation support.
 */
@Composable
private fun SearchInputField(
    query: String,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit,
    onImeAction: (String) -> Unit,
    focusRequester: FocusRequester,
    imeAction: ImeAction = ImeAction.Search
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(CardDark)
            .border(
                width = if (isFocused) 2.dp else 0.dp,
                color = if (isFocused) PrimaryRed else Color.Transparent,
                shape = RoundedCornerShape(12.dp)
            )
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = stringResource(R.string.search),
                tint = if (isFocused) PrimaryRed else TextSecondary,
                modifier = Modifier.size(24.dp)
            )

            Spacer(modifier = Modifier.width(12.dp))

            androidx.compose.foundation.text.BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                textStyle = TextStyle(
                    color = Color.White,
                    fontSize = 16.sp
                ),
                cursorBrush = SolidColor(PrimaryRed),
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    imeAction = imeAction,
                    autoCorrect = false
                ),
                keyboardActions = KeyboardActions(
                    // Bind every IME submit callback to the same handler.
                    // Fire TV's stock on-screen keyboard hardcodes its
                    // bottom-right action button to "Next" or "Go" and
                    // ignores ImeAction.Search entirely, so relying on
                    // onSearch alone would leave Fire TV users with a
                    // remote button that does nothing.
                    onSearch = { onImeAction(query) },
                    onNext = { onImeAction(query) },
                    onGo = { onImeAction(query) },
                    onDone = { onImeAction(query) }
                ),
                interactionSource = interactionSource,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester),
                decorationBox = { innerTextField ->
                    if (query.isEmpty()) {
                        Text(
                            text = stringResource(R.string.livetv_screen_type_channel_name_to_search),
                            color = TextSecondary,
                            fontSize = 16.sp
                        )
                    }
                    innerTextField()
                }
            )

            if (query.isNotEmpty()) {
                IconButton(onClick = onClear) {
                    Icon(
                        imageVector = Icons.Default.Clear,
                        contentDescription = stringResource(R.string.mobilesearch_screen_clear),
                        tint = TextSecondary
                    )
                }
            }
        }
    }
}

/**
 * Card component for displaying a category.
 */
@Composable
private fun CountryCategoryCard(
    country: CountryPlaylistCategory,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    var flagUrl by remember(country.countryCode) { mutableStateOf(country.flagUrl) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(154.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (isFocused) DarkRed else CardDark)
            .border(
                width = if (isFocused) 2.dp else 0.dp,
                color = if (isFocused) Color.White else Color.Transparent,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(flagUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = stringResource(R.string.live_tv_country_flag, country.displayName),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp),
                contentScale = ContentScale.Fit,
                onError = {
                    if (flagUrl != country.flagFallbackUrl) {
                        flagUrl = country.flagFallbackUrl
                    }
                }
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = country.displayName,
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (country.playlists.size == 1) {
                    "1 playlist"
                } else {
                    "${country.playlists.size} playlists"
                },
                color = TextSecondary,
                fontSize = 14.sp
            )
        }
    }
}

/** Lets the viewer choose a state/region file before its channels are fetched. */
@Composable
private fun CountryPlaylistChoicesContent(
    country: CountryPlaylistCategory?,
    playlists: List<CountryPlaylist>,
    onPlaylistClick: (CountryPlaylist) -> Unit,
    onBackClick: () -> Unit
) {
    val backFocusRequester = remember { FocusRequester() }
    val firstPlaylistFocusRequester = remember { FocusRequester() }

    LaunchedEffect(playlists) {
        if (playlists.isNotEmpty()) firstPlaylistFocusRequester.requestFocus()
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .onPreviewKeyEvent { event ->
                if (event.key == Key.Back && event.type == KeyEventType.KeyUp) {
                    onBackClick()
                    true
                } else false
            }
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Button(
                onClick = onBackClick,
                modifier = Modifier.focusRequester(backFocusRequester)
            ) { Text(stringResource(R.string.mobilelivetv_screen_countries)) }
            Spacer(Modifier.width(16.dp))
            Column {
                Text(
                    text = country?.displayName ?: "Country playlists",
                    color = TextPrimary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.livetv_screen_choose_a_country_or_regional_playlist),
                    color = TextSecondary
                )
            }
        }
        Spacer(Modifier.height(20.dp))
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            itemsIndexed(playlists, key = { _, playlist -> playlist.url }) { index, playlist ->
                val interactionSource = remember { MutableInteractionSource() }
                val focused by interactionSource.collectIsFocusedAsState()
                Box(
                    modifier = (if (index == 0) Modifier.focusRequester(firstPlaylistFocusRequester) else Modifier)
                        .fillMaxWidth()
                        .height(92.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (focused) DarkRed else CardDark)
                        .border(
                            width = if (focused) 2.dp else 0.dp,
                            color = if (focused) Color.White else Color.Transparent,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable(interactionSource = interactionSource, indication = null) {
                            onPlaylistClick(playlist)
                        }
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = playlist.displayName,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        }
    }
}

/**
 * Content displaying channels within a selected category.
 */
@Composable
private fun ChannelsContent(
    categoryName: String,
    channels: List<IptvChannel>,
    onChannelClick: (IptvChannel) -> Unit,
    onBackClick: () -> Unit,
    onChannelLongPress: (IptvChannel) -> Unit = {}
) {
    // Focus requesters for D-pad navigation
    val backFocusRequester = remember { FocusRequester() }
    val firstChannelFocusRequester = remember { FocusRequester() }
    val gridState = rememberLazyGridState()

    // Request focus on back button when screen opens
    LaunchedEffect(categoryName) {
        backFocusRequester.requestFocus()
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.key == Key.Back && keyEvent.type == KeyEventType.KeyUp) {
                    onBackClick()
                    true
                } else {
                    false
                }
            }
    ) {
        // Back button and category title
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 16.dp)
        ) {
            val backInteractionSource = remember { MutableInteractionSource() }
            val isBackFocused by backInteractionSource.collectIsFocusedAsState()

            Box(
                modifier = Modifier
                    .focusRequester(backFocusRequester)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isBackFocused) PrimaryRed else DarkRed)
                    .border(
                        width = if (isBackFocused) 2.dp else 0.dp,
                        color = if (isBackFocused) Color.White else Color.Transparent,
                        shape = RoundedCornerShape(8.dp)
                    )
                    .clickable(
                        interactionSource = backInteractionSource,
                        indication = null,
                        onClick = onBackClick
                    )
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    text = stringResource(R.string.livetv_screen_u2190_back),
                    color = Color.White,
                    fontSize = 14.sp
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column {
                Text(
                    text = categoryName,
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.live_tv_channels_count, channels.size),
                    color = TextSecondary,
                    fontSize = 14.sp
                )
            }
        }

        if (channels.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.livetv_screen_no_channels_in_this_category),
                    color = TextSecondary,
                    fontSize = 16.sp
                )
            }
        } else {
            // Request focus on first channel when grid is ready
            LaunchedEffect(channels) {
                if (channels.isNotEmpty()) {
                    firstChannelFocusRequester.requestFocus()
                }
            }

            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Fixed(4),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
            ) {
                itemsIndexed(channels, key = { index, channel -> "${channel.id}_$index" }) { index, channel ->
                    val modifier = if (index == 0) {
                        Modifier.focusRequester(firstChannelFocusRequester)
                    } else {
                        Modifier
                    }
                    ChannelCard(
                        channel = channel,
                        modifier = modifier,
                        onClick = { onChannelClick(channel) },
                        onLongClick = { onChannelLongPress(channel) }
                    )
                }
            }
        }
    }
}

/**
 * Card component for displaying a channel.
 * Fix: Properly handle long-press vs click for TV remote navigation
 * by using combinedClickable which handles the timing correctly.
 */
@Composable
private fun ChannelCard(
    channel: IptvChannel,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val context = LocalContext.current
    
    val longPressTimeoutMs = LocalViewConfiguration.current.longPressTimeoutMillis

    // A remote long press has to complete on KeyUp, never on KeyDown. Raising the
    // dialog while the key is still held means the matching KeyUp lands on the
    // freshly focused dialog, which reads it as a click and dismisses itself through
    // onDismissRequest. So the hold is timed here and the dialog is only raised once
    // the key has been released.
    var isConfirmHeld by remember { mutableStateOf(false) }
    var heldLongEnough by remember { mutableStateOf(false) }
    var suppressNextClick by remember { mutableStateOf(false) }
    val currentOnLongClick by rememberUpdatedState(onLongClick)

    LaunchedEffect(isConfirmHeld, longPressTimeoutMs) {
        if (isConfirmHeld) {
            delay(longPressTimeoutMs)
            heldLongEnough = true
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(140.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (isFocused) DarkRed else CardDark)
            .border(
                width = if (isFocused) 2.dp else 0.dp,
                color = if (isFocused) Color.White else Color.Transparent,
                shape = RoundedCornerShape(12.dp)
            )
            .onPreviewKeyEvent { event ->
                val isConfirmKey = event.key == Key.DirectionCenter ||
                    event.key == Key.Enter
                when {
                    // Start the hold timer on the initial press. Auto-repeat KeyDowns
                    // (repeatCount > 0) are ignored: relying on the OS to repeat
                    // DPAD_CENTER is unreliable, since many remotes never repeat it.
                    isConfirmKey && event.type == KeyEventType.KeyDown &&
                        event.nativeKeyEvent.repeatCount == 0 -> {
                        isConfirmHeld = true
                        heldLongEnough = false
                        // A fresh press means any pending suppression is stale.
                        suppressNextClick = false
                        false
                    }

                    // Release after a long enough hold: raise the dialog now that the
                    // key is up, and flag the click combinedClickable is about to emit
                    // so it is swallowed instead of starting playback.
                    isConfirmKey && event.type == KeyEventType.KeyUp && heldLongEnough -> {
                        isConfirmHeld = false
                        heldLongEnough = false
                        suppressNextClick = true
                        currentOnLongClick?.invoke()
                        false
                    }

                    isConfirmKey && event.type == KeyEventType.KeyUp -> {
                        isConfirmHeld = false
                        heldLongEnough = false
                        false
                    }

                    else -> false
                }
            }
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    // Swallow the click generated by the release that completed a long
                    // press. The KeyUp is deliberately not consumed, so the press cycle
                    // still completes and combinedClickable is not left stuck pressed.
                    if (suppressNextClick) {
                        suppressNextClick = false
                    } else {
                        onClick()
                    }
                }
            )
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Channel logo
            if (!channel.logo.isNullOrBlank()) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(channel.logo)
                        .crossfade(true)
                        .build(),
                    contentDescription = channel.name,
                    modifier = Modifier
                        .size(60.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    contentScale = ContentScale.Fit
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            Text(
                text = channel.name,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Error content with retry button.
 */
@Composable
private fun ErrorContent(
    errorMessage: String,
    onRetry: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.livetv_screen_error_loading_playlist),
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = errorMessage,
                color = TextSecondary,
                fontSize = 14.sp
            )
            Spacer(modifier = Modifier.height(16.dp))

            val interactionSource = remember { MutableInteractionSource() }
            val isRetryFocused by interactionSource.collectIsFocusedAsState()

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isRetryFocused) PrimaryRed else DarkRed)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onRetry
                    )
                    .padding(horizontal = 24.dp, vertical = 12.dp)
            ) {
                Text(
                    text = stringResource(R.string.no_streams_retry),
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}
