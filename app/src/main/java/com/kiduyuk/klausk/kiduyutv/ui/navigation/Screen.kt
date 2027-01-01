package com.kiduyuk.klausk.kiduyutv.ui.navigation

sealed class Screen(val route: String) {
    object Home : Screen("home")
    object Movies : Screen("movies")
    object TvShows : Screen("tv_shows")
    object MyList : Screen("my_list")
    object LiveTv : Screen("live_tv")
    object Schedule : Screen("schedule")
    object Search : Screen("search")
    object MobileSearch : Screen("mobile_search?query={query}") {
        fun createRoute(query: String) = "mobile_search?query=${android.net.Uri.encode(query)}"
    }
    object MovieDetail : Screen("movie/{movieId}") {
        fun createRoute(movieId: Int) = "movie/$movieId"
    }
    object TvShowDetail : Screen("tv/{tvId}") {
        fun createRoute(tvId: Int) = "tv/$tvId"
    }
    object SeasonDetail : Screen("tv/{tvId}/season/{seasonNumber}") {
        fun createRoute(tvId: Int, seasonNumber: Int) = "tv/$tvId/season/$seasonNumber"
    }
    object SeasonEpisodes : Screen("season_episodes/{tvId}/{totalSeasons}?tvShowName={tvShowName}") {
        fun createRoute(tvId: Int, tvShowName: String, totalSeasons: Int): String {
            val encodedName = android.net.Uri.encode(tvShowName)
            return "season_episodes/$tvId/$totalSeasons?tvShowName=$encodedName"
        }
    }
    object EpisodeOverview : Screen("episode_overview/{tvId}/{season}/{episode}?tvShowName={tvShowName}") {
        fun createRoute(tvId: Int, season: Int, episode: Int, tvShowName: String): String {
            val encodedName = android.net.Uri.encode(tvShowName)
            return "episode_overview/$tvId/$season/$episode?tvShowName=$encodedName"
        }
    }
    object Settings : Screen("settings")
    object Licenses : Screen("licenses")
    object TraktProfile : Screen("trakt_profile")
    object MobileCastDetail : Screen("mobile_cast_detail/{castId}?castName={castName}&character={character}&profilePath={profilePath}&knownForDepartment={knownForDepartment}") {
        fun createRoute(
            castId: Int,
            castName: String,
            character: String?,
            profilePath: String?,
            knownForDepartment: String?
        ): String {
            val encodedName = android.net.Uri.encode(castName)
            val encodedChar = android.net.Uri.encode(character ?: "")
            val encodedProfile = android.net.Uri.encode(profilePath ?: "")
            val encodedKnown = android.net.Uri.encode(knownForDepartment ?: "")
            return "mobile_cast_detail/$castId?castName=$encodedName&character=$encodedChar&profilePath=$encodedProfile&knownForDepartment=$encodedKnown"
        }
    }
    object CastDetail : Screen("cast_detail/{castId}/{castName}/{character}/{profilePath}/{knownForDepartment}") {
        fun createRoute(
            castId: Int,
            castName: String,
            character: String?,
            profilePath: String?,
            knownForDepartment: String?
        ): String {
            val encodedName = android.net.Uri.encode(castName)
            val encodedChar = android.net.Uri.encode(character ?: "N/A")
            val encodedProfile = android.net.Uri.encode(profilePath ?: "null")
            val encodedKnown = android.net.Uri.encode(knownForDepartment ?: "N/A")
            return "cast_detail/$castId/$encodedName/$encodedChar/$encodedProfile/$encodedKnown"
        }
    }

    object CastImages : Screen("cast_images/{castId}/{castName}") {
        fun createRoute(castId: Int, castName: String): String {
            val encodedName = android.net.Uri.encode(castName)
            return "cast_images/$castId/$encodedName"
        }
    }

    object MovieImages : Screen("movie_images/{movieId}/{movieTitle}?isTvShow={isTvShow}&season={season}&episode={episode}") {
        fun createRoute(
            movieId: Int,
            movieTitle: String,
            isTvShow: Boolean = false,
            season: Int? = null,
            episode: Int? = null
        ): String {
            val encodedTitle = android.net.Uri.encode(movieTitle)
            return "movie_images/$movieId/$encodedTitle?isTvShow=$isTvShow&season=${season ?: 0}&episode=${episode ?: 0}"
        }
    }

