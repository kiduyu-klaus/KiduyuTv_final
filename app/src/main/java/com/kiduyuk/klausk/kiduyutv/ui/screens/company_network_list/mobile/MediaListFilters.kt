package com.kiduyuk.klausk.kiduyutv.ui.screens.company_network_list.mobile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kiduyuk.klausk.kiduyutv.R
import com.kiduyuk.klausk.kiduyutv.data.model.Movie
import com.kiduyuk.klausk.kiduyutv.data.model.TvShow
import com.kiduyuk.klausk.kiduyutv.ui.theme.PrimaryRed
import com.kiduyuk.klausk.kiduyutv.ui.theme.SurfaceDark
import com.kiduyuk.klausk.kiduyutv.ui.theme.TextPrimary
import com.kiduyuk.klausk.kiduyutv.ui.theme.TextSecondary

/**
 * One tile of a company or network collection. Films and series share the grid, so
 * they are flattened into this shape for filtering, sorting and rendering.
 */
sealed interface MediaEntry {
    val id: Int
    val title: String
    val year: Int?
    val rating: Double
    val popularity: Double
    val genreIds: List<Int>

    data class Film(val movie: Movie) : MediaEntry {
        override val id: Int get() = movie.id
        override val title: String get() = movie.title.orEmpty()
        override val year: Int? get() = movie.releaseDate.yearOrNull()
        override val rating: Double get() = movie.voteAverage
        override val popularity: Double get() = movie.popularity ?: 0.0
        override val genreIds: List<Int> get() = movie.genreIds.orEmpty()
    }

    data class Series(val tvShow: TvShow) : MediaEntry {
        override val id: Int get() = tvShow.id
        override val title: String get() = tvShow.name.orEmpty()
        override val year: Int? get() = tvShow.firstAirDate.yearOrNull()
        override val rating: Double get() = tvShow.voteAverage
        override val popularity: Double get() = tvShow.popularity ?: 0.0
        override val genreIds: List<Int> get() = tvShow.genreIds.orEmpty()
    }
}

private fun String?.yearOrNull(): Int? =
    this?.takeIf { it.length >= 4 }?.take(4)?.toIntOrNull()

/**
 * A genre offered by the filter bar.
 *
 * Movie and TV shows use different IDs for the same idea, so [aliases] carries the
 * other media type's ID and keeps one chip useful for both lists.
 */
data class MediaGenre(val id: Int, val name: String, val aliases: List<Int> = emptyList()) {
    fun matches(genreIds: List<Int>): Boolean = genreIds.any { it == id || it in aliases }
}

val MEDIA_GENRES: List<MediaGenre> = listOf(
    MediaGenre(28, "Action", listOf(10759)),
    MediaGenre(12, "Adventure", listOf(10759)),
    MediaGenre(16, "Animation"),
    MediaGenre(35, "Comedy"),
    MediaGenre(80, "Crime"),
    MediaGenre(99, "Documentary"),
    MediaGenre(18, "Drama"),
    MediaGenre(10751, "Family"),
    MediaGenre(14, "Fantasy", listOf(10765)),
    MediaGenre(36, "History"),
    MediaGenre(27, "Horror"),
    MediaGenre(10402, "Music"),
    MediaGenre(9648, "Mystery"),
    MediaGenre(10749, "Romance"),
    MediaGenre(878, "Science Fiction", listOf(10765)),
    MediaGenre(10770, "TV Movie"),
    MediaGenre(53, "Thriller"),
    MediaGenre(10752, "War", listOf(10768)),
    MediaGenre(37, "Western"),
    MediaGenre(10762, "Kids"),
    MediaGenre(10763, "News"),
    MediaGenre(10764, "Reality"),
    MediaGenre(10766, "Soap"),
    MediaGenre(10767, "Talk")
)

/** A year bucket offered by the filter bar. Open ended at either side. */
data class YearRange(val label: String, val startYear: Int? = null, val endYear: Int? = null) {
    fun contains(year: Int?): Boolean {
        if (startYear == null && endYear == null) return true
        if (year == null) return false
        if (startYear != null && year < startYear) return false
        if (endYear != null && year > endYear) return false
        return true
    }
}

val YEAR_RANGES: List<YearRange> = listOf(
    YearRange("Any year"),
    YearRange("2020 – 2029", 2020, 2029),
    YearRange("2010 – 2019", 2010, 2019),
    YearRange("2000 – 2009", 2000, 2009),
    YearRange("1990 – 1999", 1990, 1999),
    YearRange("1980 – 1989", 1980, 1989),
    YearRange("Before 1980", endYear = 1979)
)

enum class MediaSort(val label: String) {
    POPULAR("Popular"),
    TOP_RATED("Top rated"),
    NEWEST("Newest"),
    OLDEST("Oldest"),
    TITLE_A_Z("Title (A to Z)"),
    TITLE_Z_A("Title (Z to A)")
}

/**
 * Applies the search text, the media type toggles, the genre and year filters, then
 * orders the result. Filtering happens over the pages already loaded, so a filter
 * that matches little keeps pulling pages while the list is scrolled.
 */
