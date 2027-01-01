package com.kiduyuk.klausk.kiduyutv.ui.screens.home.mobile

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.kiduyuk.klausk.kiduyutv.R
import com.kiduyuk.klausk.kiduyutv.data.model.CountryPlaylist
import com.kiduyuk.klausk.kiduyutv.data.model.IptvChannel
import com.kiduyuk.klausk.kiduyutv.data.model.LiveSportsEvent
import com.kiduyuk.klausk.kiduyutv.data.model.ScheduleChannel
import com.kiduyuk.klausk.kiduyutv.data.model.ScheduleEvent
import com.kiduyuk.klausk.kiduyutv.data.model.ScrapedChannel
import com.kiduyuk.klausk.kiduyutv.data.model.is18PlusChannel
import com.kiduyuk.klausk.kiduyutv.data.repository.ChannelScraper
import com.kiduyuk.klausk.kiduyutv.ui.components.LiveSportsTabContent
import com.kiduyuk.klausk.kiduyutv.ui.components.LottieLoadingView
import com.kiduyuk.klausk.kiduyutv.ui.components.itemsWithBannerAfterEvery
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.MobileSearchTopBar
import com.kiduyuk.klausk.kiduyutv.ui.navigation.Screen
import com.kiduyuk.klausk.kiduyutv.ui.player.iptv.IptvPlayerActivity
import com.kiduyuk.klausk.kiduyutv.ui.player.iptv.SchedulePlayerActivity
import com.kiduyuk.klausk.kiduyutv.ui.theme.BackgroundDark
import com.kiduyuk.klausk.kiduyutv.ui.theme.CardDark
import com.kiduyuk.klausk.kiduyutv.ui.theme.DarkRed
import com.kiduyuk.klausk.kiduyutv.ui.theme.PrimaryRed
import com.kiduyuk.klausk.kiduyutv.ui.theme.TextPrimary
import com.kiduyuk.klausk.kiduyutv.ui.theme.TextSecondary
import com.kiduyuk.klausk.kiduyutv.util.ScrapedChannelsCache
import com.kiduyuk.klausk.kiduyutv.viewmodel.CategoryItem
import com.kiduyuk.klausk.kiduyutv.viewmodel.LiveTvViewModel
import com.kiduyuk.klausk.kiduyutv.viewmodel.ScheduleUiState
import com.kiduyuk.klausk.kiduyutv.viewmodel.ScheduleViewModel
import kotlinx.coroutines.launch

