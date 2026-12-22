package com.fourdm.app.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.view.ViewGroup
import android.webkit.CookieManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Tab
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.fourdm.app.data.Bookmark
import com.fourdm.app.data.BrowserQuickAction
import com.fourdm.app.data.HistoryEntry

@Composable
fun BrowserScreen(
    controller: BrowserController,
    visible: Boolean,
    quickAction: BrowserQuickAction,
    bookmarks: List<Bookmark>,
    history: List<HistoryEntry>,
    onToggleBookmark: (String, String) -> Unit,
    onRecordVisit: (String, String) -> Unit,
    onRemoveHistory: (String) -> Unit,
    onClearHistory: () -> Unit,
    onQuickActionChange: (BrowserQuickAction) -> Unit,
    onDownloadRequested: (BrowserDownloadRequest) -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val activeTab = controller.activeTab ?: return

    var addressText by rememberSaveable { mutableStateOf(activeTab.url) }
    var addressFocused by remember { mutableStateOf(false) }
    var menuExpanded by remember { mutableStateOf(false) }
    var showTabsSheet by remember { mutableStateOf(false) }
    var showBookmarksSheet by remember { mutableStateOf(false) }
    var showHistorySheet by remember { mutableStateOf(false) }
    var showSavedPagesSheet by remember { mutableStateOf(false) }
    var showShortcutDialog by remember { mutableStateOf(false) }
    var savedPages by remember { mutableStateOf<List<SavedPage>>(emptyList()) }
    var grabberItems by remember { mutableStateOf<List<GrabbedItem>?>(null) }
    var savingPage by remember { mutableStateOf(false) }
    var grabbing by remember { mutableStateOf(false) }

    val isBookmarked = bookmarks.any { it.url == activeTab.url }
    val hasOverlay = showTabsSheet || showBookmarksSheet || showHistorySheet ||
        showSavedPagesSheet || showShortcutDialog || grabberItems != null ||
        activeTab.longPressUrl != null

    LaunchedEffect(activeTab.id) {
        focusManager.clearFocus()
        addressFocused = false
        addressText = activeTab.url
    }

    LaunchedEffect(activeTab.url) {
        if (!addressFocused) addressText = activeTab.url
    }

    LaunchedEffect(activeTab.url, activeTab.title) {
        val url = activeTab.url
        val title = activeTab.title
        if (title.isNotBlank() &&
            (url.startsWith("http://", ignoreCase = true) ||
                url.startsWith("https://", ignoreCase = true))
        ) {
            onRecordVisit(url, title)
        }
    }

    DisposableEffect(visible, activeTab.id) {
        if (visible) {
            activeTab.webView.onResume()
            activeTab.webView.requestLayout()
            activeTab.webView.invalidate()
        }
        onDispose {
            activeTab.webView.onPause()
        }
    }

    LaunchedEffect(visible) {
        if (!visible) {
            focusManager.clearFocus()
            addressFocused = false
            menuExpanded = false
        }
    }

    fun navigate() {
        activeTab.load(addressText)
        focusManager.clearFocus()
        addressFocused = false
    }

    fun saveCurrentPage() {
        if (savingPage) return
        savingPage = true
        PageArchiveSaver.save(
            context = context,
            webView = activeTab.webView,
            title = activeTab.title.ifBlank { activeTab.url },
        ) { result ->
            savingPage = false
            result.fold(
                onSuccess = {
                    savedPages = PageArchiveSaver.list(context)
                    Toast.makeText(context, "Saved page as MHTML", Toast.LENGTH_SHORT).show()
                },
                onFailure = { error ->
                    Toast.makeText(
                        context,
                        error.message ?: "Could not save page",
                        Toast.LENGTH_LONG,
                    ).show()
                },
            )
        }
    }

    fun runGrabber() {
        if (grabbing) return
        grabbing = true
        activeTab.webView.evaluateJavascript(GRABBER_JS) { raw ->
            grabbing = false
            val items = parseGrabberResult(raw)
            if (items.isEmpty()) {
                Toast.makeText(context, "No links or media found on this page", Toast.LENGTH_SHORT).show()
            } else {
                grabberItems = items
            }
        }
    }

    fun toggleBookmark() {
        onToggleBookmark(activeTab.url, activeTab.title.ifBlank { activeTab.url })
        Toast.makeText(
            context,
            if (isBookmarked) "Bookmark removed" else "Page bookmarked",
            Toast.LENGTH_SHORT,
        ).show()
    }

    BackHandler(enabled = visible && !hasOverlay && (activeTab.canGoBack || addressFocused)) {
        if (addressFocused) {
            focusManager.clearFocus()
            addressFocused = false
        } else if (activeTab.canGoBack) {
            activeTab.goBack()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface),
    ) {
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 2.dp, end = 2.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { activeTab.goBack() }, enabled = activeTab.canGoBack) {
                        Icon(Icons.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    IconButton(onClick = { activeTab.goForward() }, enabled = activeTab.canGoForward) {
                        Icon(Icons.Rounded.ArrowForward, contentDescription = "Forward")
                    }

                    val addressColor by animateColorAsState(
                        targetValue = if (addressFocused) {
                            MaterialTheme.colorScheme.surfaceContainerHighest
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        label = "addressBarColor",
                    )
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(22.dp),
                        color = addressColor,
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 12.dp, end = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (activeTab.url.startsWith("https://", ignoreCase = true)) {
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
                                    .padding(vertical = 10.dp)
                                    .onFocusChanged { addressFocused = it.isFocused },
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
                                    onGo = { navigate() },
                                ),
                            )
                            IconButton(
                                onClick = {
                                    if (activeTab.isLoading) activeTab.stopLoading() else activeTab.reload()
                                },
                                modifier = Modifier.size(36.dp),
                            ) {
                                Icon(
                                    imageVector = if (activeTab.isLoading) {
                                        Icons.Rounded.Close
                                    } else {
                                        Icons.Rounded.Refresh
                                    },
                                    contentDescription = if (activeTab.isLoading) "Stop" else "Reload",
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }

                    Box {
                        QuickActionButton(
                            action = quickAction,
                            tabCount = controller.tabs.size,
                            isBookmarked = isBookmarked,
                            onClick = {
                                when (quickAction) {
                                    BrowserQuickAction.TABS -> showTabsSheet = true
                                    BrowserQuickAction.BOOKMARK -> toggleBookmark()
                                    BrowserQuickAction.MORE -> menuExpanded = true
                                    BrowserQuickAction.DOWNLOADS -> onOpenDownloads()
                                }
                            },
                        )
                        if (quickAction == BrowserQuickAction.MORE) {
                            BrowserOverflowMenu(
                                expanded = menuExpanded,
                                onDismiss = { menuExpanded = false },
                                quickAction = quickAction,
                                desktopMode = controller.desktopMode,
                                isBookmarked = isBookmarked,
                                savingPage = savingPage,
                                grabbing = grabbing,
                                onNewTab = { controller.newTab() },
                                onShowTabs = { showTabsSheet = true },
                                onToggleBookmark = { toggleBookmark() },
                                onShowBookmarks = { showBookmarksSheet = true },
                                onShowHistory = { showHistorySheet = true },
                                onSavePage = { saveCurrentPage() },
                                onGrabber = { runGrabber() },
                                onShowSavedPages = {
                                    savedPages = PageArchiveSaver.list(context)
                                    showSavedPagesSheet = true
                                },
                                onDownloadPage = {
                                    onDownloadRequested(
                                        BrowserDownloadRequest(
                                            url = activeTab.url,
                                            userAgent = activeTab.currentUserAgent(),
                                            cookie = CookieManager.getInstance().getCookie(activeTab.url),
                                            referer = activeTab.url,
                                            contentDisposition = null,
                                            mimeType = "text/html",
                                        ),
                                    )
                                    Toast.makeText(context, "Added to downloads", Toast.LENGTH_SHORT).show()
                                },
                                onToggleDesktop = {
                                    val enabled = controller.toggleDesktopMode()
                                    Toast.makeText(
                                        context,
                                        if (enabled) "Desktop site" else "Mobile site",
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                },
                                onOpenExternal = { BrowserTab.openExternal(context, activeTab.url) },
                                onOpenDownloads = onOpenDownloads,
                                onOpenSettings = onOpenSettings,
                                onChangeShortcut = { showShortcutDialog = true },
                                onClearData = {
                                    controller.clearBrowsingData()
                                    addressText = activeTab.url
                                    Toast.makeText(context, "Browsing data cleared", Toast.LENGTH_SHORT).show()
                                },
                            )
                        }
                    }

                    if (quickAction != BrowserQuickAction.MORE) {
                        Box {
                            IconButton(onClick = { menuExpanded = true }) {
                                Icon(Icons.Rounded.MoreVert, contentDescription = "Browser menu")
                            }
                            BrowserOverflowMenu(
                                expanded = menuExpanded,
                                onDismiss = { menuExpanded = false },
                                quickAction = quickAction,
                                desktopMode = controller.desktopMode,
                                isBookmarked = isBookmarked,
                                savingPage = savingPage,
                                grabbing = grabbing,
                                onNewTab = { controller.newTab() },
                                onShowTabs = { showTabsSheet = true },
                                onToggleBookmark = { toggleBookmark() },
                                onShowBookmarks = { showBookmarksSheet = true },
                                onShowHistory = { showHistorySheet = true },
                                onSavePage = { saveCurrentPage() },
                                onGrabber = { runGrabber() },
                                onShowSavedPages = {
                                    savedPages = PageArchiveSaver.list(context)
                                    showSavedPagesSheet = true
                                },
                                onDownloadPage = {
                                    onDownloadRequested(
                                        BrowserDownloadRequest(
                                            url = activeTab.url,
                                            userAgent = activeTab.currentUserAgent(),
                                            cookie = CookieManager.getInstance().getCookie(activeTab.url),
                                            referer = activeTab.url,
                                            contentDisposition = null,
                                            mimeType = "text/html",
                                        ),
                                    )
                                    Toast.makeText(context, "Added to downloads", Toast.LENGTH_SHORT).show()
                                },
                                onToggleDesktop = {
                                    val enabled = controller.toggleDesktopMode()
                                    Toast.makeText(
                                        context,
                                        if (enabled) "Desktop site" else "Mobile site",
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                },
                                onOpenExternal = { BrowserTab.openExternal(context, activeTab.url) },
                                onOpenDownloads = onOpenDownloads,
                                onOpenSettings = onOpenSettings,
                                onChangeShortcut = { showShortcutDialog = true },
                                onClearData = {
                                    controller.clearBrowsingData()
                                    addressText = activeTab.url
                                    Toast.makeText(context, "Browsing data cleared", Toast.LENGTH_SHORT).show()
                                },
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp),
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        AnimatedVisibility(
                            visible = activeTab.isLoading || savingPage || grabbing,
                            enter = fadeIn(),
                            exit = fadeOut(),
                        ) {
                            if (activeTab.isLoading) {
                                LinearProgressIndicator(
                                    progress = { activeTab.progress.coerceIn(0, 100) / 100f },
                                    modifier = Modifier.fillMaxSize(),
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                )
                            } else {
                                LinearProgressIndicator(
                                    modifier = Modifier.fillMaxSize(),
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }

        val error = activeTab.errorMessage
        AnimatedVisibility(
            visible = error != null,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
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
                        TextButton(onClick = { activeTab.reload() }) {
                            Text("Retry")
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(MaterialTheme.colorScheme.surface),
        ) {
            androidx.compose.runtime.key(activeTab.id) {
                AndroidView(
                    factory = {
                        val view = activeTab.webView
                        (view.parent as? ViewGroup)?.removeView(view)
                        view
                    },
                    update = { view ->
                        view.visibility = android.view.View.VISIBLE
                        view.alpha = 1f
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }

    if (showTabsSheet) {
        TabsSheet(
            tabs = controller.tabs,
            activeTabId = controller.activeTabId,
            onSelect = {
                controller.selectTab(it)
                showTabsSheet = false
            },
            onClose = { controller.closeTab(it) },
            onNewTab = {
                controller.newTab()
                showTabsSheet = false
            },
            onDismiss = { showTabsSheet = false },
        )
    }

    if (showBookmarksSheet) {
        BookmarksSheet(
            bookmarks = bookmarks,
            onOpen = { bookmark ->
                activeTab.loadUrl(bookmark.url)
                showBookmarksSheet = false
            },
            onDelete = { bookmark ->
                onToggleBookmark(bookmark.url, bookmark.title)
            },
            onDismiss = { showBookmarksSheet = false },
        )
    }

    if (showHistorySheet) {
        HistorySheet(
            history = history,
            onOpen = { entry ->
                activeTab.loadUrl(entry.url)
                showHistorySheet = false
            },
            onDelete = { entry -> onRemoveHistory(entry.url) },
            onClearAll = {
                onClearHistory()
                showHistorySheet = false
            },
            onDismiss = { showHistorySheet = false },
        )
    }

    if (showSavedPagesSheet) {
        SavedPagesSheet(
            pages = savedPages,
            onOpen = { PageArchiveSaver.open(context, it) },
            onShare = { PageArchiveSaver.share(context, it) },
            onDelete = { page ->
                if (PageArchiveSaver.delete(page)) {
                    savedPages = PageArchiveSaver.list(context)
                    Toast.makeText(context, "Saved page deleted", Toast.LENGTH_SHORT).show()
                }
            },
            onDismiss = { showSavedPagesSheet = false },
        )
    }

    grabberItems?.let { items ->
        GrabberSheet(
            items = items,
            onDownload = { chosen ->
                grabberItems = null
                val referer = activeTab.url
                val userAgent = activeTab.currentUserAgent()
                chosen.forEach { item ->
                    onDownloadRequested(
                        BrowserDownloadRequest(
                            url = item.url,
                            userAgent = userAgent,
                            cookie = CookieManager.getInstance().getCookie(item.url),
                            referer = referer,
                            contentDisposition = null,
                            mimeType = when (item.kind) {
                                GrabberKind.IMAGE -> "image/*"
                                GrabberKind.MEDIA -> "video/*"
                                GrabberKind.LINK -> null
                            },
                        ),
                    )
                }
                Toast.makeText(
                    context,
                    if (chosen.size == 1) "Added to downloads" else "${chosen.size} downloads added",
                    Toast.LENGTH_SHORT,
                ).show()
            },
            onDismiss = { grabberItems = null },
        )
    }

    if (showShortcutDialog) {
        AlertDialog(
            onDismissRequest = { showShortcutDialog = false },
            title = { Text("Toolbar shortcut") },
            text = {
                Column {
                    BrowserQuickAction.entries.forEach { action ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onQuickActionChange(action)
                                    showShortcutDialog = false
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = quickAction == action,
                                onClick = null,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(quickActionLabel(action))
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Tabs stay available from the browser menu if you choose another shortcut.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showShortcutDialog = false }) {
                    Text("Done")
                }
            },
        )
    }

    val pressedUrl = activeTab.longPressUrl
    if (pressedUrl != null) {
        AlertDialog(
            onDismissRequest = { activeTab.longPressUrl = null },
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
                        activeTab.longPressUrl = null
                        onDownloadRequested(
                            BrowserDownloadRequest(
                                url = pressedUrl,
                                userAgent = activeTab.currentUserAgent(),
                                cookie = CookieManager.getInstance().getCookie(pressedUrl),
                                referer = activeTab.url,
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
                Column {
                    Row {
                        TextButton(
                            onClick = {
                                activeTab.longPressUrl = null
                                BrowserTab.openExternal(context, pressedUrl)
                            },
                        ) {
                            Text("Open")
                        }
                        TextButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                clipboard?.setPrimaryClip(ClipData.newPlainText("Link", pressedUrl))
                                activeTab.longPressUrl = null
                                Toast.makeText(context, "Link copied", Toast.LENGTH_SHORT).show()
                            },
                        ) {
                            Text("Copy")
                        }
                    }
                    TextButton(onClick = { activeTab.longPressUrl = null }) {
                        Text("Cancel")
                    }
                }
            },
        )
    }
}

@Composable
private fun QuickActionButton(
    action: BrowserQuickAction,
    tabCount: Int,
    isBookmarked: Boolean,
    onClick: () -> Unit,
) {
    IconButton(onClick = onClick) {
        when (action) {
            BrowserQuickAction.TABS -> {
                BadgedBox(
                    badge = {
                        Badge {
                            Text(if (tabCount > 99) "99+" else tabCount.toString())
                        }
                    },
                ) {
                    Icon(Icons.Rounded.Tab, contentDescription = "Open tabs")
                }
            }

            BrowserQuickAction.BOOKMARK -> {
                Icon(
                    imageVector = if (isBookmarked) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    contentDescription = if (isBookmarked) "Remove bookmark" else "Bookmark",
                    tint = if (isBookmarked) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        LocalContentColorFallback()
                    },
                )
            }

            BrowserQuickAction.MORE -> {
                Icon(Icons.Rounded.MoreVert, contentDescription = "Browser menu")
            }

            BrowserQuickAction.DOWNLOADS -> {
                Icon(Icons.Rounded.Download, contentDescription = "Downloads")
            }
        }
    }
}

@Composable
private fun LocalContentColorFallback(): Color = MaterialTheme.colorScheme.onSurfaceVariant

@Composable
private fun BrowserOverflowMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    quickAction: BrowserQuickAction,
    desktopMode: Boolean,
    isBookmarked: Boolean,
    savingPage: Boolean,
    grabbing: Boolean,
    onNewTab: () -> Unit,
    onShowTabs: () -> Unit,
    onToggleBookmark: () -> Unit,
    onShowBookmarks: () -> Unit,
    onShowHistory: () -> Unit,
    onSavePage: () -> Unit,
    onGrabber: () -> Unit,
    onShowSavedPages: () -> Unit,
    onDownloadPage: () -> Unit,
    onToggleDesktop: () -> Unit,
    onOpenExternal: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenSettings: () -> Unit,
    onChangeShortcut: () -> Unit,
    onClearData: () -> Unit,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        modifier = Modifier.heightIn(max = 560.dp),
    ) {
        DropdownMenuItem(
            text = { Text("New tab") },
            onClick = {
                onDismiss()
                onNewTab()
            },
            leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null) },
        )
        if (quickAction != BrowserQuickAction.TABS) {
            DropdownMenuItem(
                text = { Text("Tabs") },
                onClick = {
                    onDismiss()
                    onShowTabs()
                },
                leadingIcon = { Icon(Icons.Rounded.Tab, contentDescription = null) },
            )
        }
        DropdownMenuItem(
            text = { Text(if (isBookmarked) "Remove bookmark" else "Bookmark this page") },
            onClick = {
                onDismiss()
                onToggleBookmark()
            },
            leadingIcon = {
                Icon(
                    imageVector = if (isBookmarked) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    contentDescription = null,
                )
            },
        )
        DropdownMenuItem(
            text = { Text("Bookmarks") },
            onClick = {
                onDismiss()
                onShowBookmarks()
            },
            leadingIcon = { Icon(Icons.Rounded.Bookmarks, contentDescription = null) },
        )
        DropdownMenuItem(
            text = { Text("History") },
            onClick = {
                onDismiss()
                onShowHistory()
            },
            leadingIcon = { Icon(Icons.Rounded.History, contentDescription = null) },
        )
        HorizontalDivider()
        DropdownMenuItem(
            text = { Text(if (savingPage) "Saving page…" else "Save page (.mhtml)") },
            onClick = {
                onDismiss()
                onSavePage()
            },
            enabled = !savingPage,
            leadingIcon = { Icon(Icons.Rounded.Description, contentDescription = null) },
        )
        DropdownMenuItem(
            text = { Text(if (grabbing) "Grabbing…" else "Grabber") },
            onClick = {
                onDismiss()
                onGrabber()
            },
            enabled = !grabbing,
            leadingIcon = { Icon(Icons.Rounded.Link, contentDescription = null) },
        )
        DropdownMenuItem(
            text = { Text("Saved pages") },
            onClick = {
                onDismiss()
                onShowSavedPages()
            },
            leadingIcon = { Icon(Icons.Rounded.Description, contentDescription = null) },
        )
        DropdownMenuItem(
            text = { Text("Download this page") },
            onClick = {
                onDismiss()
                onDownloadPage()
            },
            leadingIcon = { Icon(Icons.Rounded.Download, contentDescription = null) },
        )
        DropdownMenuItem(
            text = { Text(if (desktopMode) "Mobile site" else "Desktop site") },
            onClick = {
                onDismiss()
                onToggleDesktop()
            },
            leadingIcon = { Icon(Icons.Rounded.Public, contentDescription = null) },
        )
        DropdownMenuItem(
            text = { Text("Open in external browser") },
            onClick = {
                onDismiss()
                onOpenExternal()
            },
            leadingIcon = { Icon(Icons.Rounded.OpenInNew, contentDescription = null) },
        )
        DropdownMenuItem(
            text = { Text("Home") },
            onClick = {
                onDismiss()
                onNewTab()
            },
            leadingIcon = { Icon(Icons.Rounded.Home, contentDescription = null) },
        )
        HorizontalDivider()
        DropdownMenuItem(
            text = { Text("Downloads") },
            onClick = {
                onDismiss()
                onOpenDownloads()
            },
            leadingIcon = { Icon(Icons.Rounded.Download, contentDescription = null) },
        )
        DropdownMenuItem(
            text = { Text("Settings") },
            onClick = {
                onDismiss()
                onOpenSettings()
            },
            leadingIcon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
        )
        DropdownMenuItem(
            text = { Text("Toolbar shortcut") },
            onClick = {
                onDismiss()
                onChangeShortcut()
            },
            leadingIcon = { Icon(Icons.Rounded.Tab, contentDescription = null) },
        )
        HorizontalDivider()
        DropdownMenuItem(
            text = { Text("Clear browsing data", color = MaterialTheme.colorScheme.error) },
            onClick = {
                onDismiss()
                onClearData()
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

internal fun quickActionLabel(action: BrowserQuickAction): String = when (action) {
    BrowserQuickAction.TABS -> "Open tabs"
    BrowserQuickAction.BOOKMARK -> "Bookmark (star)"
    BrowserQuickAction.MORE -> "Menu"
    BrowserQuickAction.DOWNLOADS -> "Downloads"
}
