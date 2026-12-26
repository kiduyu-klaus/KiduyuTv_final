package com.kiduyuk.klausk.kiduyutv.data.api

import com.kiduyuk.klausk.kiduyutv.data.model.CollectionDetail
import com.kiduyuk.klausk.kiduyutv.data.model.Episode
import com.kiduyuk.klausk.kiduyutv.data.model.EpisodeImagesResponse
import com.kiduyuk.klausk.kiduyutv.data.model.GenreResponse
import com.kiduyuk.klausk.kiduyutv.data.model.MovieCreditsResponse
import com.kiduyuk.klausk.kiduyutv.data.model.MovieDetail
import com.kiduyuk.klausk.kiduyutv.data.model.MovieImagesResponse
import com.kiduyuk.klausk.kiduyutv.data.model.MovieResponse
import com.kiduyuk.klausk.kiduyutv.data.model.MultiSearchResponse
import com.kiduyuk.klausk.kiduyutv.data.model.Network
import com.kiduyuk.klausk.kiduyutv.data.model.PersonDetail
import com.kiduyuk.klausk.kiduyutv.data.model.PersonImagesResponse
import com.kiduyuk.klausk.kiduyutv.data.model.PersonMovieCreditsResponse
import com.kiduyuk.klausk.kiduyutv.data.model.PersonTvCreditsResponse
import com.kiduyuk.klausk.kiduyutv.data.model.ProductionCompany
import com.kiduyuk.klausk.kiduyutv.data.model.SeasonDetail
import com.kiduyuk.klausk.kiduyutv.data.model.TvShowCreditsResponse
import com.kiduyuk.klausk.kiduyutv.data.model.TvShowDetail
import com.kiduyuk.klausk.kiduyutv.data.model.TvShowResponse
import com.kiduyuk.klausk.kiduyutv.data.model.TvShowSeasonResponse
import com.kiduyuk.klausk.kiduyutv.data.model.VideoResponse
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Interface defining the TMDB API endpoints for fetching movie and TV show data.
 * It uses Retrofit to handle network requests.
 */
interface TmdbApiService {

    companion object {
        /** Base URL for the TMDB API. */
        const val BASE_URL = "https://api.themoviedb.org/3/"
        /** Base URL for TMDB images. */
        const val IMAGE_BASE_URL = "https://image.tmdb.org/t/p/"
        /** Standard size for poster images. */
        const val POSTER_SIZE = "w500"
        /** Standard size for backdrop images. */
        const val BACKDROP_SIZE = "original"
        /** Standard size for logos. */
        const val LOGO_SIZE = "w200"
        /** Standard size for episode still images. */
        const val STILL_SIZE = "w300"
    }

    /** Fetches the list of TV shows trending today. */
    @GET("trending/tv/day")
    suspend fun getTrendingTvToday(
        @Query("page") page: Int = 1
    ): TvShowResponse

    /** Fetches the list of movies trending today. */
    @GET("trending/movie/day")
    suspend fun getTrendingMoviesToday(
        @Query("page") page: Int = 1
    ): MovieResponse

    /** Fetches the list of TV shows trending this week. */
    @GET("trending/tv/week")
    suspend fun getTrendingTvThisWeek(
        @Query("page") page: Int = 1
    ): TvShowResponse

    /** Fetches the list of movies trending this week. */
    @GET("trending/movie/week")
    suspend fun getTrendingMoviesThisWeek(
        @Query("page") page: Int = 1
    ): MovieResponse

    /** Fetches movies currently playing in theaters. */
    @GET("movie/now_playing")
    suspend fun getNowPlayingMovies(
        @Query("page") page: Int = 1
    ): MovieResponse

    /** Fetches the top-rated movies. */
    @GET("movie/top_rated")
    suspend fun getTopRatedMovies(
        @Query("page") page: Int = 1
    ): MovieResponse

    /** Fetches the top-rated TV shows. */
    @GET("tv/top_rated")
    suspend fun getTopRatedTvShows(
        @Query("page") page: Int = 1
    ): TvShowResponse

    /** Fetches movies belonging to a specific genre. */
    @GET("discover/movie")
    suspend fun getMoviesByGenre(
        @Query("with_genres") genreId: Int,
        @Query("sort_by") sortBy: String = "popularity.desc",
        @Query("page") page: Int = 1
    ): MovieResponse

