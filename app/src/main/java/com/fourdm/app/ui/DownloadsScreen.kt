package com.fourdm.app.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Checkbox as MaterialCheckbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.FileProvider
import com.fourdm.app.data.DownloadEntity
import com.fourdm.app.data.DownloadStatus
import com.fourdm.app.download.Format
import com.fourdm.app.ui.theme.FourDmPalette
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

private enum class DownloadSort(val label: String) {
    NEWEST("Newest first"),
    OLDEST("Oldest first"),
    NAME("File name"),
    SIZE("Largest first"),
    PROGRESS("Most complete"),
}

private fun matchesFilter(entity: DownloadEntity, filter: DownloadFilter): Boolean = when (filter) {
    DownloadFilter.ALL -> true
    DownloadFilter.ACTIVE ->
        entity.status == DownloadStatus.DOWNLOADING ||
            entity.status == DownloadStatus.QUEUED ||
            entity.status == DownloadStatus.PAUSED
    DownloadFilter.FINISHED -> entity.status == DownloadStatus.FINISHED
    DownloadFilter.FAILED -> entity.status == DownloadStatus.FAILED
}

private fun matchesQuery(entity: DownloadEntity, needle: String): Boolean {
    if (needle.isEmpty()) return true
    return entity.fileName.contains(needle, true) ||
        entity.url.contains(needle, true) ||
        entity.mimeType?.contains(needle, true) == true
}

