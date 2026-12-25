package com.splitsafe.app

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Base64
import java.security.SecureRandom

/** Everything that the app sends to other parts of the device. */
class Messages(private val context: Context) {

    /** For the notification "Ben paid you back". A tap opens the app. */
    fun reminder(): PendingIntent =
        PendingIntent.getActivity(context, 1, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)

    /** Tells the widget of our own app that there are new balances. */
    fun balancesChanged() {
        context.sendBroadcast(Intent("com.splitsafe.BALANCES").setPackage(context.packageName))
    }

    /** The user shares an exported file with an app of their choice. */
    fun share(fileName: String): Intent =
        Intent(Intent.ACTION_SEND).setType("text/csv")
            .putExtra(Intent.EXTRA_STREAM, Uri.parse("content://com.splitsafe.app.exports/$fileName"))
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)

    /** Whoever has this code can join the group. */
    fun inviteCode(): String {
        val bytes = ByteArray(16).also { SecureRandom().nextBytes(it) }
        return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
    }
}
