package com.kiduyuk.klausk.kiduyutv.ui.components.mobile.redesign

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.kiduyuk.klausk.kiduyutv.data.api.TmdbApiService
import kotlin.math.abs

/**
 * Tokens of the phone/tablet movies redesign. Values mirror the reference
 * mock-up one to one so screens can be compared side by side with it.
 */
internal object MobileColors {
    val Background = Color(0xFF0D0D10)
    val Surface1 = Color(0xFF17171C)
    val Surface2 = Color(0xFF202027)
    val Line = Color(0xFF2A2A33)
    val Muted = Color(0xFF9B9BA7)
    val Red = Color(0xFFE50914)
    val Soft = Color(0xFFFF5A62)
    val Text = Color(0xFFF4F4F6)
    val Body = Color(0xFFC9C9D2)
    val Gold = Color(0xFFFFBD31)
    val RatingPill = Color(0xB3000000)
    val NavIndicator = Color(0x2BE50914)
    val Tint = Color(0xFF5C1A1E)
    val GlassLight = Color(0x4DFFFFFF)
    val GlassDark = Color(0x55000000)
    val PlayMark = Color(0xFF333333)
    val Tile = Color(0xFF595963)
    val RankStroke = Color(0xFF777777)
    val ProgressTrack = Color(0x33FFFFFF)
    val NavSurface = Color(0xFF1B1B23)
}

/** Icons of the mock-up, kept as the original 24x24 SVG outlines. */
internal enum class MobileGlyph(val path: String, val filled: Boolean = false) {
    Home("M3 11l9-8 9 8v10h-6v-6H9v6H3z"),
    Film("M4 4h16v16H4zM4 9h16M9 4l2 5M15 4l2 5"),
    Live("M3 7h18v13H3zM8 3l4 4 4-4M10 11l5 3-5 3z"),
    Tv("M3 4h18v13H3zM8 21h8"),
    List("M4 6h12M4 11h12M4 16h7M16 14l5 3-5 3z"),
    Back("M19 12H5M12 19l-7-7 7-7"),
    Plus("M12 5v14M5 12h14"),
    Check("M5 13l4 4L19 7"),
    Play("M7 4l13 8-13 8z", filled = true),
    InfoDisc("M12 2a10 10 0 100 20 10 10 0 000-20z", filled = true),
    InfoMark("M12 11v6M12 7v.01")
}

@Composable
internal fun MobileGlyphIcon(
    glyph: MobileGlyph,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp
) {
    Icon(
        imageVector = glyph.toImageVector(tint),
        contentDescription = null,
        tint = Color.Unspecified,
        modifier = modifier.size(size)
    )
}

private fun MobileGlyph.toImageVector(tint: Color): ImageVector =
    ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).addPath(
        pathData = addPathNodes(path),
        fill = if (filled) SolidColor(tint) else null,
        stroke = if (filled) null else SolidColor(tint),
        strokeLineWidth = 1.9f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round
    ).build()

/**
 * `linear-gradient(155deg, hsl(h 55% 38%), hsl(h + 40 45% 13%))` where `h` is
 * the sum of the title's character codes modulo 360, as the mock-up does it.
 */
internal fun posterGradient(title: String): Brush {
    val hue = (title.sumOf { it.code } % 360).toFloat()
    return Brush.linearGradient(listOf(hsl(hue, 0.55f, 0.38f), hsl(hue + 40f, 0.45f, 0.13f)))
}

/** `linear-gradient(160deg, hsl(h 45% 32%), #17171c)` used by the poster sheets. */
internal fun shotGradient(index: Int): Brush =
    Brush.linearGradient(listOf(hsl(((index * 53 + 350) % 360).toFloat(), 0.45f, 0.32f), MobileColors.Surface1))

