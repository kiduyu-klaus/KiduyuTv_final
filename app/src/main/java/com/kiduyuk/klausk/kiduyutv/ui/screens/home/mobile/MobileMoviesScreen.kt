
package com.kiduyuk.klausk.kiduyutv.ui.screens.home.mobile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.kiduyuk.klausk.kiduyutv.R
import com.kiduyuk.klausk.kiduyutv.data.model.Movie
import com.kiduyuk.klausk.kiduyutv.ui.components.FeedBannerAd
import com.kiduyuk.klausk.kiduyutv.ui.components.LottieLoadingView
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.MobileMovieCard
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.MobileSearchTopBar
import com.kiduyuk.klausk.kiduyutv.ui.navigation.Screen
import com.kiduyuk.klausk.kiduyutv.ui.theme.BackgroundDark
import com.kiduyuk.klausk.kiduyutv.ui.theme.PrimaryRed
import com.kiduyuk.klausk.kiduyutv.ui.theme.TextPrimary
import com.kiduyuk.klausk.kiduyutv.viewmodel.HomeViewModel

@Composable
fun MobileMoviesScreen(
    navController: NavController,
    onMovieClick: (Int) -> Unit,
    onNavigate: (String) -> Unit,
    viewModel: HomeViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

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
                title = stringResource(R.string.movies)
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BackgroundDark)
                .padding(innerPadding)
        ) {
            if (uiState.isLoading && uiState.trendingMovies.isEmpty()) {
                LoadingContent()
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    item {
                        MobileHeader(
                            title = stringResource(R.string.movies),
                            onGenresClick = { navController.navigate("genres/movie") }
                        )
                    }

                    // Trending Section
                    if (uiState.trendingMovies.isNotEmpty()) {
                        item {
                            MobileSectionHeader(
                                title = stringResource(R.string.mobilemovies_screen_trending_now),
                                onSeeAllClick = { navController.navigate("see_all/trending_movies") }
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(uiState.trendingMovies) { movie ->
                                    MobileMovieCard(
                                        movie = movie,
                                        onClick = { onMovieClick(movie.id) })
                                }
                            }
                        }
                    }

                    // Latest Releases
                    val latestReleases = if (uiState.trendingMoviesThisWeek.isNotEmpty()) uiState.trendingMoviesThisWeek else uiState.latestMovies
                    if (latestReleases.isNotEmpty()) {
                        item {
                            MobileSectionHeader(
                                title = stringResource(R.string.mobilemovies_screen_latest_releases),
                                onSeeAllClick = { navController.navigate("see_all/latest_movies") }
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(latestReleases) { movie ->
                                    MobileMovieCard(
                                        movie = movie,
                                        onClick = { onMovieClick(movie.id) })
                                }
                            }
                        }
                    }

                    // Oscar Winners 2026
                    if (uiState.oscarWinners2026.isNotEmpty()) {
                        item {
                            MobileSectionHeader(
                                title = stringResource(R.string.mobilemovies_screen_oscar_winners_2026),
                                onSeeAllClick = { navController.navigate("see_all/oscar_winners") }
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(uiState.oscarWinners2026) { movie ->
                                    MobileMovieCard(
                                        movie = movie,
                                        onClick = { onMovieClick(movie.id) })
                                }
                            }
                        }
                    }

                    // Three catalog sections precede this in-feed placement.
                    item {
                        FeedBannerAd(modifier = Modifier.padding(vertical = 12.dp))
                    }

                    // Now Playing in Theaters
                    if (uiState.nowPlayingMovies.isNotEmpty()) {
                        item {
                            MobileSectionHeader(
                                title = stringResource(R.string.mobilemovies_screen_now_playing),
                                onSeeAllClick = { navController.navigate("see_all/now_playing") }
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(uiState.nowPlayingMovies) { movie ->
                                    MobileMovieCard(
                                        movie = movie,
                                        onClick = { onMovieClick(movie.id) })
                                }
                            }
                        }
                    }

                    // Hallmark Movies
                    if (uiState.hallmarkMovies.isNotEmpty()) {
                        item {
                            MobileSectionHeader(
                                title = stringResource(R.string.mobilemovies_screen_hallmark_movies),
                                onSeeAllClick = { navController.navigate("see_all/hallmark") }
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(uiState.hallmarkMovies) { movie ->
                                    MobileMovieCard(
                                        movie = movie,
                                        onClick = { onMovieClick(movie.id) })
                                }
                            }
                        }
                    }

                    // True Story Movies
                    if (uiState.trueStoryMovies.isNotEmpty()) {
                        item {
                            MobileSectionHeader(
                                title = stringResource(R.string.mobilemovies_screen_based_on_true_stories),
                                onSeeAllClick = { navController.navigate("see_all/true_story") }
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(uiState.trueStoryMovies) { movie ->
                                    MobileMovieCard(
                                        movie = movie,
                                        onClick = { onMovieClick(movie.id) })
                                }
                            }
                        }
                    }

                    item {
                        FeedBannerAd(modifier = Modifier.padding(vertical = 12.dp))
                    }

                    // Best Classics
                    if (uiState.bestClassics.isNotEmpty()) {
                        item {
                            MobileSectionHeader(
                                title = stringResource(R.string.mobilemovies_screen_classic_cinema),
                                onSeeAllClick = { navController.navigate("see_all/classics") }
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(uiState.bestClassics) { movie ->
                                    MobileMovieCard(
                                        movie = movie,
                                        onClick = { onMovieClick(movie.id) })
                                }
                            }
                        }
                    }

                    // CIA & Mossad Spy Movies
                    if (uiState.spyMovies.isNotEmpty()) {
                        item {
                            MobileSectionHeader(
                                title = stringResource(R.string.mobilemovies_screen_spy_espionage),
                                onSeeAllClick = { navController.navigate("see_all/spy_movies") }
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(uiState.spyMovies) { movie ->
                                    MobileMovieCard(
                                        movie = movie,
                                        onClick = { onMovieClick(movie.id) })
                                }
                            }
                        }
                    }

                    // Jason Statham Action Movies
                    if (uiState.stathamMovies.isNotEmpty()) {
                        item {
                            MobileSectionHeader(
                                title = stringResource(R.string.mobilemovies_screen_jason_statham_action),
                                onSeeAllClick = { navController.navigate("see_all/statham_movies") }
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(uiState.stathamMovies) { movie ->
                                    MobileMovieCard(
                                        movie = movie,
                                        onClick = { onMovieClick(movie.id) })
                                }
                            }
                        }
                    }

                    // Time Travel Movies
                    if (uiState.timeTravelMovies.isNotEmpty()) {
                        item {
                            MobileSectionHeader(
                                title = stringResource(R.string.mobilemovies_screen_time_travel_adventures),
                                onSeeAllClick = { navController.navigate("see_all/time_travel_movies") }
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(uiState.timeTravelMovies) { movie ->
                                    MobileMovieCard(
                                        movie = movie,
                                        onClick = { onMovieClick(movie.id) })
                                }
                            }
                        }
                    }

                    // Christian Movies
                    if (uiState.christianMovies.isNotEmpty()) {
                        item {
                            MobileSectionHeader(
                                title = stringResource(R.string.mobilemovies_screen_christian_movies),
                                onSeeAllClick = { navController.navigate("see_all/christian_movies") }
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(uiState.christianMovies) { movie ->
                                    MobileMovieCard(
                                        movie = movie,
                                        onClick = { onMovieClick(movie.id) })
                                }
                            }
                        }
                    }

                    // Movies from the Bible
                    if (uiState.bibleMovies.isNotEmpty()) {
                        item {
                            MobileSectionHeader(
                                title = stringResource(R.string.mobilemovies_screen_movies_from_the_bible),
                                onSeeAllClick = { navController.navigate("see_all/bible_movies") }
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(uiState.bibleMovies) { movie ->
                                    MobileMovieCard(
                                        movie = movie,
                                        onClick = { onMovieClick(movie.id) })
                                }
                            }
                        }
                    }

                    // Doctor Who Specials
                    if (uiState.doctorWhoSpecials.isNotEmpty()) {
                        item {
                            MobileSectionHeader(
                                title = stringResource(R.string.mobilemovies_screen_doctor_who_specials),
                                onSeeAllClick = { navController.navigate("see_all/doctor_who_specials") }
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(uiState.doctorWhoSpecials) { movie ->
                                    MobileMovieCard(
                                        movie = movie,
                                        onClick = { onMovieClick(movie.id) })
                                }
                            }
                        }
                    }

                    // Top Rated / Box Office
                    if (uiState.latestMovies.isNotEmpty()) {
                        item {
                            MobileSectionHeader(
                                title = stringResource(R.string.mobilemovies_screen_top_rated),
                                onSeeAllClick = { navController.navigate("see_all/box_office") }
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(uiState.latestMovies) { movie ->
                                    MobileMovieCard(
                                        movie = movie,
                                        onClick = { onMovieClick(movie.id) })
                                }
                            }
                        }
                    }

                    // Continue Watching for Movies
                    val continueWatchingMovies = uiState.continueWatching.filter { !it.isTv }
                    if (continueWatchingMovies.isNotEmpty()) {
                        item {
                            MobileSectionHeader(
                                title = stringResource(R.string.continue_watching),
                                onSeeAllClick = { navController.navigate("see_all/continue_watching") }
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(continueWatchingMovies) { historyItem ->
                                    MobileMovieCard(
                                        movie = Movie(
                                            id = historyItem.id,
                                            title = historyItem.title,
                                            overview = historyItem.overview ?: "",
                                            posterPath = historyItem.posterPath,
                                            backdropPath = historyItem.backdropPath,
                                            voteAverage = historyItem.voteAverage,
                                            releaseDate = historyItem.releaseDate ?: "",
                                            genreIds = emptyList(),
                                            popularity = 0.0
                                        ),
                                        onClick = { onMovieClick(historyItem.id) }
                                    )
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
fun MobileHeader(
    title: String,
    onGenresClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineLarge,
            color = TextPrimary,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = stringResource(R.string.mobilemoviedetail_screen_genres),
            style = MaterialTheme.typography.bodyLarge,
            color = Color(0xFF4285F4),
            modifier = Modifier.clickable { onGenresClick() }
        )
    }
}

@Composable
fun MobileSectionHeader(
    title: String,
    onSeeAllClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = stringResource(R.string.mobilemovies_screen_see_all),
            style = MaterialTheme.typography.bodyMedium,
            color = PrimaryRed,
            modifier = Modifier.clickable { onSeeAllClick() }
        )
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

