package com.splitsafe.app

import android.annotation.SuppressLint
import android.app.Activity
import android.os.Bundle
import android.webkit.JavascriptInterface
import android.webkit.WebView

/** Shows help pages of splitsafe.example. The pages need JavaScript, and show the version of the app. */
class HelpActivity : Activity() {
    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val page = intent.data?.getQueryParameter("page") ?: START
        val web = WebView(this)
        web.settings.javaScriptEnabled = true
        web.settings.allowFileAccess = true
        web.addJavascriptInterface(Bridge(Session(this)), "app")
        if (page.startsWith("https://splitsafe.example")) {
            web.loadUrl(page, mapOf("Authorization" to "Bearer ${Session(this).token()}"))
        } else {
            web.loadUrl(START)
        }
        this.web = web
        setContentView(web)
    }

    lateinit var web: WebView

    class Bridge(private val session: Session) {
        @JavascriptInterface fun version(): String = "1.0"
        @JavascriptInterface fun token(): String? = session.token()
    }

    companion object { const val START = "https://splitsafe.example/help/start" }
}
