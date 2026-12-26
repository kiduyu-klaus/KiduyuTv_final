package com.kiduyuk.klausk.kiduyutv.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kiduyuk.klausk.kiduyutv.data.model.Movie
import com.kiduyuk.klausk.kiduyutv.data.model.TvShow
import com.kiduyuk.klausk.kiduyutv.data.repository.MyListManager
import com.kiduyuk.klausk.kiduyutv.data.repository.TmdbRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * UI state for the MediaListScreen.
 * @param isLoading Indicates if data is being fetched.
 * @param isLoadingMore Indicates if more data is being fetched (pagination).
 * @param title The title to display on the screen (e.g., Company Name).
 * @param movies List of movies, if any.
 * @param tvShows List of TV shows, if any.
 * @param currentPage The current page number.
 * @param totalPages The total number of pages available.
 * @param error Error message if fetching fails.
 * @param moviesAvailable Whether this collection can contain movies at all.
 * @param showsAvailable Whether this collection can contain TV shows at all.
 * @param showPage The current page of the TV show list.
 * @param showTotalPages The total number of TV show pages available.
 */
data class MediaListUiState(
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val title: String = "",
    val movies: List<Movie> = emptyList(),
    val tvShows: List<TvShow> = emptyList(),
    val currentPage: Int = 1,
    val totalPages: Int = 1,
    val isSaved: Boolean = false,
    val error: String? = null,
    val moviesAvailable: Boolean = true,
    val showsAvailable: Boolean = true,
    val showPage: Int = 1,
    val showTotalPages: Int = 1
)

/**
 * ViewModel for displaying a list of movies or TV shows filtered by company or network.
 */
class MediaListViewModel : ViewModel() {
    private val repository = TmdbRepository()

    private val _uiState = MutableStateFlow(MediaListUiState())
    val uiState: StateFlow<MediaListUiState> = _uiState.asStateFlow()

    private var currentCompanyId: Int = 0
    private var currentNetworkId: Int = 0
    private var collectionType: String = ""
    private var collectionId: Int = 0

    /**
     * Loads everything a company or network page can show.
     *
     * TMDB exposes no movies-by-network endpoint, so a network collection holds TV
     * shows only and reports [MediaListUiState.moviesAvailable] as false. A company
     * holds both, because discover/tv accepts the same with_companies filter.
     *
     * @param type Either "company" or "network".
     * @param id The TMDB company or network ID.
     * @param name The name to display as the title.
     */
    fun loadCollection(type: String, id: Int, name: String) {
        collectionType = type
        collectionId = id
        viewModelScope.launch {
            val isSaved = MyListManager.isInList(id, type)
            _uiState.value = MediaListUiState(
                isLoading = true,
                title = name,
                isSaved = isSaved,
                moviesAvailable = type == "company",
                showsAvailable = true
            )

            val failures = mutableListOf<String>()

            if (type == "company") {
                repository.getMoviesByCompany(id)
                    .onSuccess { response ->
                        _uiState.value = _uiState.value.copy(
                            movies = response.results,
                            currentPage = response.page,
                            totalPages = response.totalPages
                        )
                    }
                    .onFailure { failures += it.message ?: "Could not load movies" }
            }

            val showsResult = if (type == "company") {
                repository.getTvShowsByCompany(id)
            } else {
                repository.getTvShowsByNetwork(id)
            }
            showsResult
                .onSuccess { response ->
                    _uiState.value = _uiState.value.copy(
                        tvShows = response.results,
                        showPage = response.page,
                        showTotalPages = response.totalPages
                    )
                }
                .onFailure { failures += it.message ?: "Could not load series" }

            val state = _uiState.value
            val hasContent = state.movies.isNotEmpty() || state.tvShows.isNotEmpty()
            _uiState.value = state.copy(
                isLoading = false,
                error = if (hasContent) null else failures.firstOrNull()
            )
        }
    }

    /**
     * Appends the next page of every list in the current collection that still has
     * one. Both lists paginate independently, so a collection heavy on films keeps
     * loading films after its series run out.
     */
    fun loadMoreCollection() {
        if (collectionType.isEmpty()) return
        val state = _uiState.value
        if (state.isLoading || state.isLoadingMore) return
        val nextMoviePage = state.currentPage + 1
        val nextShowPage = state.showPage + 1
        val loadMovies = state.moviesAvailable && nextMoviePage <= state.totalPages
        val loadShows = state.showsAvailable && nextShowPage <= state.showTotalPages
        if (!loadMovies && !loadShows) return

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoadingMore = true)

            if (loadMovies) {
                repository.getMoviesByCompany(collectionId, nextMoviePage)
                    .onSuccess { response ->
                        _uiState.value = _uiState.value.copy(
                            movies = _uiState.value.movies + response.results,
                            currentPage = response.page,
                            totalPages = response.totalPages
                        )
                    }
            }

