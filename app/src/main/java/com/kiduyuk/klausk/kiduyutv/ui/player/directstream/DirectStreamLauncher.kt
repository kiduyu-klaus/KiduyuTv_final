package com.kiduyuk.klausk.kiduyutv.ui.player.directstream

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent

/** Launches native direct playback without monetization or gating side effects. */
object DirectStreamLauncher {
    fun launch(
        context: Context,
        intent: Intent,
        launchIntent: ((Intent) -> Unit)? = null,
        onLaunched: () -> Unit = {}
    ) {
        val activity = context.findActivity()
        if (launchIntent != null) launchIntent(intent)
        else if (activity != null && !activity.isFinishing && !activity.isDestroyed) activity.startActivity(intent)
        else {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.applicationContext.startActivity(intent)
        }
        onLaunched()
    }

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}
