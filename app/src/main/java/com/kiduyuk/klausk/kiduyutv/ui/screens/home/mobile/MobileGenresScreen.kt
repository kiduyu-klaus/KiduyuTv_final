package com.kiduyuk.klausk.kiduyutv.ui.screens.home.mobile

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kiduyuk.klausk.kiduyutv.R
import com.kiduyuk.klausk.kiduyutv.data.model.Genre
import com.kiduyuk.klausk.kiduyutv.data.repository.TmdbRepository
import com.kiduyuk.klausk.kiduyutv.ui.components.LottieLoadingView
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileColors
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileScreenHeader
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileSearchBar
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.rememberPhoneInterstitialBackClick
import com.kiduyuk.klausk.kiduyutv.ui.navigation.Screen

@Composable
fun MobileGenresScreen(
    mediaType: String,
    onBackClick: () -> Unit,
    onNavigate: (String) -> Unit,
    onGenreClick: (Int, String) -> Unit
) {
    val repository = remember { TmdbRepository() }
    val handleBackClick = rememberPhoneInterstitialBackClick(onBackClick)

    var genres by remember(mediaType) { mutableStateOf<List<Genre>>(emptyList()) }
    var isLoading by remember(mediaType) { mutableStateOf(true) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    BackHandler(onBack = handleBackClick)

    LaunchedEffect(mediaType) {
        isLoading = true
        val result = if (mediaType == "movie") {
            repository.getMovieGenres()
        } else {
            repository.getTvGenres()
        }
        genres = result.getOrNull().orEmpty()
        isLoading = false
    }

    val title = if (mediaType == "movie") {
        stringResource(R.string.movies2_movie_genres)
    } else {
        stringResource(R.string.movies2_tv_genres)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MobileColors.Background)
    ) {
        MobileScreenHeader(
            title = title,
            onBack = handleBackClick,
            onSettings = { onNavigate(Screen.Settings.route) }
        )
        MobileSearchBar(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            onSubmit = {
                if (searchQuery.isNotBlank()) onNavigate(Screen.MobileSearch.createRoute(searchQuery))
            },
            placeholder = stringResource(R.string.movies2_search_movies),
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
        )

        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                LottieLoadingView(size = 150.dp)
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                items(genres) { genre ->
                    MobileGenreTile(
                        genre = genre,
                        onClick = { onGenreClick(genre.id, Uri.encode(genre.name)) }
                    )
                }
            }
        }
    }
}

/** Genre tile of the mock-up: 76dp, 18dp corners, gradient with a hairline border. */
@Composable
fun MobileGenreTile(
    genre: Genre,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(76.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.linearGradient(listOf(MobileColors.Surface2, MobileColors.Surface1)))
            .border(1.dp, MobileColors.Line, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = genre.name,
            color = MobileColors.Text,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
    }
}
