package com.fourdm.app.ui

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebView.HitTestResult
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

internal const val BROWSER_HOME_URL = "https://duckduckgo.com/"
internal const val DESKTOP_USER_AGENT =
    "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0 Safari/537.36"

internal fun normalizeBrowserAddress(input: String): String? {
    val value = input.trim()
    if (value.isEmpty()) return null
    return when {
        value.startsWith("http://", ignoreCase = true) ||
            value.startsWith("https://", ignoreCase = true) -> value

        value.contains(" ") || !value.contains(".") ->
            "https://duckduckgo.com/?q=${Uri.encode(value)}"

        else -> "https://$value"
    }
}

@SuppressLint("SetJavaScriptEnabled")
class BrowserTab(
    val id: Long,
    context: Context,
    initialUrl: String,
    private val onDownloadRequested: (BrowserDownloadRequest) -> Unit,
) {
    var url by mutableStateOf(initialUrl)
    var title by mutableStateOf("")
    var progress by mutableIntStateOf(0)
    var isLoading by mutableStateOf(false)
    var canGoBack by mutableStateOf(false)
    var canGoForward by mutableStateOf(false)
    var errorMessage by mutableStateOf<String?>(null)
    var longPressUrl by mutableStateOf<String?>(null)

    private val appContext: Context = context.applicationContext
    private var defaultUserAgent: String = DESKTOP_USER_AGENT

    val webView: WebView = WebView(context).also { view ->
        view.layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT,
        )
        defaultUserAgent = view.settings.userAgentString ?: DESKTOP_USER_AGENT
        configure(view)
        view.loadUrl(initialUrl)
    }

    private fun configure(view: WebView) {
        view.setBackgroundColor(resolveBackgroundColor(view.context))
        view.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            loadsImagesAutomatically = true
            mediaPlaybackRequiresUserGesture = true
            javaScriptCanOpenWindowsAutomatically = false
            setSupportMultipleWindows(false)
            useWideViewPort = true
            loadWithOverviewMode = true
            builtInZoomControls = true
            displayZoomControls = false
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            allowFileAccess = false
            allowContentAccess = false
            setGeolocationEnabled(false)
        }

        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(view, true)

        view.webViewClient = object : WebViewClient() {
            override fun onPageStarted(v: WebView?, pageUrl: String?, favicon: Bitmap?) {
                super.onPageStarted(v, pageUrl, favicon)
                if (!pageUrl.isNullOrBlank()) url = pageUrl
                isLoading = true
                progress = 0
                errorMessage = null
                canGoBack = v?.canGoBack() == true
                canGoForward = v?.canGoForward() == true
            }

            override fun onPageFinished(v: WebView?, pageUrl: String?) {
                super.onPageFinished(v, pageUrl)
                if (!pageUrl.isNullOrBlank()) url = pageUrl
                isLoading = false
                progress = 100
                errorMessage = null
                if (title.isBlank()) title = v?.title.orEmpty()
                canGoBack = v?.canGoBack() == true
                canGoForward = v?.canGoForward() == true
            }

            override fun doUpdateVisitedHistory(v: WebView?, pageUrl: String?, isReload: Boolean) {
                super.doUpdateVisitedHistory(v, pageUrl, isReload)
                if (!pageUrl.isNullOrBlank() && !pageUrl.startsWith("about:", true)) {
                    url = pageUrl
                }
                canGoBack = v?.canGoBack() == true
                canGoForward = v?.canGoForward() == true
            }

            override fun onReceivedError(
                v: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?,
            ) {
                super.onReceivedError(v, request, error)
                if (request?.isForMainFrame == true) {
                    isLoading = false
                    errorMessage = error?.description?.toString() ?: "Page failed to load"
                }
            }

            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val target = request?.url?.toString() ?: return false
                if (target.startsWith("http://", ignoreCase = true) ||
                    target.startsWith("https://", ignoreCase = true)
                ) {
                    return false
                }
                if (target.startsWith("about:", ignoreCase = true) ||
                    target.startsWith("blob:", ignoreCase = true) ||
                    target.startsWith("data:", ignoreCase = true)
                ) {
                    return false
                }
                return openExternal(appContext, target)
            }
        }

        view.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(v: WebView?, newProgress: Int) {
                super.onProgressChanged(v, newProgress)
                progress = newProgress
                if (newProgress in 1..99) isLoading = true
            }

            override fun onReceivedTitle(v: WebView?, pageTitle: String?) {
                super.onReceivedTitle(v, pageTitle)
                if (!pageTitle.isNullOrBlank()) title = pageTitle
            }
        }

        view.setDownloadListener { downloadUrl, userAgent, contentDisposition, mimeType, _ ->
            if (downloadUrl.startsWith("http://", ignoreCase = true) ||
                downloadUrl.startsWith("https://", ignoreCase = true)
            ) {
                onDownloadRequested(
                    BrowserDownloadRequest(
                        url = downloadUrl,
                        userAgent = userAgent ?: view.settings.userAgentString,
                        cookie = CookieManager.getInstance().getCookie(downloadUrl),
                        referer = view.url ?: url,
                        contentDisposition = contentDisposition,
                        mimeType = mimeType,
                    ),
                )
                Toast.makeText(appContext, "Added to downloads", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(appContext, "This link cannot be downloaded", Toast.LENGTH_SHORT).show()
            }
        }

        view.setOnLongClickListener {
            val result = view.hitTestResult
            val target = result.extra
            val downloadable = result.type == HitTestResult.SRC_ANCHOR_TYPE ||
                result.type == HitTestResult.IMAGE_TYPE ||
                result.type == HitTestResult.SRC_IMAGE_ANCHOR_TYPE
            if (downloadable && !target.isNullOrBlank()) {
                longPressUrl = target
                true
            } else {
                false
            }
        }

        view.viewTreeObserver.addOnWindowFocusChangeListener { hasFocus ->
            if (hasFocus && view.isAttachedToWindow) {
                view.onResume()
                view.invalidate()
                view.requestLayout()
            }
        }
    }

    fun load(input: String) {
        val target = normalizeBrowserAddress(input) ?: return
        errorMessage = null
        webView.loadUrl(target)
    }

    fun loadUrl(url: String) {
        errorMessage = null
        webView.loadUrl(url)
    }

    fun reload() {
        webView.reload()
    }

    fun stopLoading() {
        webView.stopLoading()
        isLoading = false
    }

    fun goBack() {
        if (webView.canGoBack()) webView.goBack()
    }

    fun goForward() {
        if (webView.canGoForward()) webView.goForward()
    }

    fun setDesktopMode(enabled: Boolean) {
        val ua = if (enabled) DESKTOP_USER_AGENT else defaultUserAgent
        if (webView.settings.userAgentString != ua) {
            webView.settings.userAgentString = ua
            if (!webView.url.isNullOrBlank()) webView.reload()
        }
    }

    fun currentUserAgent(): String = webView.settings.userAgentString ?: defaultUserAgent

    fun destroy() {
        runCatching {
            webView.stopLoading()
            (webView.parent as? ViewGroup)?.removeView(webView)
            webView.removeAllViews()
            webView.destroy()
        }
    }

    private fun resolveBackgroundColor(context: Context): Int {
        val typedValue = TypedValue()
        return if (context.theme.resolveAttribute(android.R.attr.colorBackground, typedValue, true)) {
            typedValue.data
        } else {
            android.graphics.Color.WHITE
        }
    }

    companion object {
        fun openExternal(context: Context, target: String): Boolean {
            if (target.isBlank()) return false
            return runCatching {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse(target)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
                true
            }.getOrElse {
                Toast.makeText(context, "No app can open this link", Toast.LENGTH_SHORT).show()
                true
            }
        }
    }
}

