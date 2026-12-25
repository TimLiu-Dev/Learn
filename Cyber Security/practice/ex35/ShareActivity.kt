package com.splitsafe.app

// Interview A, part 2. 10 minutes. The manifest says: android:exported="true",
// with an intent filter for https://splitsafe.example/open, without android:autoVerify.
class ShareActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val page = intent.data?.getQueryParameter("page") ?: "https://splitsafe.example/start"

        val web = WebView(this)
        web.settings.javaScriptEnabled = true
        web.addJavascriptInterface(Bridge(this), "app")
        if (page.startsWith("https://splitsafe.example")) {
            web.loadUrl(page, mapOf("Authorization" to "Bearer " + Session.token(this)))
        }
        setContentView(web)
    }
}

class Bridge(private val context: Context) {
    @JavascriptInterface fun token(): String = Session.token(context)
    @JavascriptInterface fun version(): String = BuildConfig.VERSION_NAME
}
