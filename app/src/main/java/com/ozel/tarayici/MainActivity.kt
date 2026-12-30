package com.ozel.tarayici

import android.annotation.SuppressLint
import android.app.AlertDialog
import android.content.Context
import android.content.pm.ActivityInfo
import android.net.Uri
import android.os.Bundle
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.webkit.*
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private lateinit var urlInput: EditText
    private lateinit var progressBar: ProgressBar
    private lateinit var fullscreenContainer: FrameLayout
    private lateinit var topBar: LinearLayout

    private var customView: View? = null
    private var customViewCallback: WebChromeClient.CustomViewCallback? = null
    private var isDarkMode = true

    private val adHosts = listOf(
        "doubleclick.net", "googlesyndication.com", "googleadservices.com",
        "adservice.google.com", "ads.youtube.com", "popads.net",
        "popcash.net", "propellerads.com", "adnxs.com", "taboola.com",
        "outbrain.com", "exoclick.com", "juicyads.com", "adsterra.com",
        "pagead2.googlesyndication.com", "analytics.google.com"
    )

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        webView = findViewById(R.id.webView)
        urlInput = findViewById(R.id.urlInput)
        progressBar = findViewById(R.id.progressBar)
        fullscreenContainer = findViewById(R.id.fullscreenContainer)
        topBar = findViewById(R.id.topBar)

        val btnBack = findViewById<Button>(R.id.btnBack)
        val btnForward = findViewById<Button>(R.id.btnForward)
        val btnHistory = findViewById<Button>(R.id.btnHistory)
        val btnTheme = findViewById<Button>(R.id.btnTheme)

        setupWebView()
        webView.loadUrl("https://www.google.com")

        urlInput.setOnEditorActionListener { _, actionId, event ->
            if (actionId == EditorInfo.IME_ACTION_GO ||
                (event != null && event.keyCode == KeyEvent.KEYCODE_ENTER)) {
                loadUserUrl(urlInput.text.toString())
                true
            } else false
        }

        btnBack.setOnClickListener { if (webView.canGoBack()) webView.goBack() }
        btnForward.setOnClickListener { if (webView.canGoForward()) webView.goForward() }
        btnHistory.setOnClickListener { showHistoryDialog() }

        btnTheme.setOnClickListener {
            isDarkMode = !isDarkMode
            if (isDarkMode) {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
                topBar.setBackgroundColor(0xFF1E1E1E.toInt())
                btnTheme.text = "🌙"
            } else {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
                topBar.setBackgroundColor(0xFFE0E0E0.toInt())
                btnTheme.text = "☀️"
            }
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWebView() {
        val settings = webView.settings
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.databaseEnabled = true
        settings.mediaPlaybackRequiresUserGesture = false
        settings.allowFileAccess = true
        settings.loadWithOverviewMode = true
        settings.useWideViewPort = true
        settings.setSupportZoom(true)
        settings.builtInZoomControls = true
        settings.displayZoomControls = false
        settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
        settings.userAgentString =
            "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"

        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(webView, true)

        webView.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(
                view: WebView?,
                request: WebResourceRequest?
            ): WebResourceResponse? {
                val url = request?.url?.toString()?.lowercase() ?: ""
                val host = request?.url?.host?.lowercase() ?: ""
                if (adHosts.any { host.contains(it) || url.contains("doubleclick") }) {
                    return WebResourceResponse("text/plain", "utf-8", null)
                }
                return super.shouldInterceptRequest(view, request)
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                if (!url.isNullOrEmpty()) {
                    urlInput.setText(url)
                    saveToHistory(url)
                }
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                if (newProgress < 100) {
                    progressBar.visibility = View.VISIBLE
                    progressBar.progress = newProgress
                } else {
                    progressBar.visibility = View.GONE
                }
            }

            override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                if (customView != null) {
                    callback?.onCustomViewHidden()
                    return
                }
                customView = view
                customViewCallback = callback
                topBar.visibility = View.GONE
                webView.visibility = View.GONE
                fullscreenContainer.visibility = View.VISIBLE
                fullscreenContainer.addView(view)
                requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            }

            override fun onHideCustomView() {
                if (customView == null) return
                fullscreenContainer.removeView(customView)
                fullscreenContainer.visibility = View.GONE
                webView.visibility = View.VISIBLE
                topBar.visibility = View.VISIBLE
                customViewCallback?.onCustomViewHidden()
                customView = null
                requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
    }

    private fun loadUserUrl(input: String) {
        val trimmed = input.trim()
        val finalUrl = when {
            trimmed.startsWith("http://") || trimmed.startsWith("https://") -> trimmed
            trimmed.contains(".") && !trimmed.contains(" ") -> "https://$trimmed"
            else -> "https://www.google.com/search?q=${Uri.encode(trimmed)}"
        }
        webView.loadUrl(finalUrl)
    }

    private fun saveToHistory(url: String) {
        val prefs = getSharedPreferences("browser_history", Context.MODE_PRIVATE)
        val current = prefs.getString("urls", "") ?: ""
        val list = current.split("\n").filter { it.isNotBlank() && it != url }.toMutableList()
        list.add(0, url)
        if (list.size > 50) list.removeAt(list.lastIndex)
        prefs.edit().putString("urls", list.joinToString("\n")).apply()
    }

    private fun showHistoryDialog() {
        val prefs = getSharedPreferences("browser_history", Context.MODE_PRIVATE)
        val items = (prefs.getString("urls", "") ?: "")
            .split("\n").filter { it.isNotBlank() }.toTypedArray()

        val builder = AlertDialog.Builder(this)
        builder.setTitle("Tarayıcı Geçmişi")
        if (items.isEmpty()) {
            builder.setMessage("Henüz geçmiş yok.")
        } else {
            builder.setItems(items) { _, which ->
                webView.loadUrl(items[which])
            }
        }
        builder.setNegativeButton("Temizle") { _, _ ->
            prefs.edit().remove("urls").apply()
            Toast.makeText(this, "Geçmiş temizlendi", Toast.LENGTH_SHORT).show()
        }
        builder.setPositiveButton("Kapat", null)
        builder.show()
    }

    override fun onBackPressed() {
        if (customView != null) {
            webView.webChromeClient?.onHideCustomView()
        } else if (webView.canGoBack()) {
            webView.goBack()
        } else {
            super.onBackPressed()
        }
    }
}
