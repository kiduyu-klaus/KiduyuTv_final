package com.kiduyuk.klausk.kiduyutv.ui.screens.home.mobile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.kiduyuk.klausk.kiduyutv.R
import com.kiduyuk.klausk.kiduyutv.data.model.TvShow
import com.kiduyuk.klausk.kiduyutv.ui.components.FeedBannerAd
import com.kiduyuk.klausk.kiduyutv.ui.components.LottieLoadingView
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.MobileSearchTopBar
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.MobileTvShowCard
import com.kiduyuk.klausk.kiduyutv.ui.navigation.Screen
import com.kiduyuk.klausk.kiduyutv.ui.theme.BackgroundDark
import com.kiduyuk.klausk.kiduyutv.viewmodel.HomeViewModel

@Composable
fun MobileTvShowsScreen(
    navController: NavController,
    onTvShowClick: (Int) -> Unit,
    onNavigate: (String) -> Unit,
    viewModel: HomeViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    // Search state
    var searchQuery by remember { mutableStateOf("") }
    var isSearchExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.loadHomeContent(context)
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
                title = stringResource(R.string.mobiletvshows_screen_tvshows)
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BackgroundDark)
                .padding(innerPadding)
        ) {
            if (uiState.isLoading && uiState.trendingTvShows.isEmpty()) {
                LoadingContent()
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    item {
                        MobileHeader(
                            title = stringResource(R.string.tv_shows),
                            onGenresClick = { navController.navigate("genres/tv") }
                        )
                    }

                    // Trending Section
                    if (uiState.trendingTvShows.isNotEmpty()) {
                        item {
                            MobileSectionHeader(
                                title = stringResource(R.string.mobilemovies_screen_trending_now),
                                onSeeAllClick = { navController.navigate("see_all/trending_tv") }
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(uiState.trendingTvShows) { tvShow ->
                                    MobileTvShowCard(
                                        tvShow = tvShow,
                                        onClick = { onTvShowClick(tvShow.id) })
                                }
                            }
                        }
                    }

                    // Popular TV Shows (Top Rated)
                    if (uiState.topTvShows.isNotEmpty()) {
                        item {
                            MobileSectionHeader(
                                title = stringResource(R.string.mobiletvshows_screen_popular_tv_shows),
                                onSeeAllClick = { navController.navigate("see_all/popular_tv") }
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(uiState.topTvShows) { tvShow ->
                                    MobileTvShowCard(
                                        tvShow = tvShow,
                                        onClick = { onTvShowClick(tvShow.id) })
                                }
                            }
                        }
                    }

                    item {
                        FeedBannerAd(modifier = Modifier.padding(vertical = 12.dp))
                    }

                    // Continue Watching for TV Shows
                    val continueWatchingTv = uiState.continueWatching.filter { it.isTv }
                    if (continueWatchingTv.isNotEmpty()) {
                        item {
                            MobileSectionHeader(
                                title = stringResource(R.string.continue_watching),
                                onSeeAllClick = { navController.navigate("see_all/continue_watching") }
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(continueWatchingTv) { historyItem ->
                                    MobileTvShowCard(
                                        tvShow = TvShow(
                                            id = historyItem.id,
                                            name = historyItem.title,
                                            overview = historyItem.overview ?: "",
                                            posterPath = historyItem.posterPath,
                                            backdropPath = historyItem.backdropPath,
                                            voteAverage = historyItem.voteAverage,
                                            firstAirDate = historyItem.releaseDate ?: "",
                                            genreIds = emptyList(),
                                            popularity = 0.0
                                        ),
                                        onClick = { onTvShowClick(historyItem.id) }
                                    )
                                }
                            }
                        }
                    }

                    // Best Sitcoms
                    if (uiState.bestSitcoms.isNotEmpty()) {
                        item {
                            MobileSectionHeader(
                                title = stringResource(R.string.mobiletvshows_screen_best_sitcoms),
                                onSeeAllClick = { navController.navigate("see_all/favorite_tv") }
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(uiState.bestSitcoms) { tvShow ->
                                    MobileTvShowCard(
                                        tvShow = tvShow,
                                        onClick = { onTvShowClick(tvShow.id) })
                                }
                            }
                        }
                    }

                    item {
                        FeedBannerAd(modifier = Modifier.padding(vertical = 12.dp))
                    }

                    // Time Travel TV Shows
                    if (uiState.timeTravelTvShows.isNotEmpty()) {
                        item {
                            MobileSectionHeader(
                                title = stringResource(R.string.mobiletvshows_screen_time_travel_tv),
                                onSeeAllClick = { navController.navigate("see_all/time_travel_tv") }
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(uiState.timeTravelTvShows) { tvShow ->
                                    MobileTvShowCard(
                                        tvShow = tvShow,
                                        onClick = { onTvShowClick(tvShow.id) })
                                }
                            }
                        }
                    }

                    // Christian TV Shows
                    if (uiState.christianTvShows.isNotEmpty()) {
                        item {
                            MobileSectionHeader(
                                title = stringResource(R.string.mobiletvshows_screen_christian_tv_shows),
                                onSeeAllClick = { navController.navigate("see_all/christian_tv") }
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(uiState.christianTvShows) { tvShow ->
                                    MobileTvShowCard(
                                        tvShow = tvShow,
                                        onClick = { onTvShowClick(tvShow.id) })
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LoadingContent() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        LottieLoadingView(size = 200.dp)
    }
}