class BrowserController(
    private val context: Context,
    private val onDownloadRequested: (BrowserDownloadRequest) -> Unit,
) {
    private var nextTabId = 1L
    private val appContext = context.applicationContext
    private val tabContext = context

    val tabs = mutableStateListOf<BrowserTab>()
    var activeTabId by mutableStateOf(-1L)
        private set
    var desktopMode by mutableStateOf(false)
        private set

    val activeTab: BrowserTab?
        get() = tabs.firstOrNull { it.id == activeTabId } ?: tabs.firstOrNull()

    init {
        newTab(BROWSER_HOME_URL)
    }

    fun newTab(url: String = BROWSER_HOME_URL): BrowserTab {
        if (tabs.size >= MAX_TABS) {
            Toast.makeText(appContext, "Tab limit reached", Toast.LENGTH_SHORT).show()
            return activeTab ?: createTab(url)
        }
        return createTab(url)
    }

    private fun createTab(url: String): BrowserTab {
        val tab = BrowserTab(
            id = nextTabId++,
            context = tabContext,
            initialUrl = url,
            onDownloadRequested = onDownloadRequested,
        )
        if (desktopMode) tab.setDesktopMode(true)
        tabs.add(tab)
        activeTabId = tab.id
        return tab
    }

    fun selectTab(id: Long) {
        if (tabs.any { it.id == id }) {
            activeTabId = id
        }
    }

    fun closeTab(id: Long) {
        val index = tabs.indexOfFirst { it.id == id }
        if (index < 0) return
        val closing = tabs.removeAt(index)
        if (tabs.isEmpty()) {
            createTab(BROWSER_HOME_URL)
        } else if (activeTabId == id) {
            activeTabId = tabs.getOrNull(index.coerceAtMost(tabs.lastIndex))?.id
                ?: tabs.last().id
        }
        // Let Compose detach the old AndroidView before tearing the WebView down.
        Handler(Looper.getMainLooper()).postDelayed({ closing.destroy() }, 500L)
    }

    fun toggleDesktopMode(): Boolean {
        desktopMode = !desktopMode
        tabs.forEach { it.setDesktopMode(desktopMode) }
        return desktopMode
    }

    fun clearBrowsingData() {
        runCatching {
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
            android.webkit.WebStorage.getInstance().deleteAllData()
            tabs.forEach { tab ->
                tab.webView.clearCache(true)
                tab.webView.clearHistory()
                tab.webView.clearFormData()
            }
        }
        tabs.forEach {
            it.canGoBack = false
            it.canGoForward = false
        }
    }

    fun destroy() {
        tabs.toList().forEach { it.destroy() }
        tabs.clear()
        activeTabId = -1L
    }

    companion object {
        private const val MAX_TABS = 24
    }
}
