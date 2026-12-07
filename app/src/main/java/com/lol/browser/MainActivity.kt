package com.lol.browser

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    private lateinit var webView: WebView
    private lateinit var urlBar: EditText
    private lateinit var progressBar: ProgressBar
    private val homeUrl = "https://example.com"

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(8, 8, 8, 4)
        }

        val backBtn = Button(this).apply {
            text = "←"
            minWidth = 0
            minimumWidth = 0
            setOnClickListener {
                if (webView.canGoBack()) webView.goBack()
            }
        }

        val forwardBtn = Button(this).apply {
            text = "→"
            minWidth = 0
            minimumWidth = 0
            setOnClickListener {
                if (webView.canGoForward()) webView.goForward()
            }
        }

        val refreshBtn = Button(this).apply {
            text = "↻"
            minWidth = 0
            minimumWidth = 0
            setOnClickListener { webView.reload() }
        }

        urlBar = EditText(this).apply {
            hint = "Search or enter URL"
            setText(homeUrl)
            imeOptions = EditorInfo.IME_ACTION_GO
            isSingleLine = true
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val goBtn = Button(this).apply {
            text = "GO"
            minWidth = 0
            minimumWidth = 0
            setOnClickListener { loadFromBar() }
        }

        val homeBtn = Button(this).apply {
            text = "⌂"
            minWidth = 0
            minimumWidth = 0
            setOnClickListener {
                urlBar.setText(homeUrl)
                webView.loadUrl(homeUrl)
            }
        }

        urlBar.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_GO || actionId == EditorInfo.IME_ACTION_DONE) {
                loadFromBar()
                true
            } else {
                false
            }
        }

        topBar.addView(backBtn)
        topBar.addView(forwardBtn)
        topBar.addView(refreshBtn)
        topBar.addView(urlBar)
        topBar.addView(goBtn)
        topBar.addView(homeBtn)

        progressBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progress = 0
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        webView = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.loadWithOverviewMode = true
            settings.useWideViewPort = true
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
            webViewClient = object : WebViewClient() {
                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    super.onPageStarted(view, url, favicon)
                    url?.let { urlBar.setText(it) }
                }
            }
            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    super.onProgressChanged(view, newProgress)
                    if (newProgress < 100) {
                        progressBar.visibility = View.VISIBLE
                        progressBar.progress = newProgress
                    } else {
                        progressBar.visibility = View.GONE
                    }
                }
            }
            loadUrl(homeUrl)
        }

        root.addView(topBar)
        root.addView(progressBar)
        root.addView(webView)
        setContentView(root)
    }

    private fun loadFromBar() {
        var input = urlBar.text.toString().trim()
        if (input.isEmpty()) return
        val looksLikeUrl = !input.contains(" ") && (input.contains(".") || input.startsWith("http://") || input.startsWith("https://"))
        val targetUrl = if (looksLikeUrl) {
            if (!input.startsWith("http://") && !input.startsWith("https://")) {
                "https://$input"
            } else {
                input
            }
        } else {
            "https://www.google.com/search?q=${android.net.Uri.encode(input)}"
        }
        urlBar.setText(targetUrl)
        webView.loadUrl(targetUrl)
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (webView.canGoBack()) {
            webView.goBack()
        } else {
            @Suppress("DEPRECATION")
            super.onBackPressed()
        }
    }
}
