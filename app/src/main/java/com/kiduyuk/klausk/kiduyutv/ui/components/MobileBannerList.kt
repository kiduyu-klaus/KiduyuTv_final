package com.kiduyuk.klausk.kiduyutv.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.grid.LazyGridScope

/**
 * Renders phone list content while retaining the old API used by callers.
 *
 * Banner views must not be created inside lazy content. Compose disposes and
 * recreates those items while scrolling, whereas the fallback providers own
 * shared banner state. The stable screen-level [BannerAdView] in
 * [MobileNavGraph] is now the single mobile banner host.
 *
 * [rowsPerBanner] remains part of the API for source compatibility. It is
 * validated so callers cannot silently pass an invalid layout configuration,
 * but it no longer controls ad insertion.
 */
fun <T> LazyListScope.itemsWithBannerAfterEvery(
    items: List<T>,
    rowsPerBanner: Int,
    key: ((T) -> Any)? = null,
    itemContent: @Composable (T) -> Unit
) {
    require(rowsPerBanner > 0) { "rowsPerBanner must be greater than zero" }

    items.forEach { value ->
        item(key = key?.invoke(value)) {
            itemContent(value)
        }
    }
}

/**
 * Renders grid content without creating banners in recycled grid items.
 *
 * A banner is intentionally hosted outside the lazy grid so provider-owned
 * views cannot be detached by another grid item being composed or disposed.
 * [columns] and [rowsPerBanner] are still validated for compatibility with
 * existing callers.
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

    items.forEach { value ->
        item(key = key?.invoke(value)) {
            itemContent(value)
        }
    }
}
