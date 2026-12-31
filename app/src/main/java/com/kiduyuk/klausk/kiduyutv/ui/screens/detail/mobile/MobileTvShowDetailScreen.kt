package com.kiduyuk.klausk.kiduyutv.ui.screens.detail.mobile

//import androidx.compose.foundation.BorderStroke
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.kiduyuk.klausk.kiduyutv.R
import com.kiduyuk.klausk.kiduyutv.data.api.TmdbApiService
import com.kiduyuk.klausk.kiduyutv.data.model.StreamProviderManager
import com.kiduyuk.klausk.kiduyutv.ui.components.CastRow
import com.kiduyuk.klausk.kiduyutv.ui.components.CrewRow
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.rememberPhoneInterstitialBackClick
import com.kiduyuk.klausk.kiduyutv.ui.components.shimmer.MobileMovieDetailSkeleton
import com.kiduyuk.klausk.kiduyutv.ui.navigation.Screen
import com.kiduyuk.klausk.kiduyutv.ui.player.webview.PlayerActivity
import com.kiduyuk.klausk.kiduyutv.ui.screens.home.mobile.MobileCategoryRow
import com.kiduyuk.klausk.kiduyutv.ui.theme.BackgroundDark
import com.kiduyuk.klausk.kiduyutv.ui.theme.CardDark
import com.kiduyuk.klausk.kiduyutv.ui.theme.PrimaryRed
import com.kiduyuk.klausk.kiduyutv.ui.theme.SurfaceDark
import com.kiduyuk.klausk.kiduyutv.ui.theme.TextPrimary
import com.kiduyuk.klausk.kiduyutv.ui.theme.TextSecondary
import com.kiduyuk.klausk.kiduyutv.util.SettingsManager
import com.kiduyuk.klausk.kiduyutv.viewmodel.DetailViewModel
import com.kiduyuk.klausk.kiduyutv.viewmodel.StreamLinksViewModel

