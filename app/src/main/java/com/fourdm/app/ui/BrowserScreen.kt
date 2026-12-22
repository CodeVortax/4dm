package com.fourdm.app.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Tab
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.fourdm.app.data.Bookmark
import com.fourdm.app.data.BrowserQuickAction
import com.fourdm.app.data.HistoryEntry
import com.fourdm.app.ui.theme.FourDmColors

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

    var addressText by rememberSaveable { mutableStateOf("") }
    var addressFocused by remember { mutableStateOf(false) }
    var showTabs by remember { mutableStateOf(false) }
    var showBookmarks by remember { mutableStateOf(false) }
    var showHistory by remember { mutableStateOf(false) }
    var showSavedPages by remember { mutableStateOf(false) }
    var showShortcutDialog by remember { mutableStateOf(false) }
    var showOverflow by remember { mutableStateOf(false) }
    var homeQuery by remember(activeTab.id) { mutableStateOf("") }
    var savedPages by remember { mutableStateOf<List<SavedPage>>(emptyList()) }
    var grabberItems by remember { mutableStateOf<List<GrabbedItem>?>(null) }
    var savingPage by remember { mutableStateOf(false) }
    var grabbing by remember { mutableStateOf(false) }
    var toolbarVisible by remember { mutableStateOf(true) }

    val isBookmarked = bookmarks.any { it.url == activeTab.url }
    val hasOverlay = showTabs || showBookmarks || showHistory || showSavedPages ||
        showShortcutDialog || showOverflow || grabberItems != null ||
        activeTab.longPressUrl != null

    LaunchedEffect(activeTab.id) {
        focusManager.clearFocus()
        addressFocused = false
        addressText = if (activeTab.isHome) "" else activeTab.url
        toolbarVisible = true
        activeTab.onScrollChanged = { oldY, newY ->
            if (newY > oldY + 8 && newY > 80) {
                toolbarVisible = false
            } else if (newY < oldY - 8) {
                toolbarVisible = true
            }
        }
    }

    LaunchedEffect(activeTab.url, activeTab.isHome) {
        if (!addressFocused) {
            addressText = if (activeTab.isHome) "" else activeTab.url
        }
    }

    LaunchedEffect(activeTab.url, activeTab.title, activeTab.isHome) {
        val url = activeTab.url
        val title = activeTab.title
        if (!activeTab.isHome &&
            title.isNotBlank() &&
            (url.startsWith("http://", true) || url.startsWith("https://", true))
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
        onDispose { activeTab.webView.onPause() }
    }

    LaunchedEffect(visible) {
        if (!visible) {
            focusManager.clearFocus()
            addressFocused = false
            showOverflow = false
        }
    }

    fun submitAddress() {
        val value = addressText.trim()
        if (value.isEmpty()) {
            activeTab.goHome()
        } else {
            activeTab.load(value)
        }
        focusManager.clearFocus()
        addressFocused = false
    }

    fun toggleBookmark() {
        if (activeTab.isHome) {
            Toast.makeText(context, "Open a page first", Toast.LENGTH_SHORT).show()
            return
        }
        onToggleBookmark(activeTab.url, activeTab.title.ifBlank { activeTab.url })
        Toast.makeText(
            context,
            if (isBookmarked) "Bookmark removed" else "Page bookmarked",
            Toast.LENGTH_SHORT,
        ).show()
    }

    fun downloadCurrentPage() {
        if (activeTab.isHome) return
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
    }

    fun saveCurrentPage() {
        if (activeTab.isHome || savingPage) return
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
        if (activeTab.isHome || grabbing) return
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

    val backEnabled = visible && (hasOverlay || addressFocused || activeTab.canGoBack)
    BackHandler(enabled = backEnabled) {
        when {
            showOverflow -> showOverflow = false
            showShortcutDialog -> showShortcutDialog = false
            grabberItems != null -> grabberItems = null
            activeTab.longPressUrl != null -> activeTab.longPressUrl = null
            showTabs -> showTabs = false
            showBookmarks -> showBookmarks = false
            showHistory -> showHistory = false
            showSavedPages -> showSavedPages = false
            addressFocused -> {
                focusManager.clearFocus()
                addressFocused = false
            }
            activeTab.canGoBack -> activeTab.goBack()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(FourDmColors.Page),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            BrowserToolbar(
                toolbarVisible = toolbarVisible,
                tabCount = controller.tabs.size,
                address = addressText,
                onAddressChange = { addressText = it },
                onSubmit = { submitAddress() },
                onReload = { activeTab.reload() },
                reloadEnabled = !activeTab.isHome,
                onOpenTabs = { showTabs = true },
                onTabLongPress = {
                    when (quickAction) {
                        BrowserQuickAction.TABS -> showTabs = true
                        BrowserQuickAction.BOOKMARK -> toggleBookmark()
                        BrowserQuickAction.MORE -> showOverflow = true
                        BrowserQuickAction.DOWNLOADS -> onOpenDownloads()
                    }
                },
                onDownload = { downloadCurrentPage() },
                downloadEnabled = !activeTab.isHome,
                onOverflow = { showOverflow = true },
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .navigationBarsPadding(),
            ) {
                key(activeTab.id) {
                    AndroidView(
                        factory = {
                            val view = activeTab.webView
                            (view.parent as? ViewGroup)?.removeView(view)
                            view
                        },
                        update = { view ->
                            view.visibility = if (activeTab.isHome) View.INVISIBLE else View.VISIBLE
                            view.alpha = 1f
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                if (activeTab.isHome) {
                    BrowserHomePage(
                        query = homeQuery,
                        onQueryChange = { homeQuery = it },
                        onSubmit = {
                            val value = homeQuery.trim()
                            if (value.isNotEmpty()) {
                                activeTab.load(value)
                                homeQuery = ""
                            }
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = showOverflow,
            enter = slideInHorizontally(initialOffsetX = { it }) + fadeIn(),
            exit = slideOutHorizontally(targetOffsetX = { it }) + fadeOut(),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { showOverflow = false },
                )
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(top = 4.dp, bottom = 8.dp)
                        .width(250.dp)
                        .fillMaxHeight(),
                    color = FourDmColors.MenuSurface,
                    shadowElevation = 8.dp,
                    shape = RoundedCornerShape(8.dp),
                ) {
                    BrowserOverflowPanel(
                        canGoBack = activeTab.canGoBack,
                        canGoForward = activeTab.canGoForward,
                        isBookmarked = isBookmarked,
                        canReload = !activeTab.isHome,
                        hasPage = !activeTab.isHome,
                        desktopMode = controller.desktopMode,
                        quickAction = quickAction,
                        tabCount = controller.tabs.size,
                        bookmarkCount = bookmarks.size,
                        historyCount = history.size,
                        savingPage = savingPage,
                        grabbing = grabbing,
                        onBack = {
                            showOverflow = false
                            activeTab.goBack()
                        },
                        onForward = {
                            showOverflow = false
                            activeTab.goForward()
                        },
                        onBookmark = {
                            showOverflow = false
                            toggleBookmark()
                        },
                        onReload = {
                            showOverflow = false
                            activeTab.reload()
                        },
                        onSettings = {
                            showOverflow = false
                            onOpenSettings()
                        },
                        onNewTab = {
                            showOverflow = false
                            controller.newTab()
                        },
                        onTabs = {
                            showOverflow = false
                            showTabs = true
                        },
                        onBookmarks = {
                            showOverflow = false
                            showBookmarks = true
                        },
                        onHistory = {
                            showOverflow = false
                            showHistory = true
                        },
                        onSavePage = {
                            showOverflow = false
                            saveCurrentPage()
                        },
                        onGrabber = {
                            showOverflow = false
                            runGrabber()
                        },
                        onSavedPages = {
                            showOverflow = false
                            savedPages = PageArchiveSaver.list(context)
                            showSavedPages = true
                        },
                        onDownloadPage = {
                            showOverflow = false
                            downloadCurrentPage()
                        },
                        onToggleDesktop = {
                            val enabled = controller.toggleDesktopMode()
                            Toast.makeText(
                                context,
                                if (enabled) "Desktop site" else "Mobile site",
                                Toast.LENGTH_SHORT,
                            ).show()
                        },
                        onExternal = {
                            showOverflow = false
                            BrowserTab.openExternal(context, activeTab.url)
                        },
                        onHome = {
                            showOverflow = false
                            activeTab.goHome()
                        },
                        onDownloads = {
                            showOverflow = false
                            onOpenDownloads()
                        },
                        onShortcut = {
                            showOverflow = false
                            showShortcutDialog = true
                        },
                        onClearData = {
                            showOverflow = false
                            controller.clearBrowsingData()
                            Toast.makeText(context, "Browsing data cleared", Toast.LENGTH_SHORT).show()
                        },
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = showTabs,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize(),
        ) {
            TabsDrawer(
                tabs = controller.tabs,
                activeTabId = controller.activeTabId,
                canGoBack = activeTab.canGoBack,
                canGoForward = activeTab.canGoForward,
                onSelect = {
                    controller.selectTab(it)
                    showTabs = false
                },
                onClose = { controller.closeTab(it) },
                onNewTab = {
                    controller.newTab()
                    showTabs = false
                },
                onBack = { activeTab.goBack() },
                onForward = { activeTab.goForward() },
                onHome = {
                    activeTab.goHome()
                    showTabs = false
                },
                onDismiss = { showTabs = false },
                drawerModifier = Modifier.animateEnterExit(
                    enter = slideInHorizontally(initialOffsetX = { -it }),
                    exit = slideOutHorizontally(targetOffsetX = { -it }),
                ),
            )
        }

        if (showBookmarks) {
            BookmarksSheet(
                bookmarks = bookmarks,
                onOpen = { bookmark ->
                    activeTab.loadUrl(bookmark.url)
                    showBookmarks = false
                },
                onDelete = { bookmark -> onToggleBookmark(bookmark.url, bookmark.title) },
                onDismiss = { showBookmarks = false },
            )
        }

        if (showHistory) {
            HistorySheet(
                history = history,
                onOpen = { entry ->
                    activeTab.loadUrl(entry.url)
                    showHistory = false
                },
                onDelete = { entry -> onRemoveHistory(entry.url) },
                onClearAll = {
                    onClearHistory()
                    showHistory = false
                },
                onDismiss = { showHistory = false },
            )
        }

        if (showSavedPages) {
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
                onDismiss = { showSavedPages = false },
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
                modifier = Modifier
                .width(310.dp)
                .then(rememberDialogMotionModifier()),
                title = {
                    Text(
                        text = "Tab button long-press",
                        color = FourDmColors.TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium,
                    )
                },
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
                                RadioButton(selected = quickAction == action, onClick = null)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = quickActionLabel(action),
                                    color = FourDmColors.TextPrimary,
                                    fontSize = 16.sp,
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "A short press always opens tabs. This action runs when you hold the tab counter.",
                            color = FourDmColors.TextSecondary,
                            fontSize = 16.sp,
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showShortcutDialog = false }) {
                        Text("OK", color = FourDmColors.PurpleAction)
                    }
                },
            )
        }

        val pressedUrl = activeTab.longPressUrl
        if (pressedUrl != null) {
            AlertDialog(
                onDismissRequest = { activeTab.longPressUrl = null },
                modifier = Modifier
                .width(310.dp)
                .then(rememberDialogMotionModifier()),
                title = {
                    Text(
                        text = "Link",
                        color = FourDmColors.TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium,
                    )
                },
                text = {
                    Text(
                        text = pressedUrl,
                        color = FourDmColors.TextSecondary,
                        fontSize = 16.sp,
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
                        Text("Download", color = FourDmColors.PurpleAction)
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
                                Text("Open", color = FourDmColors.PurpleAction)
                            }
                            TextButton(
                                onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    clipboard?.setPrimaryClip(ClipData.newPlainText("Link", pressedUrl))
                                    activeTab.longPressUrl = null
                                    Toast.makeText(context, "Link copied", Toast.LENGTH_SHORT).show()
                                },
                            ) {
                                Text("Copy", color = FourDmColors.PurpleAction)
                            }
                        }
                        TextButton(onClick = { activeTab.longPressUrl = null }) {
                            Text("Cancel", color = FourDmColors.PurpleAction)
                        }
                    }
                },
            )
        }
    }
}

@Composable
private fun BrowserOverflowPanel(
    canGoBack: Boolean,
    canGoForward: Boolean,
    isBookmarked: Boolean,
    canReload: Boolean,
    hasPage: Boolean,
    desktopMode: Boolean,
    quickAction: BrowserQuickAction,
    tabCount: Int,
    bookmarkCount: Int,
    historyCount: Int,
    savingPage: Boolean,
    grabbing: Boolean,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onBookmark: () -> Unit,
    onReload: () -> Unit,
    onSettings: () -> Unit,
    onNewTab: () -> Unit,
    onTabs: () -> Unit,
    onBookmarks: () -> Unit,
    onHistory: () -> Unit,
    onSavePage: () -> Unit,
    onGrabber: () -> Unit,
    onSavedPages: () -> Unit,
    onDownloadPage: () -> Unit,
    onToggleDesktop: () -> Unit,
    onExternal: () -> Unit,
    onHome: () -> Unit,
    onDownloads: () -> Unit,
    onShortcut: () -> Unit,
    onClearData: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OverflowTopIcon(Icons.Rounded.ArrowBack, "Back", canGoBack, onBack)
            OverflowTopIcon(Icons.Rounded.ArrowForward, "Forward", canGoForward, onForward)
            OverflowTopIcon(
                icon = if (isBookmarked) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                description = "Bookmark",
                enabled = hasPage,
                onClick = onBookmark,
            )
            OverflowTopIcon(Icons.Rounded.Refresh, "Reload", canReload, onReload)
            OverflowTopIcon(Icons.Rounded.Settings, "Settings", true, onSettings)
        }
        OverflowDivider()

        OverflowItem(Icons.Rounded.Add, "New tab", onClick = onNewTab)
        OverflowItem(
            icon = Icons.Rounded.Tab,
            label = "Tabs",
            subtitle = "$tabCount open",
            onClick = onTabs,
        )
        OverflowItem(
            icon = if (isBookmarked) Icons.Rounded.Star else Icons.Rounded.StarBorder,
            label = if (isBookmarked) "Remove bookmark" else "Bookmark this page",
            enabled = hasPage,
            onClick = onBookmark,
        )
        OverflowItem(
            icon = Icons.Rounded.Bookmarks,
            label = "Bookmarks",
            subtitle = "$bookmarkCount saved",
            onClick = onBookmarks,
        )
        OverflowItem(
            icon = Icons.Rounded.History,
            label = "History",
            subtitle = "$historyCount pages",
            onClick = onHistory,
        )
        OverflowDivider()

        OverflowItem(
            icon = Icons.Rounded.Description,
            label = if (savingPage) "Saving page…" else "Save page (.mhtml)",
            enabled = hasPage && !savingPage,
            onClick = onSavePage,
        )
        OverflowItem(
            icon = Icons.Rounded.Link,
            label = if (grabbing) "Grabbing…" else "Grabber",
            subtitle = "Links, images and media",
            enabled = hasPage && !grabbing,
            onClick = onGrabber,
        )
        OverflowItem(Icons.Rounded.Description, "Saved pages", onClick = onSavedPages)
        OverflowItem(
            icon = Icons.Rounded.Download,
            label = "Download this page",
            enabled = hasPage,
            onClick = onDownloadPage,
        )
        OverflowItem(
            icon = Icons.Rounded.Public,
            label = if (desktopMode) "Mobile site" else "Desktop site",
            toggle = true,
            checked = desktopMode,
            onClick = onToggleDesktop,
        )
        OverflowItem(
            icon = Icons.Rounded.OpenInNew,
            label = "Open in external browser",
            enabled = hasPage,
            onClick = onExternal,
        )
        OverflowItem(Icons.Rounded.Home, "Home", onClick = onHome)
        OverflowDivider()

        OverflowItem(Icons.Rounded.Download, "Downloads", onClick = onDownloads)
        OverflowItem(Icons.Rounded.Settings, "Settings", onClick = onSettings)
        OverflowItem(
            icon = Icons.Rounded.Tab,
            label = "Tab button long-press",
            subtitle = quickActionLabel(quickAction),
            onClick = onShortcut,
        )
        OverflowDivider()
        OverflowItem(
            icon = Icons.Rounded.Delete,
            label = "Clear browsing data",
            onClick = onClearData,
        )
    }
}