    /** Fetches movies belonging to a specific production company. */
    @GET("discover/movie")
    suspend fun getMoviesByCompany(
        @Query("with_companies") companyId: Int,
        @Query("sort_by") sortBy: String = "popularity.desc",
        @Query("page") page: Int = 1
    ): MovieResponse

    /** Fetches TV shows belonging to a specific production company. */
    @GET("discover/tv")
    suspend fun getTvShowsByCompany(
        @Query("with_companies") companyId: Int,
        @Query("sort_by") sortBy: String = "popularity.desc",
        @Query("page") page: Int = 1
    ): TvShowResponse

    /** Fetches TV shows belonging to a specific network. */
    @GET("discover/tv")
    suspend fun getTvShowsByNetwork(
        @Query("with_networks") networkId: Int,
        @Query("sort_by") sortBy: String = "popularity.desc",
        @Query("page") page: Int = 1
    ): TvShowResponse

    /** Fetches TV shows belonging to a specific genre. */
    @GET("discover/tv")
    suspend fun getTvShowsByGenre(
        @Query("with_genres") genreId: Int,
        @Query("sort_by") sortBy: String = "popularity.desc",
        @Query("page") page: Int = 1
    ): TvShowResponse

    /** Fetches popular movies. */
    @GET("movie/popular")
    suspend fun getPopularMovies(
        @Query("page") page: Int = 1
    ): MovieResponse

    /** Fetches popular TV shows. */
    @GET("tv/popular")
    suspend fun getPopularTvShows(
        @Query("page") page: Int = 1
    ): TvShowResponse

    /** Fetches detailed information for a specific movie. */
    @GET("movie/{movie_id}")
    suspend fun getMovieDetail(
        @Path("movie_id") movieId: Int
    ): MovieDetail

    /** Fetches poster and backdrop images for a specific movie. */
    @GET("movie/{movie_id}/images")
    suspend fun getMovieImages(
        @Path("movie_id") movieId: Int,
        @Query("language") language: String = "en-US",
        @Query("include_image_language") includeImageLanguage: String = "en,null"
    ): MovieImagesResponse

    /** Fetches detailed information for a specific TV show. */
    @GET("tv/{tv_id}")
    suspend fun getTvShowDetail(
        @Path("tv_id") tvId: Int
    ): TvShowDetail

    /**
     * Fetches external IDs for a TV show (contains `imdb_id`).
     * Returns a simple map where `imdb_id` can be read.
     */
    @GET("tv/{tv_id}/external_ids")
    suspend fun getTvExternalIds(
        @Path("tv_id") tvId: Int
    ): Map<String, String?>

    /** Fetches poster and backdrop images for a specific TV show. */
    @GET("tv/{tv_id}/images")
    suspend fun getTvShowImages(
        @Path("tv_id") tvId: Int,
        @Query("language") language: String = "en-US",
        @Query("include_image_language") includeImageLanguage: String = "en,null"
    ): MovieImagesResponse

    /** Fetches the list of seasons for a specific TV show. */
    @GET("tv/{tv_id}/seasons")
    suspend fun getTvShowSeasons(
        @Path("tv_id") tvId: Int
    ): TvShowSeasonResponse

    /** Fetches detailed information for a specific season of a TV show. */
    @GET("tv/{tv_id}/season/{season_number}")
    suspend fun getSeasonDetail(
        @Path("tv_id") tvId: Int,
        @Path("season_number") seasonNumber: Int
    ): SeasonDetail

    /**
     * Fetches detailed information for a single episode of a TV show, including
     * its [Episode.runtime] in minutes. Used to obtain the canonical episode
     * duration before the underlying stream reports its own [durationMs].
     *
     * Endpoint: `tv/{tv_id}/season/{season_number}/episode/{episode_number}`
     */
    @GET("tv/{tv_id}/season/{season_number}/episode/{episode_number}")
    suspend fun getEpisodeDetails(
        @Path("tv_id") tvId: Int,
        @Path("season_number") seasonNumber: Int,
        @Path("episode_number") episodeNumber: Int
    ): Episode

    /** Fetches still/backdrop images for a specific TV episode. */
    @GET("tv/{tv_id}/season/{season_number}/episode/{episode_number}/images")
    suspend fun getEpisodeImages(
        @Path("tv_id") tvId: Int,
        @Path("season_number") seasonNumber: Int,
        @Path("episode_number") episodeNumber: Int,
        @Query("include_image_language") includeImageLanguage: String = "en,null"
    ): EpisodeImagesResponse

