package com.kiduyuk.klausk.kiduyutv.ui.components

import android.content.Context
import android.util.Log
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.edit
import com.kiduyuk.klausk.kiduyutv.R
import com.kiduyuk.klausk.kiduyutv.ui.theme.CardDark
import com.kiduyuk.klausk.kiduyutv.ui.theme.TextPrimary
import com.kiduyuk.klausk.kiduyutv.ui.theme.TextSecondary
import com.kiduyuk.klausk.kiduyutv.util.FirebaseManager
import kotlinx.coroutines.tasks.await

@Composable
fun TraktAnnouncementDialog(
    onFinished: () -> Unit = {}
) {
    val context = LocalContext.current
    val dialogPrefs = remember { context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE) }
    var dialogMessage by remember { mutableStateOf<String?>(null) }
    var showDialog by remember { mutableStateOf(false) }
    var finishedNotified by remember { mutableStateOf(false) }

    fun notifyFinished() {
        if (!finishedNotified) {
            finishedNotified = true
            onFinished()
        }
    }

    LaunchedEffect(Unit) {
        if (dialogPrefs.getBoolean("trakt_announcement_shown", false)) {
            notifyFinished()
            return@LaunchedEffect
        }

        runCatching {
            FirebaseManager.getFirebaseDatabaseInstance()
                .getReference("app_config/home_dialog/dialog_message")
                .get()
                .await()
                .getValue(String::class.java)
                ?.trim()
        }.onSuccess { message ->
            if (!message.isNullOrBlank()) {
                dialogMessage = message
                showDialog = true
            } else {
                notifyFinished()
            }
        }.onFailure { throwable ->
            Log.w("TraktAnnouncementDialog", "Failed to fetch home dialog message", throwable)
            notifyFinished()
        }
    }

    fun dismissDialog() {
        showDialog = false
        dialogPrefs.edit { putBoolean("trakt_announcement_shown", true) }
        notifyFinished()
    }

    if (showDialog && !dialogMessage.isNullOrBlank()) {
        AlertDialog(
            onDismissRequest = { dismissDialog() },
            containerColor = CardDark,
            title = {
                Text(
                    text = context.getString(R.string.traktannouncement_dialog_kiduyu_tv),
                    color = TextPrimary
                )
            },
            text = {
                Text(
                    text = dialogMessage.orEmpty(),
                    color = TextSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { dismissDialog() }
                ) {
                    Text(context.getString(R.string.phonesignin_activity_ok), color = TextSecondary)
                }
            }
        )
    }
}
