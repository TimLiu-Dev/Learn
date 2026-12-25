package com.splitsafe.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** The test team changes the server with this. */
class ServerReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        AppGraph.server = intent.getStringExtra("url") ?: return
    }
}