private fun hsl(hue: Float, saturation: Float, lightness: Float): Color {
    val h = ((hue % 360f) + 360f) % 360f
    val c = (1f - abs(2f * lightness - 1f)) * saturation
    val x = c * (1f - abs((h / 60f) % 2f - 1f))
    val m = lightness - c / 2f
    val (r, g, b) = when {
        h < 60f -> Triple(c, x, 0f)
        h < 120f -> Triple(x, c, 0f)
        h < 180f -> Triple(0f, c, x)
        h < 240f -> Triple(0f, x, c)
        h < 300f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    return Color(r + m, g + m, b + m)
}

internal fun posterUrl(path: String?): String? =
    path?.let { "${TmdbApiService.IMAGE_BASE_URL}${TmdbApiService.POSTER_SIZE}$it" }

internal fun backdropUrl(path: String?): String? =
    path?.let { "${TmdbApiService.IMAGE_BASE_URL}${TmdbApiService.BACKDROP_SIZE}$it" }

/** One poster as the grid and the rails draw it: artwork, or its tinted placeholder. */
internal data class MobilePoster(
    val id: Int,
    val title: String,
    val posterPath: String?,
    val rating: Double,
    val isMovie: Boolean,
    val subtitle: String? = null,
    val backdropPath: String? = null
)

@Composable
internal fun MobileScreenHeader(
    title: String,
    onBack: (() -> Unit)? = null,
    onSettings: (() -> Unit)? = null,
    onSearch: (() -> Unit)? = null,
    background: Color = Color.Transparent,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth().background(background)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (onBack != null) {
                MobileRoundButton(MobileGlyph.Back, onBack)
            }
            Text(
                text = title,
                color = MobileColors.Text,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.4).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (onSearch != null) {
                MobileRoundButton(Icons.Outlined.Search, onSearch)
            }
            if (onSettings != null) {
                MobileRoundButton(Icons.Outlined.Settings, onSettings)
            }
        }
    }
}

/** Sticky sub-screen header: back button, title and a small subtitle. */
@Composable
internal fun MobileSubHeader(
    title: String,
    subtitle: String?,
    onBack: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        MobileRoundButton(MobileGlyph.Back, onBack)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = MobileColors.Text,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.4).sp,
                maxLines = 1
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    color = MobileColors.Muted,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** Bottom hairline that closes a sticky header block. */
@Composable
internal fun MobileHeaderDivider(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(MobileColors.Line)
    )
}

@Composable
internal fun MobileRoundButton(
    glyph: MobileGlyph,
    onClick: () -> Unit,
    tint: Color = MobileColors.Text,
    background: Color = MobileColors.Surface1
) {
    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(background)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        MobileGlyphIcon(glyph, tint)
    }
}

/** Same button carrying a Material icon, for the actions Material draws better. */
@Composable
internal fun MobileRoundButton(
    icon: ImageVector,
    onClick: () -> Unit,
    tint: Color = MobileColors.Text,
    background: Color = MobileColors.Surface1,
    iconSize: Dp = 22.dp
) {
    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(background)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
internal fun MobileSearchBar(
    value: String,
    onValueChange: (String) -> Unit,
    onSubmit: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MobileColors.Surface1)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(color = MobileColors.Text, fontSize = 14.sp),
            cursorBrush = SolidColor(MobileColors.Text),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSubmit(value.trim()) }),
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { inner ->
                if (value.isEmpty()) {
                    Text(placeholder, color = MobileColors.Muted, fontSize = 14.sp)
                }
                inner()
            }
        )
    }
}

@Composable
internal fun MobileChipRow(
    items: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.forEach { item ->
            MobileChip(text = item, selected = item == selected, onClick = { onSelect(item) })
        }
    }
}

@Composable
internal fun MobileChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .heightIn(min = 40.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(if (selected) MobileColors.Text else MobileColors.Surface2)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (selected) Color.Black else MobileColors.Text,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1
        )
    }
}

