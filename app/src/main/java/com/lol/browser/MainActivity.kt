package com.lol.browser

import android.annotation.SuppressLint
import android.os.Bundle
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.EditText
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private lateinit var urlBar: EditText

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL

        urlBar = EditText(this)
        urlBar.hint = "Search or enter address"
        urlBar.setSingleLine(true)
        urlBar.imeOptions = android.view.inputmethod.EditorInfo.IME_ACTION_GO

        webView = WebView(this)
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.webViewClient = WebViewClient()

        urlBar.setOnEditorActionListener { _, _, _ ->
            loadInput(urlBar.text.toString())
            true
        }

        root.addView(urlBar, LinearLayout.LayoutParams(-1, -2))
        root.addView(webView, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)

        webView.loadUrl("https://www.google.com")
    }

    private
