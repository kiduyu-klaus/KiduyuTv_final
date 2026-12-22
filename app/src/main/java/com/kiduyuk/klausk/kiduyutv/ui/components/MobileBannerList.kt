package com.kiduyuk.klausk.kiduyutv.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope

/**
 * Renders phone list content and inserts a full-width banner after every
 * [rowsPerBanner] rows. The banner is a separate lazy-list item so it does not
 * affect the row content or click handling.
 */
fun <T> LazyListScope.itemsWithBannerAfterEvery(
    items: List<T>,
    rowsPerBanner: Int,
    key: ((T) -> Any)? = null,
    itemContent: @Composable (T) -> Unit
) {
    require(rowsPerBanner > 0) { "rowsPerBanner must be greater than zero" }

    items.forEachIndexed { index, value ->
        item(key = key?.invoke(value)) {
            itemContent(value)
        }
        if ((index + 1) % rowsPerBanner == 0) {
            item {
                BannerAdView(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                )
            }
        }
    }
}

/**
 * Renders grid content and inserts a full-width banner after every
 * [rowsPerBanner] grid rows.
 */
fun <T> LazyGridScope.itemsWithBannerAfterEveryGridRows(
    items: List<T>,
    columns: Int,
    rowsPerBanner: Int,
    key: ((T) -> Any)? = null,
    itemContent: @Composable (T) -> Unit
) {
    require(columns > 0) { "columns must be greater than zero" }
    require(rowsPerBanner > 0) { "rowsPerBanner must be greater than zero" }

    items.forEachIndexed { index, value ->
        item(key = key?.invoke(value)) {
            itemContent(value)
        }
        val completedRows = (index + 1) / columns
        if ((index + 1) % columns == 0 && completedRows % rowsPerBanner == 0) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                BannerAdView(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                )
            }
        }
    }
}
