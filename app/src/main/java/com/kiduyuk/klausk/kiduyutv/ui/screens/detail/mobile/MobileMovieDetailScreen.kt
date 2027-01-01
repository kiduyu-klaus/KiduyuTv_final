package com.kiduyuk.klausk.kiduyutv.ui.screens.detail.mobile

import android.content.Intent
import android.widget.Toast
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
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.kiduyuk.klausk.kiduyutv.R
import com.kiduyuk.klausk.kiduyutv.data.api.TmdbApiService
import com.kiduyuk.klausk.kiduyutv.data.model.StreamProviderManager
import com.kiduyuk.klausk.kiduyutv.ui.components.LottieLoadingView
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileActionTile
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileColors
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileGlyph
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobilePersonBubble
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobilePrimaryButton
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileRailHeader
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileRailPoster
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileRoundButton
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileTag
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.asPoster
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.backdropScrim
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.backdropUrl
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.rememberPhoneInterstitialBackClick
import com.kiduyuk.klausk.kiduyutv.ui.navigation.Screen
import com.kiduyuk.klausk.kiduyutv.ui.player.webview.PlayerActivity
import com.kiduyuk.klausk.kiduyutv.util.SettingsManager
import com.kiduyuk.klausk.kiduyutv.viewmodel.DetailViewModel
import com.kiduyuk.klausk.kiduyutv.viewmodel.StreamLinksViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MobileMovieDetailScreen(
    movieId: Int,
    onBackClick: () -> Unit,
    onMovieClick: (Int) -> Unit,
    onPlayClick: (String) -> Unit,
    onCastClick: (Int, String, String?, String?, String?) -> Unit,
    onNavigateToCastDetail: (String) -> Unit,
    onCompanyClick: (Int, String) -> Unit = { _, _ -> },
    onImagesClick: (Int, String) -> Unit = { _, _ -> },
    onVideosClick: (Int, Boolean, String) -> Unit = { _, _, _ -> },
    viewModel: DetailViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val scrollState = rememberScrollState()
    val context = LocalContext.current
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    LaunchedEffect(movieId) {
        viewModel.loadMovieDetail(context, movieId)
        Toast.makeText(
            context,
            "You can create or select companies in My List to see curated movie collections",
            Toast.LENGTH_LONG
        ).show()
    }

    val handleBackClick = rememberPhoneInterstitialBackClick(onBackClick)
    BackHandler(onBack = handleBackClick)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MobileColors.Background)
    ) {
        val movie = uiState.movieDetail
        if (uiState.isLoading || movie == null) {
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
                    val artwork = backdropUrl(movie.backdropPath)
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
                        text = movie.title.orEmpty(),
                        color = MobileColors.Text,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 33.sp
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "★ " + String.format("%.1f", movie.voteAverage),
                            color = MobileColors.Gold,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        val runtimeLabel = movie.runtime?.let {
                            context.getString(R.string.runtime_minutes_short, it)
                        }
                        val meta = listOfNotNull(
                            movie.releaseDate?.take(4)?.takeIf { it.isNotBlank() },
                            runtimeLabel
                        )
                        meta.forEach { entry ->
                            Text(
                                text = " · $entry",
                                color = MobileColors.Muted,
                                fontSize = 13.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    MobilePrimaryButton(
                        text = stringResource(R.string.play_now),
                        onClick = {
                            val settings = SettingsManager(context)
                            val defaultProvider = if (settings.isDirectStreamEnabled()) {
                                SettingsManager.AUTO
                            } else {
                                settings.getDefaultProvider()
                            }
                            val directUrl = if (defaultProvider != SettingsManager.AUTO) {
                                StreamLinksViewModel.resolveProviderUrl(
                                    providerName = defaultProvider,
                                    tmdbId = movie.id,
                                    isTv = false,
                                    season = null,
                                    episode = null,
                                    timestamp = uiState.watchHistoryItem?.playbackPosition ?: 0L,
                                    isTvDevice = false
                                )
                            } else null

                            val iframeHtml = StreamProviderManager.generateIframeHtml(
                                providerName = defaultProvider,
                                tmdbId = movie.id,
                                isTv = false,
                                season = null,
                                episode = null,
                                timestamp = uiState.watchHistoryItem?.playbackPosition ?: 0L,
                                isTvDevice = false
                            )

                            if (directUrl != null) {
                                val intent = Intent(context, PlayerActivity::class.java).apply {
                                    putExtra("IFRAME_HTML", iframeHtml)
                                    putExtra("STREAM_URL", directUrl)
                                    putExtra("TMDB_ID", movie.id)
                                    putExtra("IS_TV", false)
                                    putExtra("TITLE", movie.title ?: "")
                                    putExtra("OVERVIEW", movie.overview)
                                    putExtra("POSTER_PATH", movie.posterPath)
                                    putExtra("BACKDROP_PATH", movie.backdropPath)
                                    putExtra("VOTE_AVERAGE", movie.voteAverage)
                                    putExtra("RELEASE_DATE", movie.releaseDate)
                                }
                                context.startActivity(intent)
                            } else {
                                val route = Screen.MobileStreamLinks.createRoute(
                                    tmdbId = movie.id,
                                    isTv = false,
                                    title = movie.title ?: "",
                                    overview = movie.overview,
                                    posterPath = movie.posterPath,
                                    backdropPath = movie.backdropPath,
                                    voteAverage = movie.voteAverage,
                                    releaseDate = movie.releaseDate
                                )
                                onPlayClick(route)
                            }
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
                            onClick = { onVideosClick(movie.id, false, movie.title ?: "Movie") },
                            modifier = Modifier.weight(1f)
                        )
                        MobileActionTile(
                            glyph = "▣",
                            label = stringResource(R.string.movies2_posters),
                            onClick = { onImagesClick(movie.id, movie.title ?: "Movie") },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = movie.overview.orEmpty(),
                        color = MobileColors.Body,
                        fontSize = 14.sp,
                        lineHeight = 22.sp
                    )

                    if (!movie.genres.isNullOrEmpty()) {
                        Spacer(modifier = Modifier.height(14.dp))
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            movie.genres.orEmpty().forEach { genre ->
                                MobileTag(genre.name)
                            }
                        }
                    }

                    val collection = uiState.collectionDetail
                    if (collection != null && collection.parts.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        MobileRailHeader(
                            title = collection.name,
                            seeAllText = ""
                        )
                        LazyRow(
                            contentPadding = PaddingValues(bottom = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            itemsIndexed(collection.parts) { index, part ->
                                MobileRailPoster(
                                    poster = part.asPoster(),
                                    index = index,
                                    onClick = { onMovieClick(part.id) }
                                )
                            }
                        }
                    }

                    if (uiState.cast.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        MobileRailHeader(
                            title = stringResource(R.string.episodeoverview_screen_cast),
                            seeAllText = ""
                        )
                        PeopleStrip(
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
                        PeopleStrip(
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

                    if (!movie.productionCompanies.isNullOrEmpty()) {
                        MobileRailHeader(
                            title = stringResource(R.string.mobilemoviedetail_screen_production_companies),
                            seeAllText = ""
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            movie.productionCompanies.orEmpty().take(6).forEach { company ->
                                Box(modifier = Modifier.clickable { onCompanyClick(company.id, company.name) }) {
                                    MobileTag(company.name)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    if (uiState.similarMovies.isNotEmpty()) {
                        MobileRailHeader(
                            title = stringResource(R.string.mobilemoviedetail_screen_similar_movies),
                            seeAllText = ""
                        )
                        LazyRow(
                            contentPadding = PaddingValues(bottom = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            itemsIndexed(uiState.similarMovies) { index, similar ->
                                MobileRailPoster(
                                    poster = similar.asPoster(),
                                    index = index,
                                    onClick = { onMovieClick(similar.id) }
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

/** Horizontal row of circular people bubbles, shared by cast and crew. */
@Composable
private fun <T> PeopleStrip(
    people: List<T>,
    nameOf: (T) -> String,
    photoOf: (T) -> String?,
    roleOf: (T) -> String?,
    onClick: (T) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(people) { person ->
            MobilePersonBubble(
                name = nameOf(person),
                photoUrl = photoOf(person)?.let { "${TmdbApiService.IMAGE_BASE_URL}h632$it" },
                role = roleOf(person),
                onClick = { onClick(person) }
            )
        }
    }
}
