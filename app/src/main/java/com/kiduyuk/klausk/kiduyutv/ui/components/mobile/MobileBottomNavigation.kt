package com.kiduyuk.klausk.kiduyutv.ui.components.mobile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileColors
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileGlyph
import com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign.MobileGlyphIcon
import com.kiduyuk.klausk.kiduyutv.ui.navigation.Screen

internal data class BottomNavItem(val route: String, val glyph: MobileGlyph, val label: String)

/** Tab bar of the redesign: soft red active state with the pill behind the icon. */
@Composable
fun MobileBottomNavigation(
    navController: NavController,
    currentRoute: String?,
    modifier: Modifier = Modifier
) {
    val items = listOf(
        BottomNavItem(Screen.Home.route, MobileGlyph.Home, "Home"),
        BottomNavItem(Screen.Movies.route, MobileGlyph.Film, "Movies"),
        BottomNavItem(Screen.LiveTv.route, MobileGlyph.Live, "Live TV"),
        BottomNavItem(Screen.TvShows.route, MobileGlyph.Tv, "TV Shows"),
        BottomNavItem(Screen.MyList.route, MobileGlyph.List, "My List")
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(MobileColors.Surface1)
            .navigationBarsPadding()
            .padding(horizontal = 4.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.Center
    ) {
        items.forEach { item ->
            val selected = currentRoute == item.route
            Column(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 96.dp)
                    .clickable {
                        navController.navigate(item.route) {
                            popUpTo(navController.graph.startDestinationId) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Box(
                    modifier = Modifier
                        .height(28.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (selected) MobileColors.NavIndicator else androidx.compose.ui.graphics.Color.Transparent)
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    MobileGlyphIcon(
                        glyph = item.glyph,
                        tint = if (selected) MobileColors.Soft else MobileColors.Muted
                    )
                }
                Text(
                    text = item.label,
                    color = if (selected) MobileColors.Soft else MobileColors.Muted,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            }
        }
    }
}
