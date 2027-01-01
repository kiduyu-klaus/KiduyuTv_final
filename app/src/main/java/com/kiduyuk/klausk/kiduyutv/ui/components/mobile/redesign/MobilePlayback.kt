package com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign

import android.content.Context
import android.content.Intent
import com.kiduyuk.klausk.kiduyutv.data.model.Movie
import com.kiduyuk.klausk.kiduyutv.data.model.TvShow
import com.kiduyuk.klausk.kiduyutv.ui.player.webview.PlayerActivity
import com.kiduyuk.klausk.kiduyutv.util.SettingsManager
import com.kiduyuk.klausk.kiduyutv.viewmodel.StreamLinksViewModel

/**
 * Starts playback with the default provider when one is selected, otherwise
 * hands the movie back to the caller so it can open the stream links page.
 */
internal fun launchMoviePlayback(
    context: Context,
    movie: Movie,
    onNeedsProvider: () -> Unit
) {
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
            timestamp = 0L,
            isTvDevice = false
        )
    } else {
        null
    }

    if (directUrl == null) {
        onNeedsProvider()
        return
    }

    val intent = Intent(context, PlayerActivity::class.java).apply {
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
}

internal fun Movie.asPoster(subtitle: String? = null): MobilePoster = MobilePoster(
    id = id,
    title = title ?: "",
    posterPath = posterPath,
    rating = voteAverage,
    isMovie = true,
    subtitle = subtitle
)

internal fun TvShow.asPoster(subtitle: String? = null): MobilePoster =
    MobilePoster(
        id = id,
        title = name ?: "",
        posterPath = posterPath,
        rating = voteAverage,
        isMovie = false,
        subtitle = subtitle
    )