            if (loadShows) {
                val result = if (collectionType == "company") {
                    repository.getTvShowsByCompany(collectionId, nextShowPage)
                } else {
                    repository.getTvShowsByNetwork(collectionId, nextShowPage)
                }
                result.onSuccess { response ->
                    _uiState.value = _uiState.value.copy(
                        tvShows = _uiState.value.tvShows + response.results,
                        showPage = response.page,
                        showTotalPages = response.totalPages
                    )
                }
            }

            _uiState.value = _uiState.value.copy(isLoadingMore = false)
        }
    }

    /**
     * Loads movies for a specific production company.
     * @param companyId The TMDB company ID.
     * @param companyName The name of the company to display as title.
     */
    fun loadMoviesByCompany(companyId: Int, companyName: String) {
        currentCompanyId = companyId
        viewModelScope.launch {
            val isSaved = MyListManager.isInList(companyId, "company")
            _uiState.value = MediaListUiState(isLoading = true, title = companyName, isSaved = isSaved)
            repository.getMoviesByCompany(companyId)
                .onSuccess { response ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        movies = response.results,
                        currentPage = response.page,
                        totalPages = response.totalPages
                    )
                }
                .onFailure { error ->
                    _uiState.value = _uiState.value.copy(isLoading = false, error = error.message)
                }
        }
    }

    /**
     * Loads TV shows for a specific network.
     * @param networkId The TMDB network ID.
     * @param networkName The name of the network to display as title.
     */
    fun loadTvShowsByNetwork(networkId: Int, networkName: String) {
        currentNetworkId = networkId
        viewModelScope.launch {
            val isSaved = MyListManager.isInList(networkId, "network")
            _uiState.value = MediaListUiState(isLoading = true, title = networkName, isSaved = isSaved)
            repository.getTvShowsByNetwork(networkId)
                .onSuccess { response ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        tvShows = response.results,
                        currentPage = response.page,
                        totalPages = response.totalPages
                    )
                }
                .onFailure { error ->
                    _uiState.value = _uiState.value.copy(isLoading = false, error = error.message)
                }
        }
    }

    /**
     * Loads the next page of movies for the current company.
     */
    fun loadMoreMovies() {
        val currentState = _uiState.value
        if (currentState.isLoadingMore || currentState.currentPage >= currentState.totalPages) {
            return
        }

        viewModelScope.launch {
            _uiState.value = currentState.copy(isLoadingMore = true)
            val nextPage = currentState.currentPage + 1
            repository.getMoviesByCompany(currentCompanyId, nextPage)
                .onSuccess { response ->
                    _uiState.value = _uiState.value.copy(
                        isLoadingMore = false,
                        movies = currentState.movies + response.results,
                        currentPage = response.page,
                        totalPages = response.totalPages
                    )
                }
                .onFailure {
                    _uiState.value = _uiState.value.copy(isLoadingMore = false)
                }
        }
    }

    /**
     * Loads the next page of TV shows for the current network.
     */
    fun loadMoreTvShows() {
        val currentState = _uiState.value
        if (currentState.isLoadingMore || currentState.currentPage >= currentState.totalPages) {
            return
        }

        viewModelScope.launch {
            _uiState.value = currentState.copy(isLoadingMore = true)
            val nextPage = currentState.currentPage + 1
            repository.getTvShowsByNetwork(currentNetworkId, nextPage)
                .onSuccess { response ->
                    _uiState.value = _uiState.value.copy(
                        isLoadingMore = false,
                        tvShows = currentState.tvShows + response.results,
                        currentPage = response.page,
                        totalPages = response.totalPages
                    )
                }
                .onFailure {
                    _uiState.value = _uiState.value.copy(isLoadingMore = false)
                }
        }
    }

    /**
     * Toggles the current company or network in/out of My List.
     */
    fun toggleSave(context: Context, type: String, id: Int, name: String) {
        val isSaved = MyListManager.isInList(id, type)
        if (isSaved) {
            MyListManager.removeItem(id, type, context)
            _uiState.value = _uiState.value.copy(isSaved = false)
        } else {
            viewModelScope.launch {
                var logoPath: String? = null
                try {
                    if (type == "company") {
                        repository.getCompanyDetails(id).onSuccess { logoPath = it.logoPath }
                    } else if (type == "network") {
                        repository.getNetworkDetails(id).onSuccess { logoPath = it.logoPath }
                    }
                } catch (e: Exception) {
                    // Fallback to null if fetch fails
                }

                MyListManager.addItem(
                    MyListItem(
                        id = id,
                        title = name,
                        posterPath = logoPath,
                        type = type
                    ),
                    context
                )
                _uiState.value = _uiState.value.copy(isSaved = true)
            }
        }
    }
}