    object TvShowImages : Screen("tv_show_images/{tvId}/{tvShowName}") {
        fun createRoute(tvId: Int, tvShowName: String): String {
            val encodedName = android.net.Uri.encode(tvShowName)
            return "tv_show_images/$tvId/$encodedName"
        }
    }

    object Videos : Screen("videos/{mediaId}/{isTv}?title={title}") {
        fun createRoute(mediaId: Int, isTv: Boolean, title: String): String {
            val encodedTitle = android.net.Uri.encode(title)
            return "videos/$mediaId/$isTv?title=$encodedTitle"
        }
    }

    object ImageSlider : Screen("image_slider/{initialIndex}?imageUrls={imageUrls}") {
        fun createRoute(initialIndex: Int, imageUrls: List<String>): String {
            val encodedUrls = android.net.Uri.encode(imageUrls.joinToString(","))
            return "image_slider/$initialIndex?imageUrls=$encodedUrls"
        }
    }
    object MobileStreamLinks : Screen("mobile_stream_links/{tmdbId}/{isTv}?season={season}&episode={episode}&title={title}&overview={overview}&posterPath={posterPath}&backdropPath={backdropPath}&voteAverage={voteAverage}&releaseDate={releaseDate}&timestamp={timestamp}") {
        fun createRoute(
            tmdbId: Int,
            isTv: Boolean,
            title: String,
            overview: String?,
            posterPath: String?,
            backdropPath: String?,
            voteAverage: Double?,
            releaseDate: String?,
            season: Int? = null,
            episode: Int? = null,
            timestamp: Long = 0L
        ): String {
            val encodedTitle = android.net.Uri.encode(title)
            val encodedOverview = android.net.Uri.encode(overview ?: "")
            val encodedPoster = android.net.Uri.encode(posterPath ?: "")
            val encodedBackdrop = android.net.Uri.encode(backdropPath ?: "")
            val encodedReleaseDate = android.net.Uri.encode(releaseDate ?: "")
            return "mobile_stream_links/$tmdbId/$isTv?season=${season ?: 0}&episode=${episode ?: 0}&title=$encodedTitle&overview=$encodedOverview&posterPath=$encodedPoster&backdropPath=$encodedBackdrop&voteAverage=$voteAverage&releaseDate=$encodedReleaseDate&timestamp=$timestamp"
        }
    }
    object MobileSeasonEpisodes : Screen("mobile_season_episodes/{tvId}/{totalSeasons}?tvShowName={tvShowName}") {
        fun createRoute(tvId: Int, tvShowName: String, totalSeasons: Int): String {
            val encodedName = android.net.Uri.encode(tvShowName)
            return "mobile_season_episodes/$tvId/$totalSeasons?tvShowName=$encodedName"
        }
    }
    object MobileEpisodeOverview : Screen("mobile_episode_overview/{tvId}/{season}/{episode}?tvShowName={tvShowName}") {
        fun createRoute(tvId: Int, season: Int, episode: Int, tvShowName: String): String {
            val encodedName = android.net.Uri.encode(tvShowName)
            return "mobile_episode_overview/$tvId/$season/$episode?tvShowName=$encodedName"
        }
    }
    object StreamLinks : Screen("stream_links/{tmdbId}/{isTv}?season={season}&episode={episode}&title={title}&overview={overview}&posterPath={posterPath}&backdropPath={backdropPath}&voteAverage={voteAverage}&releaseDate={releaseDate}&timestamp={timestamp}") {
        fun createRoute(
            tmdbId: Int,
            isTv: Boolean,
            title: String,
            overview: String?,
            posterPath: String?,
            backdropPath: String?,
            voteAverage: Double?,
            releaseDate: String?,
            season: Int? = null,
            episode: Int? = null,
            timestamp: Long = 0L
        ): String {
            val encodedTitle = android.net.Uri.encode(title)
            val encodedOverview = android.net.Uri.encode(overview ?: "")
            val encodedPoster = android.net.Uri.encode(posterPath ?: "")
            val encodedBackdrop = android.net.Uri.encode(backdropPath ?: "")
            val encodedReleaseDate = android.net.Uri.encode(releaseDate ?: "")
            return "stream_links/$tmdbId/$isTv?season=${season ?: 0}&episode=${episode ?: 0}&title=$encodedTitle&overview=$encodedOverview&posterPath=$encodedPoster&backdropPath=$encodedBackdrop&voteAverage=$voteAverage&releaseDate=$encodedReleaseDate&timestamp=$timestamp"
        }


    }
}
