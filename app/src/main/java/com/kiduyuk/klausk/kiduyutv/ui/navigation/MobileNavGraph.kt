package com.kiduyuk.klausk.kiduyutv.ui.navigation

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.media3.common.util.UnstableApi
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.navArgument
import com.kiduyuk.klausk.kiduyutv.ui.components.BannerAdView
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.MobileBottomNavigation
import com.kiduyuk.klausk.kiduyutv.ui.player.webview.PlayerActivity
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.DirectStreamActivity
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.DirectStreamLauncher
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.MobileDirectStreamActivity
import com.kiduyuk.klausk.kiduyutv.ui.player.youtube.YouTubePlayerActivity
import com.kiduyuk.klausk.kiduyutv.ui.screens.cast.mobile.MobileCastDetailScreen
import com.kiduyuk.klausk.kiduyutv.ui.screens.cast.tv.CastDetailScreen
import com.kiduyuk.klausk.kiduyutv.ui.screens.cast.mobile.MobileCastImagesScreen
import com.kiduyuk.klausk.kiduyutv.ui.screens.cast.mobile.MobileImageSliderScreen
import com.kiduyuk.klausk.kiduyutv.ui.screens.company_network_list.mobile.MobileMediaListScreen
import com.kiduyuk.klausk.kiduyutv.ui.screens.detail.mobile.MobileImagesScreen
import com.kiduyuk.klausk.kiduyutv.ui.screens.detail.mobile.MobileMovieDetailScreen
import com.kiduyuk.klausk.kiduyutv.ui.screens.detail.mobile.MobileEpisodeOverviewScreen
import com.kiduyuk.klausk.kiduyutv.ui.screens.detail.mobile.MobileSeasonEpisodesScreen
import com.kiduyuk.klausk.kiduyutv.ui.screens.detail.mobile.MobileStreamLinksScreen
import com.kiduyuk.klausk.kiduyutv.ui.screens.detail.mobile.MobileTvShowDetailScreen
import com.kiduyuk.klausk.kiduyutv.ui.screens.detail.mobile.MobileVideosScreen
import com.kiduyuk.klausk.kiduyutv.ui.screens.detail.tv.SeasonEpisodesScreen
import com.kiduyuk.klausk.kiduyutv.ui.screens.detail.tv.StreamLinksScreen
import com.kiduyuk.klausk.kiduyutv.ui.screens.home.mobile.MobileGenreContentScreen
import com.kiduyuk.klausk.kiduyutv.ui.screens.home.mobile.MobileGenresScreen
import com.kiduyuk.klausk.kiduyutv.ui.screens.home.mobile.MobileHomeScreen
import com.kiduyuk.klausk.kiduyutv.ui.screens.home.mobile.MobileLiveTvScreen
import com.kiduyuk.klausk.kiduyutv.ui.screens.home.mobile.MobileMoviesScreen
import com.kiduyuk.klausk.kiduyutv.ui.screens.home.mobile.MobileMyListScreen
import com.kiduyuk.klausk.kiduyutv.ui.screens.home.mobile.MobileTvShowsScreen
import com.kiduyuk.klausk.kiduyutv.ui.screens.home.mobile.SeeAllScreen
import com.kiduyuk.klausk.kiduyutv.ui.screens.settings.redesign.SettingsLicensesPage
import com.kiduyuk.klausk.kiduyutv.ui.screens.search.mobile.MobileSearchScreen
import com.kiduyuk.klausk.kiduyutv.ui.screens.settings.mobile.MobileSettingsScreen
import com.kiduyuk.klausk.kiduyutv.ui.screens.settings.mobile.MobileTraktProfileScreen
import com.kiduyuk.klausk.kiduyutv.util.SettingsManager

/** Destinations that carry a tab in [MobileBottomNavigation]. */
private val MOBILE_TAB_ROUTES = setOf(
    Screen.Home.route,
    Screen.Movies.route,
    Screen.LiveTv.route,
    Screen.TvShows.route,
    Screen.MyList.route
)

