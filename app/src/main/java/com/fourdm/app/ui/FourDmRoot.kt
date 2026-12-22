package com.fourdm.app.ui

import android.Manifest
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fourdm.app.BuildConfig
import com.fourdm.app.storage.StorageAccess

private enum class HomeScreen {
    BROWSER,
    DOWNLOADS,
    SETTINGS,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FourDmRoot(viewModel: DownloadsViewModel) {
    var screen by rememberSaveable { mutableStateOf(HomeScreen.BROWSER) }
    var showAddSheet by rememberSaveable { mutableStateOf(false) }

    val context = LocalContext.current
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val conflictPolicy by viewModel.conflictPolicy.collectAsStateWithLifecycle()
    val quickAction by viewModel.browserQuickAction.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val pendingBrowserUrl by viewModel.pendingBrowserUrl.collectAsStateWithLifecycle()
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

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            if (screen != HomeScreen.BROWSER) {
                TopAppBar(
                    title = {
                        if (screen == HomeScreen.DOWNLOADS) {
                            Column {
                                Text(
                                    text = "Downloads",
                                    style = MaterialTheme.typography.titleLarge,
                                )
                                val count = downloads.size
                                Text(
                                    text = if (count == 1) "1 download" else "$count downloads",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        } else {
                            Text(
                                text = "Settings",
                                style = MaterialTheme.typography.titleLarge,
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = { screen = HomeScreen.BROWSER }) {
                            Icon(Icons.Rounded.ArrowBack, contentDescription = "Back to browser")
                        }
                    },
                    actions = {
                        if (screen == HomeScreen.DOWNLOADS) {
                            IconButton(onClick = { screen = HomeScreen.SETTINGS }) {
                                Icon(Icons.Rounded.Settings, contentDescription = "Settings")
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                )
            }
        },
        floatingActionButton = {
            if (screen == HomeScreen.DOWNLOADS) {
                FloatingActionButton(
                    onClick = { showAddSheet = true },
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add download")
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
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
                            HomeScreen.DOWNLOADS -> Column(modifier = Modifier.fillMaxSize()) {
                                if (!hasStorageAccess) {
                                    StorageAccessBanner(onAllow = { requestStorageAccess() })
                                }
                                DownloadsScreen(
                                    downloads = downloads,
                                    filter = filter,
                                    onFilterChange = viewModel::setFilter,
                                    onPause = viewModel::pause,
                                    onResume = viewModel::resume,
                                    onRetry = viewModel::retry,
                                    onDelete = viewModel::delete,
                                    onAddClick = { showAddSheet = true },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f),
                                )
                            }

                            HomeScreen.SETTINGS -> SettingsScreen(
                                themeMode = themeMode,
                                onThemeChange = viewModel::setThemeMode,
                                conflictPolicy = conflictPolicy,
                                onConflictPolicyChange = viewModel::setConflictPolicy,
                                quickAction = quickAction,
                                onQuickActionChange = viewModel::setBrowserQuickAction,
                                hasStorageAccess = hasStorageAccess,
                                onRequestStorageAccess = { requestStorageAccess() },
                                updateState = updateState,
                                onCheckForUpdates = viewModel::checkForUpdates,
                                modifier = Modifier.fillMaxSize(),
                            )

                            HomeScreen.BROWSER -> Unit
                        }
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        AddDownloadSheet(
            hasStorageAccess = hasStorageAccess,
            initialConflictPolicy = conflictPolicy,
            onRequestStorageAccess = { requestStorageAccess() },
            onDismiss = { showAddSheet = false },
            onAdd = { url, policy ->
                viewModel.addDownload(url, policy)
                showAddSheet = false
            },
        )
    }

    val availableUpdate = (updateState as? UpdateState.Available)?.info
    if (availableUpdate != null) {
        val apkUrl = availableUpdate.apkUrl
        AlertDialog(
            onDismissRequest = viewModel::dismissUpdateState,
            icon = { Icon(Icons.Rounded.SystemUpdate, contentDescription = null) },
            title = { Text("Update available") },
            text = {
                Column {
                    Text(
                        text = "4DM ${availableUpdate.version} is available. You're running ${BuildConfig.VERSION_NAME}.",
                    )
                    if (availableUpdate.notes.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = availableUpdate.notes.trim(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                        Text("Download APK")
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
                            Text("Release page")
                        }
                    }
                    TextButton(onClick = viewModel::dismissUpdateState) {
                        Text("Later")
                    }
                }
            },
        )
    }
}

@Composable
private fun StorageAccessBanner(
    onAllow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Folder,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Save to Downloads",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                Text(
                    text = "Allow file access to use your public Downloads folder.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
            TextButton(onClick = onAllow) {
                Text("Allow")
            }
        }
    }
}