@Composable
private fun RowScope.OverflowTopIcon(
    icon: ImageVector,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = FourDmColors.Icon.copy(alpha = if (enabled) 1f else 0.35f),
            modifier = Modifier.size(24.dp),
        )
    }
}

@Composable
private fun OverflowItem(
    icon: ImageVector,
    label: String,
    subtitle: String? = null,
    enabled: Boolean = true,
    toggle: Boolean = false,
    checked: Boolean = false,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (subtitle == null) 48.dp else 64.dp)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = FourDmColors.Icon.copy(alpha = if (enabled) 1f else 0.35f),
            modifier = Modifier.size(24.dp),
        )
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                color = FourDmColors.TextPrimary.copy(alpha = if (enabled) 1f else 0.35f),
                fontSize = 16.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    color = FourDmColors.TextSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (toggle) {
            Checkbox(
                checked = checked,
                onCheckedChange = null,
                colors = CheckboxDefaults.colors(
                    checkedColor = FourDmColors.PurpleAction,
                    checkmarkColor = FourDmColors.OnAccent,
                    uncheckedColor = FourDmColors.Icon,
                ),
            )
        }
    }
}

@Composable
private fun OverflowDivider() {
    HorizontalDivider(thickness = 1.dp, color = FourDmColors.Divider)
}

internal fun quickActionLabel(action: BrowserQuickAction): String = when (action) {
    BrowserQuickAction.TABS -> "Open tabs"
    BrowserQuickAction.BOOKMARK -> "Bookmark (star)"
    BrowserQuickAction.MORE -> "Menu"
    BrowserQuickAction.DOWNLOADS -> "Downloads"
}
