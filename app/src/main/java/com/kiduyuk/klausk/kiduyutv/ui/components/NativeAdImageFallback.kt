package com.kiduyuk.klausk.kiduyutv.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import com.kiduyuk.klausk.kiduyutv.R

private const val NATIVE_AD_FALLBACK_URL = "https://kiduyutv.s.gy/link"

@Composable
fun NativeAdImageFallback(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val shape = RoundedCornerShape(12.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 160.dp, max = 260.dp)
            .padding(vertical = 4.dp)
            .clip(shape)
            .background(Color(0xFF101820))
            .clickable {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse(NATIVE_AD_FALLBACK_URL))
                )
            }
            .focusable()
            .semantics { role = Role.Button }
    ) {
        Image(
            painter = painterResource(R.drawable.native_ad_fallback),
            contentDescription = stringResource(R.string.nativeadimagefallback_advertisement_open_kiduyutv_download_page),
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