@androidx.media3.common.util.UnstableApi
@OptIn(UnstableApi::class)
@Composable
fun MobileNavGraph(
    navController: NavHostController,
    startDestination: String = Screen.Home.route,
    onRootBack: () -> Unit = {}
) {
    val currentRoute = navController.currentBackStackEntryAsState().value?.destination?.route
    // Detail screens keep the banner but not the tabs. Before the back stack
    // reports a destination the start destination is the one on screen.
    val showTabBar = (currentRoute ?: startDestination) in MOBILE_TAB_ROUTES

    Column(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
        composable(Screen.Home.route) {
            MobileHomeScreen(
                navController = navController,
                onMovieClick = { movieId ->
                    navController.navigate(
                        Screen.MovieDetail.createRoute(
                            movieId
                        )
                    )
                },
                onTvShowClick = { tvShowId ->
                    navController.navigate(
                        Screen.TvShowDetail.createRoute(
                            tvShowId
                        )
                    )
                },
                onNavigate = { route -> navController.navigate(route) }
            )
        }

        composable(Screen.Movies.route) {
            MobileMoviesScreen(
                navController = navController,
                onMovieClick = { movieId ->
                    navController.navigate(
                        Screen.MovieDetail.createRoute(
                            movieId
                        )
                    )
                },
                onNavigate = { route -> navController.navigate(route) }  // Add this line
            )
        }

        composable(Screen.LiveTv.route) {
            MobileLiveTvScreen(
                onNavigate = { route -> navController.navigate(route) }
            )
        }

        composable(Screen.TvShows.route) {
            MobileTvShowsScreen(
                navController = navController,
                onTvShowClick = { tvShowId ->
                    navController.navigate(
                        Screen.TvShowDetail.createRoute(
                            tvShowId
                        )
                    )
                }
                ,
                onNavigate = { route -> navController.navigate(route) }
            )
        }

        composable(Screen.Search.route) {
            MobileSearchScreen(
                onBackClick = { navController.popBackStack() },
                onMovieClick = { movieId -> navController.navigate(Screen.MovieDetail.createRoute(movieId)) },
                onTvShowClick = { tvShowId -> navController.navigate(Screen.TvShowDetail.createRoute(tvShowId)) }
            )
        }

        composable(
            route = Screen.MobileSearch.route,
            arguments = listOf(
                navArgument("query") { type = NavType.StringType; defaultValue = "" }
            )
        ) { backStackEntry ->
            MobileSearchScreen(
                initialQuery = backStackEntry.arguments?.getString("query").orEmpty(),
                onBackClick = { navController.popBackStack() },
                onMovieClick = { movieId -> navController.navigate(Screen.MovieDetail.createRoute(movieId)) },
                onTvShowClick = { tvShowId -> navController.navigate(Screen.TvShowDetail.createRoute(tvShowId)) }
            )
        }

        composable(Screen.Settings.route) {
            MobileSettingsScreen(
                onBackClick = {
                    if (!navController.popBackStack()) onRootBack()
                },
                onMyListClick = { navController.navigate(Screen.MyList.route) },
                onNavigateToTraktProfile = { navController.navigate(Screen.TraktProfile.route) },
                onNavigateToLicenses = { navController.navigate(Screen.Licenses.route) },
                onNavigateToLiveTv = { navController.navigate(Screen.LiveTv.route) }
            )
        }

        composable(Screen.Licenses.route) {
            SettingsLicensesPage(onBackClick = { navController.popBackStack() })
        }

        composable(Screen.TraktProfile.route) {
            MobileTraktProfileScreen(
                onBackClick = { navController.popBackStack() },
                onMovieClick = { movieId ->
                    navController.navigate(Screen.MovieDetail.createRoute(movieId))
                },
                onTvShowClick = { tvShowId ->
                    navController.navigate(Screen.TvShowDetail.createRoute(tvShowId))
                }
            )
        }

        composable(Screen.MyList.route) {
            MobileMyListScreen(
                navController = navController,
                onMovieClick = { movieId ->
                    navController.navigate(
                        Screen.MovieDetail.createRoute(
                            movieId
                        )
                    )
                },
                onTvShowClick = { tvShowId ->
                    navController.navigate(
                        Screen.TvShowDetail.createRoute(
                            tvShowId
                        )
                    )
                },
                onCompanyClick = { id, name ->
                    navController.navigate(
                        "media_list/company/$id/${
                            Uri.encode(
                                name
                            )
                        }"
                    )
                },
                onNetworkClick = { id, name ->
                    navController.navigate(
                        "media_list/network/$id/${
                            Uri.encode(
                                name
                            )
                        }"
                    )
                },
                onCastClick = { id, name, character, profilePath, knownForDepartment ->
                    navController.navigate(
                        Screen.MobileCastDetail.createRoute(
                            id,
                            name,
                            character,
                            profilePath,
                            knownForDepartment
                        )
                    )
                }
                ,
                onNavigate = { route -> navController.navigate(route) }
            )
        }

        // See All Screen
        composable(
            route = "see_all/{category}",
            arguments = listOf(navArgument("category") { type = NavType.StringType })
        ) { backStackEntry ->
            val category = backStackEntry.arguments?.getString("category") ?: ""
            SeeAllScreen(
                category = category,
                onBackClick = { navController.popBackStack() },
                onMovieClick = { movieId ->
                    navController.navigate(
                        Screen.MovieDetail.createRoute(
                            movieId
                        )
                    )
                },
                onTvShowClick = { tvShowId ->
                    navController.navigate(
                        Screen.TvShowDetail.createRoute(
                            tvShowId
                        )
                    )
                },
                onNavigate = { route -> navController.navigate(route) }
            )
        }

        // Genres Screen
        composable(
            route = "genres/{mediaType}",
            arguments = listOf(navArgument("mediaType") { type = NavType.StringType })
        ) { backStackEntry ->
            val mediaType = backStackEntry.arguments?.getString("mediaType") ?: "movie"
            MobileGenresScreen(
                mediaType = mediaType,
                onBackClick = { navController.popBackStack() },
                onGenreClick = { genreId, genreName ->
                    navController.navigate("genre_content/$mediaType/$genreId/$genreName")
                }
                ,
                onNavigate = { route -> navController.navigate(route) }
            )
        }

        // Genre Content Screen (See All for a specific genre)
        composable(
            route = "genre_content/{mediaType}/{genreId}/{genreName}",
            arguments = listOf(
                navArgument("mediaType") { type = NavType.StringType },
                navArgument("genreId") { type = NavType.IntType },
                navArgument("genreName") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val mediaType = backStackEntry.arguments?.getString("mediaType") ?: "movie"
            val genreId = backStackEntry.arguments?.getInt("genreId") ?: 0
            val genreName = backStackEntry.arguments?.getString("genreName") ?: ""

            MobileGenreContentScreen(
                mediaType = mediaType,
                genreId = genreId,
                genreName = genreName,
                onBackClick = { navController.popBackStack() },
                onMovieClick = { movieId ->
                    navController.navigate(
                        Screen.MovieDetail.createRoute(
                            movieId
                        )
                    )
                },
                onTvShowClick = { tvShowId ->
                    navController.navigate(
                        Screen.TvShowDetail.createRoute(
                            tvShowId
                        )
                    )
                }
            )
        }

        // Movie Detail Screen
        composable(
            route = Screen.MovieDetail.route,
            arguments = listOf(navArgument("movieId") { type = NavType.IntType })
        ) { backStackEntry ->
            val movieId = backStackEntry.arguments?.getInt("movieId") ?: return@composable
            MobileMovieDetailScreen(
                movieId = movieId,
                onBackClick = { navController.popBackStack() },
                onMovieClick = { newMovieId ->
                    navController.navigate(
                        Screen.MovieDetail.createRoute(
                            newMovieId
                        )
                    )
                },
                onPlayClick = { route ->
                    navController.navigate(route)
                },
                onCastClick = { castId, castName, character, profilePath, knownForDepartment ->
                    navController.navigate(
                        "cast_detail/$castId/${Uri.encode(castName)}/${Uri.encode(character ?: "")}/${
                            Uri.encode(
                                profilePath ?: ""
                            )
                        }/${Uri.encode(knownForDepartment ?: "")}"
                    )
                },
                onNavigateToCastDetail = { route -> navController.navigate(route) },
                onCompanyClick = { id, name ->
                    navController.navigate("media_list/company/$id/${Uri.encode(name)}")
                },
                onImagesClick = { id, title ->
                    navController.navigate(Screen.MovieImages.createRoute(id, title))
                },
                onVideosClick = { id, isTv, title ->
                    navController.navigate(Screen.Videos.createRoute(id, isTv, title))
                }
            )
        }

        // TV Show Detail Screen
        composable(
            route = Screen.TvShowDetail.route,
            arguments = listOf(navArgument("tvId") { type = NavType.IntType })
        ) { backStackEntry ->
            val tvId = backStackEntry.arguments?.getInt("tvId") ?: return@composable
            MobileTvShowDetailScreen(
                tvId = tvId,
                onBackClick = { navController.popBackStack() },
                onTvShowClick = { newTvId ->
                    navController.navigate(
                        Screen.TvShowDetail.createRoute(
                            newTvId
                        )
                    )
                },
                onEpisodesClick = { id, name, totalSeasons ->
                    navController.navigate(
                        Screen.MobileSeasonEpisodes.createRoute(
                            id,
                            name,
                            totalSeasons
                        )
                    )
                },
                onPlayClick = { route ->
                    navController.navigate(route)
                },
                onCastClick = { castId, castName, character, profilePath, knownForDepartment ->
                    navController.navigate(
                        "cast_detail/$castId/${Uri.encode(castName)}/${Uri.encode(character ?: "")}/${
                            Uri.encode(
                                profilePath ?: ""
                            )
                        }/${Uri.encode(knownForDepartment ?: "")}"
                    )
                },
                onNavigateToCastDetail = { route -> navController.navigate(route) },
                onNetworkClick = { id, name ->
                    navController.navigate("media_list/network/$id/${Uri.encode(name)}")
                },
                onImagesClick = { id, title ->
                    navController.navigate(Screen.TvShowImages.createRoute(id, title))
                },
                onVideosClick = { id, isTv, title ->
                    navController.navigate(Screen.Videos.createRoute(id, isTv, title))
                }
            )
        }

        // Mobile Season Episodes Screen
        composable(
            route = Screen.MobileEpisodeOverview.route,
            arguments = listOf(
                navArgument("tvId") { type = NavType.IntType },
                navArgument("season") { type = NavType.IntType },
                navArgument("episode") { type = NavType.IntType },
                navArgument("tvShowName") { type = NavType.StringType; defaultValue = "" }
            )
        ) { backStackEntry ->
            MobileEpisodeOverviewScreen(
                tvId = backStackEntry.arguments?.getInt("tvId") ?: return@composable,
                seasonNumber = backStackEntry.arguments?.getInt("season") ?: 1,
                episodeNumber = backStackEntry.arguments?.getInt("episode") ?: 1,
                tvShowName = backStackEntry.arguments?.getString("tvShowName") ?: "",
                onBackClick = { navController.popBackStack() },
                onPlayClick = { route -> navController.navigate(route) },
                onCastClick = { cast ->
                    navController.navigate(
                        Screen.MobileCastDetail.createRoute(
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
                        Screen.MobileCastDetail.createRoute(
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
                            Screen.MobileEpisodeOverview.createRoute(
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

        // Mobile Season Episodes Screen
        composable(
            route = Screen.MobileSeasonEpisodes.route,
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
            MobileSeasonEpisodesScreen(
                tvShowId = tvId,
                tvShowName = tvShowName,
                totalSeasons = totalSeasons,
                onBackClick = { navController.popBackStack() },
                onPlayClick = { route ->
                    navController.navigate(route)
                }
            )
        }

        // Season Episodes Screen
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

        // Mobile Media List Screen (for company/network browse)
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
            MobileMediaListScreen(
                type = type,
                id = id,
                name = name,
                onBackClick = { navController.popBackStack() },
                onMovieClick = { movieId ->
                    navController.navigate(
                        Screen.MovieDetail.createRoute(
                            movieId
                        )
                    )
                },
                onTvShowClick = { tvId ->
                    navController.navigate(
                        Screen.TvShowDetail.createRoute(
                            tvId
                        )
                    )
                }
            )
        }

        // Mobile Cast Detail Screen
        composable(
            route = Screen.MobileCastDetail.route,
            arguments = listOf(
                navArgument("castId") { type = NavType.IntType },
                navArgument("castName") { type = NavType.StringType; defaultValue = "" },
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

            val castMember = com.kiduyuk.klausk.kiduyutv.data.model.CastMember(
                id = castId,
                name = android.net.Uri.decode(castName),
                character = android.net.Uri.decode(character ?: ""),
                profilePath = if (profilePath.isNullOrBlank()) null else android.net.Uri.decode(profilePath),
                knownForDepartment = android.net.Uri.decode(knownForDepartment ?: ""),
                popularity = null,
                order = null
            )

            MobileCastDetailScreen(
                castMember = castMember,
                onBackClick = { navController.popBackStack() },
                onMovieClick = { movieId ->
                    navController.navigate(
                        Screen.MovieDetail.createRoute(
                            movieId
                        )
                    )
                },
                onTvShowClick = { tvId ->
                    navController.navigate(
                        Screen.TvShowDetail.createRoute(
                            tvId
                        )
                    )
                },
                onShowImagesClick = { id, name ->
                    navController.navigate(Screen.CastImages.createRoute(id, name))
                }
            )
        }

        // Cast Detail Screen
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

            val castMember = com.kiduyuk.klausk.kiduyutv.data.model.CastMember(
                id = castId,
                name = android.net.Uri.decode(castName),
                character = android.net.Uri.decode(character ?: ""),
                profilePath = if (profilePath.isNullOrBlank()) null else android.net.Uri.decode(profilePath),
                knownForDepartment = android.net.Uri.decode(knownForDepartment ?: ""),
                popularity = null,
                order = null
            )

            CastDetailScreen(
                castMember = castMember,
                onBackClick = { navController.popBackStack() },
                onMovieClick = { movieId ->
                    navController.navigate(
                        Screen.MovieDetail.createRoute(
                            movieId
                        )
                    )
                },
                onTvShowClick = { tvId ->
                    navController.navigate(
                        Screen.TvShowDetail.createRoute(
                            tvId
                        )
                    )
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
            MobileCastImagesScreen(
                castId = castId,
                castName = android.net.Uri.decode(castName),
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
            MobileImagesScreen(
                mediaId = movieId,
                title = Uri.decode(movieTitle),
                isTv = isTvShow,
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
            MobileImagesScreen(
                mediaId = tvId,
                title = Uri.decode(tvShowName),
                isTv = true,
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
            val mediaId = backStackEntry.arguments?.getInt("mediaId") ?: 0
            val isTv = backStackEntry.arguments?.getBoolean("isTv") ?: false
            val title = Uri.decode(backStackEntry.arguments?.getString("title") ?: "")
            MobileVideosScreen(
                mediaId = mediaId,
                isTv = isTv,
                title = title,
                onBackClick = { navController.popBackStack() },
                onVideoClick = { video ->
                    val intent = Intent(navController.context, YouTubePlayerActivity::class.java).apply {
                        putExtra("VIDEO_ID", video.key)
                        putExtra("TITLE", video.name)
                    }
                    navController.context.startActivity(intent)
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
            val imageUrls = android.net.Uri.decode(imageUrlsString).split(",")

            MobileImageSliderScreen(
                initialIndex = initialIndex,
                imageUrls = imageUrls,
                onBackClick = { navController.popBackStack() }
            )
        }

        // Mobile Stream Links Screen
        composable(
            route = Screen.MobileStreamLinks.route,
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
                        ).apply {
                            if (
                                SettingsManager(navController.context)
                                    .directStreamActivityChoiceForDevice() ==
                                SettingsManager.DIRECT_STREAM_ACTIVITY_NORMAL
                            ) {
                                setClass(navController.context, DirectStreamActivity::class.java)
                            } else {
                                setClass(navController.context, MobileDirectStreamActivity::class.java)
                            }
                        },
                        launchIntent = { playerIntent ->
                            if (isDirectStreamLauncherActive.value) {
                                try {
                                    directStreamResultLauncher.launch(playerIntent)
                                } catch (_: IllegalStateException) {
                                    showStreamLinks.value = true
                                    navController.context.startActivity(playerIntent)
                                }
                            } else {
                                showStreamLinks.value = true
                                navController.context.startActivity(playerIntent)
                            }
                        }
                    )
                }
            } else MobileStreamLinksScreen(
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
                showDirectStreamPrompt = !showStreamLinks.value,
                onProviderClick = { providerUrl ->
                    val intent = Intent(navController.context, PlayerActivity::class.java).apply {
                        putExtra("TMDB_ID", tmdbId)
                        putExtra("IS_TV", isTv)
                        putExtra("SEASON_NUMBER", season ?: 0)
                        putExtra("EPISODE_NUMBER", episode ?: 0)
                        putExtra("TITLE", title)
                        putExtra("OVERVIEW", overview)
                        putExtra("POSTER_PATH", posterPath ?: "")
                        putExtra("BACKDROP_PATH", backdropPath ?: "")
                        putExtra("VOTE_AVERAGE", voteAverage)
                        putExtra("RELEASE_DATE", releaseDate ?: "")
                        putExtra("STREAM_URL", providerUrl)
                    }
                    navController.context.startActivity(intent)
                }
            )
        }

        // Stream Links Screen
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
                        ).apply {
                            if (
                                SettingsManager(navController.context)
                                    .directStreamActivityChoiceForDevice() ==
                                SettingsManager.DIRECT_STREAM_ACTIVITY_NORMAL
                            ) {
                                setClass(navController.context, DirectStreamActivity::class.java)
                            } else {
                                setClass(navController.context, MobileDirectStreamActivity::class.java)
                            }
                        },
                        launchIntent = { playerIntent ->
                            if (isDirectStreamLauncherActive.value) {
                                try {
                                    directStreamResultLauncher.launch(playerIntent)
                                } catch (_: IllegalStateException) {
                                    showStreamLinks.value = true
                                    navController.context.startActivity(playerIntent)
                                }
                            } else {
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
        }
        // The tab bar owns the system inset when it is on screen. Destinations
        // that hide it leave the banner against the gesture bar, so the banner
        // takes the inset itself there.
        BannerAdView(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF141414))
                .then(if (showTabBar) Modifier else Modifier.navigationBarsPadding())
        )
        if (showTabBar) {
            MobileBottomNavigation(navController, currentRoute)
        }
    }
}
