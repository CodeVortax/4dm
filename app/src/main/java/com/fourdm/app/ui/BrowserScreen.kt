package com.fourdm.app.ui

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.HitTestResult
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

private const val HOME_URL = "https://duckduckgo.com/"
private const val DESKTOP_USER_AGENT =
    "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0 Safari/537.36"

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun BrowserScreen(
    visible: Boolean,
    onDownloadRequested: (BrowserDownloadRequest) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val downloadCallback by rememberUpdatedState(onDownloadRequested)

    var addressText by rememberSaveable { mutableStateOf(HOME_URL) }
    var currentUrl by rememberSaveable { mutableStateOf(HOME_URL) }
    var progress by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(false) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }
    var desktopMode by rememberSaveable { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var menuExpanded by remember { mutableStateOf(false) }
    var longPressUrl by remember { mutableStateOf<String?>(null) }
    var addressFocused by remember { mutableStateOf(false) }

    val webView = remember {
        WebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.databaseEnabled = true
            settings.loadsImagesAutomatically = true
            settings.mediaPlaybackRequiresUserGesture = true
            settings.javaScriptCanOpenWindowsAutomatically = false
            settings.setSupportMultipleWindows(false)
            settings.useWideViewPort = true
            settings.loadWithOverviewMode = true
            settings.builtInZoomControls = true
            settings.displayZoomControls = false
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.setGeolocationEnabled(false)

            CookieManager.getInstance().apply {
                setAcceptCookie(true)
            }
            CookieManager.getInstance().setAcceptThirdPartyCookies(this)

            webViewClient = object : WebViewClient() {
                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    super.onPageStarted(view, url, favicon)
                    if (url != null) {
                        currentUrl = url
                        if (!addressFocused) addressText = url
                    }
                    isLoading = true
                    progress = 0
                    errorMessage = null
                    canGoBack = view?.canGoBack() == true
                    canGoForward = view?.canGoForward() == true
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    if (url != null) {
                        currentUrl = url
                        if (!addressFocused) addressText = url
                    }
                    isLoading = false
                    progress = 100
                    errorMessage = null
                    canGoBack = view?.canGoBack() == true
                    canGoForward = view?.canGoForward() == true
                }

                override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
                    super.doUpdateVisitedHistory(view, url, isReload)
                    canGoBack = view?.canGoBack() == true
                    canGoForward = view?.canGoForward() == true
                }

                override fun onReceivedError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    error: WebResourceError?,
                ) {
                    super.onReceivedError(view, request, error)
                    if (request?.isForMainFrame == true) {
                        isLoading = false
                        errorMessage = error?.description?.toString() ?: "Page failed to load"
                    }
                }

                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?,
                ): Boolean {
                    val url = request?.url?.toString() ?: return false
                    if (url.startsWith("http://", true) || url.startsWith("https://", true)) {
                        return false
                    }
                    if (url.startsWith("intent:", true) ||
                        url.startsWith("mailto:", true) ||
                        url.startsWith("tel:", true)
                    ) {
                        return runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                        }.isSuccess
                    }
                    return false
                }
            }

            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    super.onProgressChanged(view, newProgress)
                    progress = newProgress
                    if (newProgress in 1..99) isLoading = true
                }
            }

            setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
                if (url.startsWith("http://", true) || url.startsWith("https://", true)) {
                    val cookie = CookieManager.getInstance().getCookie(url)
                    downloadCallback(
                        BrowserDownloadRequest(
                            url = url,
                            userAgent = userAgent,
                            cookie = cookie,
                            referer = this.url,
                            contentDisposition = contentDisposition,
                            mimeType = mimeType,
                        ),
                    )
                    Toast.makeText(context, "Added to downloads", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "This link cannot be downloaded", Toast.LENGTH_SHORT).show()
                }
            }

            setOnLongClickListener {
                val result = hitTestResult
                val url = result.extra
                val downloadable = result.type == HitTestResult.SRC_ANCHOR_TYPE ||
                    result.type == HitTestResult.IMAGE_TYPE ||
                    result.type == HitTestResult.SRC_IMAGE_ANCHOR_TYPE
                if (downloadable && !url.isNullOrBlank()) {
                    longPressUrl = url
                    true
                } else {
                    false
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        if (webView.url == null) {
            webView.loadUrl(currentUrl)
        }
    }

    LaunchedEffect(desktopMode) {
        webView.settings.userAgentString = if (desktopMode) DESKTOP_USER_AGENT else null
        if (webView.url != null) {
            webView.reload()
        }
    }

    LaunchedEffect(visible) {
        if (!visible) {
            focusManager.clearFocus()
            webView.clearFocus()
        }
        webView.visibility = if (visible) View.VISIBLE else View.INVISIBLE
        if (visible) webView.onResume() else webView.onPause()
    }

    DisposableEffect(Unit) {
        onDispose {
            webView.stopLoading()
            webView.destroy()
        }
    }

    BackHandler(enabled = visible && canGoBack) {
        if (webView.canGoBack()) webView.goBack()
    }

    fun navigate(input: String) {
        val value = input.trim()
        if (value.isEmpty()) return
        val target = when {
            value.startsWith("http://", true) || value.startsWith("https://", true) -> value
            value.contains(" ") || !value.contains(".") ->
                "https://duckduckgo.com/?q=${Uri.encode(value)}"
            else -> "https://$value"
        }
        errorMessage = null
        webView.loadUrl(target)
    }

    fun openExternal(url: String) {
        if (url.isBlank()) return
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }.onFailure {
            Toast.makeText(context, "No browser available", Toast.LENGTH_SHORT).show()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .alpha(if (visible) 1f else 0f),
    ) {
        Surface(color = MaterialTheme.colorScheme.surface) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 4.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = { if (webView.canGoBack()) webView.goBack() },
                        enabled = canGoBack,
                    ) {
                        Icon(Icons.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    IconButton(
                        onClick = { if (webView.canGoForward()) webView.goForward() },
                        enabled = canGoForward,
                    ) {
                        Icon(Icons.Rounded.ArrowForward, contentDescription = "Forward")
                    }

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .onFocusChanged { addressFocused = it.isFocused },
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (currentUrl.startsWith("https://", true)) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = "Secure connection",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(15.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                            }
                            BasicTextField(
                                value = addressText,
                                onValueChange = { addressText = it },
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(vertical = 10.dp),
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurface,
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Uri,
                                    imeAction = ImeAction.Go,
                                ),
                                keyboardActions = KeyboardActions(
                                    onGo = {
                                        navigate(addressText)
                                        addressFocused = false
                                        focusManager.clearFocus()
                                    },
                                ),
                            )
                        }
                    }

                    if (isLoading) {
                        IconButton(
                            onClick = {
                                webView.stopLoading()
                                isLoading = false
                            },
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Stop")
                        }
                    } else {
                        IconButton(onClick = { webView.reload() }) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Reload")
                        }
                    }

                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = "Browser menu")
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("Home") },
                                onClick = {
                                    menuExpanded = false
                                    webView.loadUrl(HOME_URL)
                                },
                                leadingIcon = { Icon(Icons.Rounded.Home, contentDescription = null) },
                            )
                            DropdownMenuItem(
                                text = { Text(if (desktopMode) "Mobile site" else "Desktop site") },
                                onClick = {
                                    menuExpanded = false
                                    desktopMode = !desktopMode
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Open in browser") },
                                onClick = {
                                    menuExpanded = false
                                    openExternal(webView.url ?: currentUrl)
                                },
                                leadingIcon = {
                                    Icon(Icons.Rounded.OpenInNew, contentDescription = null)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Download this page") },
                                onClick = {
                                    menuExpanded = false
                                    val url = webView.url ?: currentUrl
                                    downloadCallback(
                                        BrowserDownloadRequest(
                                            url = url,
                                            userAgent = webView.settings.userAgentString,
                                            cookie = CookieManager.getInstance().getCookie(url),
                                            referer = url,
                                            contentDisposition = null,
                                            mimeType = "text/html",
                                        ),
                                    )
                                },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Download, contentDescription = null)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Clear browsing data") },
                                onClick = {
                                    menuExpanded = false
                                    CookieManager.getInstance().removeAllCookies(null)
                                    CookieManager.getInstance().flush()
                                    WebStorage.getInstance().deleteAllData()
                                    webView.clearCache(true)
                                    webView.clearHistory()
                                    canGoBack = false
                                    canGoForward = false
                                    Toast.makeText(
                                        context,
                                        "Browsing data cleared",
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.Delete,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                    )
                                },
                            )
                        }
                    }
                }

                if (isLoading) {
                    LinearProgressIndicator(
                        progress = { progress.coerceIn(0, 100) / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    )
                } else {
                    Spacer(Modifier.height(2.dp))
                }
            }
        }

        val error = errorMessage
        if (error != null) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { webView.reload() }) {
                        Text("Retry")
                    }
                }
            }
        }

        AndroidView(
            factory = { webView },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        )
    }

    val pressedUrl = longPressUrl
    if (pressedUrl != null) {
        AlertDialog(
            onDismissRequest = { longPressUrl = null },
            title = { Text("Link") },
            text = {
                Text(
                    text = pressedUrl,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        longPressUrl = null
                        downloadCallback(
                            BrowserDownloadRequest(
                                url = pressedUrl,
                                userAgent = webView.settings.userAgentString,
                                cookie = CookieManager.getInstance().getCookie(pressedUrl),
                                referer = webView.url,
                                contentDisposition = null,
                                mimeType = null,
                            ),
                        )
                        Toast.makeText(context, "Added to downloads", Toast.LENGTH_SHORT).show()
                    },
                ) {
                    Text("Download")
                }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            longPressUrl = null
                            openExternal(pressedUrl)
                        },
                    ) {
                        Text("Open")
                    }
                    TextButton(onClick = { longPressUrl = null }) {
                        Text("Cancel")
                    }
                }
            },
        )
    }
}