@Composable
fun MobileLiveTvScreen(
    onNavigate: (String) -> Unit = {},
    viewModel: LiveTvViewModel = viewModel(),
    scheduleViewModel: ScheduleViewModel = viewModel()
) {
    val context = LocalContext.current
    val daddyLiveScope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsState()
    val scheduleUiState by scheduleViewModel.uiState.collectAsState()
    var scrapedChannels by remember { mutableStateOf<List<IptvChannel>>(emptyList()) }
    var scrapedChannelsLoading by remember { mutableStateOf(false) }
    var scrapedChannelsError by remember { mutableStateOf<String?>(null) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var favoriteChannelToConfirm by remember { mutableStateOf<IptvChannel?>(null) }
    var scrapedChannelToConfirm by remember { mutableStateOf<IptvChannel?>(null) }
    var liveSportsToConfirm by remember { mutableStateOf<LiveSportsEvent?>(null) }
    var selectedFavoriteTab by remember { mutableIntStateOf(0) }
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
        if (selectedTab == 1 && scheduleUiState.scheduleDays.isEmpty()) {
            scheduleViewModel.loadSchedule()
        }
        if (selectedTab == 2 && scrapedChannels.isEmpty() && !scrapedChannelsLoading) {
            scrapedChannelsLoading = true
            val cached = ScrapedChannelsCache.loadChannels(context)
                .filter { it.watchPageUrl.startsWith("https://thedaddy.li/") }
            scrapedChannels = cached.map { it.toMobileIptvChannel() }
            scrapedChannelsError = if (scrapedChannels.isEmpty()) {
                "No cached channels yet. Tap Scrape Channels to load DaddyLive."
            } else {
                null
            }
            scrapedChannelsLoading = false
        }
    }

    Scaffold(
        // The tab bar lives in the nav graph now and covers the system
        // bar strip, so the content must not reserve it a second time.
        contentWindowInsets = ScaffoldDefaults.contentWindowInsets
            .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
        topBar = {
            MobileSearchTopBar(
                onSearchClick = { onNavigate(Screen.Search.route) },
                onSettingsClick = { onNavigate(Screen.Settings.route) },
                title = context.getString(R.string.mobilelivetv_screen_live_tv)
            )
        },
    ) { innerPadding ->
        Box(modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)) {

            if (uiState.isLoading && selectedTab == 0) {
                Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    LottieLoadingView(size = 200.dp)
                }
                return@Box
            }

            if (uiState.error != null && selectedTab == 0) {
                Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Text(text = "${uiState.error}")
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(onClick = { viewModel.loadPlaylist(forceRefresh = true) }) {
                        Text(context.getString(R.string.no_streams_retry))
                    }
                }
                return@Box
            }

            Column(modifier = Modifier.fillMaxSize()) {
                // Scrollable Material tabs keep all destinations usable on phones.
                val tabItems = listOf(
                    "Live TV" to Icons.Default.Tv,
                    "Schedule" to Icons.Default.CalendarToday,
                    "DaddyLive" to Icons.Default.PlayCircle,
                    "Live Sports" to Icons.Default.SportsSoccer,
                    "My Channels" to Icons.Default.List
                )
                ScrollableTabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = CardDark,
                    contentColor = TextPrimary,
                    edgePadding = 12.dp,
                    divider = {}
                ) {
                    tabItems.forEachIndexed { index, (title, icon) ->
                        Tab(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            selectedContentColor = Color.White,
                            unselectedContentColor = TextSecondary,
                            icon = {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            text = {
                                Text(
                                    text = if (index == 4) {
                                        val count = viewModel.getFavoriteChannels()
                                            .count { !uiState.hide18PlusChannels || !it.is18PlusChannel() } +
                                            visibleSavedScrapedChannels.size +
                                            favoriteLiveSports.size
                                        if (count > 0) "$title ($count)" else title
                                    } else title,
                                    maxLines = 1
                                )
                            }
                        )
                    }
                }

                // Tab content
                when (selectedTab) {
                    0 -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            val isCountryDirectory = uiState.selectedCategory == null &&
                                uiState.playlistChoices.isEmpty()
                            OutlinedTextField(
                                value = uiState.searchQuery,
                                onValueChange = { viewModel.updateSearchQuery(it) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                placeholder = {
                                    Text(if (isCountryDirectory) "Search countries..." else "Search channels...")
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.Search, contentDescription = context.getString(R.string.search))
                                },
                                trailingIcon = {
                                    if (uiState.searchQuery.isNotBlank()) {
                                        IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                                            Icon(Icons.Default.Clear, contentDescription = context.getString(R.string.mobilemedialist_screen_clear_search))
                                        }
                                    }
                                },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = Color(0xFF121212),
                                    unfocusedContainerColor = Color(0xFF121212),
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedPlaceholderColor = Color.LightGray,
                                    unfocusedPlaceholderColor = Color.LightGray,
                                    focusedBorderColor = PrimaryRed,
                                    unfocusedBorderColor = TextSecondary
                                ),
                                singleLine = true
                            )

                            if (uiState.searchQuery.isNotBlank()) {
                                if (isCountryDirectory) {
                                    val matchingCountries = uiState.categories.filter { country ->
                                        country.name.contains(uiState.searchQuery, ignoreCase = true) ||
                                            country.countryCode?.contains(uiState.searchQuery, ignoreCase = true) == true
                                    }
                                    if (matchingCountries.isEmpty()) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(24.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = stringResource(R.string.no_countries_match, uiState.searchQuery),
                                                color = TextSecondary
                                            )
                                        }
                                    } else {
                                        LazyColumn(
                                            modifier = Modifier.fillMaxSize(),
                                            contentPadding = PaddingValues(12.dp)
                                        ) {
                                            itemsWithBannerAfterEvery(
                                                items = matchingCountries,
                                                rowsPerBanner = 5
                                            ) { country ->
                                                CountryCategoryRow(country) {
                                                    country.countryCode?.let(viewModel::selectCountry)
                                                }
                                                Spacer(modifier = Modifier.height(8.dp))
                                            }
                                        }
                                    }
                                } else if (uiState.searchResults.isEmpty()) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(text = stringResource(R.string.no_channels_match, uiState.searchQuery), color = TextSecondary)
                                    }
                                } else {
                                    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(12.dp)) {
                                        itemsWithBannerAfterEvery(
                                            items = uiState.searchResults,
                                            rowsPerBanner = 5
                                        ) { channel ->
                                            ChannelRow(
                                                channel,
                                                onLongClick = { favoriteChannelToConfirm = channel }
                                            ) { selected ->
                                                val intent = IptvPlayerActivity.createIntent(
                                                    context,
                                                    selected.name,
                                                    selected.url,
                                                    selected.logo,
                                                    selected.tvgId,
                                                    selected.tvgName,
                                                    selected.group,
                                                    playlistChannels = viewModel.getAllChannels()
                                                )
                                                context.startActivity(intent)
                                            }
                                            Spacer(modifier = Modifier.height(8.dp))
                                        }
                                    }
                                }
                            } else {
                                if (uiState.playlistChoices.isNotEmpty()) {
                                    CountryPlaylistList(
                                        playlists = uiState.playlistChoices,
                                        onPlaylistClick = viewModel::selectCountryPlaylist,
                                        onBackClick = viewModel::clearCategorySelection
                                    )
                                } else if (uiState.selectedCategory == null) {
                                    val lastSelectedCountryCode = uiState.lastSelectedCountryCode
                                    LaunchedEffect(uiState.categories, lastSelectedCountryCode) {
                                        val targetIndex = lastSelectedCountryCode
                                            ?.let { code -> uiState.categories.indexOfFirst { it.countryCode.equals(code, ignoreCase = true) } }
                                            ?.takeIf { it >= 0 }
                                            ?: 0
                                        if (uiState.categories.isNotEmpty()) {
                                            countryListState.scrollToItem(targetIndex)
                                        }
                                    }
                                    LazyColumn(
                                        state = countryListState,
                                        modifier = Modifier.fillMaxSize(),
                                        contentPadding = PaddingValues(12.dp)
                                    ) {
                                        itemsWithBannerAfterEvery(
                                            items = uiState.categories,
                                            rowsPerBanner = 5,
                                            key = { it.countryCode ?: it.name }
                                        ) { category ->
                                            CountryCategoryRow(category) {
                                                category.countryCode?.let(viewModel::selectCountry)
                                            }
                                            Spacer(modifier = Modifier.height(8.dp))
                                        }
                                    }
                                } else {
                                    // Channels list for selected category
                                    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(12.dp)) {
                                        itemsWithBannerAfterEvery(
                                            items = uiState.channels,
                                            rowsPerBanner = 5
                                        ) { channel ->
                                            ChannelRow(
                                                channel,
                                                onLongClick = { favoriteChannelToConfirm = channel }
                                            ) { selected ->
                                                val intent = IptvPlayerActivity.createIntent(
                                                    context,
                                                    selected.name,
                                                    selected.url,
                                                    selected.logo,
                                                    selected.tvgId,
                                                    selected.tvgName,
                                                    selected.group,
                                                    playlistChannels = viewModel.getAllChannels()
                                                )
                                                context.startActivity(intent)
                                            }
                                            Spacer(modifier = Modifier.height(8.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                    3 -> LiveSportsTabContent(
                        useGrid = false,
                        onEventClick = { event ->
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
                    4 -> {
                        // My Channels tab - favorites
                        LaunchedEffect(Unit) {
                            viewModel.syncFavoriteChannelsWithFirebase()
                        }
                        val favorites = viewModel.getFavoriteChannels().let { channels ->
                            if (uiState.hide18PlusChannels) {
                                channels.filterNot(IptvChannel::is18PlusChannel)
                            } else {
                                channels
                            }
                        }
                        val favoriteTabs = listOf("IPTV (${favorites.size})", "DaddyLive (${visibleSavedScrapedChannels.size})", "Live Sports (${favoriteLiveSports.size})")
                        ScrollableTabRow(
                            selectedTabIndex = selectedFavoriteTab,
                            containerColor = Color.Transparent,
                            contentColor = PrimaryRed,
                            edgePadding = 12.dp,
                            divider = {}
                        ) {
                            favoriteTabs.forEachIndexed { index, title ->
                                Tab(
                                    selected = selectedFavoriteTab == index,
                                    onClick = { selectedFavoriteTab = index },
                                    text = { Text(title, color = if (selectedFavoriteTab == index) TextPrimary else TextSecondary) }
                                )
                            }
                        }
                        val hasSelectedFavorites = when (selectedFavoriteTab) {
                            0 -> favorites.isNotEmpty()
                            1 -> visibleSavedScrapedChannels.isNotEmpty()
                            else -> favoriteLiveSports.isNotEmpty()
                        }
                        if (!hasSelectedFavorites) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(text = when (selectedFavoriteTab) {
                                    0 -> "No IPTV favorites yet"
                                    1 -> "No DaddyLive favorites yet"
                                    else -> "No Live Sports favorites yet"
                                })
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(text = context.getString(R.string.mobilelivetv_screen_long_press_an_item_to_add_it_here))
                            }
                        } else {
                            LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(12.dp)) {
                                if (selectedFavoriteTab == 1) {
                                    item {
                                        Text(
                                            text = context.getString(R.string.mobilelivetv_screen_saved_daddylive),
                                            color = PrimaryRed,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                    }
                                    itemsWithBannerAfterEvery(
                                        items = visibleSavedScrapedChannels,
                                        rowsPerBanner = 5,
                                        key = { "saved_scraped_${it.tvgId}" }
                                    ) { channel ->
                                        ChannelRow(channel) { selected ->
                                            playScrapedChannelIntent(context, selected)
                                                ?.let { context.startActivity(it) }
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                    }
                                    item { Spacer(modifier = Modifier.height(8.dp)) }
                                }
                                if (selectedFavoriteTab == 0 && favorites.isNotEmpty()) {
                                    item {
                                        Text(
                                            text = context.getString(R.string.mobilelivetv_screen_favorites),
                                            color = PrimaryRed,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                    }
                                }
                                if (selectedFavoriteTab == 0) itemsWithBannerAfterEvery(
                                    items = favorites,
                                    rowsPerBanner = 5,
                                    key = { "saved_favorite_${it.tvgId}_${it.name}" }
                                ) { channel ->
                                    ChannelRow(channel) { selected ->
                                        val intent = IptvPlayerActivity.createIntent(
                                            context,
                                            selected.name,
                                            selected.url,
                                            selected.logo,
                                            selected.tvgId,
                                            selected.tvgName,
                                            selected.group,
                                            playlistChannels = viewModel.getAllChannels()
                                        )
                                        context.startActivity(intent)
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                }
                                if (selectedFavoriteTab == 2) itemsWithBannerAfterEvery(
                                    items = favoriteLiveSports,
                                    rowsPerBanner = 5,
                                    key = { "saved_sports_${it.source}_${it.id}" }
                                ) { event ->
                                    LiveSportsFavoriteRow(event) {
                                        context.startActivity(SchedulePlayerActivity.createIntent(
                                            context = context,
                                            channelId = "",
                                            channelName = event.name,
                                            eventTitle = event.name,
                                            iframeUrls = event.playbackUrls,
                                            iframeNames = event.playbackNames
                                        ))
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                }
                            }
                        }
                    }
                    1 -> {
                        MobileScheduleTabContent(
                            uiState = scheduleUiState,
                            viewModel = scheduleViewModel,
                            onChannelClick = { channel, event ->
                                context.startActivity(
                                    SchedulePlayerActivity.createIntent(
                                        context = context,
                                        channelId = channel.id,
                                        channelName = channel.name,
                                        eventTitle = event.title
                                    )
                                )
                            }
                        )
                    }
                    2 -> {
                        MobileDaddyLiveContent(
                            channels = visibleScrapedChannels,
                            isLoading = scrapedChannelsLoading,
                            error = scrapedChannelsError,
                            onScrape = {
                                daddyLiveScope.launch {
                                    scrapedChannelsLoading = true
                                    scrapedChannelsError = null
                                    // Stream URLs are resolved by the player at click
                                    // time, so the scrape only collects watch pages.
                                    val result = ChannelScraper.fetchChannels(fetchStreamUrls = false)
                                    val scraped = result.getOrNull()
                                    if (scraped != null) {
                                        ScrapedChannelsCache.saveChannels(context, scraped)
                                        scrapedChannels = scraped.map { it.toMobileIptvChannel() }
                                        scrapedChannelsError = if (scrapedChannels.isEmpty()) {
                                            "No channels were found. Check the DaddyLive address and try again."
                                        } else null
                                    } else {
                                        val cachedChannels = ScrapedChannelsCache.loadChannels(context)
                                            .filter { it.watchPageUrl.startsWith("https://thedaddy.li/") }
                                        scrapedChannels = cachedChannels.map { it.toMobileIptvChannel() }
                                        scrapedChannelsError = if (scrapedChannels.isEmpty()) {
                                            result.exceptionOrNull()?.message
                                                ?: "Unable to scrape DaddyLive channels."
                                        } else {
                                            null
                                        }
                                    }
                                    scrapedChannelsLoading = false
                                }
                            },
                            onChannelClick = { channel ->
                                playScrapedChannelIntent(context, channel)
                                    ?.let { context.startActivity(it) }
                            },
                            onChannelLongClick = { channel ->
                                scrapedChannelToConfirm = channel
                            }
                        )
                    }
                    3 -> {
                        LiveSportsTabContent(
                            useGrid = false,
                            onEventClick = { event ->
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
                            },
                            onEventLongClick = { event ->
                                liveSportsToConfirm = event
                            }
                        )
                    }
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

        scrapedChannelToConfirm?.let { channelToConfirm ->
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

        liveSportsToConfirm?.let { eventToConfirm ->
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
}

}

/**
 * Compact schedule presentation for phones. Events expand to reveal playable channels.
 */
@Composable
private fun MobileScheduleTabContent(
    uiState: ScheduleUiState,
    viewModel: ScheduleViewModel,
    onChannelClick: (ScheduleChannel, ScheduleEvent) -> Unit
) {
    when {
        uiState.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            LottieLoadingView(size = 180.dp)
        }
        uiState.error != null -> MobileScheduleEmptyState(
            message = uiState.error ?: "Unable to load schedule",
            actionLabel = "Retry",
            onAction = { viewModel.loadSchedule(forceRefresh = true) }
        )
        uiState.scheduleDays.isEmpty() -> MobileScheduleEmptyState(
            message = stringResource(R.string.mobilelivetv_screen_no_schedule_is_available_right_now),
            actionLabel = "Refresh",
            onAction = { viewModel.loadSchedule(forceRefresh = true) }
        )
        else -> LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            uiState.scheduleDays.forEach { day ->
                item(key = day.date) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CardDark),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text(
                                text = day.dateTitle,
                                color = PrimaryRed,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            day.categories.forEach { category ->
                                Text(
                                    text = category.name,
                                    color = TextSecondary,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(vertical = 6.dp)
                                )
                                category.events.forEach { event ->
                                    val expanded = event.id in uiState.expandedEventIds
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { viewModel.toggleEventExpansion(event.id) },
                                        color = if (expanded) DarkRed.copy(alpha = 0.35f) else BackgroundDark,
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Column(Modifier.padding(10.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = event.displayTime,
                                                    color = PrimaryRed,
                                                    style = MaterialTheme.typography.labelMedium
                                                )
                                                Spacer(Modifier.width(10.dp))
                                                Text(
                                                    text = event.title,
                                                    color = TextPrimary,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Icon(
                                                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                                    contentDescription = if (expanded) "Collapse" else "Expand",
                                                    tint = TextSecondary
                                                )
                                            }
                                            if (expanded) {
                                                event.channels.forEach { channel ->
                                                    TextButton(
                                                        onClick = { onChannelClick(channel, event) },
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        Text(channel.name, color = Color.White, modifier = Modifier.weight(1f))
                                                        Icon(Icons.Default.PlayCircle, contentDescription = stringResource(R.string.episodeoverview_screen_play))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(6.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Displays a consistent retry state for mobile schedule loading failures. */
@Composable
private fun MobileScheduleEmptyState(
    message: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Default.EventBusy, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(52.dp))
        Spacer(Modifier.height(12.dp))
        Text(message, color = TextSecondary, textAlign = TextAlign.Center)
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = onAction,
            colors = ButtonDefaults.buttonColors(containerColor = PrimaryRed)
        ) {
            Icon(Icons.Default.Refresh, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(actionLabel)
        }
    }
}

@Composable
private fun MobileDaddyLiveContent(
    channels: List<IptvChannel>,
    isLoading: Boolean,
    error: String?,
    onScrape: () -> Unit,
    onChannelClick: (IptvChannel) -> Unit,
    onChannelLongClick: (IptvChannel) -> Unit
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
        isLoading -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                CircularProgressIndicator(color = PrimaryRed)
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.mobilelivetv_screen_loading_daddylive_channels),
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )
            }
        }

        error != null -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(text = error, color = TextSecondary)
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = onScrape) {
                    Text(stringResource(R.string.mobilelivetv_screen_scrape_channels))
                }
            }
        }

        else -> {
            Column(modifier = Modifier.fillMaxSize()) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    placeholder = { Text(stringResource(R.string.mobilelivetv_screen_search_daddylive_channels)) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = stringResource(R.string.search)) },
                    trailingIcon = {
                        if (query.isNotBlank()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = stringResource(R.string.mobilemedialist_screen_clear_search))
                            }
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color(0xFF121212),
                        unfocusedContainerColor = Color(0xFF121212),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedPlaceholderColor = Color.LightGray,
                        unfocusedPlaceholderColor = Color.LightGray,
                        focusedBorderColor = PrimaryRed,
                        unfocusedBorderColor = TextSecondary
                    ),
                    singleLine = true
                )

                if (filteredChannels.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(stringResource(R.string.mobilelivetv_screen_no_daddylive_channels_found), color = TextSecondary)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        itemsWithBannerAfterEvery(
                            items = filteredChannels,
                            rowsPerBanner = 5,
                            key = { "daddylive_${it.id}" }
                        ) { channel ->
                            ChannelRow(
                                channel = channel,
                                onLongClick = { onChannelLongClick(channel) },
                                onPlay = onChannelClick
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                }
            }
        }
    }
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
        Toast.makeText(context, context.getString(R.string.mobilelivetv_screen_this_daddylive_channel_has_no_valid), Toast.LENGTH_SHORT).show()
        return null
    }
    return SchedulePlayerActivity.createIntent(
        context = context,
        channelId = scrapedChannelId,
        channelName = channel.name,
        eventTitle = channel.name
    )
}

@Composable
private fun CountryCategoryRow(category: CategoryItem, onClick: () -> Unit) {
    val fallbackFlagUrl = category.countryCode?.let { countryCode ->
        "https://cdn.jsdelivr.net/gh/hampusborgos/country-flags@main/svg/$countryCode.svg"
    }
    var flagUrl by remember(category.countryCode, category.flagUrl) {
        mutableStateOf(category.flagUrl)
    }
    Row(modifier = Modifier
        .fillMaxWidth()
        .clickable { onClick() }
        .padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
        AsyncImage(
            model = flagUrl,
            contentDescription = stringResource(R.string.live_tv_country_flag, category.name),
            modifier = Modifier.size(32.dp),
            onError = {
                if (!fallbackFlagUrl.isNullOrBlank() && flagUrl != fallbackFlagUrl) {
                    flagUrl = fallbackFlagUrl
                }
            }
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(text = category.name, modifier = Modifier.weight(1f))
        Text(text = if (category.channelCount == 1) "1 playlist" else "${category.channelCount} playlists")
    }
}

@Composable
private fun CountryPlaylistList(
    playlists: List<CountryPlaylist>,
    onPlaylistClick: (CountryPlaylist) -> Unit,
    onBackClick: () -> Unit
) {
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(12.dp)) {
        item {
            Button(onClick = onBackClick) { Text(stringResource(R.string.mobilelivetv_screen_countries)) }
            Spacer(modifier = Modifier.height(12.dp))
            Text(text = stringResource(R.string.mobilelivetv_screen_choose_a_playlist))
            Spacer(modifier = Modifier.height(8.dp))
        }
        itemsWithBannerAfterEvery(
            items = playlists,
            rowsPerBanner = 5,
            key = { it.url }
        ) { playlist ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onPlaylistClick(playlist) }
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = playlist.displayName, modifier = Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun LiveSportsFavoriteRow(event: LiveSportsEvent, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(model = event.posterUrl, contentDescription = event.name, modifier = Modifier.size(64.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(event.name, color = TextPrimary, fontWeight = FontWeight.Bold)
            Text(event.source.tabLabel, color = TextSecondary, modifier = Modifier.padding(top = 4.dp))
        }
        Button(onClick = onClick) { Text(stringResource(R.string.episodeoverview_screen_play)) }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChannelRow(
    channel: IptvChannel,
    onLongClick: (() -> Unit)? = null,
    onPlay: (IptvChannel) -> Unit
) {
    Row(modifier = Modifier
        .fillMaxWidth()
        .combinedClickable(
            onClick = { onPlay(channel) },
            onLongClick = onLongClick
        )
        .padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
        AsyncImage(model = channel.logo, contentDescription = null, modifier = Modifier.size(64.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = channel.name)
            Text(text = channel.group ?: "", modifier = Modifier.padding(top = 4.dp))
        }
        Button(onClick = { onPlay(channel) }) { Text(stringResource(R.string.episodeoverview_screen_play)) }
    }
}