@Composable
internal fun MobileRailHeader(
    title: String,
    seeAllText: String = "",
    onSeeAll: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            color = MobileColors.Text,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            modifier = Modifier.weight(1f)
        )
        if (onSeeAll != null) {
            Box(
                modifier = Modifier
                    .heightIn(min = 36.dp)
                    .clickable(onClick = onSeeAll),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = seeAllText,
                    color = MobileColors.Soft,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

/**
 * 2:3 poster. Before the artwork arrives it is the mock-up placeholder: a
 * tinted gradient that carries the title, plus the rating pill.
 */
@Composable
internal fun MobilePosterCard(
    poster: MobilePoster,
    index: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val url = posterUrl(poster.posterPath)
    Box(
        modifier = modifier
            .aspectRatio(2f / 3f)
            .clip(RoundedCornerShape(16.dp))
            .background(posterGradient(poster.title))
            .clickable(onClick = onClick)
    ) {
        if (url != null) {
            AsyncImage(
                model = url,
                contentDescription = poster.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = poster.title,
                color = MobileColors.Text,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
            )
        }
        MobileRatingPill(
            rating = poster.rating,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(7.dp)
        )
    }
}

@Composable
private fun MobileRatingPill(rating: Double, modifier: Modifier = Modifier) {
    if (rating <= 0.0) return
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(MobileColors.RatingPill)
            .padding(horizontal = 7.dp, vertical = 1.dp)
    ) {
        Text(
            text = "★ " + String.format("%.1f", rating),
            color = MobileColors.Text,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

/** 16:9 Continue Watching card: artwork, rating and the mock-up progress bar. */
@Composable
internal fun MobileWideCard(
    poster: MobilePoster,
    progress: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val url = backdropUrl(poster.backdropPath) ?: posterUrl(poster.posterPath)
    Column(
        modifier = modifier
            .width(230.dp)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(16.dp))
                .background(posterGradient(poster.title))
        ) {
            if (url != null) {
                AsyncImage(
                    model = url,
                    contentDescription = poster.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(
                    text = poster.title,
                    color = MobileColors.Text,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp)
                )
            }
            MobileRatingPill(
                rating = poster.rating,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(7.dp)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(MobileColors.ProgressTrack)
        ) {
            if (progress > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .background(MobileColors.Red)
                )
            }
        }
    }
}

/** Network or studio tile: 348:252 slab with the logo, or the name when it has none. */
@Composable
internal fun MobileLogoTile(
    name: String,
    logoPath: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .width(126.dp)
            .aspectRatio(348f / 252f)
            .clip(RoundedCornerShape(11.dp))
            .background(MobileColors.Tile)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        val url = logoPath?.let { "${TmdbApiService.IMAGE_BASE_URL}w300$it" }
        if (url != null) {
            AsyncImage(
                model = url,
                contentDescription = name,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = name,
                color = MobileColors.Text,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Top 10 cell: outlined rank numeral tucked under the poster's left edge. */
@Composable
internal fun MobileRankedCard(
    rank: Int,
    poster: MobilePoster,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        MobilePosterCard(
            poster = poster,
            index = rank,
            onClick = onClick,
            modifier = Modifier
                .padding(start = 34.dp)
                .width(116.dp)
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(bottom = 2.dp)
        ) {
            Text(
                text = rank.toString(),
                color = MobileColors.Background,
                fontSize = 86.sp,
                fontWeight = FontWeight.Black,
                lineHeight = 69.sp
            )
            Text(
                text = rank.toString(),
                color = MobileColors.RankStroke,
                fontSize = 86.sp,
                fontWeight = FontWeight.Black,
                lineHeight = 69.sp,
                style = TextStyle(drawStyle = Stroke(width = 2f, join = StrokeJoin.Round))
            )
        }
    }
}


/** Rail cell of the home rows: 118dp wide, poster plus optional caption. */
@Composable
internal fun MobileRailPoster(
    poster: MobilePoster,
    index: Int,
    onClick: () -> Unit
) {
    Column(modifier = Modifier.width(118.dp)) {
        MobilePosterCard(
            poster = poster,
            index = index,
            onClick = onClick,
            modifier = Modifier.fillMaxWidth()
        )
        if (poster.subtitle.isNullOrBlank().not()) {
            Text(
                text = poster.subtitle.orEmpty(),
                color = MobileColors.Muted,
                fontSize = 12.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
    }
}

@Composable
internal fun MobilePrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 50.dp,
    leading: String? = null
) {
    Box(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(16.dp))
            .background(MobileColors.Red)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        ButtonLabel(text = text, leading = leading, bold = true)
    }
}

@Composable
internal fun MobileTonalButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leading: String? = null
) {
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(MobileColors.Surface2)
            .clickable(onClick = onClick)
            .padding(horizontal = 28.dp),
        contentAlignment = Alignment.Center
    ) {
        ButtonLabel(text = text, leading = leading, bold = false)
    }
}

/** Optional glyph in front of a button caption, as the mock-up draws it. */
@Composable
private fun ButtonLabel(text: String, leading: String?, bold: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (!leading.isNullOrBlank()) {
            Text(leading, color = MobileColors.Text, fontSize = 14.sp)
        }
        Text(
            text = text,
            color = MobileColors.Text,
            fontSize = 16.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold
        )
    }
}

/** One cell of the three-pill action row on the details page. */
@Composable
internal fun MobileActionTile(
    glyph: String,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MobileColors.Surface1)
            .clickable(onClick = onClick)
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(text = glyph, color = MobileColors.Soft, fontSize = 18.sp)
        Text(
            text = label,
            color = MobileColors.Text,
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun MobileTag(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(MobileColors.Surface2)
            .padding(horizontal = 14.dp, vertical = 7.dp)
    ) {
        Text(text, color = MobileColors.Text, fontSize = 14.sp)
    }
}

@Composable
internal fun MobileNote(text: String) {
    Text(
        text = text,
        color = MobileColors.Muted,
        fontSize = 14.sp,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 48.dp)
    )
}

