package com.splitsafe.app

import android.annotation.SuppressLint
import android.app.Activity
import android.net.Uri
import android.os.Bundle
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient

/** Shows help pages of splitsafe.example. The pages need JavaScript, and show the version of the app. */
class HelpActivity : Activity() {
    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val page = intent.data?.takeIf { it.isHierarchical }?.getQueryParameter("page")?.takeIf(::isOurs) ?: START
        val web = WebView(this)
        web.settings.javaScriptEnabled = true
        web.settings.allowFileAccess = false
        web.addJavascriptInterface(Bridge(), "app")
        // The bridge must never meet a foreign page, also not after a tap on a link
        web.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) = !isOurs(request.url.toString())
        }
        web.loadUrl(page)
        this.web = web
        setContentView(web)
    }

    lateinit var web: WebView

    private fun isOurs(address: String): Boolean {
        val uri = Uri.parse(address)
        return uri.isHierarchical && uri.scheme == "https" && uri.encodedAuthority == "splitsafe.example" && uri.path.orEmpty().startsWith("/help/")
    }

    class Bridge {
        @JavascriptInterface fun version(): String = "1.0"
    }

    companion object { const val START = "https://splitsafe.example/help/start" }
}
