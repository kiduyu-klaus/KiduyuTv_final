package com.kiduyuk.klausk.kiduyutv.ui.navigation

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.annotation.OptIn
import androidx.annotation.RequiresApi
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.util.UnstableApi
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.kiduyuk.klausk.kiduyutv.BuildConfig
import com.kiduyuk.klausk.kiduyutv.data.model.CastMember
import com.kiduyuk.klausk.kiduyutv.ui.components.TvBannerAdView
import com.kiduyuk.klausk.kiduyutv.ui.player.iptv.IptvPlayerActivity
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.DirectStreamActivity
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.DirectStreamLauncher
import com.kiduyuk.klausk.kiduyutv.ui.player.youtube.YouTubePlayerActivity
import com.kiduyuk.klausk.kiduyutv.ui.screens.cast.tv.CastDetailScreen
import com.kiduyuk.klausk.kiduyutv.ui.screens.cast.tv.CastImagesScreen
import com.kiduyuk.klausk.kiduyutv.ui.screens.cast.tv.ImageSliderScreen
import com.kiduyuk.klausk.kiduyutv.ui.screens.cast.tv.MovieImagesScreen
import com.kiduyuk.klausk.kiduyutv.ui.screens.company_network_list.tv.MediaListScreen
import com.kiduyuk.klausk.kiduyutv.ui.screens.detail.tv.MovieDetailScreen
import com.kiduyuk.klausk.kiduyutv.ui.screens.detail.tv.EpisodeOverviewScreen
import com.kiduyuk.klausk.kiduyutv.ui.screens.detail.tv.SeasonEpisodesScreen
import com.kiduyuk.klausk.kiduyutv.ui.screens.detail.tv.StreamLinksScreen
import com.kiduyuk.klausk.kiduyutv.ui.screens.detail.tv.TvShowDetailScreen
import com.kiduyuk.klausk.kiduyutv.ui.screens.detail.tv.VideosScreen
import com.kiduyuk.klausk.kiduyutv.ui.screens.home.tv.HomeScreen
import com.kiduyuk.klausk.kiduyutv.ui.screens.home.tv.LiveTvScreen
import com.kiduyuk.klausk.kiduyutv.ui.screens.home.tv.MoviesScreen
import com.kiduyuk.klausk.kiduyutv.ui.screens.home.tv.MyListScreen
import com.kiduyuk.klausk.kiduyutv.ui.screens.home.tv.TvShowsScreen
import com.kiduyuk.klausk.kiduyutv.ui.screens.licenses.LicensesScreen
import com.kiduyuk.klausk.kiduyutv.ui.screens.search.tv.SearchScreen
import com.kiduyuk.klausk.kiduyutv.ui.screens.settings.tv.SettingsScreen
import com.kiduyuk.klausk.kiduyutv.ui.screens.settings.tv.TraktProfileScreen
import com.kiduyuk.klausk.kiduyutv.viewmodel.SearchViewModel
import com.kiduyuk.klausk.kiduyutv.viewmodel.SearchViewModelFactory
import com.kiduyuk.klausk.kiduyutv.util.SettingsManager

/**
 * Main navigation graph for the application.
 * Defines all the screens and their navigation logic using Jetpack Compose Navigation.
 *
 * @param navController The [NavHostController] responsible for managing app navigation.
 */
