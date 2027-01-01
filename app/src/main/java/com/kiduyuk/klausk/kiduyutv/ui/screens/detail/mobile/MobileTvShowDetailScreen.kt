package com.kiduyuk.klausk.kiduyutv.ui.screens.detail.mobile

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.kiduyuk.klausk.kiduyutv.data.model.TvShow
import com.kiduyuk.klausk.kiduyutv.data.model.TvShowDetail
import com.kiduyuk.klausk.kiduyutv.ui.components.LottieLoadingView
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileActionTile
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileColors
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileGlyph
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobilePeopleStrip
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobilePrimaryButton
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileRailHeader
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileRailPoster
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileRoundButton
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileTag
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileTonalButton
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.asPoster
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.backdropScrim
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.backdropUrl
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.launchTvShowPlayback
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.rememberPhoneInterstitialBackClick
import com.kiduyuk.klausk.kiduyutv.ui.navigation.Screen
import com.kiduyuk.klausk.kiduyutv.viewmodel.DetailViewModel

@OptIn(ExperimentalLayoutApi::class)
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
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    LaunchedEffect(tvId) {
        viewModel.loadTvShowDetail(context, tvId)
    }

    // Override back navigation to show an interstitial (phone flavour only)
    val handleBackClick = rememberPhoneInterstitialBackClick(onBackClick)
    BackHandler(onBack = handleBackClick)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MobileColors.Background)
    ) {
        val show = uiState.tvShowDetail
        if (uiState.isLoading || show == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                LottieLoadingView(size = 200.dp)
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp + topInset)
                ) {
                    val artwork = backdropUrl(show.backdropPath)
                    if (artwork != null) {
                        AsyncImage(
                            model = artwork,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MobileColors.Surface1)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(backdropScrim())
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset(y = (-60).dp)
                        .padding(horizontal = 16.dp)
                ) {
                    Text(
                        text = show.name.orEmpty(),
                        color = MobileColors.Text,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 33.sp
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "★ " + String.format("%.1f", show.voteAverage),
                            color = MobileColors.Gold,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        val year = show.firstAirDate?.take(4)?.takeIf { it.isNotBlank() }
                        if (year != null) {
                            Text(text = year, color = MobileColors.Muted, fontSize = 13.sp)
                        }
                        val seasons = show.numberOfSeasons?.takeIf { it > 0 }
                        if (seasons != null) {
                            Text(
                                text = stringResource(R.string.seasons_count, seasons),
                                color = MobileColors.Muted,
                                fontSize = 13.sp
                            )
                        }
                        if (!show.status.isNullOrBlank()) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MobileColors.NavIndicator)
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = show.status.orEmpty(),
                                    color = MobileColors.Soft,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    MobilePrimaryButton(
                        text = stringResource(R.string.play_now),
                        leading = "▶",
                        onClick = {
                            val history = uiState.watchHistoryItem
                            val hasEpisodeHistory = (history?.seasonNumber ?: 0) > 0 &&
                                (history?.episodeNumber ?: 0) > 0
                            // A show without an episode record starts at S01E01.
                            val season = history?.seasonNumber?.takeIf { it > 0 } ?: 1
                            val episode = history?.episodeNumber?.takeIf { it > 0 } ?: 1
                            val timestamp = if (hasEpisodeHistory) {
                                history?.playbackPosition ?: 0L
                            } else {
                                0L
                            }
                            launchTvShowPlayback(
                                context = context,
                                show = show.playable(),
                                season = season,
                                episode = episode,
                                timestamp = timestamp
                            ) {
                                onPlayClick(
                                    Screen.MobileStreamLinks.createRoute(
                                        tmdbId = show.id,
                                        isTv = true,
                                        title = show.name ?: "",
                                        overview = show.overview,
                                        posterPath = show.posterPath,
                                        backdropPath = show.backdropPath,
                                        voteAverage = show.voteAverage,
                                        releaseDate = show.firstAirDate,
                                        season = season,
                                        episode = episode,
                                        timestamp = timestamp
                                    )
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    MobileTonalButton(
                        text = stringResource(R.string.player_episodes),
                        leading = "☰",
                        onClick = {
                            onEpisodesClick(
                                show.id,
                                show.name ?: "",
                                show.numberOfSeasons ?: 1
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MobileActionTile(
                            glyph = if (uiState.isInMyList) "✓" else "＋",
                            label = stringResource(R.string.my_list),
                            onClick = { viewModel.toggleMyList(context) },
                            modifier = Modifier.weight(1f)
                        )
                        MobileActionTile(
                            glyph = "▶",
                            label = stringResource(R.string.moviedetail_screen_videos),
                            onClick = { onVideosClick(show.id, true, show.name ?: "TV Show") },
                            modifier = Modifier.weight(1f)
                        )
                        MobileActionTile(
                            glyph = "▣",
                            label = stringResource(R.string.moviedetail_screen_images),
                            onClick = { onImagesClick(show.id, show.name ?: "TV Show") },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = show.overview.orEmpty(),
                        color = MobileColors.Body,
                        fontSize = 14.sp,
                        lineHeight = 22.sp
                    )

                    val tags: List<Pair<String, Int?>> = buildList {
                        show.genres.orEmpty().forEach { add(it.name to null) }
                        show.networks.orEmpty().take(4).forEach { add(it.name to it.id) }
                    }
                    if (tags.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(14.dp))
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            tags.forEach { (name, networkId) ->
                                if (networkId != null) {
                                    Box(
                                        modifier = Modifier.clickable {
                                            onNetworkClick(networkId, name)
                                        }
                                    ) {
                                        MobileTag(name)
                                    }
                                } else {
                                    MobileTag(name)
                                }
                            }
                        }
                    }

                    if (uiState.cast.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        MobileRailHeader(
                            title = stringResource(R.string.episodeoverview_screen_cast),
                            seeAllText = ""
                        )
                        MobilePeopleStrip(
                            people = uiState.cast.take(14),
                            nameOf = { it.name },
                            photoOf = { it.profilePath },
                            roleOf = { it.character },
                            onClick = { castMember ->
                                onNavigateToCastDetail(
                                    Screen.MobileCastDetail.createRoute(
                                        castId = castMember.id,
                                        castName = castMember.name,
                                        character = castMember.character,
                                        profilePath = castMember.profilePath,
                                        knownForDepartment = castMember.knownForDepartment
                                    )
                                )
                            }
                        )
                    }

                    if (uiState.writingAndProductionCrew.isNotEmpty()) {
                        MobileRailHeader(
                            title = stringResource(R.string.episodeoverview_screen_writing_production),
                            seeAllText = ""
                        )
                        MobilePeopleStrip(
                            people = uiState.writingAndProductionCrew.take(14),
                            nameOf = { it.name },
                            photoOf = { it.profilePath },
                            roleOf = { it.job },
                            onClick = { crewMember ->
                                onNavigateToCastDetail(
                                    Screen.MobileCastDetail.createRoute(
                                        castId = crewMember.id,
                                        castName = crewMember.name,
                                        character = crewMember.job,
                                        profilePath = crewMember.profilePath,
                                        knownForDepartment = crewMember.department
                                    )
                                )
                            }
                        )
                    }

                    if (uiState.similarTvShows.isNotEmpty()) {
                        MobileRailHeader(
                            title = stringResource(R.string.mobiletvshowdetail_screen_similar_tv_shows),
                            seeAllText = ""
                        )
                        LazyRow(
                            contentPadding = PaddingValues(bottom = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            itemsIndexed(uiState.similarTvShows) { index, similar ->
                                MobileRailPoster(
                                    poster = similar.asPoster(),
                                    index = index,
                                    onClick = { onTvShowClick(similar.id) }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(40.dp))
                }
            }

            Box(
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(start = 16.dp, top = 12.dp)
            ) {
                MobileRoundButton(
                    glyph = MobileGlyph.Back,
                    onClick = handleBackClick,
                    background = MobileColors.Surface1,
                    tint = Color.White
                )
            }
        }
    }
}

/** The detail model carries the playback fields; playback itself wants a [TvShow]. */
private fun TvShowDetail.playable(): TvShow = TvShow(
    id = id,
    name = name,
    overview = overview,
    posterPath = posterPath,
    backdropPath = backdropPath,
    voteAverage = voteAverage,
    firstAirDate = firstAirDate,
    genreIds = null,
    popularity = null
)