private fun sortDownloads(
    downloads: List<DownloadEntity>,
    sort: DownloadSort,
): List<DownloadEntity> = when (sort) {
    DownloadSort.NEWEST -> downloads.sortedByDescending { it.createdAt }
    DownloadSort.OLDEST -> downloads.sortedBy { it.createdAt }
    DownloadSort.NAME -> downloads.sortedBy { it.fileName.lowercase(Locale.ROOT) }
    DownloadSort.SIZE -> downloads.sortedByDescending { it.totalBytes }
    DownloadSort.PROGRESS -> downloads.sortedByDescending {
        if (it.totalBytes > 0L) it.downloadedBytes.toDouble() / it.totalBytes else 0.0
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DownloadsScreen(
    downloads: List<DownloadEntity>,
    filter: DownloadFilter,
    onFilterChange: (DownloadFilter) -> Unit,
    onPause: (Long) -> Unit,
    onResume: (Long) -> Unit,
    onRetry: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    onAddClick: () -> Unit,
    onAddUrls: (List<String>) -> Unit,
    saveLocation: String,
    onSaveLocationChange: (String) -> Unit,
    maxDownloads: Int,
    onMaxDownloadsChange: (Int) -> Unit,
    maxParts: Int,
    onMaxPartsChange: (Int) -> Unit,
    speedLimit: Long,
    onSpeedLimitChange: (Long) -> Unit,
    onOpenBrowser: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val searchFocus = remember { FocusRequester() }
    val clipboard = remember(context) {
        context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    }

    var query by remember { mutableStateOf("") }
    var searchActive by remember { mutableStateOf(false) }
    var sort by remember { mutableStateOf(DownloadSort.NEWEST) }
    var selectedType by remember { mutableStateOf(DownloadType.EVERYTHING) }
    var showNavigationDrawer by remember { mutableStateOf(false) }
    var sortMenu by remember { mutableStateOf(false) }
    var overflowMenu by remember { mutableStateOf(false) }
    var aboutDialog by remember { mutableStateOf(false) }
    var detailsTarget by remember { mutableStateOf<DownloadEntity?>(null) }
    var deleteTarget by remember { mutableStateOf<DownloadEntity?>(null) }
    var speedDialOpen by remember { mutableStateOf(false) }
    var pendingUrls by remember { mutableStateOf<List<String>?>(null) }
    var selectedUrls by remember { mutableStateOf<Set<String>>(emptySet()) }

    fun queueUrls(urls: List<String>) {
        val valid = urls
            .map { it.trim() }
            .filter { it.startsWith("http://", true) || it.startsWith("https://", true) }
            .distinct()
        when {
            valid.isEmpty() -> Toast.makeText(context, "No http/https links found", Toast.LENGTH_SHORT).show()
            valid.size == 1 -> onAddUrls(valid)
            else -> {
                pendingUrls = valid
                selectedUrls = valid.toSet()
            }
        }
    }

    val filePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            val text = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull().orEmpty()
            val lines = text.lineSequence()
                .map { it.trim() }
                .filter { it.startsWith("http://", true) || it.startsWith("https://", true) }
                .toList()
            if (lines.isEmpty()) {
                Toast.makeText(context, "No http/https links in that file", Toast.LENGTH_SHORT).show()
            } else {
                queueUrls(lines)
            }
        }
    }

    BackHandler(enabled = speedDialOpen || showNavigationDrawer) {
        if (speedDialOpen) speedDialOpen = false else showNavigationDrawer = false
    }

    LaunchedEffect(searchActive) {
        if (searchActive) searchFocus.requestFocus() else focusManager.clearFocus()
    }

    val counts = remember(downloads) {
        mapOf(
            DownloadFilter.ALL to downloads.size,
            DownloadFilter.ACTIVE to downloads.count {
                it.status == DownloadStatus.DOWNLOADING ||
                    it.status == DownloadStatus.QUEUED ||
                    it.status == DownloadStatus.PAUSED
            },
            DownloadFilter.FINISHED to downloads.count { it.status == DownloadStatus.FINISHED },
            DownloadFilter.FAILED to downloads.count { it.status == DownloadStatus.FAILED },
        )
    }

    val pagerState = rememberPagerState(
        initialPage = filter.ordinal,
        pageCount = { DownloadFilter.entries.size },
    )
    val scope = rememberCoroutineScope()
    val pages = remember(downloads, query, sort, selectedType) {
        val needle = query.trim()
        DownloadFilter.entries.map { item ->
            sortDownloads(
                downloads.filter {
                    matchesFilter(it, item) &&
                        selectedType.matches(it) &&
                        matchesQuery(it, needle)
                },
                sort,
            )
        }
    }

    LaunchedEffect(filter) {
        if (pagerState.currentPage != filter.ordinal) {
            pagerState.animateScrollToPage(filter.ordinal)
        }
    }
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage to pagerState.isScrollInProgress }
            .distinctUntilChanged()
            .collect { (page, scrolling) ->
                if (!scrolling) onFilterChange(DownloadFilter.entries[page])
            }
    }

    val hasActive = downloads.any {
        it.status == DownloadStatus.DOWNLOADING || it.status == DownloadStatus.QUEUED
    }
    val hasResumable = downloads.any {
        it.status == DownloadStatus.PAUSED || it.status == DownloadStatus.FAILED
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(FourDmPalette.Page)
            .navigationBarsPadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Surface(color = FourDmPalette.Purple) {
                Column(Modifier.statusBarsPadding()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TopBarIcon(Icons.Rounded.Menu, "Open navigation drawer") {
                            showNavigationDrawer = true
                        }

                        if (searchActive) {
                            BasicTextField(
                                value = query,
                                onValueChange = { query = it },
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 8.dp)
                                    .focusRequester(searchFocus),
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    color = FourDmPalette.White,
                                    fontSize = 16.sp,
                                ),
                                cursorBrush = SolidColor(FourDmPalette.White),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Text,
                                    imeAction = ImeAction.Search,
                                ),
                                keyboardActions = KeyboardActions(
                                    onSearch = { focusManager.clearFocus() },
                                ),
                                decorationBox = { inner ->
                                    if (query.isEmpty()) {
                                        Text(
                                            text = "Search downloads",
                                            color = FourDmPalette.UnselectedTab,
                                            fontSize = 16.sp,
                                        )
                                    }
                                    inner()
                                },
                            )
                            TopBarIcon(Icons.Rounded.Close, "Close search") {
                                searchActive = false
                                query = ""
                            }
                        } else {
                            Text(
                                text = "4DM",
                                color = FourDmPalette.White,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(start = 4.dp),
                                maxLines = 1,
                            )
                            TopBarIcon(Icons.Rounded.Search, "Search downloads") {
                                searchActive = true
                            }
                            Box {
                                TopBarIcon(Icons.Rounded.Sort, "Sort downloads") { sortMenu = true }
                                DropdownMenu(
                                    expanded = sortMenu,
                                    onDismissRequest = { sortMenu = false },
                                ) {
                                    DownloadSort.entries.forEach { option ->
                                        DropdownMenuItem(
                                            text = { Text(option.label) },
                                            onClick = {
                                                sort = option
                                                sortMenu = false
                                            },
                                            leadingIcon = {
                                                if (sort == option) {
                                                    Icon(Icons.Rounded.Check, contentDescription = null)
                                                } else {
                                                    Spacer(Modifier.size(24.dp))
                                                }
                                            },
                                        )
                                    }
                                }
                            }
                            TopBarIcon(Icons.Rounded.Public, "Open browser") { onOpenBrowser() }
                            Box {
                                TopBarIcon(Icons.Rounded.MoreVert, "More download actions") {
                                    overflowMenu = true
                                }
                                DropdownMenu(
                                    expanded = overflowMenu,
                                    onDismissRequest = { overflowMenu = false },
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Add download") },
                                        onClick = {
                                            overflowMenu = false
                                            onAddClick()
                                        },
                                        leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Pause all") },
                                        enabled = hasActive,
                                        onClick = {
                                            overflowMenu = false
                                            downloads.filter {
                                                it.status == DownloadStatus.DOWNLOADING ||
                                                    it.status == DownloadStatus.QUEUED
                                            }.forEach { onPause(it.id) }
                                        },
                                        leadingIcon = { Icon(Icons.Rounded.Pause, contentDescription = null) },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Resume all") },
                                        enabled = hasResumable,
                                        onClick = {
                                            overflowMenu = false
                                            downloads.filter {
                                                it.status == DownloadStatus.PAUSED ||
                                                    it.status == DownloadStatus.FAILED
                                            }.forEach { onResume(it.id) }
                                        },
                                        leadingIcon = { Icon(Icons.Rounded.PlayArrow, contentDescription = null) },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Settings") },
                                        onClick = {
                                            overflowMenu = false
                                            onOpenSettings()
                                        },
                                        leadingIcon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("About 4DM") },
                                        onClick = {
                                            overflowMenu = false
                                            aboutDialog = true
                                        },
                                        leadingIcon = { Icon(Icons.Rounded.Info, contentDescription = null) },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            DownloadTabRow(
                pagerState = pagerState,
                counts = counts,
                onTabClick = { index ->
                    scope.launch { pagerState.animateScrollToPage(index) }
                },
            )

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) { pageIndex ->
                val pageFilter = DownloadFilter.entries[pageIndex]
                val pageDownloads = pages[pageIndex]
                if (pageDownloads.isEmpty()) {
                    EmptyDownloads(
                        filter = pageFilter,
                        hasDownloads = downloads.isNotEmpty(),
                        isSearching = query.isNotBlank(),
                        onAddClick = onAddClick,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(FourDmPalette.Page),
                        contentPadding = PaddingValues(bottom = 80.dp),
                    ) {
                        itemsIndexed(pageDownloads, key = { _, item -> item.id }) { index, entity ->
                            DownloadRow(
                                entity = entity,
                                onPause = { onPause(entity.id) },
                                onResume = { onResume(entity.id) },
                                onRetry = { onRetry(entity.id) },
                                onOpen = { openDownloadedFile(context, entity) },
                                onDetails = { detailsTarget = entity },
                                onDeleteRequest = { deleteTarget = entity },
                                modifier = Modifier.animateItem(),
                            )
                            if (index < pageDownloads.lastIndex) {
                                HorizontalDivider(
                                    thickness = 1.dp,
                                    color = FourDmPalette.Divider,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (speedDialOpen) {
            val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        if (dark) {
                            Color.Black.copy(alpha = 0.5f)
                        } else {
                            Color.White.copy(alpha = 0.5f)
                        },
                    )
                    .pointerInput(Unit) {
                        detectTapGestures { speedDialOpen = false }
                    },
            )
        }

        val rotation by animateFloatAsState(
            targetValue = if (speedDialOpen) 45f else 0f,
            animationSpec = spring(stiffness = Spring.StiffnessMedium),
            label = "speedDialRotation",
        )
        val fabColor by animateColorAsState(
            targetValue = if (speedDialOpen) FourDmPalette.Teal else FourDmPalette.PurpleAction,
            animationSpec = tween(200),
            label = "speedDialColor",
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
            horizontalAlignment = Alignment.End,
        ) {
            SpeedDialAction(
                visible = speedDialOpen,
                delayMillis = 80,
                color = Color(0xFF8BA63A),
                label = "Import from text file",
                icon = Icons.Rounded.UploadFile,
                onClick = {
                    speedDialOpen = false
                    filePicker.launch(arrayOf("text/plain"))
                },
            )
            SpeedDialAction(
                visible = speedDialOpen,
                delayMillis = 40,
                color = Color(0xFFF4703A),
                label = "From clipboard",
                icon = Icons.Rounded.ContentPaste,
                onClick = {
                    speedDialOpen = false
                    val text = clipboard?.primaryClip
                        ?.takeIf { it.itemCount > 0 }
                        ?.getItemAt(0)
                        ?.coerceToText(context)
                        ?.toString()
                    queueUrls(extractHttpUrls(text))
                },
            )
            SpeedDialAction(
                visible = speedDialOpen,
                delayMillis = 0,
                color = Color(0xFF3D5AFE),
                label = "Add link",
                icon = Icons.Rounded.Link,
                onClick = {
                    speedDialOpen = false
                    onAddClick()
                },
            )
            Spacer(Modifier.height(16.dp))
            FloatingActionButton(
                onClick = { speedDialOpen = !speedDialOpen },
                modifier = Modifier.size(56.dp),
                shape = CircleShape,
                containerColor = fabColor,
                contentColor = FourDmPalette.White,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = if (speedDialOpen) "Close add menu" else "Add download",
                    modifier = Modifier
                        .size(24.dp)
                        .rotate(rotation),
                )
            }
        }

        AnimatedVisibility(
            visible = showNavigationDrawer,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            DownloadsNavigationDrawer(
                downloads = downloads,
                selectedType = selectedType,
                onTypeSelected = { selectedType = it },
                saveLocation = saveLocation,
                onSaveLocationChange = onSaveLocationChange,
                maxDownloads = maxDownloads,
                onMaxDownloadsChange = onMaxDownloadsChange,
                maxParts = maxParts,
                onMaxPartsChange = onMaxPartsChange,
                speedLimit = speedLimit,
                onSpeedLimitChange = onSpeedLimitChange,
                onOpenSettings = onOpenSettings,
                onDismiss = { showNavigationDrawer = false },
            )
        }
    }

    if (aboutDialog) {
        AlertDialog(
            onDismissRequest = { aboutDialog = false },
            modifier = Modifier.width(310.dp),
            title = {
                Text(
                    text = "4DM",
                    color = FourDmPalette.TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                )
            },
            text = {
                Column {
                    Text(
                        text = "A fast, private, open-source download manager with a built-in browser.",
                        color = FourDmPalette.TextSecondary,
                        fontSize = 16.sp,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Version ${com.fourdm.app.BuildConfig.VERSION_NAME}",
                        color = FourDmPalette.TextSecondary,
                        fontSize = 16.sp,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Licensed under GNU AGPL-3.0-only\n© 2026 MR.English2008",
                        color = FourDmPalette.TextSecondary,
                        fontSize = 13.sp,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { aboutDialog = false }) {
                    Text("OK", color = FourDmPalette.PurpleAction)
                }
            },
        )
    }

    detailsTarget?.let { entity ->
        DownloadDetailsDialog(
            entity = entity,
            onOpen = { openDownloadedFile(context, entity) },
            onDelete = {
                detailsTarget = null
                deleteTarget = entity
            },
            onDismiss = { detailsTarget = null },
        )
    }

    deleteTarget?.let { entity ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            modifier = Modifier.width(310.dp),
            title = {
                Text(
                    text = "Delete download?",
                    color = FourDmPalette.TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                )
            },
            text = {
                Text(
                    text = "This removes “${entity.fileName}” and its file from your device.",
                    color = FourDmPalette.TextSecondary,
                    fontSize = 16.sp,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        deleteTarget = null
                        onDelete(entity.id)
                    },
                ) {
                    Text("Delete", color = FourDmPalette.PurpleAction)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text("Cancel", color = FourDmPalette.PurpleAction)
                }
            },
        )
    }

    pendingUrls?.let { urls ->
        AlertDialog(
            onDismissRequest = { pendingUrls = null },
            modifier = Modifier.width(310.dp),
            title = {
                Text(
                    text = "Add links",
                    color = FourDmPalette.TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    urls.forEach { url ->
                        val checked = url in selectedUrls
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedUrls = if (checked) {
                                        selectedUrls - url
                                    } else {
                                        selectedUrls + url
                                    }
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            MaterialCheckbox(checked = checked, onCheckedChange = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = url,
                                color = FourDmPalette.TextSecondary,
                                fontSize = 14.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = selectedUrls.isNotEmpty(),
                    onClick = {
                        val chosen = urls.filter { it in selectedUrls }
                        pendingUrls = null
                        if (chosen.isNotEmpty()) onAddUrls(chosen)
                    },
                ) {
                    Text("Add", color = FourDmPalette.PurpleAction)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingUrls = null }) {
                    Text("Cancel", color = FourDmPalette.PurpleAction)
                }
            },
        )
    }
}

@Composable
private fun TopBarIcon(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = FourDmPalette.White,
            modifier = Modifier.size(24.dp),
        )
    }
}