/** Circular cast avatar with initials or the profile photo, as in the mock-up. */
@Composable
internal fun MobilePersonBubble(
    name: String,
    photoUrl: String?,
    role: String?,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(96.dp)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(76.dp)
                .clip(CircleShape)
                .background(MobileColors.Surface2),
            contentAlignment = Alignment.Center
        ) {
            if (photoUrl != null) {
                AsyncImage(
                    model = photoUrl,
                    contentDescription = name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(
                    text = initialsOf(name),
                    color = MobileColors.Text,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Text(
            text = name,
            color = MobileColors.Text,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (role.isNullOrBlank().not()) {
            Text(
                text = role.orEmpty(),
                color = MobileColors.Muted,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

internal fun initialsOf(name: String): String =
    name.split(' ')
        .filter { it.isNotBlank() }
        .take(2)
        .mapNotNull { it.firstOrNull()?.uppercaseChar() }
        .joinToString("")
        .ifBlank { "K" }

/** Poster grid is three across everywhere, tablets included. */
internal fun mobileGridColumns(screenWidthDp: Int): Int = 3

/** Scrim of the details backdrop, matching `linear-gradient(#0000 40%, var(--bg))`. */
internal fun backdropScrim(): Brush = Brush.verticalGradient(
    0.0f to Color.Transparent,
    0.4f to Color.Transparent,
    1.0f to MobileColors.Background
)

/** Horizontal row of circular people bubbles, shared by cast and crew rows. */
@Composable
internal fun <T> MobilePeopleStrip(
    people: List<T>,
    nameOf: (T) -> String,
    photoOf: (T) -> String?,
    roleOf: (T) -> String?,
    onClick: (T) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(people) { person ->
            MobilePersonBubble(
                name = nameOf(person),
                photoUrl = photoOf(person)?.let { "${TmdbApiService.IMAGE_BASE_URL}h632$it" },
                role = roleOf(person),
                onClick = { onClick(person) }
            )
        }
    }
}
