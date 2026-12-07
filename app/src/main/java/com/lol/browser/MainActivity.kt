package com.lol.browser

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import java.io.ByteArrayInputStream

class MainActivity : AppCompatActivity() {
    private lateinit var webView: WebView
    private lateinit var homeOverlay: LinearLayout
    private lateinit var recordingsView: ScrollView
    private lateinit var recordingsListLayout: LinearLayout
    private lateinit var searchInput: EditText
    private lateinit var progressBar: ProgressBar
    private lateinit var recordBtn: TextView

    private val googleUrl = "https://www.google.com"
    private var blockAdsEnabled = true
    private var desktopModeEnabled = false
    private var isRecording = false
    private val recordings = mutableListOf<String>()

    private val mobileUserAgent =
        "Mozilla/5.0 (Linux; Android 13; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"
    private val desktopUserAgent =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36"

    private val adDomains = listOf(
        "doubleclick.net",
        "googlesyndication.com",
        "googleadservices.com",
        "adservice.google.com",
        "ads.youtube.com",
        "pagead2.googlesyndication.com"
    )

    private val screenCaptureLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK && result.data != null) {
                val intent = Intent(this, ScreenRecordService::class.java).apply {
                    action = ScreenRecordService.ACTION_START
                    putExtra(ScreenRecordService.EXTRA_RESULT_CODE, result.resultCode)
                    putExtra(ScreenRecordService.EXTRA_DATA, result.data)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    startForegroundService(intent)
                } else {
                    startService(intent)
                }
                isRecording = true
                recordBtn.text = "Stop"
                val currentSource = if (webView.visibility == View.VISIBLE) {
                    webView.url ?: googleUrl
                } else {
                    "Home Screen"
                }
                recordings.add(0, "MP4 • $currentSource")
                refreshRecordingsList()
                Toast.makeText(this, "Screen recording started", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Permission cancelled", Toast.LENGTH_SHORT).show()
            }
        }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val bgDark = Color.parseColor("#12090D")
        val cardDark = Color.parseColor("#211218")
        val borderGold = Color.parseColor("#6E4B32")
        val accentRed = Color.parseColor("#C62828")
        val textMuted = Color.parseColor("#B8A4A8")
        val textWhite = Color.parseColor("#FFFFFF")

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bgDark)
        }

        progressBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progress = 0
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                6
            )
        }

        val contentContainer = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }

        webView = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.mediaPlaybackRequiresUserGesture = false
            settings.userAgentString = mobileUserAgent
            visibility = View.GONE
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            webViewClient = object : WebViewClient() {
                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    super.onPageStarted(view, url, favicon)
                    visibility = View.VISIBLE
                    homeOverlay.visibility = View.GONE
                    recordingsView.visibility = View.GONE
                }

                override fun shouldInterceptRequest(
                    view: WebView?,
                    request: WebResourceRequest?
                ): WebResourceResponse? {
                    if (blockAdsEnabled) {
                        val host = request?.url?.host?.lowercase() ?: ""
                        if (adDomains.any { host.contains(it) }) {
                            return WebResourceResponse(
                                "text/plain",
                                "utf-8",
                                ByteArrayInputStream(ByteArray(0))
                            )
                        }
                    }
                    return super.shouldInterceptRequest(view, request)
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
        }

        homeOverlay = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(48, 32, 48, 32)
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }

        val eyeBadge = TextView(this).apply {
            text = "◉"
            textSize = 46f
            setTextColor(accentRed)
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 20
            }
        }

        val titleText = TextView(this).apply {
            text = "Browse the web"
            textSize = 22f
            setTextColor(textWhite)
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 32
            }
        }

        val searchBoxBg = GradientDrawable().apply {
            setColor(cardDark)
            cornerRadius = 60f
            setStroke(3, borderGold)
        }

        val searchBox = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = searchBoxBg
            setPadding(36, 18, 36, 18)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 28
            }
        }

        val leftSearchIcon = TextView(this).apply {
            text = "🔍"
            textSize = 16f
            setTextColor(textMuted)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                rightMargin = 20
            }
        }

        searchInput = EditText(this).apply {
            hint = "Search or enter address"
            setHintTextColor(textMuted)
            setTextColor(textWhite)
            textSize = 16f
            background = null
            isSingleLine = true
            imeOptions = EditorInfo.IME_ACTION_GO
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            )
            setOnEditorActionListener { _, actionId, _ ->
                if (actionId == EditorInfo.IME_ACTION_GO || actionId == EditorInfo.IME_ACTION_DONE) {
                    openQueryOrUrl(text.toString())
                    true
                } else {
                    false
                }
            }
        }

        val rightSearchIcon = TextView(this).apply {
            text = "🔍"
            textSize = 16f
            setTextColor(textMuted)
            setOnClickListener { openQueryOrUrl(searchInput.text.toString()) }
        }

        searchBox.addView(leftSearchIcon)
        searchBox.addView(searchInput)
        searchBox.addView(rightSearchIcon)

        val openGoogleBtn = TextView(this).apply {
            text = "Open Google"
            textSize = 17f
            setTextColor(Color.parseColor("#E6C7B2"))
            gravity = Gravity.CENTER
            setPadding(24, 16, 24, 16)
            setOnClickListener { openUrl(googleUrl) }
        }

        homeOverlay.addView(eyeBadge)
        homeOverlay.addView(titleText)
        homeOverlay.addView(searchBox)
        homeOverlay.addView(openGoogleBtn)

        recordingsView = ScrollView(this).apply {
            setBackgroundColor(bgDark)
            setPadding(32, 32, 32, 32)
            visibility = View.GONE
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }

        recordingsListLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        recordingsView.addView(recordingsListLayout)
        refreshRecordingsList()

        contentContainer.addView(webView)
        contentContainer.addView(homeOverlay)
        contentContainer.addView(recordingsView)

        val bottomDockBg = GradientDrawable().apply {
            setColor(cardDark)
            cornerRadii = floatArrayOf(48f, 48f, 48f, 48f, 0f, 0f, 0f, 0f)
            setStroke(2, borderGold)
        }

        val bottomDock = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            background = bottomDockBg
            setPadding(16, 14, 16, 22)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        fun makeDockButton(label: String, onClick: () -> Unit): TextView {
            return TextView(this).apply {
                text = label
                textSize = 20f
                setTextColor(textWhite)
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                setOnClickListener { onClick() }
            }
        }

        val backBtn = makeDockButton("←") {
            if (recordingsView.visibility == View.VISIBLE) {
                recordingsView.visibility = View.GONE
                homeOverlay.visibility = View.VISIBLE
            } else if (webView.visibility == View.VISIBLE && webView.canGoBack()) {
                webView.goBack()
            } else {
                homeOverlay.visibility = View.VISIBLE
                webView.visibility = View.GONE
            }
        }

        val findBtn = makeDockButton("🔍") {
            recordingsView.visibility = View.GONE
            webView.visibility = View.GONE
            homeOverlay.visibility = View.VISIBLE
            searchInput.requestFocus()
        }

        val tabsBtn = makeDockButton("❐") {
            toggleDesktopMode()
        }

        recordBtn = TextView(this).apply {
            text = "Record"
            textSize = 12f
            setTextColor(textWhite)
            gravity = Gravity.CENTER or Gravity.BOTTOM
            setPadding(0, 12, 0, 4)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(accentRed)
                setStroke(5, Color.parseColor("#E57373"))
            }
            layoutParams = LinearLayout.LayoutParams(128, 128).apply {
                leftMargin = 8
                rightMargin = 8
            }
            setOnClickListener {
                if (!isRecording) {
                    val manager =
                        getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
                    screenCaptureLauncher.launch(manager.createScreenCaptureIntent())
                } else {
                    val stopIntent = Intent(this@MainActivity, ScreenRecordService::class.java).apply {
                        action = ScreenRecordService.ACTION_STOP
                    }
                    startService(stopIntent)
                    isRecording = false
                    text = "Record"
                    Toast.makeText(
                        this@MainActivity,
                        "Saved to Movies/lolbrowser",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }

        val mediaBtn = makeDockButton("▷") {
            homeOverlay.visibility = View.GONE
            webView.visibility = View.GONE
            recordingsView.visibility = View.VISIBLE
            refreshRecordingsList()
        }

        val lensBtn = makeDockButton("🛡") {
            blockAdsEnabled = !blockAdsEnabled
            val stateLabel = if (blockAdsEnabled) "Block ads: ON" else "Block ads: OFF"
            Toast.makeText(this, stateLabel, Toast.LENGTH_SHORT).show()
            if (webView.visibility == View.VISIBLE) webView.reload()
        }

        val settingsBtn = makeDockButton("↻") {
            if (webView.visibility == View.VISIBLE) {
                webView.reload()
                Toast.makeText(this, "Reloaded", Toast.LENGTH_SHORT).show()
            } else {
                openUrl(googleUrl)
            }
        }

        bottomDock.addView(backBtn)
        bottomDock.addView(findBtn)
        bottomDock.addView(tabsBtn)
        bottomDock.addView(recordBtn)
        bottomDock.addView(mediaBtn)
        bottomDock.addView(lensBtn)
        bottomDock.addView(settingsBtn)

        root.addView(progressBar)
        root.addView(contentContainer)
        root.addView(bottomDock)
        setContentView(root)
    }

    private fun toggleDesktopMode() {
        desktopModeEnabled = !desktopModeEnabled
        webView.settings.userAgentString = if (desktopModeEnabled) {
            desktopUserAgent
        } else {
            mobileUserAgent
        }
        val msg = if (desktopModeEnabled) "Desktop site: ON" else "Desktop site: OFF"
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
        if (webView.visibility == View.VISIBLE) {
            webView.reload()
        }
    }

    private fun refreshRecordingsList() {
        recordingsListLayout.removeAllViews()

        val header = TextView(this).apply {
            text = "Recordings"
            textSize = 24f
            setTextColor(Color.WHITE)
            setPadding(0, 0, 0, 12)
        }

        val subHeader = TextView(this).apply {
            text = "${recordings.size} recordings • Movies/lolbrowser"
            textSize = 13f
            setTextColor(Color.parseColor("#B8A4A8"))
            setPadding(0, 0, 0, 24)
        }

        recordingsListLayout.addView(header)
        recordingsListLayout.addView(subHeader)

        if (recordings.isEmpty()) {
            val emptyCard = TextView(this).apply {
                text = "No recordings yet. Tap Record to capture screen as MP4."
                textSize = 15f
                setTextColor(Color.parseColor("#B8A4A8"))
                setPadding(28, 28, 28, 28)
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#211218"))
                    cornerRadius = 28f
                    setStroke(2, Color.parseColor("#6E4B32"))
                }
            }
            recordingsListLayout.addView(emptyCard)
        } else {
            recordings.forEach { item ->
                val card = TextView(this).apply {
                    text = item
                    textSize = 15f
                    setTextColor(Color.WHITE)
                    setPadding(28, 24, 28, 24)
                    background = GradientDrawable().apply {
                        setColor(Color.parseColor("#211218"))
                        cornerRadius = 28f
                        setStroke(2, Color.parseColor("#6E4B32"))
                    }
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply {
                        bottomMargin = 16
                    }
                }
                recordingsListLayout.addView(card)
            }
        }
    }

    private fun openQueryOrUrl(raw: String) {
        val input = raw.trim()
        if (input.isEmpty()) return
        val looksLikeUrl = !input.contains(" ") &&
            (input.contains(".") || input.startsWith("http://") || input.startsWith("https://"))
        val target = if (looksLikeUrl) {
            if (!input.startsWith("http://") && !input.startsWith("https://")) {
                "https://$input"
            } else {
                input
            }
        } else {
            "https://www.google.com/search?q=${android.net.Uri.encode(input)}"
        }
        openUrl(target)
    }

    private fun openUrl(url: String) {
        homeOverlay.visibility = View.GONE
        recordingsView.visibility = View.GONE
        webView.visibility = View.VISIBLE
        webView.loadUrl(url)
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (recordingsView.visibility == View.VISIBLE) {
            recordingsView.visibility = View.GONE
            homeOverlay.visibility = View.VISIBLE
        } else if (webView.visibility == View.VISIBLE && webView.canGoBack()) {
            webView.goBack()
        } else if (webView.visibility == View.VISIBLE) {
            webView.visibility = View.GONE
            homeOverlay.visibility = View.VISIBLE
        } else {
            @Suppress("DEPRECATION")
            super.onBackPressed()
        }
    }
}