@Composable
private fun SpeedDialAction(
    visible: Boolean,
    delayMillis: Int,
    color: Color,
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180, delayMillis)) +
            slideInVertically(spring(stiffness = Spring.StiffnessMediumLow)),
        exit = fadeOut(tween(120)) + slideOutVertically(tween(120)),
    ) {
        Row(
            modifier = Modifier.padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                color = color,
                shape = RoundedCornerShape(4.dp),
            ) {
                Text(
                    text = label,
                    color = FourDmPalette.White,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
            Spacer(Modifier.width(8.dp))
            FloatingActionButton(
                onClick = onClick,
                modifier = Modifier.size(40.dp),
                shape = CircleShape,
                containerColor = color,
                contentColor = FourDmPalette.White,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun DownloadTabRow(
    pagerState: PagerState,
    counts: Map<DownloadFilter, Int>,
    onTabClick: (Int) -> Unit,
) {
    ScrollableTabRow(
        selectedTabIndex = pagerState.currentPage,
        modifier = Modifier.fillMaxWidth(),
        containerColor = FourDmPalette.Purple,
        contentColor = FourDmPalette.White,
        edgePadding = 0.dp,
        divider = {},
        indicator = { tabPositions ->
            if (tabPositions.isNotEmpty()) {
                val page = pagerState.currentPage.coerceIn(tabPositions.indices)
                val offset = pagerState.currentPageOffsetFraction
                val target = (page + if (offset >= 0f) 1 else -1)
                    .coerceIn(tabPositions.indices)
                val fraction = abs(offset).coerceIn(0f, 1f)
                val left = tabPositions[page].left.value +
                    (tabPositions[target].left.value - tabPositions[page].left.value) * fraction
                val right = tabPositions[page].right.value +
                    (tabPositions[target].right.value - tabPositions[page].right.value) * fraction
                Box(
                    modifier = Modifier
                        .offset(x = left.dp)
                        .width((right - left).dp)
                        .height(3.dp)
                        .background(FourDmPalette.Yellow),
                )
            }
        },
    ) {
        DownloadFilter.entries.forEachIndexed { index, item ->
            val selected = pagerState.currentPage == index
            val label = when (item) {
                DownloadFilter.ALL -> "ALL"
                DownloadFilter.ACTIVE -> "DOWNLOADING"
                DownloadFilter.FINISHED -> "FINISHED"
                DownloadFilter.FAILED -> "ERROR"
            }
            Tab(
                selected = selected,
                onClick = { onTabClick(index) },
                modifier = Modifier.height(48.dp),
                text = {
                    Text(
                        text = "$label (${counts[item] ?: 0})",
                        color = if (selected) FourDmPalette.White else FourDmPalette.UnselectedTab,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                    )
                },
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DownloadRow(
    entity: DownloadEntity,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRetry: () -> Unit,
    onOpen: () -> Unit,
    onDetails: () -> Unit,
    onDeleteRequest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var finishedMenu by remember { mutableStateOf(false) }
    val status = entity.status
    val finished = status == DownloadStatus.FINISHED
    val resumeYes = status == DownloadStatus.PAUSED || status == DownloadStatus.FAILED
    val rowBackground by animateColorAsState(
        targetValue = if (finished) FourDmPalette.CompletedRow else FourDmPalette.Page,
        animationSpec = tween(400),
        label = "downloadRowColor",
    )
    val fraction = if (entity.totalBytes > 0L) {
        (entity.downloadedBytes.toFloat() / entity.totalBytes.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val animatedFraction by animateFloatAsState(
        targetValue = fraction,
        animationSpec = tween(300),
        label = "downloadProgress",
    )
    val percent = (animatedFraction * 100f).roundToInt()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 70.dp)
            .background(rowBackground),
    ) {
        if (!finished && animatedFraction > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(animatedFraction)
                    .background(FourDmPalette.Purple.copy(alpha = 0.06f)),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxSize()
                .combinedClickable(
                    onClick = { if (finished) onOpen() else onDetails() },
                    onLongClick = onDetails,
                )
                .padding(horizontal = 6.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Spacer(Modifier.width(6.dp))
            Icon(
                imageVector = fileIconFor(entity.fileName),
                contentDescription = null,
                tint = FourDmPalette.Icon,
                modifier = Modifier.size(24.dp),
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = entity.fileName,
                        color = FourDmPalette.TextPrimary,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Text(
                        text = " (Resume: ${if (resumeYes) "Yes" else "N/A"})",
                        color = if (resumeYes) FourDmPalette.ResumeYes else FourDmPalette.TextPrimary,
                        fontSize = 14.sp,
                        maxLines = 1,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = rowLeft(entity, percent),
                        color = FourDmPalette.TextSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = rowMiddle(entity),
                        color = FourDmPalette.TextSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = rowRight(entity),
                        color = FourDmPalette.TextSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Box(
                modifier = Modifier
                    .heightIn(min = 60.dp)
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                when (status) {
                    DownloadStatus.PAUSED -> CircleRowAction(
                        icon = Icons.Rounded.PlayArrow,
                        description = "Resume",
                        onClick = onResume,
                    )
                    DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED -> CircleRowAction(
                        icon = Icons.Rounded.Pause,
                        description = "Pause",
                        onClick = onPause,
                    )
                    DownloadStatus.FAILED -> CircleRowAction(
                        icon = Icons.Rounded.Refresh,
                        description = "Retry",
                        onClick = onRetry,
                    )
                    DownloadStatus.FINISHED -> {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .clickable { finishedMenu = true },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Rounded.MoreVert,
                                contentDescription = "Finished download actions",
                                tint = FourDmPalette.Icon,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        DropdownMenu(
                            expanded = finishedMenu,
                            onDismissRequest = { finishedMenu = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("Open") },
                                onClick = {
                                    finishedMenu = false
                                    onOpen()
                                },
                                leadingIcon = { Icon(Icons.Rounded.OpenInNew, contentDescription = null) },
                            )
                            DropdownMenuItem(
                                text = { Text("Details") },
                                onClick = {
                                    finishedMenu = false
                                    onDetails()
                                },
                                leadingIcon = { Icon(Icons.Rounded.Info, contentDescription = null) },
                            )
                            DropdownMenuItem(
                                text = { Text("Share") },
                                onClick = {
                                    finishedMenu = false
                                    shareDownloadedFile(context, entity)
                                },
                                leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) },
                            )
                            DropdownMenuItem(
                                text = { Text("Delete") },
                                onClick = {
                                    finishedMenu = false
                                    onDeleteRequest()
                                },
                                leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CircleRowAction(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .border(1.dp, FourDmPalette.Divider, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Crossfade(
            targetState = icon,
            animationSpec = tween(150),
            label = "rowActionIcon",
        ) { currentIcon ->
            Icon(
                imageVector = currentIcon,
                contentDescription = description,
                tint = FourDmPalette.TextSecondary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun EmptyDownloads(
    filter: DownloadFilter,
    hasDownloads: Boolean,
    isSearching: Boolean,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .background(FourDmPalette.Page)
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.Download,
            contentDescription = null,
            tint = FourDmPalette.Icon,
            modifier = Modifier.size(44.dp),
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = when {
                isSearching -> "No matches"
                hasDownloads && filter != DownloadFilter.ALL -> "Nothing here yet"
                else -> "No downloads yet"
            },
            color = FourDmPalette.TextPrimary,
            fontSize = 20.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = when {
                isSearching -> "Try a different file name, link or type."
                hasDownloads && filter != DownloadFilter.ALL ->
                    "Try another filter to see your downloads."
                else -> "Browse the web or paste a direct link. 4DM downloads it in the background."
            },
            color = FourDmPalette.TextSecondary,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
        )
        if (!hasDownloads) {
            Spacer(Modifier.height(20.dp))
            TextButton(onClick = onAddClick) {
                Text("Add download", color = FourDmPalette.PurpleAction)
            }
        }
    }
}

@Composable
private fun DownloadDetailsDialog(
    entity: DownloadEntity,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val file = remember(entity.filePath) { File(entity.filePath) }
    val exists = remember(file, entity.updatedAt) { file.exists() }
    val dateFormat = remember { SimpleDateFormat("MMM d, yyyy • HH:mm", Locale.getDefault()) }
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val dialogScale by animateFloatAsState(
        targetValue = if (shown) 1f else 0.9f,
        animationSpec = tween(180),
        label = "detailsScale",
    )
    val dialogAlpha by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(180),
        label = "detailsAlpha",
    )

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .width(310.dp)
                .graphicsLayer(
                    scaleX = dialogScale,
                    scaleY = dialogScale,
                    alpha = dialogAlpha,
                ),
            shape = RoundedCornerShape(2.dp),
            color = FourDmPalette.Page,
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = entity.fileName,
                    color = FourDmPalette.TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(12.dp))
                DetailLine("Status", statusLine(entity))
                DetailLine("Link", entity.url)
                DetailLine("Saved to", entity.filePath)
                DetailLine(
                    "Size",
                    if (entity.totalBytes > 0L) {
                        "${Format.bytes(entity.downloadedBytes)} / ${Format.bytes(entity.totalBytes)}"
                    } else {
                        Format.bytes(entity.downloadedBytes)
                    },
                )
                DetailLine("Speed", Format.speed(entity.speedBytesPerSec))
                if (entity.mimeType != null) DetailLine("Type", entity.mimeType)
                DetailLine("Policy", entity.conflictPolicy.name.lowercase(Locale.ROOT))
                if (entity.etag != null) DetailLine("ETag", entity.etag)
                if (entity.lastModified != null) DetailLine("Last modified", entity.lastModified)
                DetailLine("Created", dateFormat.format(Date(entity.createdAt)))
                DetailLine("Updated", dateFormat.format(Date(entity.updatedAt)))
                if (entity.errorMessage != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = entity.errorMessage,
                        color = FourDmPalette.DialogWarning,
                        fontSize = 14.sp,
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (exists) {
                        TextButton(onClick = onOpen) {
                            Text("Open", color = FourDmPalette.PurpleAction)
                        }
                        TextButton(onClick = { shareDownloadedFile(context, entity) }) {
                            Text("Share", color = FourDmPalette.PurpleAction)
                        }
                    }
                    TextButton(onClick = onDelete) {
                        Text("Delete", color = FourDmPalette.PurpleAction)
                    }
                    TextButton(onClick = onDismiss) {
                        Text("OK", color = FourDmPalette.PurpleAction)
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(
            text = label,
            color = FourDmPalette.Purple,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
        )
        Text(
            text = value,
            color = FourDmPalette.TextSecondary,
            fontSize = 16.sp,
            maxLines = 4,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun statusLine(entity: DownloadEntity): String = when (entity.status) {
    DownloadStatus.QUEUED -> "Queued"
    DownloadStatus.DOWNLOADING -> if (entity.speedBytesPerSec > 0L) {
        "Downloading • ${Format.speed(entity.speedBytesPerSec)}"
    } else {
        "Downloading…"
    }
    DownloadStatus.PAUSED -> "Paused"
    DownloadStatus.FINISHED -> {
        val size = if (entity.totalBytes > 0L) entity.totalBytes else entity.downloadedBytes
        "Completed • ${Format.bytes(size)}"
    }
    DownloadStatus.FAILED -> "Error"
}

private fun rowLeft(entity: DownloadEntity, percent: Int): String {
    val size = if (entity.totalBytes > 0L) entity.totalBytes else entity.downloadedBytes
    return "$percent% | ${Format.bytes(size)}"
}

private fun rowMiddle(entity: DownloadEntity): String = when (entity.status) {
    DownloadStatus.PAUSED -> "Paused"
    DownloadStatus.FINISHED -> "Completed"
    DownloadStatus.FAILED -> "Error"
    DownloadStatus.QUEUED -> "Queued"
    DownloadStatus.DOWNLOADING -> if (entity.speedBytesPerSec > 0L) {
        Format.speed(entity.speedBytesPerSec)
    } else {
        "Downloading"
    }
}

private fun rowRight(entity: DownloadEntity): String {
    if (entity.status != DownloadStatus.DOWNLOADING || entity.speedBytesPerSec <= 0L) return ""
    val speed = entity.speedBytesPerSec
    val totalSeconds = if (entity.totalBytes > 0L) entity.totalBytes / speed else 0L
    val remainingSeconds = if (entity.totalBytes > 0L) {
        (entity.totalBytes - entity.downloadedBytes).coerceAtLeast(0L) / speed
    } else {
        0L
    }
    return "${shortDuration(remainingSeconds)}/${shortDuration(totalSeconds)}"
}

private val HTTP_URL_PATTERN = Regex("https?://\\S+", RegexOption.IGNORE_CASE)

private fun extractHttpUrls(text: String?): List<String> {
    if (text.isNullOrBlank()) return emptyList()
    return HTTP_URL_PATTERN.findAll(text)
        .map { match ->
            match.value.trimEnd('.', ',', ';', ')', ']', '}', '"', '\'')
        }
        .filter { it.startsWith("http://", true) || it.startsWith("https://", true) }
        .distinct()
        .toList()
}

private fun shortDuration(totalSeconds: Long): String {
    val safe = totalSeconds.coerceAtLeast(0L)
    val hours = safe / 3600
    val minutes = (safe % 3600) / 60
    val seconds = safe % 60
    return when {
        hours > 0 -> "${hours}h${minutes.toString().padStart(2, '0')}m"
        minutes > 0 -> "${minutes}m${seconds.toString().padStart(2, '0')}s"
        else -> "${seconds}s"
    }
}

private fun fileIconFor(fileName: String): ImageVector {
    val extension = fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)
    return when (extension) {
        "jpg", "jpeg", "png", "gif", "webp", "bmp", "svg", "heic" -> Icons.Rounded.Image
        "mp4", "mkv", "webm", "avi", "mov", "3gp", "ts", "m4v" -> Icons.Rounded.Movie
        "mp3", "m4a", "aac", "flac", "ogg", "wav", "opus" -> Icons.Rounded.MusicNote
        "zip", "rar", "7z", "tar", "gz", "xz" -> Icons.Rounded.FolderZip
        "apk", "xapk", "apks" -> Icons.Rounded.Android
        "pdf", "doc", "docx", "txt", "md", "html", "json", "xml", "csv" -> Icons.Rounded.Description
        else -> Icons.Rounded.InsertDriveFile
    }
}

private fun openDownloadedFile(context: Context, entity: DownloadEntity) {
    val file = File(entity.filePath)
    if (!file.exists()) {
        Toast.makeText(context, "File not found", Toast.LENGTH_SHORT).show()
        return
    }
    val uri = runCatching {
        FileProvider.getUriForFile(context, "${context.packageName}.files", file)
    }.getOrNull()
    if (uri == null) {
        Toast.makeText(context, "Unable to open file", Toast.LENGTH_SHORT).show()
        return
    }
    val mimeType = entity.mimeType?.takeIf { it.isNotBlank() }
        ?: context.contentResolver.getType(uri)
        ?: MimeTypeMap.getSingleton().getMimeTypeFromExtension(file.extension.lowercase(Locale.ROOT))
        ?: "*/*"
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, mimeType)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    runCatching {
        context.startActivity(Intent.createChooser(intent, "Open with"))
    }.onFailure {
        Toast.makeText(context, "No app can open this file", Toast.LENGTH_SHORT).show()
    }
}

private fun shareDownloadedFile(context: Context, entity: DownloadEntity) {
    val file = File(entity.filePath)
    if (!file.exists()) {
        Toast.makeText(context, "File not found", Toast.LENGTH_SHORT).show()
        return
    }
    val uri = runCatching {
        FileProvider.getUriForFile(context, "${context.packageName}.files", file)
    }.getOrNull()
    if (uri == null) {
        Toast.makeText(context, "Unable to share file", Toast.LENGTH_SHORT).show()
        return
    }
    val mimeType = entity.mimeType?.takeIf { it.isNotBlank() }
        ?: context.contentResolver.getType(uri)
        ?: MimeTypeMap.getSingleton().getMimeTypeFromExtension(file.extension.lowercase(Locale.ROOT))
        ?: "*/*"
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    runCatching {
        context.startActivity(Intent.createChooser(intent, "Share file"))
    }.onFailure {
        Toast.makeText(context, "No app can share this file", Toast.LENGTH_SHORT).show()
    }
}