@RequiresApi(Build.VERSION_CODES.O)
@androidx.media3.common.util.UnstableApi
@OptIn(UnstableApi::class)
@Composable
fun NavGraph(
    navController: NavHostController,
    startDestination: String = Screen.Home.route,
    onRootBack: () -> Unit = {}
) {
    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.fillMaxSize()
        ) {
        // Home Screen: The main landing page with hero and mixed content.
        composable(Screen.Home.route) {
            HomeScreen(
                onMovieClick = { movieId ->
                    navController.navigate(Screen.MovieDetail.createRoute(movieId))
                },
                onTvShowClick = { tvId ->
                    navController.navigate(Screen.TvShowDetail.createRoute(tvId))
                },
                onNavigate = { route ->
                    if (route != Screen.Home.route) {
                        navController.navigate(route)
                    }
                },
                onSearchClick = {
                    navController.navigate(Screen.Search.route)
                },
                onSettingsClick = {
                    navController.navigate(Screen.Settings.route)
                }
            )
        }

        // Movies Screen: Dedicated screen for browsing movies.
        composable(Screen.Movies.route) {
            MoviesScreen(
                onMovieClick = { movieId ->
                    navController.navigate(Screen.MovieDetail.createRoute(movieId))
                },
                onNavigate = { route ->
                    if (route != Screen.Movies.route) {
                        navController.navigate(route)
                    }
                },
                onSearchClick = {
                    navController.navigate(Screen.Search.route)
                },
                onSettingsClick = {
                    navController.navigate(Screen.Settings.route)
                }
            )
        }

        // TV Shows Screen: Dedicated screen for browsing TV shows.
        composable(Screen.TvShows.route) {
            TvShowsScreen(
                onTvShowClick = { tvId ->
                    navController.navigate(Screen.TvShowDetail.createRoute(tvId))
                },
                onNavigate = { route ->
                    if (route != Screen.TvShows.route) {
                        navController.navigate(route)
                    }
                },
                onSearchClick = {
                    navController.navigate(Screen.Search.route)
                },
                onSettingsClick = {
                    navController.navigate(Screen.Settings.route)
                }
            )
        }

        // My List Screen: Screen displaying the user's saved movies and TV shows.
        composable(Screen.MyList.route) {
            MyListScreen(
                onMovieClick = { movieId ->
                    navController.navigate(Screen.MovieDetail.createRoute(movieId))
                },
                onTvShowClick = { tvId ->
                    navController.navigate(Screen.TvShowDetail.createRoute(tvId))
                },
                onNavigate = { route ->
                    if (route != Screen.MyList.route) {
                        navController.navigate(route)
                    }
                },
                onSearchClick = {
                    navController.navigate(Screen.Search.route)
                },
                onSettingsClick = {
                    navController.navigate(Screen.Settings.route)
                },
                onCompanyClick = { id, name ->
                    navController.navigate("media_list/company/$id/$name")
                },
                onNetworkClick = { id, name ->
                    navController.navigate("media_list/network/$id/$name")
                },
                onCastClick = { castMember ->
                    navController.navigate(
                        "cast_detail/${castMember.id}/${Uri.encode(castMember.name)}/${Uri.encode(castMember.character ?: "")}/${Uri.encode(castMember.profilePath ?: "")}/${Uri.encode(castMember.knownForDepartment ?: "")}"
                    )
                }
            )
        }

        // Live TV Screen: Screen for live TV channels and Schedule.
        composable(Screen.LiveTv.route) {
            val context = LocalContext.current
            LiveTvScreen(
                onChannelPlay = { channel, playlistChannels ->
                    // Start the IPTV player activity with the active playlist
                    val intent = IptvPlayerActivity.createIntent(
                        context = context,
                        channelName = channel.name,
                        streamUrl = channel.url,
                        channelLogo = channel.logo,
                        tvgId = channel.tvgId,
                        tvgName = channel.tvgName,
                        group = channel.group,
                        playlistChannels = playlistChannels
                    )
                    context.startActivity(intent)
                },
                onNavigate = { route ->
                    if (route != Screen.LiveTv.route) {
                        navController.navigate(route)
                    }
                },
                onSearchClick = {
                    navController.navigate(Screen.Search.route)
                },
                onSettingsClick = {
                    navController.navigate(Screen.Settings.route)
                },
                initialTab = 0
            )
        }

        // Schedule Screen: Now part of LiveTvScreen.
        composable(Screen.Schedule.route) {
            val context = LocalContext.current
            LiveTvScreen(
                onChannelPlay = { channel, playlistChannels ->
                    // Start the IPTV player activity with the active playlist
                    val intent = IptvPlayerActivity.createIntent(
                        context = context,
                        channelName = channel.name,
                        streamUrl = channel.url,
                        channelLogo = channel.logo,
                        tvgId = channel.tvgId,
                        tvgName = channel.tvgName,
                        group = channel.group,
                        playlistChannels = playlistChannels
                    )
                    context.startActivity(intent)
                },
                onNavigate = { route ->
                    if (route != Screen.Schedule.route) {
                        navController.navigate(route)
                    }
                },
                onSearchClick = {
                    navController.navigate(Screen.Search.route)
                },
                onSettingsClick = {
                    navController.navigate(Screen.Settings.route)
                },
                initialTab = 1
            )
        }

        // Search Screen: Screen for searching movies and TV shows.
        composable(Screen.Search.route) {
            val context = LocalContext.current
            val application = context.applicationContext as Application
            val searchViewModel: SearchViewModel = viewModel(
                factory = SearchViewModelFactory(application)
            )
            SearchScreen(
                viewModel = searchViewModel,
                onBackClick = { navController.popBackStack() },
                onMovieClick = { movieId ->
                    navController.navigate(Screen.MovieDetail.createRoute(movieId))
                },
                onTvShowClick = { tvId ->
                    navController.navigate(Screen.TvShowDetail.createRoute(tvId))
                }
            )
        }

        // Movie Detail Screen: Detailed information about a specific movie.
        composable(
            route = Screen.MovieDetail.route,
            arguments = listOf(navArgument("movieId") { type = NavType.IntType })
        ) { backStackEntry ->
            val movieId = backStackEntry.arguments?.getInt("movieId") ?: return@composable
            MovieDetailScreen(
                movieId = movieId,
                onBackClick = { navController.popBackStack() },
                onMovieClick = { newMovieId ->
                    navController.navigate(Screen.MovieDetail.createRoute(newMovieId))
                },
                onCompanyClick = { id, name ->
                    navController.navigate("media_list/company/$id/$name")
                },
                onPlayClick = { route ->
                    navController.navigate(route)
                },
                onCastClick = { castId, castName, character, profilePath, knownForDepartment ->
                    navController.navigate(
                        "cast_detail/$castId/${Uri.encode(castName)}/${Uri.encode(character ?: "")}/${Uri.encode(profilePath ?: "")}/${Uri.encode(knownForDepartment ?: "")}"
                    )
                },
                onImagesClick = { id, title ->
                    navController.navigate(Screen.MovieImages.createRoute(id, title))
                },
                onVideosClick = { id, isTv, title ->
                    navController.navigate(Screen.Videos.createRoute(id, isTv, title))
                }
            )
        }

        // TV Show Detail Screen: Detailed information about a specific TV show.
        composable(
            route = Screen.TvShowDetail.route,
            arguments = listOf(navArgument("tvId") { type = NavType.IntType })
        ) { backStackEntry ->
            val tvId = backStackEntry.arguments?.getInt("tvId") ?: return@composable
            TvShowDetailScreen(
                tvId = tvId,
                onBackClick = { navController.popBackStack() },
                onTvShowClick = { newTvId ->
                    navController.navigate(Screen.TvShowDetail.createRoute(newTvId))
                },
                onEpisodesClick = { id, name, totalSeasons ->
                    navController.navigate(Screen.SeasonEpisodes.createRoute(id, name, totalSeasons))
                },
                onNetworkClick = { id, name ->
                    navController.navigate("media_list/network/$id/$name")
                },
                onPlayClick = { route ->
                    navController.navigate(route)
                },
                onCastClick = { castId, castName, character, profilePath, knownForDepartment ->
                    navController.navigate(
                        "cast_detail/$castId/${Uri.encode(castName)}/${Uri.encode(character ?: "")}/${Uri.encode(profilePath ?: "")}/${Uri.encode(knownForDepartment ?: "")}"
                    )
                },
                onImagesClick = { id, title ->
                    navController.navigate(Screen.TvShowImages.createRoute(id, title))
                },
                onVideosClick = { id, isTv, title ->
                    navController.navigate(Screen.Videos.createRoute(id, isTv, title))
                }
            )
        }

        // Stream Links Screen: Screen for selecting a streaming provider.
        composable(
            route = Screen.StreamLinks.route,
            arguments = listOf(
                navArgument("tmdbId") { type = NavType.IntType },
                navArgument("isTv") { type = NavType.BoolType },
                navArgument("season") { type = NavType.IntType; defaultValue = 0 },
                navArgument("episode") { type = NavType.IntType; defaultValue = 0 },
                navArgument("title") { type = NavType.StringType; defaultValue = "" },
                navArgument("overview") { type = NavType.StringType; defaultValue = "" },
                navArgument("posterPath") { type = NavType.StringType; defaultValue = "" },
                navArgument("backdropPath") { type = NavType.StringType; defaultValue = "" },
                navArgument("voteAverage") { type = NavType.FloatType; defaultValue = 0f },
                navArgument("releaseDate") { type = NavType.StringType; defaultValue = "" },
                navArgument("timestamp") { type = NavType.LongType; defaultValue = 0L }
            )
        ) { backStackEntry ->
            val tmdbId = backStackEntry.arguments?.getInt("tmdbId") ?: 0
            val isTv = backStackEntry.arguments?.getBoolean("isTv") ?: false
            val season = backStackEntry.arguments?.getInt("season")
            val episode = backStackEntry.arguments?.getInt("episode")
            val title = backStackEntry.arguments?.getString("title") ?: ""
            val overview = backStackEntry.arguments?.getString("overview") ?: ""
            val posterPath = backStackEntry.arguments?.getString("posterPath")
            val backdropPath = backStackEntry.arguments?.getString("backdropPath")
            val voteAverage = backStackEntry.arguments?.getFloat("voteAverage")?.toDouble() ?: 0.0
            val releaseDate = backStackEntry.arguments?.getString("releaseDate")
            val timestamp = backStackEntry.arguments?.getLong("timestamp") ?: 0L
            val showStreamLinks = remember(tmdbId, isTv, season, episode) {
                mutableStateOf(false)
            }
            val directStreamResultLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.StartActivityForResult()
            ) { result ->
                if (result.resultCode == DirectStreamActivity.RESULT_SHOW_STREAM_LINKS) {
                    showStreamLinks.value = true
                } else {
                    navController.popBackStack()
                }
            }
            var isDirectStreamLauncherActive = remember { mutableStateOf(false) }
            DisposableEffect(Unit) {
                isDirectStreamLauncherActive.value = true
                onDispose { isDirectStreamLauncherActive.value = false }
            }

            if (
                SettingsManager(navController.context).isDirectStreamEnabled() &&
                !showStreamLinks.value
            ) {
                androidx.compose.runtime.LaunchedEffect(tmdbId, season, episode) {
                    DirectStreamLauncher.launch(
                        context = navController.context,
                        intent = DirectStreamActivity.createIntent(
                            context = navController.context,
                            tmdbId = tmdbId,
                            isTv = isTv,
                            season = season?.takeIf { it > 0 },
                            episode = episode?.takeIf { it > 0 },
                            title = title,
                            posterPath = posterPath,
                            backdropPath = backdropPath,
                            overview = overview,
                            voteAverage = voteAverage,
                            releaseDate = releaseDate
                        ),
                        launchIntent = { playerIntent ->
                            if (isDirectStreamLauncherActive.value) {
                                try {
                                    directStreamResultLauncher.launch(playerIntent)
                                } catch (_: IllegalStateException) {
                                    // The registry may unregister during an ad
                                    // dismissal in the same frame.
                                    showStreamLinks.value = true
                                    navController.context.startActivity(playerIntent)
                                }
                            } else {
                                // An interstitial can outlive this NavHost entry. Do
                                // not invoke its disposed result launcher in that case.
                                showStreamLinks.value = true
                                navController.context.startActivity(playerIntent)
                            }
                        }
                    )
                }
            } else StreamLinksScreen(
                tmdbId = tmdbId,
                isTv = isTv,
                title = title,
                overview = overview,
                posterPath = posterPath,
                backdropPath = backdropPath,
                voteAverage = voteAverage,
                releaseDate = releaseDate,
                season = if (season == 0) null else season,
                episode = if (episode == 0) null else episode,
                timestamp = timestamp,
                onBackClick = { navController.popBackStack() },
                onOpenSettings = { navController.navigate(Screen.Settings.route) },
                showDirectStreamPrompt = !showStreamLinks.value
            )
        }

        // Season Episodes Screen: Dedicated screen for viewing episodes of a TV show season.
        composable(
            route = Screen.EpisodeOverview.route,
            arguments = listOf(
                navArgument("tvId") { type = NavType.IntType },
                navArgument("season") { type = NavType.IntType },
                navArgument("episode") { type = NavType.IntType },
                navArgument("tvShowName") { type = NavType.StringType; defaultValue = "" }
            )
        ) { backStackEntry ->
            EpisodeOverviewScreen(
                tvId = backStackEntry.arguments?.getInt("tvId") ?: return@composable,
                seasonNumber = backStackEntry.arguments?.getInt("season") ?: 1,
                episodeNumber = backStackEntry.arguments?.getInt("episode") ?: 1,
                tvShowName = backStackEntry.arguments?.getString("tvShowName") ?: "",
                onBackClick = { navController.popBackStack() },
                onPlayClick = { route -> navController.navigate(route) },
                onCastClick = { cast ->
                    navController.navigate(
                        Screen.CastDetail.createRoute(
                            castId = cast.id,
                            castName = cast.name,
                            character = cast.character,
                            profilePath = cast.profilePath,
                            knownForDepartment = cast.knownForDepartment
                        )
                    )
                },
                onCrewClick = { crew ->
                    navController.navigate(
                        Screen.CastDetail.createRoute(
                            castId = crew.id,
                            castName = crew.name,
                            character = crew.job,
                            profilePath = crew.profilePath,
                            knownForDepartment = crew.department
                        )
                    )
                },
                onImagesClick = {
                    navController.navigate(
                        Screen.MovieImages.createRoute(
                            movieId = backStackEntry.arguments?.getInt("tvId") ?: 0,
                            movieTitle = "${backStackEntry.arguments?.getString("tvShowName") ?: "Episode"} S${backStackEntry.arguments?.getInt("season") ?: 1}E${backStackEntry.arguments?.getInt("episode") ?: 1}",
                            isTvShow = true,
                            season = backStackEntry.arguments?.getInt("season") ?: 1,
                            episode = backStackEntry.arguments?.getInt("episode") ?: 1
                        )
                    )
                },
                onNextEpisode = { nextSeason, nextEpisode ->
                    val nextTvId = backStackEntry.arguments?.getInt("tvId") ?: 0
                    if (nextTvId > 0) {
                        navController.navigate(
                            Screen.EpisodeOverview.createRoute(
                                tvId = nextTvId,
                                season = nextSeason,
                                episode = nextEpisode,
                                tvShowName = backStackEntry.arguments?.getString("tvShowName") ?: ""
                            )
                        ) {
                            popUpTo(backStackEntry.destination.id) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                }
            )
        }

        // Season Episodes Screen: Dedicated screen for viewing episodes of a TV show season.
        composable(
            route = Screen.SeasonEpisodes.route,
            arguments = listOf(
                navArgument("tvId") { type = NavType.IntType },
                navArgument("totalSeasons") { type = NavType.IntType },
                navArgument("tvShowName") {
                    type = NavType.StringType
                    defaultValue = ""
                }
            )
        ) { backStackEntry ->
            val tvId = backStackEntry.arguments?.getInt("tvId") ?: return@composable
            val totalSeasons = backStackEntry.arguments?.getInt("totalSeasons") ?: 1
            val tvShowName = backStackEntry.arguments?.getString("tvShowName") ?: ""
            SeasonEpisodesScreen(
                tvShowId = tvId,
                tvShowName = tvShowName,
                totalSeasons = totalSeasons,
                onPlayClick = { route ->
                    navController.navigate(route)
                }
            )
        }

        // Media List Screen: Generic screen for showing media by company or network.
        composable(
            route = "media_list/{type}/{id}/{name}",
            arguments = listOf(
                navArgument("type") { type = NavType.StringType },
                navArgument("id") { type = NavType.IntType },
                navArgument("name") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val type = backStackEntry.arguments?.getString("type") ?: "company"
            val id = backStackEntry.arguments?.getInt("id") ?: 0
            val name = backStackEntry.arguments?.getString("name") ?: ""

            MediaListScreen(
                type = type,
                id = id,
                name = name,
                onBackClick = { navController.popBackStack() },
                onMovieClick = { movieId ->
                    navController.navigate(Screen.MovieDetail.createRoute(movieId))
                },
                onTvShowClick = { tvId ->
                    navController.navigate(Screen.TvShowDetail.createRoute(tvId))
                }
            )
        }

        // Settings Screen: Screen for app settings, information, and version details.
        composable(Screen.Settings.route) {
            SettingsScreen(
                onBackClick = {
                    if (!navController.popBackStack()) onRootBack()
                },
                onNavigateToTraktProfile = { navController.navigate(Screen.TraktProfile.route) },
                onNavigateToLicenses = { navController.navigate(Screen.Licenses.route) }
            )
        }

        composable(Screen.Licenses.route) {
            LicensesScreen(
                onBackClick = { navController.popBackStack() },
                isTv = true
            )
        }

        // Trakt Profile Screen
        composable(Screen.TraktProfile.route) {
            TraktProfileScreen(
                onBackClick = { navController.popBackStack() },
                onMovieClick = { movieId ->
                    navController.navigate(Screen.MovieDetail.createRoute(movieId))
                },
                onTvShowClick = { tvId ->
                    navController.navigate(Screen.TvShowDetail.createRoute(tvId))
                }
            )
        }

        // Cast Detail Screen: Screen for displaying all movies and TV shows by a cast member.
        composable(
            route = Screen.CastDetail.route,
            arguments = listOf(
                navArgument("castId") { type = NavType.IntType },
                navArgument("castName") { type = NavType.StringType },
                navArgument("character") { type = NavType.StringType; defaultValue = "" },
                navArgument("profilePath") { type = NavType.StringType; defaultValue = "" },
                navArgument("knownForDepartment") { type = NavType.StringType; defaultValue = "" }
            )
        ) { backStackEntry ->
            val castId = backStackEntry.arguments?.getInt("castId") ?: 0
            val castName = backStackEntry.arguments?.getString("castName") ?: ""
            val character = backStackEntry.arguments?.getString("character")
            val profilePath = backStackEntry.arguments?.getString("profilePath")
            val knownForDepartment = backStackEntry.arguments?.getString("knownForDepartment")

            val castMember = CastMember(
                id = castId,
                name = Uri.decode(castName),
                character = Uri.decode(character ?: ""),
                profilePath = if (profilePath.isNullOrBlank()) null else Uri.decode(profilePath),
                knownForDepartment = Uri.decode(knownForDepartment ?: ""),
                popularity = null,
                order = null
            )

            CastDetailScreen(
                castMember = castMember,
                onBackClick = { navController.popBackStack() },
                onMovieClick = { movieId ->
                    navController.navigate(Screen.MovieDetail.createRoute(movieId))
                },
                onTvShowClick = { tvId ->
                    navController.navigate(Screen.TvShowDetail.createRoute(tvId))
                },
                onShowImagesClick = { id, name ->
                    navController.navigate(Screen.CastImages.createRoute(id, name))
                }
            )
        }

        // Cast Images Screen
        composable(
            route = Screen.CastImages.route,
            arguments = listOf(
                navArgument("castId") { type = NavType.IntType },
                navArgument("castName") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val castId = backStackEntry.arguments?.getInt("castId") ?: 0
            val castName = backStackEntry.arguments?.getString("castName") ?: ""
            CastImagesScreen(
                castId = castId,
                castName = Uri.decode(castName),
                onBackClick = { navController.popBackStack() },
                onImageClick = { initialIndex, imageUrls ->
                    navController.navigate(Screen.ImageSlider.createRoute(initialIndex, imageUrls))
                }
            )
        }

        // Movie Images Screen
        composable(
            route = Screen.MovieImages.route,
            arguments = listOf(
                navArgument("movieId") { type = NavType.IntType },
                navArgument("movieTitle") { type = NavType.StringType },
                navArgument("isTvShow") { type = NavType.BoolType; defaultValue = false },
                navArgument("season") { type = NavType.IntType; defaultValue = 0 },
                navArgument("episode") { type = NavType.IntType; defaultValue = 0 }
            )
        ) { backStackEntry ->
            val movieId = backStackEntry.arguments?.getInt("movieId") ?: 0
            val movieTitle = backStackEntry.arguments?.getString("movieTitle") ?: ""
            val isTvShow = backStackEntry.arguments?.getBoolean("isTvShow") ?: false
            val season = backStackEntry.arguments?.getInt("season") ?: 0
            val episode = backStackEntry.arguments?.getInt("episode") ?: 0
            MovieImagesScreen(
                movieId = movieId,
                movieTitle = Uri.decode(movieTitle),
                isTvShow = isTvShow,
                seasonNumber = season.takeIf { it > 0 },
                episodeNumber = episode.takeIf { it > 0 },
                onBackClick = { navController.popBackStack() },
                onImageClick = { initialIndex, imageUrls ->
                    navController.navigate(Screen.ImageSlider.createRoute(initialIndex, imageUrls))
                }
            )
        }

        // TV Show Images Screen
        composable(
            route = Screen.TvShowImages.route,
            arguments = listOf(
                navArgument("tvId") { type = NavType.IntType },
                navArgument("tvShowName") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val tvId = backStackEntry.arguments?.getInt("tvId") ?: 0
            val tvShowName = backStackEntry.arguments?.getString("tvShowName") ?: ""
            MovieImagesScreen(
                movieId = tvId,
                movieTitle = Uri.decode(tvShowName),
                isTvShow = true,
                onBackClick = { navController.popBackStack() },
                onImageClick = { initialIndex, imageUrls ->
                    navController.navigate(Screen.ImageSlider.createRoute(initialIndex, imageUrls))
                }
            )
        }

        // Videos Screen
        composable(
            route = Screen.Videos.route,
            arguments = listOf(
                navArgument("mediaId") { type = NavType.IntType },
                navArgument("isTv") { type = NavType.BoolType },
                navArgument("title") {
                    type = NavType.StringType
                    defaultValue = ""
                }
            )
        ) { backStackEntry ->
            val context = LocalContext.current
            val mediaId = backStackEntry.arguments?.getInt("mediaId") ?: 0
            val isTv = backStackEntry.arguments?.getBoolean("isTv") ?: false
            val title = Uri.decode(backStackEntry.arguments?.getString("title") ?: "")

            VideosScreen(
                mediaId = mediaId,
                isTv = isTv,
                title = title,
                onBackClick = { navController.popBackStack() },
                onVideoClick = { video ->
                    val intent = Intent(context, YouTubePlayerActivity::class.java).apply {
                        putExtra("VIDEO_ID", video.key)
                        putExtra("TITLE", video.name)
                    }
                    context.startActivity(intent)
                }
            )
        }

        // Image Slider Screen
        composable(
            route = Screen.ImageSlider.route,
            arguments = listOf(
                navArgument("initialIndex") { type = NavType.IntType },
                navArgument("imageUrls") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val initialIndex = backStackEntry.arguments?.getInt("initialIndex") ?: 0
            val imageUrlsString = backStackEntry.arguments?.getString("imageUrls") ?: ""
            val imageUrls = Uri.decode(imageUrlsString).split(",")

            ImageSliderScreen(
                initialIndex = initialIndex,
                imageUrls = imageUrls,
                onBackClick = { navController.popBackStack() }
            )
        }

        }

        // Keep the banner outside NavHost so route changes don't dispose its
        // network view or issue another request.
        if (BuildConfig.FLAVOR == "tv") {
            TvBannerAdView(modifier = Modifier.align(Alignment.BottomCenter))
        }
    }
}
