package com.example.networktoolapp

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import com.example.networktoolapp.databinding.ActivityWebviewBinding

class WebViewActivity : AppCompatActivity() {

    private lateinit var binding: ActivityWebviewBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        binding = ActivityWebviewBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.root.setOnApplyWindowInsetsListener { view, insets ->
            val systemBars = insets.getInsets(android.view.WindowInsets.Type.systemBars())
            view.setPadding(view.paddingLeft, systemBars.top, view.paddingRight, systemBars.bottom)
            insets
        }

        val pageTitle = intent.getStringExtra(EXTRA_TITLE).orEmpty().ifBlank { getString(R.string.embedded_page) }
        val targetUrl = normalizeTargetUrl(intent.getStringExtra(EXTRA_URL).orEmpty())

        binding.pageTitleText.text = pageTitle
        binding.closeButton.setOnClickListener { finish() }
        setupWebView(binding.pageWebView)

        binding.pageRefresh.setOnChildScrollUpCallback { _, _ -> binding.pageWebView.scrollY > 0 }

        binding.pageRefresh.setOnRefreshListener {
            binding.pageWebView.reload()
        }

        binding.pageWebView.loadUrl(targetUrl)
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (binding.pageWebView.canGoBack()) {
            binding.pageWebView.goBack()
        } else {
            super.onBackPressed()
        }
    }

    private fun setupWebView(webView: WebView) {
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = true
            allowContentAccess = true
            loadsImagesAutomatically = true
            useWideViewPort = true
            loadWithOverviewMode = true
            builtInZoomControls = true
            displayZoomControls = false
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            mediaPlaybackRequiresUserGesture = false
        }

        webView.webChromeClient = WebChromeClient()
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                binding.pageRefresh.isRefreshing = false
            }
        }
    }

    private fun normalizeTargetUrl(value: String): String {
        return if ((Build.FINGERPRINT.contains("generic") || Build.MODEL.contains("Emulator", true)) && value == MODULE_URL) {
            EMULATOR_MODULE_URL
        } else {
            value
        }
    }

    companion object {
        private const val EXTRA_TITLE = "extra_title"
        private const val EXTRA_URL = "extra_url"
        private const val MODULE_URL = "http://127.0.0.1:666"
        private const val EMULATOR_MODULE_URL = "http://10.0.2.2:666"

        fun createIntent(context: Context, title: String, url: String): Intent {
            return Intent(context, WebViewActivity::class.java).apply {
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_URL, url)
            }
        }

        fun createWidgetConsoleIntent(context: Context): Intent {
            return createIntent(context, context.getString(R.string.widget_open_console), ClncWidgetProvider.widgetWebUiUrl())
        }
    }
}
