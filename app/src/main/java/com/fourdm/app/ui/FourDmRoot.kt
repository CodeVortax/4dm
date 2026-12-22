package com.fourdm.app.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.core.view.WindowCompat
import com.fourdm.app.BuildConfig
import com.fourdm.app.download.ScheduleManager
import com.fourdm.app.storage.StorageAccess
import com.fourdm.app.ui.theme.FourDmColors

private enum class HomeScreen {
    BROWSER,
    DOWNLOADS,
    SETTINGS,
}

@Composable
fun FourDmRoot(viewModel: DownloadsViewModel) {
    var screen by rememberSaveable { mutableStateOf(HomeScreen.BROWSER) }
    var showAddSheet by rememberSaveable { mutableStateOf(false) }

    val context = LocalContext.current
    val view = LocalView.current
    val activity = remember(context) { context.findActivity() }
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val conflictPolicy by viewModel.conflictPolicy.collectAsStateWithLifecycle()
    val quickAction by viewModel.browserQuickAction.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val pendingBrowserUrl by viewModel.pendingBrowserUrl.collectAsStateWithLifecycle()
    val saveLocationPath by viewModel.saveLocationPath.collectAsStateWithLifecycle()
    val maxDownloads by viewModel.maxConcurrentDownloads.collectAsStateWithLifecycle()
    val maxParts by viewModel.maxParts.collectAsStateWithLifecycle()
    val speedLimit by viewModel.speedLimitBytesPerSec.collectAsStateWithLifecycle()
    val wifiOnly by viewModel.wifiOnly.collectAsStateWithLifecycle()
    val proxyHost by viewModel.proxyHost.collectAsStateWithLifecycle()
    val proxyPort by viewModel.proxyPort.collectAsStateWithLifecycle()
    val scheduleEnabled by viewModel.scheduleEnabled.collectAsStateWithLifecycle()
    val scheduleStart by viewModel.scheduleStart.collectAsStateWithLifecycle()
    val scheduleStop by viewModel.scheduleStop.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()

    val browser = remember(context) {
        BrowserController(context) { request -> viewModel.addBrowserDownload(request) }
    }
    DisposableEffect(browser) {
        onDispose { browser.destroy() }
    }

    LaunchedEffect(pendingBrowserUrl) {
        val target = pendingBrowserUrl ?: return@LaunchedEffect
        screen = HomeScreen.BROWSER
        val tab = browser.activeTab
        if (tab != null) tab.loadUrl(target) else browser.newTab(target)
        viewModel.consumePendingBrowserUrl()
    }

    LaunchedEffect(scheduleEnabled, scheduleStart, scheduleStop) {
        ScheduleManager.schedule(context, scheduleEnabled, scheduleStart, scheduleStop)
    }

    var hasStorageAccess by remember { mutableStateOf(StorageAccess.hasDownloadAccess(context)) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasStorageAccess = StorageAccess.hasDownloadAccess(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val legacyPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        hasStorageAccess = StorageAccess.hasDownloadAccess(context)
    }
    val manageFilesLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        hasStorageAccess = StorageAccess.hasDownloadAccess(context)
    }

    fun requestStorageAccess() {
        if (hasStorageAccess) return
        if (StorageAccess.needsLegacyWritePermission()) {
            legacyPermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else {
            runCatching {
                manageFilesLauncher.launch(StorageAccess.manageAllFilesIntent(context))
            }.onFailure {
                runCatching {
                    manageFilesLauncher.launch(StorageAccess.generalManageAllFilesIntent())
                }.onFailure {
                    Toast.makeText(
                        context,
                        "Open Settings > Apps > 4DM > Permissions to allow file access.",
                        Toast.LENGTH_LONG,
                    ).show()
                }
            }
        }
    }

    BackHandler(enabled = screen != HomeScreen.BROWSER) {
        screen = HomeScreen.BROWSER
    }

    val lightBackground = MaterialTheme.colorScheme.background.luminance() > 0.5f
    SideEffect {
        val window = activity?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars =
            screen == HomeScreen.BROWSER && lightBackground
    }

    Box(modifier = Modifier.fillMaxSize()) {
        BrowserScreen(
            controller = browser,
            visible = screen == HomeScreen.BROWSER,
            quickAction = quickAction,
            bookmarks = bookmarks,
            history = history,
            onToggleBookmark = viewModel::toggleBookmark,
            onRecordVisit = viewModel::recordVisit,
            onRemoveHistory = viewModel::removeHistory,
            onClearHistory = viewModel::clearHistory,
            onQuickActionChange = viewModel::setBrowserQuickAction,
            onDownloadRequested = viewModel::addBrowserDownload,
            onOpenDownloads = { screen = HomeScreen.DOWNLOADS },
            onOpenSettings = { screen = HomeScreen.SETTINGS },
            modifier = Modifier.fillMaxSize(),
        )

        AnimatedContent(
            targetState = screen,
            transitionSpec = {
                (fadeIn() + slideInHorizontally(initialOffsetX = { it / 10 })) togetherWith
                    (fadeOut() + slideOutHorizontally(targetOffsetX = { it / 10 }))
            },
            label = "homeScreen",
        ) { target ->
            if (target != HomeScreen.BROWSER) {
                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    awaitPointerEvent(PointerEventPass.Initial).changes.forEach {
                                        it.consume()
                                    }
                                }
                            }
                        },
                    color = MaterialTheme.colorScheme.surface,
                ) {
                    when (target) {
                        HomeScreen.DOWNLOADS -> DownloadsScreen(
                            downloads = downloads,
                            filter = filter,
                            onFilterChange = viewModel::setFilter,
                            onPause = viewModel::pause,
                            onResume = viewModel::resume,
                            onRetry = viewModel::retry,
                            onDelete = viewModel::delete,
                            onAddClick = { showAddSheet = true },
                            onAddUrls = { urls ->
                                urls.forEach { url -> viewModel.addDownload(url, conflictPolicy) }
                            },
                            saveLocation = saveLocationPath
                                ?: StorageAccess.downloadDirectory(context).absolutePath,
                            onSaveLocationChange = viewModel::setSaveLocation,
                            maxDownloads = maxDownloads,
                            onMaxDownloadsChange = viewModel::setMaxConcurrentDownloads,
                            maxParts = maxParts,
                            onMaxPartsChange = viewModel::setMaxParts,
                            speedLimit = speedLimit,
                            onSpeedLimitChange = viewModel::setSpeedLimitBytesPerSec,
                            onOpenBrowser = { screen = HomeScreen.BROWSER },
                            onOpenSettings = { screen = HomeScreen.SETTINGS },
                            modifier = Modifier.fillMaxSize(),
                        )

                        HomeScreen.SETTINGS -> SettingsScreen(
                            themeMode = themeMode,
                            onThemeChange = viewModel::setThemeMode,
                            conflictPolicy = conflictPolicy,
                            onConflictPolicyChange = viewModel::setConflictPolicy,
                            quickAction = quickAction,
                            onQuickActionChange = viewModel::setBrowserQuickAction,
                            hasStorageAccess = hasStorageAccess,
                            onRequestStorageAccess = { requestStorageAccess() },
                            wifiOnly = wifiOnly,
                            onWifiOnlyChange = viewModel::setWifiOnly,
                            proxyHost = proxyHost,
                            onProxyHostChange = viewModel::setProxyHost,
                            proxyPort = proxyPort,
                            onProxyPortChange = viewModel::setProxyPort,
                            scheduleEnabled = scheduleEnabled,
                            onScheduleEnabledChange = viewModel::setScheduleEnabled,
                            scheduleStart = scheduleStart,
                            onScheduleStartChange = viewModel::setScheduleStart,
                            scheduleStop = scheduleStop,
                            onScheduleStopChange = viewModel::setScheduleStop,
                            updateState = updateState,
                            onCheckForUpdates = viewModel::checkForUpdates,
                            onBack = { screen = HomeScreen.BROWSER },
                            modifier = Modifier.fillMaxSize(),
                        )

                        HomeScreen.BROWSER -> Unit
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        AddDownloadDialog(
            hasStorageAccess = hasStorageAccess,
            initialConflictPolicy = conflictPolicy,
            onRequestStorageAccess = { requestStorageAccess() },
            onOpenLink = { url ->
                screen = HomeScreen.BROWSER
                val tab = browser.activeTab
                if (tab != null) tab.loadUrl(url) else browser.newTab(url)
            },
            onDismiss = { showAddSheet = false },
            onAdd = { request, startImmediately ->
                viewModel.addDownload(request, startImmediately)
                showAddSheet = false
            },
        )
    }

    val availableUpdate = (updateState as? UpdateState.Available)?.info
    if (availableUpdate != null) {
        val apkUrl = availableUpdate.apkUrl
        AlertDialog(
            onDismissRequest = viewModel::dismissUpdateState,
            modifier = Modifier
                .width(310.dp)
                .then(rememberDialogMotionModifier()),
            title = {
                Text(
                    text = "Update available",
                    color = FourDmColors.TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                )
            },
            text = {
                Column {
                    Text(
                        text = "4DM ${availableUpdate.version} is available. You're running ${BuildConfig.VERSION_NAME}.",
                        color = FourDmColors.TextSecondary,
                        fontSize = 16.sp,
                    )
                    if (availableUpdate.notes.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = availableUpdate.notes.trim(),
                            color = FourDmColors.TextSecondary,
                            fontSize = 14.sp,
                            maxLines = 10,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            },
            confirmButton = {
                if (!apkUrl.isNullOrBlank()) {
                    TextButton(
                        onClick = {
                            viewModel.downloadUpdate(availableUpdate)
                            Toast.makeText(
                                context,
                                "Downloading 4DM ${availableUpdate.version}…",
                                Toast.LENGTH_SHORT,
                            ).show()
                        },
                    ) {
                        Text("Download APK", color = FourDmColors.PurpleAction)
                    }
                }
            },
            dismissButton = {
                Row {
                    if (availableUpdate.releaseUrl.startsWith("https://")) {
                        TextButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(availableUpdate.releaseUrl)),
                                    )
                                }.onFailure {
                                    Toast.makeText(context, "No browser available", Toast.LENGTH_SHORT).show()
                                }
                            },
                        ) {
                            Text("Release page", color = FourDmColors.PurpleAction)
                        }
                    }
                    TextButton(onClick = viewModel::dismissUpdateState) {
                        Text("Later", color = FourDmColors.PurpleAction)
                    }
                }
            },
        )
    }
}

private fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return current as? Activity
}
