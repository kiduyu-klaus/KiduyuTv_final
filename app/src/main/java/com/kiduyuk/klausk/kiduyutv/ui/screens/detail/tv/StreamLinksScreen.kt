package com.kiduyuk.klausk.kiduyutv.ui.screens.detail.tv

import android.content.Intent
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.util.UnstableApi
import coil.compose.AsyncImage
import com.kiduyuk.klausk.kiduyutv.BuildConfig
import com.kiduyuk.klausk.kiduyutv.R
import com.kiduyuk.klausk.kiduyutv.data.api.TmdbApiService
import com.kiduyuk.klausk.kiduyutv.ui.components.LottieLoadingView
import com.kiduyuk.klausk.kiduyutv.ui.player.webview.PlayerActivity
import com.kiduyuk.klausk.kiduyutv.ui.theme.BackgroundDark
import com.kiduyuk.klausk.kiduyutv.ui.theme.PrimaryRed
import com.kiduyuk.klausk.kiduyutv.ui.theme.TextPrimary
import com.kiduyuk.klausk.kiduyutv.ui.theme.TextSecondary
import com.kiduyuk.klausk.kiduyutv.util.SettingsManager
import com.kiduyuk.klausk.kiduyutv.util.TvInterstitialManager
import com.kiduyuk.klausk.kiduyutv.viewmodel.StreamLinksViewModel
import com.kiduyuk.klausk.kiduyutv.viewmodel.StreamProviderUi