@Composable
fun MobileTvShowDetailScreen(
    tvId: Int,
    onBackClick: () -> Unit,
    onTvShowClick: (Int) -> Unit,
    onEpisodesClick: (tvId: Int, tvShowName: String, totalSeasons: Int) -> Unit,
    onPlayClick: (String) -> Unit,
    onCastClick: (Int, String, String?, String?, String?) -> Unit,
    onNavigateToCastDetail: (String) -> Unit,
    onNetworkClick: (Int, String) -> Unit = { _, _ -> },
    onImagesClick: (Int, String) -> Unit = { _, _ -> },
    onVideosClick: (Int, Boolean, String) -> Unit = { _, _, _ -> },
    viewModel: DetailViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val scrollState = rememberScrollState()
    val context = LocalContext.current

    LaunchedEffect(tvId) {
        viewModel.loadTvShowDetail(context, tvId)
    }

    // Override back navigation to show an interstitial (phone flavour only)
    val handleBackClick = rememberPhoneInterstitialBackClick(onBackClick)
    BackHandler(onBack = handleBackClick)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundDark)
    ) {
        if (uiState.isLoading) {
            MobileMovieDetailSkeleton()
        } else if (uiState.tvShowDetail != null) {
            val tvShow = uiState.tvShowDetail!!

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
            ) {
                // Backdrop with overlay
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(280.dp)
                ) {
                    AsyncImage(
                        model = "${TmdbApiService.IMAGE_BASE_URL}${TmdbApiService.BACKDROP_SIZE}${tvShow.backdropPath}",
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, BackgroundDark.copy(alpha = 0.8f), BackgroundDark)
                                )
                            )
                    )
                    IconButton(
                        onClick = handleBackClick,
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = context.getString(R.string.medialist_screen_back), tint = Color.White)
                    }
                }

                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Text(
                        text = tvShow.name ?: "",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Star, contentDescription = null, tint = PrimaryRed, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = String.format("%.1f", tvShow.voteAverage), color = TextPrimary, fontSize = 14.sp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(text = tvShow.firstAirDate?.take(4) ?: "", color = TextSecondary, fontSize = 14.sp)
                        if (tvShow.numberOfSeasons != null) {
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = stringResource(R.string.seasons_count, tvShow.numberOfSeasons),
                                color = TextSecondary,
                                fontSize = 14.sp
                            )
                        }
                        if (tvShow.status != null) {
                            Spacer(modifier = Modifier.width(12.dp))
                            Surface(
                                color = PrimaryRed.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = tvShow.status,
                                    color = PrimaryRed,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(
                            onClick = {
                                val history = uiState.watchHistoryItem
                                val hasEpisodeHistory = history?.seasonNumber?.let { it > 0 } == true &&
                                    history.episodeNumber?.let { it > 0 } == true
                                // A TV show without an episode-history record starts at S01E01.
                                val seasonNumber = history?.seasonNumber?.takeIf { it > 0 } ?: 1
                                val episodeNumber = history?.episodeNumber?.takeIf { it > 0 } ?: 1
                                val timestamp = if (hasEpisodeHistory) history?.playbackPosition ?: 0L else 0L
                                val settings = SettingsManager(context)
                                val defaultProvider = if (settings.isDirectStreamEnabled()) {
                                    SettingsManager.AUTO
                                } else settings.getDefaultProvider()
                                val directUrl = if (defaultProvider != SettingsManager.AUTO) {
                                    StreamLinksViewModel.resolveProviderUrl(
                                        providerName = defaultProvider,
                                        tmdbId = tvShow.id,
                                        isTv = true,
                                        season = seasonNumber,
                                        episode = episodeNumber,
                                    timestamp = timestamp,
                                    isTvDevice = false
                                    )
                                } else null

                                val iframeHtml = StreamProviderManager.generateIframeHtml(
                                        providerName = defaultProvider,
                                        tmdbId = tvShow.id,
                                        isTv = true,
                                        season = seasonNumber,
                                        episode = episodeNumber,
                                        timestamp = timestamp,
                                        isTvDevice = false
                                    )

                                    if (directUrl != null) {
                                        val intent = Intent(context, PlayerActivity::class.java).apply {
                                            putExtra("IFRAME_HTML", iframeHtml)
                                            putExtra("STREAM_URL", directUrl)
                                            putExtra("TMDB_ID", tvShow.id)
                                            putExtra("IS_TV", true)
                                            putExtra("TITLE", tvShow.name ?: "")
                                            putExtra("OVERVIEW", tvShow.overview)
                                            putExtra("POSTER_PATH", tvShow.posterPath)
                                            putExtra("BACKDROP_PATH", tvShow.backdropPath)
                                            putExtra("VOTE_AVERAGE", tvShow.voteAverage)
                                            putExtra("RELEASE_DATE", tvShow.firstAirDate)
                                            putExtra("SEASON_NUMBER", seasonNumber)
                                            putExtra("EPISODE_NUMBER", episodeNumber)
                                        }
                                        context.startActivity(intent)
                                    } else {
                                    val route = Screen.MobileStreamLinks.createRoute(
                                        tmdbId = tvShow.id,
                                        isTv = true,
                                        title = tvShow.name ?: "",
                                        overview = tvShow.overview,
                                        posterPath = tvShow.posterPath,
                                        backdropPath = tvShow.backdropPath,
                                        voteAverage = tvShow.voteAverage,
                                        releaseDate = tvShow.firstAirDate,
                                        season = seasonNumber,
                                        episode = episodeNumber,
                                        timestamp = timestamp
                                    )
                                    onPlayClick(route)
                                }
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryRed),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(context.getString(R.string.play_now))
                        }

                        OutlinedButton(
                            onClick = {
                                val route = Screen.MobileSeasonEpisodes.createRoute(
                                    tvId = tvShow.id,
                                    tvShowName = tvShow.name ?: "",
                                    totalSeasons = tvShow.numberOfSeasons ?: 1
                                )
                                onEpisodesClick(tvShow.id, tvShow.name ?: "", tvShow.numberOfSeasons ?: 1)
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, TextSecondary)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.List, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(context.getString(R.string.player_episodes))
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = { viewModel.toggleMyList(context) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (uiState.isInMyList) CardDark else SurfaceDark
                        ),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(
                            if (uiState.isInMyList) Icons.Default.Check else Icons.Default.Add,
                            contentDescription = null,
                            tint = if (uiState.isInMyList) PrimaryRed else Color.White
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (uiState.isInMyList) "In My List" else "Add to My List",
                            color = if (uiState.isInMyList) PrimaryRed else Color.White
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(
                            onClick = { onVideosClick(tvShow.id, true, tvShow.name ?: "TV Show") },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, TextSecondary)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Movie,
                                contentDescription = null,
                                tint = PrimaryRed
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(context.getString(R.string.moviedetail_screen_videos))
                        }

                        OutlinedButton(
                            onClick = { onImagesClick(tvShow.id, tvShow.name ?: "TV Show") },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, TextSecondary)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Image,
                                contentDescription = null,
                                tint = PrimaryRed
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(context.getString(R.string.moviedetail_screen_images))
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = tvShow.overview ?: "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        lineHeight = 20.sp
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    if (tvShow.genres != null) {
                        Text(text = context.getString(R.string.mobilemoviedetail_screen_genres), style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            tvShow.genres.take(3).forEach { genre ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = CardDark,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                ) {
                                    Text(
                                        text = genre.name,
                                        color = TextPrimary,
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (tvShow.networks != null && tvShow.networks.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(text = context.getString(R.string.mobiletvshowdetail_screen_networks), style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            tvShow.networks.take(5).forEach { network ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = CardDark,
                                    modifier = Modifier
                                        .padding(vertical = 4.dp)
                                        .clickable { onNetworkClick(network.id, network.name) }
                                ) {
                                    Text(
                                        text = network.name,
                                        color = TextPrimary,
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    if (uiState.writingAndProductionCrew.isNotEmpty()) {
                        CrewRow(
                            title = context.getString(R.string.episodeoverview_screen_writing_production),
                            crew = uiState.writingAndProductionCrew,
                            onCrewClick = { crewMember ->
                                val route = Screen.MobileCastDetail.createRoute(
                                    castId = crewMember.id,
                                    castName = crewMember.name,
                                    character = crewMember.job,
                                    profilePath = crewMember.profilePath,
                                    knownForDepartment = crewMember.department
                                )
                                onNavigateToCastDetail(route)
                            }
                        )
                    }

                    if (uiState.cast.isNotEmpty()) {
                        CastRow(
                            title = context.getString(R.string.episodeoverview_screen_cast),
                            cast = uiState.cast,
                            onCastClick = { castMember ->
                                val route = Screen.MobileCastDetail.createRoute(
                                    castId = castMember.id,
                                    castName = castMember.name,
                                    character = castMember.character,
                                    profilePath = castMember.profilePath,
                                    knownForDepartment = castMember.knownForDepartment
                                )
                                onNavigateToCastDetail(route)
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    if (uiState.similarTvShows.isNotEmpty()) {
                        MobileCategoryRow(
                            title = context.getString(R.string.mobiletvshowdetail_screen_similar_tv_shows),
                            items = uiState.similarTvShows,
                            onItemClick = { onTvShowClick(it.id) }
                        )
                    }

                    Spacer(modifier = Modifier.height(32.dp))
                }
            }
        }
    }
}
