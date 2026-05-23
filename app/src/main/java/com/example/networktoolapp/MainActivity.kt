package com.example.networktoolapp

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.MotionEvent
import android.view.View
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.widget.doOnTextChanged
import com.example.networktoolapp.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val preferences by lazy { getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }
    private var initialTouchY = 0f
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupInsets()
        setupWebView(binding.previewWebView)
        setupWebView(binding.netcardWebView)
        setupForm()
        setupActions()
        showInitialScreen()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        when {
            binding.previewWebView.canGoBack() && binding.homeContent.visibility == View.VISIBLE -> binding.previewWebView.goBack()
            binding.netcardWebView.canGoBack() && binding.homeContent.visibility == View.VISIBLE -> binding.netcardWebView.goBack()
            else -> super.onBackPressed()
        }
    }

    private fun setupInsets() {
        binding.root.setOnApplyWindowInsetsListener { view, insets ->
            val systemBars = insets.getInsets(android.view.WindowInsets.Type.systemBars())
            view.setPadding(view.paddingLeft, systemBars.top, view.paddingRight, systemBars.bottom)
            insets
        }
    }

    private fun setupForm() {
        binding.urlInput.doOnTextChanged { _, _, _, _ ->
            binding.urlInput.error = null
        }

        binding.confirmButton.setOnClickListener {
            val raw = binding.urlInput.text?.toString().orEmpty()
            val normalized = raw.toNormalizedUrl()

            if (normalized == null) {
                binding.urlInput.error = getString(R.string.invalid_url)
                return@setOnClickListener
            }

            preferences.edit().putString(KEY_URL, normalized).apply()
            showHome(normalized)
        }

    }

    private fun setupActions() {
        binding.homeRefresh.setOnChildScrollUpCallback { _, _ ->
            binding.homeContent.visibility != View.VISIBLE ||
                binding.netcardWebView.scrollY > 0 ||
                binding.previewWebView.scrollY > 0 ||
                binding.root.scrollY > 0
        }

        binding.homeRefresh.setOnRefreshListener {
            binding.netcardWebView.reload()
            binding.previewWebView.reload()
        }

        binding.speedTestButton.setOnClickListener {
            openPage(getString(R.string.speed_test), TEST_URL)
        }

        binding.trafficTestButton.setOnClickListener {
            openPage(getString(R.string.traffic_test), TRAFFIC_URL)
        }

        binding.moduleButton.setOnClickListener {
            openPage(getString(R.string.module_support), getModuleUrl())
        }
    }

    private fun showInitialScreen() {
        val savedUrl = preferences.getString(KEY_URL, null)
        if (savedUrl.isNullOrBlank()) {
            binding.loginCard.visibility = View.VISIBLE
            binding.homeContent.visibility = View.GONE
        } else {
            showHome(savedUrl)
        }
    }

    private fun showHome(url: String) {
        binding.loginCard.visibility = View.GONE
        binding.homeContent.visibility = View.VISIBLE
        loadIntoPreview(url)
        binding.netcardWebView.loadUrl(NETCARD_URL)
    }

    private fun loadIntoPreview(url: String) {
        binding.previewWebView.loadUrl(url)
    }

    private fun openPage(title: String, url: String) {
        startActivity(WebViewActivity.createIntent(this, title, url))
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

        webView.isNestedScrollingEnabled = true
        webView.overScrollMode = View.OVER_SCROLL_ALWAYS
        webView.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    initialTouchY = event.y
                    binding.homeRefresh.isEnabled = false
                    webView.parent?.requestDisallowInterceptTouchEvent(true)
                }

                MotionEvent.ACTION_MOVE -> {
                    val pullingDownAtTop = !webView.canScrollVertically(-1) && event.y > initialTouchY
                    binding.homeRefresh.isEnabled = pullingDownAtTop
                    webView.parent?.requestDisallowInterceptTouchEvent(!pullingDownAtTop)
                }

                MotionEvent.ACTION_UP,
                MotionEvent.ACTION_CANCEL -> {
                    binding.homeRefresh.isEnabled = true
                    webView.parent?.requestDisallowInterceptTouchEvent(false)
                }
            }
            false
        }

        webView.webChromeClient = WebChromeClient()
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                binding.homeRefresh.isRefreshing = false
            }

            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                return false
            }
        }
    }

    private fun getModuleUrl(): String {
        return if (Build.FINGERPRINT.contains("generic") || Build.MODEL.contains("Emulator", true)) {
            EMULATOR_MODULE_URL
        } else {
            MODULE_URL
        }
    }

    private fun String.toNormalizedUrl(): String? {
        val source = trim()
        if (source.isEmpty()) return null

        return try {
            java.net.URL(source).toString()
        } catch (_: Exception) {
            try {
                java.net.URL("https://$source").toString()
            } catch (_: Exception) {
                null
            }
        }
    }

    companion object {
        private const val PREFS_NAME = "network_tool_prefs"
        private const val KEY_URL = "saved_url"
        private const val NETCARD_URL = "https://tool.lu/netcard/"
        private const val TEST_URL = "https://test.ustc.edu.cn/"
        private const val TRAFFIC_URL = "https://net.arsn.cn/"
        private const val MODULE_URL = "http://127.0.0.1:666"
        private const val EMULATOR_MODULE_URL = "http://10.0.2.2:666"
    }
}