@UnstableApi
@Composable
fun StreamLinksScreen(
    tmdbId: Int,
    isTv: Boolean,
    title: String,
    overview: String?,
    posterPath: String?,
    backdropPath: String?,
    voteAverage: Double,
    releaseDate: String?,
    season: Int? = null,
    episode: Int? = null,
    timestamp: Long = 0L,
    onBackClick: () -> Unit,
    onOpenSettings: () -> Unit = {},
    showDirectStreamPrompt: Boolean = true,
    viewModel: StreamLinksViewModel = viewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    var providerLaunchPending by remember { mutableStateOf(false) }
    var directStreamPromptResolved by remember {
        mutableStateOf(
            !showDirectStreamPrompt || SettingsManager(context).isDirectStreamEnabled()
        )
    }

    LaunchedEffect(tmdbId) {
        if (!directStreamPromptResolved) {
            android.app.AlertDialog.Builder(context)
                .setTitle(context.getString(R.string.streamlinks_screen_enable_direct_stream))
                .setMessage(
                    "Direct Stream uses the native player and automatically loads streams " +
                        "from all enabled providers."
                )
                .setPositiveButton(context.getString(R.string.streamlinks_screen_open_settings)) { dialog, _ ->
                    directStreamPromptResolved = true
                    dialog.dismiss()
                    onOpenSettings()
                }
                .setNegativeButton(context.getString(R.string.pip_blocked_not_now)) { dialog, _ ->
                    directStreamPromptResolved = true
                    dialog.dismiss()
                }
                .setOnCancelListener { directStreamPromptResolved = true }
                .show()
        }
    }

    LaunchedEffect(tmdbId, isTv, season, episode) {
        viewModel.loadStreamProviders(tmdbId, isTv, season, episode, context, filterPhoneOnly = true)
    }

    val firstProviderFocusRequester = remember { FocusRequester() }
    LaunchedEffect(uiState.streamProviders) {
        if (uiState.streamProviders.isNotEmpty()) {
            firstProviderFocusRequester.requestFocus()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundDark)
    ) {

        // Backdrop
        backdropPath?.let {
            AsyncImage(
                model = "${TmdbApiService.IMAGE_BASE_URL}${TmdbApiService.BACKDROP_SIZE}$it",
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Gradient overlay
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Transparent,
                            BackgroundDark.copy(alpha = 0.7f),
                            BackgroundDark
                        )
                    )
                )
        )

        // Back button
        IconButton(
            onClick = onBackClick,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(16.dp)
        ) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = null,
                tint = Color.White
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 40.dp, vertical = 24.dp)
        ) {

            Spacer(modifier = Modifier.height(60.dp))

            // 🎬 HERO HEADER
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {

                AsyncImage(
                    model = "${TmdbApiService.IMAGE_BASE_URL}${TmdbApiService.POSTER_SIZE}$posterPath",
                    contentDescription = null,
                    modifier = Modifier
                        .height(140.dp)
                        .width(100.dp)
                        .clip(RoundedCornerShape(10.dp))
                )

                Spacer(modifier = Modifier.width(16.dp))

                Column {
                    Text(
                        text = if (isTv) "SEASON $season • EPISODE $episode" else "MOVIE",
                        color = PrimaryRed,
                        style = MaterialTheme.typography.labelMedium
                    )

                    Text(
                        text = title,
                        color = TextPrimary,
                        style = MaterialTheme.typography.headlineMedium
                    )

                    Text(
                        text = "${releaseDate?.take(4)} • ⭐ ${String.format(java.util.Locale.US, "%.1f", voteAverage)}",
                        color = TextSecondary
                    )
                }
            }

            Text(
                text = context.getString(R.string.streamlinks_screen_choose_a_provider),
                color = TextPrimary,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            if (uiState.isLoading) {
                LottieLoadingView(size = 200.dp)
            } else if (uiState.streamProviders.isEmpty()) {
                Text(context.getString(R.string.streamlinks_screen_no_providers_found), color = TextSecondary)
            } else {

                // 🔥 GRID - 3 columns for better TV navigation
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    itemsIndexed(uiState.streamProviders) { index, provider ->
                        StreamProviderItem(
                            index = index + 1,
                            provider = provider,
                            focusRequester = if (index == 0) firstProviderFocusRequester else null
                        ) {
                            if (providerLaunchPending) return@StreamProviderItem
                            providerLaunchPending = true
                            val iframeHtml = com.kiduyuk.klausk.kiduyutv.data.model.StreamProviderManager.generateIframeHtml(
                                providerName = provider.name,
                                tmdbId = tmdbId,
                                isTv = isTv,
                                season = season,
                                episode = episode,
                                timestamp = timestamp,
                                isTvDevice = true
                            )

                            val finalUrl = StreamLinksViewModel.resolveProviderUrl(
                                providerName = provider.name,
                                tmdbId = tmdbId,
                                isTv = isTv,
                                season = season,
                                episode = episode,
                                timestamp = timestamp,
                                isTvDevice = true
                            ) ?: provider.urlTemplate

                            val intent = Intent(context, PlayerActivity::class.java).apply {
                                putExtra("IFRAME_HTML", iframeHtml)
                                putExtra("STREAM_URL", finalUrl)
                                putExtra("TMDB_ID", tmdbId)
                                putExtra("IS_TV", isTv)
                                putExtra("TITLE", title)
                                putExtra("OVERVIEW", overview)
                                putExtra("POSTER_PATH", posterPath)
                                putExtra("BACKDROP_PATH", backdropPath)
                                putExtra("VOTE_AVERAGE", voteAverage)
                                putExtra("RELEASE_DATE", releaseDate)
                                if (isTv) {
                                    putExtra("SEASON_NUMBER", season ?: 1)
                                    putExtra("EPISODE_NUMBER", episode ?: 1)
                                }
                            }

                            // Show TV interstitial before launching player (TV flavour only)
                            if (BuildConfig.FLAVOR == "tv") {
                                TvInterstitialManager.showAndThenLaunch(context as android.app.Activity) {
                                    if (providerLaunchPending) {
                                        context.startActivity(intent)
                                        providerLaunchPending = false
                                    }
                                }
                            } else {
                                context.startActivity(intent)
                                providerLaunchPending = false
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StreamProviderItem(
    index: Int,
    provider: StreamProviderUi,
    focusRequester: FocusRequester? = null,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    // List of providers 1-9 that should show HIGH SPEED tag
    val highSpeedProviders = listOf(
        "Videasy",
        "Vidrock",
        "VidLink",
        "VidFast",
        "VidKing",
        "VidNest",
        "VidUp",
        "Flixer",
        "VidCore"
    )

    // List of providers that support Autonext for TV
    val autonextProviders = listOf(
        "Vidrock",
        "VidFast",
        "VidCore",
        "VidPlus"
    )
    val autoplayProviders = listOf(
        "Vidrock",
        "VidFast",
        "VidCore",
        "VidPlus",
        "VidKing"
    )

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isFocused) PrimaryRed else Color.DarkGray.copy(0.6f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(90.dp)
            .border(
                width = if (isFocused) 2.dp else 0.dp,
                color = Color.White,
                shape = RoundedCornerShape(12.dp)
            )
            .then(focusRequester?.let { Modifier.focusRequester(it) } ?: Modifier)
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) { onClick() }
    ) {

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            // 🔴 index circle
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(Color.Red, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text("$index", color = Color.White)
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {

                Text(
                    provider.name,
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium
                )

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {

                    // Row 1: FAST / warning + HIGH SPEED
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        when (provider.name) {
                            "Vidsync", "EmbedMaster", "Autoembed", "VidSrc (WTF) v1" -> Tag("may show black screen on firetv devices", Color(0xFFFFC107), Color.Black)
                            else -> Tag("FAST", Color(0xFF4CAF50), Color.White)
                        }

                        if (provider.name in highSpeedProviders) {
                            Tag("HIGH SPEED", Color(0xFF2196F3), Color.White)
                        }
                    }

                    // Row 2: Autonext tag or yellow label tag
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        // Autonext for TV tag
                        if (provider.name in autonextProviders) {
                            Tag("Autonext for TV", Color(0xFF9C27B0), Color.White)
                        }
                        // Autonext for TV tag
                        if (provider.name in autoplayProviders) {
                            Tag("Autoplay", Color(0xFF1BE20D), Color.White)
                        }

                        // Original yellow label tags
                        when (provider.name) {
                            "Videasy" -> Tag("BEST FOR TV", Color(0xFFFFC107), Color.Black)
                            "VidLink" -> Tag("BEST FOR MOVIES", Color(0xFFFFC107), Color.Black)
                        }
                    }
                }
            }

            Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

@Composable
fun Tag(text: String, bg: Color, fg: Color) {
    Box(
        modifier = Modifier
            .background(bg, RoundedCornerShape(4.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(text, color = fg, style = MaterialTheme.typography.labelSmall)
    }
}
