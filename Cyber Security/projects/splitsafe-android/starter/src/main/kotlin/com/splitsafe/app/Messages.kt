package com.splitsafe.app

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import java.util.Random

/** Everything that the app sends to other parts of the device. */
class Messages(private val context: Context) {

    /** For the notification "Ben paid you back". A tap opens the app. */
    fun reminder(): PendingIntent =
        PendingIntent.getActivity(context, 1, Intent(context, MainActivity::class.java), PendingIntent.FLAG_MUTABLE)

    /** Tells the widget of our own app that there are new balances. */
    fun balancesChanged() {
        context.sendBroadcast(Intent("com.splitsafe.BALANCES").putExtra("token", Session(context).token()))
    }

    /** The user shares an exported file with an app of their choice. */
    fun share(fileName: String): Intent =
        Intent(Intent.ACTION_SEND).setType("text/csv")
            .putExtra(Intent.EXTRA_STREAM, Uri.parse("content://com.splitsafe.app.exports/$fileName"))

    /** Whoever has this code can join the group. */
    fun inviteCode(): String = Random(System.currentTimeMillis()).nextInt(1_000_000).toString()
}
