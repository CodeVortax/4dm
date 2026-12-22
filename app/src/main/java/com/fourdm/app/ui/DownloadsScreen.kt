package com.fourdm.app.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.fourdm.app.data.DownloadEntity
import com.fourdm.app.data.DownloadStatus
import com.fourdm.app.download.Format
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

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
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }

    val counts = remember(downloads) {
        mapOf(
            DownloadFilter.ALL to downloads.size,
            DownloadFilter.ACTIVE to downloads.count {
                it.status == DownloadStatus.DOWNLOADING || it.status == DownloadStatus.QUEUED
            },
            DownloadFilter.FINISHED to downloads.count { it.status == DownloadStatus.FINISHED },
            DownloadFilter.FAILED to downloads.count { it.status == DownloadStatus.FAILED },
        )
    }

    val filtered = remember(downloads, filter, query) {
        val base = when (filter) {
            DownloadFilter.ALL -> downloads
            DownloadFilter.ACTIVE -> downloads.filter {
                it.status == DownloadStatus.DOWNLOADING || it.status == DownloadStatus.QUEUED
            }
            DownloadFilter.FINISHED -> downloads.filter { it.status == DownloadStatus.FINISHED }
            DownloadFilter.FAILED -> downloads.filter { it.status == DownloadStatus.FAILED }
        }
        val needle = query.trim()
        if (needle.isEmpty()) {
            base
        } else {
            base.filter { entity ->
                entity.fileName.contains(needle, ignoreCase = true) ||
                    entity.url.contains(needle, ignoreCase = true) ||
                    entity.mimeType?.contains(needle, ignoreCase = true) == true
            }
        }
    }

    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DownloadFilter.entries.forEach { item ->
                val label = when (item) {
                    DownloadFilter.ALL -> "All"
                    DownloadFilter.ACTIVE -> "Active"
                    DownloadFilter.FINISHED -> "Finished"
                    DownloadFilter.FAILED -> "Failed"
                }
                val count = counts[item] ?: 0
                FilterChip(
                    selected = filter == item,
                    onClick = { onFilterChange(item) },
                    label = { Text(if (count > 0) "$label · $count" else label) },
                )
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            singleLine = true,
            placeholder = { Text("Search downloads") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                    }
                }
            },
            shape = MaterialTheme.shapes.medium,
        )

        if (filtered.isEmpty()) {
            EmptyDownloads(
                filter = filter,
                hasDownloads = downloads.isNotEmpty(),
                isSearching = query.isNotBlank(),
                onAddClick = onAddClick,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(filtered, key = { it.id }) { entity ->
                    DownloadCard(
                        entity = entity,
                        onPause = { onPause(entity.id) },
                        onResume = { onResume(entity.id) },
                        onRetry = { onRetry(entity.id) },
                        onDelete = { onDelete(entity.id) },
                        onOpen = { openDownloadedFile(context, entity) },
                    )
                }
            }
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
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(88.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(38.dp),
                )
            }
        }
        Spacer(Modifier.height(20.dp))
        Text(
            text = when {
                isSearching -> "No matches"
                hasDownloads && filter != DownloadFilter.ALL -> "Nothing here yet"
                else -> "No downloads yet"
            },
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = when {
                isSearching -> "Try a different file name, link or type."
                hasDownloads && filter != DownloadFilter.ALL ->
                    "Try another filter to see your downloads."
                else -> "Browse the web or paste a direct link — 4DM downloads it in the background."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (!hasDownloads) {
            Spacer(Modifier.height(24.dp))
            FilledTonalButton(onClick = onAddClick) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Add download")
            }
        }
    }
}