fun filterAndSortMedia(
    movies: List<Movie>,
    tvShows: List<TvShow>,
    query: String,
    showMovies: Boolean,
    showSeries: Boolean,
    genre: MediaGenre?,
    year: YearRange,
    sort: MediaSort
): List<MediaEntry> {
    if (!showMovies && !showSeries) return emptyList()

    val term = query.trim()
    val entries = ArrayList<MediaEntry>(movies.size + tvShows.size)
    if (showMovies) movies.forEach { entries += MediaEntry.Film(it) }
    if (showSeries) tvShows.forEach { entries += MediaEntry.Series(it) }

    val filtered = entries.filter { entry ->
        (term.isEmpty() || entry.title.contains(term, ignoreCase = true)) &&
            (genre == null || genre.matches(entry.genreIds)) &&
            year.contains(entry.year)
    }

    return when (sort) {
        MediaSort.POPULAR -> filtered.sortedByDescending { it.popularity }
        MediaSort.TOP_RATED -> filtered.sortedWith(
            compareByDescending<MediaEntry> { it.rating }.thenByDescending { it.popularity }
        )
        MediaSort.NEWEST -> filtered.sortedWith(
            compareByDescending<MediaEntry> { it.year ?: Int.MIN_VALUE }
                .thenByDescending { it.popularity }
        )
        MediaSort.OLDEST -> filtered.sortedWith(
            compareBy<MediaEntry> { it.year ?: Int.MAX_VALUE }
                .thenByDescending { it.popularity }
        )
        MediaSort.TITLE_A_Z -> filtered.sortedBy { it.title.lowercase() }
        MediaSort.TITLE_Z_A -> filtered.sortedByDescending { it.title.lowercase() }
    }
}

/**
 * Horizontal strip of filter pills: the media type toggles, then the genre and year
 * menus. A toggle that is switched off removes its media type from the grid; with
 * both off the grid is empty, which the screen reports back to the user.
 */
@Composable
fun MediaFilterBar(
    moviesAvailable: Boolean,
    showsAvailable: Boolean,
    showMovies: Boolean,
    showSeries: Boolean,
    selectedGenre: MediaGenre?,
    selectedYear: YearRange,
    onToggleMovies: () -> Unit,
    onToggleSeries: () -> Unit,
    onGenreSelected: (MediaGenre?) -> Unit,
    onYearSelected: (YearRange) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (moviesAvailable) {
            item {
                FilterPill(
                    label = if (showMovies) "✓ Movies" else "Movies",
                    selected = showMovies,
                    onClick = onToggleMovies
                )
            }
        }
        if (showsAvailable) {
            item {
                FilterPill(
                    label = if (showSeries) "✓ Series" else "Series",
                    selected = showSeries,
                    onClick = onToggleSeries
                )
            }
        }
        item {
            OptionPill(
                text = selectedGenre?.name ?: "All genres",
                options = listOf<MediaGenre?>(null) + MEDIA_GENRES,
                optionLabel = { it?.name ?: "All genres" },
                isOptionSelected = { option ->
                    if (option == null) selectedGenre == null else option.id == selectedGenre?.id
                },
                onSelected = onGenreSelected
            )
        }
        item {
            OptionPill(
                text = selectedYear.label,
                options = YEAR_RANGES,
                optionLabel = { it.label },
                isOptionSelected = { it == selectedYear },
                onSelected = onYearSelected
            )
        }
    }
}

/** Modal list of sort orders, matching the ordering applied by [filterAndSortMedia]. */
@Composable
fun MediaSortDialog(
    current: MediaSort,
    onSelect: (MediaSort) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        title = { Text(text = stringResource(R.string.medialistfilters_sort_by), color = TextPrimary) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                MediaSort.values().forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelect(option)
                                onDismiss()
                            }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = option == current,
                            onClick = {
                                onSelect(option)
                                onDismiss()
                            }
                        )
                        Text(text = option.label, color = TextPrimary, fontSize = 15.sp)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.medialistfilters_cancel), color = TextSecondary)
            }
        }
    )
}

@Composable
private fun FilterPill(label: String, selected: Boolean, onClick: () -> Unit) {
    val accent = if (selected) PrimaryRed else Color(0xFF3A3A3A)
    Box(
        modifier = Modifier
            .heightIn(min = 36.dp)
            .background(color = if (selected) PrimaryRed else SurfaceDark, shape = RoundedCornerShape(50))
            .border(border = BorderStroke(1.dp, accent), shape = RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun <T> OptionPill(
    text: String,
    options: List<T>,
    optionLabel: (T) -> String,
    isOptionSelected: (T) -> Boolean,
    onSelected: (T) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        FilterPill(label = "$text ▾", selected = false, onClick = { expanded = true })
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = optionLabel(option),
                            color = if (isOptionSelected(option)) PrimaryRed else TextPrimary
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelected(option)
                    }
                )
            }
        }
    }
}
