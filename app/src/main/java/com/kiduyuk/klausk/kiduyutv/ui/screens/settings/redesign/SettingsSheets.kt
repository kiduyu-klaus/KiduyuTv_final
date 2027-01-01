package com.kiduyuk.klausk.kiduyutv.ui.screens.settings.redesign

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.android.volley.Request
import com.android.volley.toolbox.JsonObjectRequest
import com.android.volley.toolbox.Volley
import com.google.firebase.auth.FirebaseAuth
import com.kiduyuk.klausk.kiduyutv.R
import org.json.JSONObject

/** Every sheet the settings flow can present. */
internal sealed interface SettingsSheet {
    data object TraktDisconnect : SettingsSheet
    data object SignOut : SettingsSheet
    data object DeleteAccount : SettingsSheet
    data object ClearCache : SettingsSheet
    data object ClearHistory : SettingsSheet
    data object ClearMyList : SettingsSheet
    data object ClearFavourites : SettingsSheet
    data object TvSignIn : SettingsSheet
    data object WhatsNew : SettingsSheet
    data object RestartForAds : SettingsSheet
    data class Picker(val kind: PickerKind) : SettingsSheet
}

internal enum class PickerKind { Player, Server, DirectProvider, WebProvider, Language, UpdateChannel }

// Title, note, search field, filter chips, Cancel button and paddings.
private const val PICKER_CHROME_HEIGHT_DP = 250f
private const val PICKER_LIST_MIN_DP = 160f
private const val PICKER_LIST_MAX_DP = 420f

internal class SettingsPickerOption(
    val value: String,
    val title: String,
    val subtitle: String? = null,
    val categories: List<String> = emptyList(),
    val isAggregate: Boolean = false
)

/** Confirmation sheet: red action, optional typed word before it becomes usable. */
@Composable
internal fun SettingsConfirmSheet(
    title: String,
    message: String,
    confirmLabel: String,
    confirmWord: String?,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    var typed by remember { mutableStateOf("") }
    val ready = confirmWord == null || typed.equals(confirmWord, ignoreCase = true)

    SettingsSheet(onDismiss = onDismiss) {
        SettingsSheetTitle(title)
        SettingsNote(message)
        if (confirmWord != null) {
            SettingsTextField(
                value = typed,
                onValueChange = { typed = it },
                placeholder = confirmWord,
                imeAction = ImeAction.Done
            )
            Box(modifier = Modifier.height(10.dp))
        }
        SettingsButton(
            text = confirmLabel,
            onClick = onConfirm,
            style = SettingsButtonStyle.Primary,
            enabled = ready
        )
        SettingsButton(
            text = stringResource(R.string.medialistfilters_cancel),
            onClick = onDismiss,
            style = SettingsButtonStyle.Surface
        )
    }
}