@Composable
private fun DownloadCard(
    entity: DownloadEntity,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRetry: () -> Unit,
    onDelete: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showDetails by remember { mutableStateOf(false) }

    val colors = MaterialTheme.colorScheme
    val status = entity.status
    val isActive = status == DownloadStatus.DOWNLOADING || status == DownloadStatus.QUEUED
    val hasKnownTotal = entity.totalBytes > 0L
    val fraction = if (hasKnownTotal) {
        (entity.downloadedBytes.toFloat() / entity.totalBytes.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val percent = (fraction * 100f).roundToInt()

    val accent = when (status) {
        DownloadStatus.FAILED -> colors.error
        DownloadStatus.PAUSED -> colors.outline
        else -> colors.primary
    }
    val iconContainer = when (status) {
        DownloadStatus.FINISHED -> colors.secondaryContainer
        DownloadStatus.FAILED -> colors.errorContainer
        DownloadStatus.PAUSED -> colors.surfaceVariant
        else -> colors.primaryContainer
    }
    val iconTint = when (status) {
        DownloadStatus.FINISHED -> colors.onSecondaryContainer
        DownloadStatus.FAILED -> colors.onErrorContainer
        DownloadStatus.PAUSED -> colors.onSurfaceVariant
        else -> colors.onPrimaryContainer
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLow),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(iconContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = fileIconFor(entity.fileName),
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(24.dp),
                    )
                }

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entity.fileName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = statusLine(entity),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (status == DownloadStatus.FAILED) colors.error else colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(Modifier.width(4.dp))

                when (status) {
                    DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED -> {
                        IconButton(onClick = onPause) {
                            Icon(Icons.Rounded.Pause, contentDescription = "Pause")
                        }
                    }

                    DownloadStatus.PAUSED -> {
                        FilledTonalIconButton(onClick = onResume, modifier = Modifier.size(40.dp)) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Resume")
                        }
                    }

                    DownloadStatus.FAILED -> {
                        FilledTonalIconButton(onClick = onRetry, modifier = Modifier.size(40.dp)) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Retry")
                        }
                    }

                    DownloadStatus.FINISHED -> {
                        IconButton(onClick = onOpen) {
                            Icon(Icons.Rounded.OpenInNew, contentDescription = "Open")
                        }
                    }
                }

                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "More options")
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                    ) {
                        when (status) {
                            DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED -> {
                                DropdownMenuItem(
                                    text = { Text("Pause") },
                                    onClick = {
                                        menuExpanded = false
                                        onPause()
                                    },
                                    leadingIcon = { Icon(Icons.Rounded.Pause, contentDescription = null) },
                                )
                            }

                            DownloadStatus.PAUSED -> {
                                DropdownMenuItem(
                                    text = { Text("Resume") },
                                    onClick = {
                                        menuExpanded = false
                                        onResume()
                                    },
                                    leadingIcon = { Icon(Icons.Rounded.PlayArrow, contentDescription = null) },
                                )
                            }

                            DownloadStatus.FAILED -> {
                                DropdownMenuItem(
                                    text = { Text("Retry") },
                                    onClick = {
                                        menuExpanded = false
                                        onRetry()
                                    },
                                    leadingIcon = { Icon(Icons.Rounded.Refresh, contentDescription = null) },
                                )
                            }

                            DownloadStatus.FINISHED -> {
                                DropdownMenuItem(
                                    text = { Text("Open") },
                                    onClick = {
                                        menuExpanded = false
                                        onOpen()
                                    },
                                    leadingIcon = { Icon(Icons.Rounded.OpenInNew, contentDescription = null) },
                                )
                            }
                        }
                        DropdownMenuItem(
                            text = { Text("Details") },
                            onClick = {
                                menuExpanded = false
                                showDetails = true
                            },
                            leadingIcon = { Icon(Icons.Rounded.Info, contentDescription = null) },
                        )
                        DropdownMenuItem(
                            text = { Text("Delete", color = colors.error) },
                            onClick = {
                                menuExpanded = false
                                showDeleteDialog = true
                            },
                            leadingIcon = {
                                Icon(Icons.Rounded.Delete, contentDescription = null, tint = colors.error)
                            },
                        )
                    }
                }
            }

            if (status != DownloadStatus.FINISHED) {
                Spacer(Modifier.height(12.dp))

                val barModifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))

                when {
                    isActive && !hasKnownTotal -> {
                        LinearProgressIndicator(
                            modifier = barModifier,
                            color = accent,
                            trackColor = colors.surfaceVariant,
                        )
                    }

                    hasKnownTotal || entity.downloadedBytes > 0L -> {
                        LinearProgressIndicator(
                            progress = { if (hasKnownTotal) fraction else 0f },
                            modifier = barModifier,
                            color = accent,
                            trackColor = colors.surfaceVariant,
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = progressLeft(entity),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = progressRight(entity, percent),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                    )
                }

                if (status == DownloadStatus.FAILED && !entity.errorMessage.isNullOrBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = entity.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.error,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete download?") },
            text = { Text("This removes “${entity.fileName}” and its file from your device.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDelete()
                    },
                ) {
                    Text("Delete", color = colors.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    if (showDetails) {
        DownloadDetailsSheet(
            entity = entity,
            onOpen = onOpen,
            onDelete = {
                showDetails = false
                showDeleteDialog = true
            },
            onDismiss = { showDetails = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DownloadDetailsSheet(
    entity: DownloadEntity,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val file = remember(entity.filePath) { File(entity.filePath) }
    val exists = remember(file, entity.updatedAt) { file.exists() }
    val dateFormat = remember { SimpleDateFormat("MMM d, yyyy • HH:mm", Locale.getDefault()) }
    val hasTotal = entity.totalBytes > 0L
    val fraction = if (hasTotal) {
        (entity.downloadedBytes.toFloat() / entity.totalBytes.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = fileIconFor(entity.fileName),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entity.fileName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = statusLine(entity),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (hasTotal) {
                Spacer(Modifier.height(16.dp))
                LinearProgressIndicator(
                    progress = { fraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                )
            }

            Spacer(Modifier.height(16.dp))
            HorizontalDivider()
            Spacer(Modifier.height(12.dp))
            DetailRow("Link", entity.url)
            DetailRow("Saved to", entity.filePath)
            DetailRow(
                "Size",
                if (hasTotal) {
                    "${Format.bytes(entity.downloadedBytes)} of ${Format.bytes(entity.totalBytes)}"
                } else {
                    Format.bytes(entity.downloadedBytes)
                },
            )
            if (entity.mimeType != null) DetailRow("Type", entity.mimeType)
            DetailRow("Conflict policy", entity.conflictPolicy.name.lowercase(Locale.ROOT))
            if (entity.etag != null) DetailRow("ETag", entity.etag)
            if (entity.lastModified != null) DetailRow("Last modified", entity.lastModified)
            DetailRow("Created", dateFormat.format(Date(entity.createdAt)))
            DetailRow("Updated", dateFormat.format(Date(entity.updatedAt)))
            if (entity.errorMessage != null) DetailRow("Error", entity.errorMessage)

            Spacer(Modifier.height(12.dp))
            HorizontalDivider()
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        clipboard?.setPrimaryClip(ClipData.newPlainText("Download link", entity.url))
                        Toast.makeText(context, "Link copied", Toast.LENGTH_SHORT).show()
                    },
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Copy link")
                }
                if (exists) {
                    TextButton(
                        onClick = {
                            if (entity.status == DownloadStatus.FINISHED) onOpen()
                            else shareDownloadedFile(context, entity)
                        },
                    ) {
                        Icon(
                            imageVector = if (entity.status == DownloadStatus.FINISHED) {
                                Icons.Rounded.OpenInNew
                            } else {
                                Icons.Rounded.Share
                            },
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (entity.status == DownloadStatus.FINISHED) "Open" else "Share")
                    }
                }
            }
            TextButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text("Delete download", color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Column(modifier = Modifier.padding(vertical = 5.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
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

    DownloadStatus.FAILED -> "Failed"
}

private fun progressLeft(entity: DownloadEntity): String =
    if (entity.totalBytes > 0L) {
        "${Format.bytes(entity.downloadedBytes)} / ${Format.bytes(entity.totalBytes)}"
    } else {
        Format.bytes(entity.downloadedBytes)
    }

private fun progressRight(entity: DownloadEntity, percent: Int): String = when (entity.status) {
    DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED -> {
        val remaining = if (entity.totalBytes > 0L) {
            entity.totalBytes - entity.downloadedBytes
        } else {
            -1L
        }
        val eta = Format.eta(remaining, entity.speedBytesPerSec)
        when {
            entity.speedBytesPerSec > 0L && eta != null -> "$percent% • ETA $eta"
            entity.speedBytesPerSec > 0L -> "$percent% • ${Format.speed(entity.speedBytesPerSec)}"
            else -> "$percent%"
        }
    }

    else -> "$percent%"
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