    /** Fetches the list of available movie genres. */
    @GET("genre/movie/list")
    suspend fun getMovieGenres(): GenreResponse

    /** Fetches the list of available TV show genres. */
    @GET("genre/tv/list")
    suspend fun getTvGenres(): GenreResponse

    /** Fetches details for a specific network, including its logo. */
    @GET("network/{network_id}")
    suspend fun getNetworkDetails(
        @Path("network_id") networkId: Int
    ): Network

    /** Fetches details for a specific production company, including its logo. */
    @GET("company/{company_id}")
    suspend fun getCompanyDetails(
        @Path("company_id") companyId: Int
    ): ProductionCompany

    /** Fetches videos (trailers, teasers, etc.) for a specific movie. */
    @GET("movie/{movie_id}/videos")
    suspend fun getMovieVideos(
        @Path("movie_id") movieId: Int
    ): VideoResponse

    /** Fetches videos (trailers, teasers, etc.) for a specific TV show. */
    @GET("tv/{tv_id}/videos")
    suspend fun getTvShowVideos(
        @Path("tv_id") tvId: Int
    ): VideoResponse

    /** Searches for movies matching a query string. */
    @GET("search/movie")
    suspend fun searchMovies(
        @Query("query") query: String,
        @Query("page") page: Int = 1
    ): MovieResponse

    /** Searches for TV shows matching a query string. */
    @GET("search/tv")
    suspend fun searchTvShows(
        @Query("query") query: String,
        @Query("page") Int: Int = 1
    ): TvShowResponse

    /** Searches for both movies and TV shows matching a query string. */
    @GET("search/multi")
    suspend fun searchMulti(
        @Query("query") query: String,
        @Query("page") page: Int = 1
    ): MultiSearchResponse

    /** Fetches TV shows with the "time travel" keyword (ID: 4379). */
    @GET("discover/tv")
    suspend fun getTimeTravelTvShows(
        @Query("include_adult") includeAdult: Boolean = false,
        @Query("include_null_first_air_dates") includeNullFirstAirDates: Boolean = false,
        @Query("language") language: String = "en-US",
        @Query("page") page: Int = 1,
        @Query("sort_by") sortBy: String = "popularity.desc",
        @Query("with_keywords") withKeywords: String = "4379",
        @Query("with_original_language") withOriginalLanguage: String = "en"
    ): TvShowResponse

    /** Fetches a list of recommended movies for a specific movie. */
    @GET("movie/{movie_id}/recommendations")
    suspend fun getRecommendedMovies(
        @Path("movie_id") movieId: Int,
        @Query("page") page: Int = 1
    ): MovieResponse

    /** Fetches a list of recommended TV shows for a specific TV show. */
    @GET("tv/{tv_id}/recommendations")
    suspend fun getRecommendedTvShows(
        @Path("tv_id") tvId: Int,
        @Query("page") page: Int = 1
    ): TvShowResponse

    /** Fetches detailed information for a movie collection. */
    @GET("collection/{collection_id}")
    suspend fun getCollectionDetails(
        @Path("collection_id") collectionId: Int
    ): CollectionDetail

    /** Fetches movie credits (cast and crew) for a specific movie. */
    @GET("movie/{movie_id}/credits")
    suspend fun getMovieCredits(
        @Path("movie_id") movieId: Int
    ): MovieCreditsResponse

    /** Fetches TV show credits (cast and crew) for a specific TV show. */
    @GET("tv/{tv_id}/credits")
    suspend fun getTvShowCredits(
        @Path("tv_id") tvId: Int
    ): TvShowCreditsResponse

    /** Fetches movie credits for a specific person. */
    @GET("person/{person_id}/movie_credits")
    suspend fun getPersonMovieCredits(
        @Path("person_id") personId: Int
    ): PersonMovieCreditsResponse

    /** Fetches TV show credits for a specific person. */
    @GET("person/{person_id}/tv_credits")
    suspend fun getPersonTvCredits(
        @Path("person_id") personId: Int
    ): PersonTvCreditsResponse

    /** Fetches detailed information for a specific person. */
    @GET("person/{person_id}")
    suspend fun getPersonDetails(
        @Path("person_id") personId: Int,
        @Query("language") language: String = "en-US"
    ): PersonDetail

    /** Fetches images for a specific person. */
    @GET("person/{person_id}/images")
    suspend fun getPersonImages(
        @Path("person_id") personId: Int
    ): PersonImagesResponse
}