/** Searchable picker sheet used for players, servers, providers, language and channel. */
@Composable
internal fun SettingsPickerSheet(
    title: String,
    help: String?,
    options: List<SettingsPickerOption>,
    selectedValue: String,
    showFilters: Boolean,
    searchPlaceholder: String? = null,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(FILTER_ALL) }

    val filtered = options.filter { option ->
        val matchesQuery = option.title.contains(query.trim(), ignoreCase = true)
        val matchesFilter = when (filter) {
            FILTER_ALL -> true
            else -> option.isAggregate || option.categories.any { it.contains(filter, ignoreCase = true) }
        }
        matchesQuery && matchesFilter
    }

    SettingsSheet(onDismiss = onDismiss) {
        SettingsSheetTitle(title)
        if (!help.isNullOrBlank()) SettingsNote(help)
        if (options.size > 8) {
            SettingsSearchField(
                value = query,
                onValueChange = { query = it },
                placeholder = searchPlaceholder
                    ?: stringResource(R.string.settings2_picker_search, options.size),
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }
        if (showFilters) {
            SettingsChips(
                options = FILTERS,
                selected = filter,
                onSelect = { filter = it },
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }
        // The list claims what is left of the sheet, so the Cancel button below
        // stays on screen whatever the option count or the keyboard does.
        SettingsOptionList(modifier = Modifier.weight(1f, fill = false)) {
            if (filtered.isEmpty()) {
                SettingsNote(stringResource(R.string.settings2_picker_empty))
            } else {
                filtered.forEach { option ->
                    SettingsOption(
                        title = option.title,
                        subtitle = option.subtitle,
                        selected = option.value == selectedValue,
                        onClick = { onSelect(option.value) }
                    )
                }
            }
        }
        SettingsButton(
            text = stringResource(R.string.medialistfilters_cancel),
            onClick = onDismiss,
            style = SettingsButtonStyle.Surface
        )
    }
}

private const val FILTER_ALL = "All"
private val FILTERS = listOf(FILTER_ALL, "Movies", "TV", "Anime")

/** Activation-code sheet: six boxes over a transparent field, then Authorize. */
@Composable
internal fun SettingsTvSignInSheet(
    onDismiss: () -> Unit,
    onAuthorized: () -> Unit
) {
    val context = LocalContext.current
    var code by remember { mutableStateOf("") }
    var isAuthorizing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) { runCatching { focusRequester.requestFocus() } }

    SettingsSheet(onDismiss = onDismiss) {
        SettingsSheetTitle(stringResource(R.string.settings2_tv_sign_in_title))
        SettingsNote(stringResource(R.string.settings2_tv_sign_in_note))

        Box(modifier = Modifier.padding(top = 4.dp, bottom = 4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                repeat(6) { index ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(SettingsColors.Surface),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = code.getOrNull(index)?.toString() ?: "",
                            color = SettingsColors.Text,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            BasicTextField(
                value = code,
                onValueChange = { raw ->
                    code = raw.filter { it.isLetterOrDigit() }.uppercase().take(6)
                },
                singleLine = true,
                textStyle = TextStyle(color = Color.Transparent, fontSize = 1.sp),
                cursorBrush = SolidColor(Color.Transparent),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    keyboardType = KeyboardType.Ascii,
                    imeAction = ImeAction.Done
                ),
                modifier = Modifier
                    .matchParentSize()
                    .focusRequester(focusRequester)
                    .alpha(0.01f)
            )
        }

        if (error != null) {
            Text(
                text = error.orEmpty(),
                color = SettingsColors.SoftRed,
                fontSize = 13.sp,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        SettingsButton(
            text = stringResource(R.string.settings2_tv_sign_in_action),
            onClick = {
                isAuthorizing = true
                error = null
                authorizeTvCode(
                    context = context,
                    code = code,
                    onResult = { success, message ->
                        isAuthorizing = false
                        if (success) {
                            onAuthorized()
                        } else {
                            error = message
                        }
                    }
                )
            },
            style = SettingsButtonStyle.Primary,
            enabled = code.length == 6 && !isAuthorizing
        )
        SettingsButton(
            text = stringResource(R.string.medialistfilters_cancel),
            onClick = onDismiss,
            style = SettingsButtonStyle.Surface
        )
    }
}

/**
 * Authorises a television with the six-character code from its settings screen.
 * The Firebase ID token proves who the code belongs to; the cPanel endpoint links
 * the TV to that account. Request and error handling are unchanged from the
 * previous settings screen.
 */
private fun authorizeTvCode(
    context: Context,
    code: String,
    onResult: (Boolean, String) -> Unit
) {
    val user = FirebaseAuth.getInstance().currentUser
    if (user == null) {
        onResult(false, context.getString(R.string.mobilesettings_screen_you_must_be_signed_in_first))
        return
    }
    user.getIdToken(true)
        .addOnSuccessListener { result ->
            val idToken = result.token
            if (idToken == null) {
                onResult(false, context.getString(R.string.mobilesettings_screen_failed_to_get_id_token))
                return@addOnSuccessListener
            }
            val body = JSONObject().apply {
                put("code", code)
                put("idToken", idToken)
            }
            val request = JsonObjectRequest(
                Request.Method.POST,
                "https://sflatransport.com/api/connectTv",
                body,
                {
                    Toast.makeText(
                        context,
                        context.getString(R.string.mobilesettings_screen_tv_authorized_successfully),
                        Toast.LENGTH_SHORT
                    ).show()
                    onResult(true, "")
                },
                { requestError ->
                    val message = try {
                        val responseBody = String(requestError.networkResponse.data, Charsets.UTF_8)
                        JSONObject(responseBody).optString("error", "Unknown error")
                    } catch (_: Exception) {
                        requestError.message ?: "Connection failed"
                    }
                    onResult(false, message)
                }
            )
            Volley.newRequestQueue(context).add(request)
        }
        .addOnFailureListener { exception ->
            onResult(
                false,
                context.getString(R.string.id_token_error, exception.message)
            )
        }
}

/** Explains that the ads preference only takes effect after a restart. */
@Composable
internal fun SettingsRestartForAdsSheet(
    onRestart: () -> Unit,
    onLater: () -> Unit
) {
    SettingsSheet(onDismiss = onLater) {
        SettingsSheetTitle(stringResource(R.string.settings2_restart_title))
        SettingsNote(stringResource(R.string.settings2_restart_note))
        SettingsButton(
            text = stringResource(R.string.settings2_restart_action),
            onClick = onRestart,
            style = SettingsButtonStyle.Primary
        )
        SettingsButton(
            text = stringResource(R.string.settings2_later),
            onClick = onLater,
            style = SettingsButtonStyle.Surface
        )
    }
}
