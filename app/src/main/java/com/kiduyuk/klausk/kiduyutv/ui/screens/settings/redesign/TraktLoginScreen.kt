package com.kiduyuk.klausk.kiduyutv.ui.screens.settings.redesign

import android.content.Context
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.kiduyuk.klausk.kiduyutv.R

/** What the Trakt login page shows while the device-code flow runs. */
sealed interface TraktLoginUiState {
    data object Starting : TraktLoginUiState
    data class Waiting(val code: String, val authorizing: Boolean = false) : TraktLoginUiState
    data class Failed(val message: String) : TraktLoginUiState
}

private const val TRAKT_ACTIVATE_URL = "https://trakt.tv/activate"

/**
 * Trakt device-code sign-in. The activation code and its Copy button sit above the
 * WebView, which fills the rest of the page and loads trakt.tv/activate.
 */
@Composable
fun TraktLoginScreen(
    uiState: TraktLoginUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onCopyCode: (String) -> Unit,
    onWebViewCreated: (WebView) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SettingsColors.Background)
            .statusBarsPadding()
    ) {
        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
            SettingsHeader(
                title = stringResource(R.string.settings2_trakt_login_title),
                onBack = onBack,
                backDescription = stringResource(R.string.medialist_screen_back)
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
        ) {
            ActivationCodeBar(uiState = uiState, onCopyCode = onCopyCode)
            when (uiState) {
                is TraktLoginUiState.Failed -> FailedPanel(
                    message = uiState.message,
                    onRetry = onRetry,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
                is TraktLoginUiState.Waiting -> WebViewPanel(
                    onWebViewCreated = onWebViewCreated,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
                TraktLoginUiState.Starting -> StartingPanel(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ActivationCodeBar(
    uiState: TraktLoginUiState,
    onCopyCode: (String) -> Unit
) {
    val code = (uiState as? TraktLoginUiState.Waiting)?.code
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(SettingsColors.Card)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(
                text = stringResource(R.string.settings2_trakt_activation_code),
                color = SettingsColors.Muted,
                fontSize = 12.sp
            )
            Text(
                text = code ?: stringResource(R.string.settings2_trakt_code_placeholder),
                color = if (code != null) SettingsColors.Text else SettingsColors.Muted,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 3.sp
            )
        }
        if (code != null) {
            val authorizing = (uiState as? TraktLoginUiState.Waiting)?.authorizing == true
            if (authorizing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = SettingsColors.Red,
                    strokeWidth = 3.dp
                )
            } else {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(SettingsColors.Amber)
                        .clickableNoRipple { onCopyCode(code) }
                        .padding(horizontal = 13.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = stringResource(R.string.settings2_trakt_copy),
                        color = SettingsColors.BannerInk,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun StartingPanel(modifier: Modifier = Modifier) {
    SettingsDashedPlaceholder(modifier = modifier) {
        Text(
            text = stringResource(R.string.settings2_trakt_login_starting),
            color = SettingsColors.Muted,
            fontSize = 13.sp
        )
        CircularProgressIndicator(
            modifier = Modifier.size(28.dp),
            color = SettingsColors.Red,
            strokeWidth = 3.dp
        )
    }
}

@Composable
private fun FailedPanel(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        SettingsNote(message, center = true)
        SettingsButton(
            text = stringResource(R.string.settings2_try_again),
            onClick = onRetry,
            style = SettingsButtonStyle.Primary
        )
    }
}

@Composable
private fun WebViewPanel(onWebViewCreated: (WebView) -> Unit, modifier: Modifier = Modifier) {
    AndroidView(
        modifier = modifier,
        factory = { context -> createTraktWebView(context).also(onWebViewCreated) }
    )
}

private fun createTraktWebView(context: Context): WebView =
    WebView(context).apply {
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        webViewClient = WebViewClient()
        loadUrl(TRAKT_ACTIVATE_URL)
    }

/** Small no-ripple click helper so the pill behaves like the prototype. */
@Composable
private fun Modifier.clickableNoRipple(onClick: () -> Unit): Modifier {
    val interaction = remember { MutableInteractionSource() }
    return clickable(interactionSource = interaction, indication = null, onClick = onClick)
}
