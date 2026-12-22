package com.fourdm.app.ui

import android.content.Context
import android.content.Intent
import android.webkit.MimeTypeMap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.fourdm.app.data.ConflictPolicy
import com.fourdm.app.download.DownloadEngine
import com.fourdm.app.download.Format
import com.fourdm.app.storage.StorageAccess
import com.fourdm.app.ui.theme.FourDmColors
import java.io.File
import java.io.IOException
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

private data class LinkInfo(
    val size: Long?,
    val fileName: String?,
    val mimeType: String?,
)

@Composable
fun AddDownloadDialog(
    hasStorageAccess: Boolean,
    initialConflictPolicy: ConflictPolicy,
    initialUrl: String = "",
    onRequestStorageAccess: () -> Unit,
    onOpenLink: (String) -> Unit,
    onDismiss: () -> Unit,
    onAdd: (NewDownloadRequest, Boolean) -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var link by rememberSaveable { mutableStateOf(initialUrl) }
    var referrer by rememberSaveable { mutableStateOf("") }
    var fileName by rememberSaveable { mutableStateOf("") }
    var extension by rememberSaveable { mutableStateOf("") }
    var folder by remember {
        mutableStateOf(StorageAccess.downloadDirectory(context))
    }
    var wifiOnly by rememberSaveable { mutableStateOf(false) }
    var retry by rememberSaveable { mutableStateOf(true) }
    var useProxy by rememberSaveable { mutableStateOf(false) }
    var advanced by rememberSaveable { mutableStateOf(false) }
    var parts by rememberSaveable { mutableIntStateOf(8) }
    var speedLimit by rememberSaveable { mutableLongStateOf(0L) }
    var policyName by rememberSaveable { mutableStateOf(initialConflictPolicy.name) }
    var size by remember { mutableStateOf<Long?>(null) }
    var mimeType by remember { mutableStateOf<String?>(null) }
    var connected by remember { mutableStateOf(false) }
    var connecting by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var showFolderPicker by remember { mutableStateOf(false) }

    val policy = runCatching { ConflictPolicy.valueOf(policyName) }
        .getOrDefault(ConflictPolicy.RENAME)
    val storage = remember(folder) {
        val free = runCatching { folder.usableSpace }.getOrDefault(0L)
        val total = runCatching { folder.totalSpace }.getOrDefault(0L)
        Triple(free, total, if (total > 0L) (free * 100L / total).toInt() else 0)
    }

    fun fullFileName(): String {
        val base = DownloadEngine.sanitizeFileName(
            fileName.trim().ifBlank { DownloadEngine.fileNameFromUrl(link.trim()) },
        )
        val ext = extension.trim().trimStart('.').trim()
        if (ext.isEmpty()) return base
        val stem = base.substringBeforeLast('.', base)
        return "$stem.$ext"
    }

    fun buildRequest(): NewDownloadRequest = NewDownloadRequest(
        url = link.trim(),
        suggestedFileName = fullFileName(),
        mimeType = mimeType,
        referer = referrer.trim().ifBlank { null },
        conflictPolicy = policy,
        wifiOnly = wifiOnly,
        retryEnabled = retry,
        useProxy = useProxy,
        maxParts = if (advanced) parts else 0,
        speedLimitBytesPerSec = if (advanced) speedLimit else 0L,
        destinationDirectory = folder,
    )

    fun connect() {
        val target = link.trim()
        if (!DownloadsViewModel.isValidHttpUrl(target)) {
            error = "Enter a valid http or https link"
            return
        }
        if (connecting) return
        connecting = true
        error = null
        scope.launch {
            val result = withContext(Dispatchers.IO) { fetchLinkInfo(target, referrer.trim()) }
            connecting = false
            result.fold(
                onSuccess = { info ->
                    size = info.size
                    mimeType = info.mimeType
                    if (!info.fileName.isNullOrBlank()) {
                        val name = info.fileName
                        val dot = name.lastIndexOf('.')
                        if (dot > 0) {
                            fileName = name.substring(0, dot)
                            extension = name.substring(dot + 1)
                        } else {
                            fileName = name
                            extension = ""
                        }
                    } else if (fileName.isBlank()) {
                        val name = DownloadEngine.fileNameFromUrl(target)
                        val dot = name.lastIndexOf('.')
                        if (dot > 0) {
                            fileName = name.substring(0, dot)
                            extension = name.substring(dot + 1)
                        } else {
                            fileName = name
                        }
                    }
                    connected = true
                },
                onFailure = { failure ->
                    connected = false
                    error = failure.message?.takeIf { it.isNotBlank() } ?: "Could not connect to the link"
                },
            )
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .width(310.dp)
                .then(rememberDialogMotionModifier()),
            shape = RoundedCornerShape(4.dp),
            color = FourDmColors.DialogSurface,
        ) {
            Column(
                modifier = Modifier
                    .imePadding()
                    .heightIn(max = 650.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Download file",
                        color = FourDmColors.TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = {
                            if (DownloadsViewModel.isValidHttpUrl(link.trim())) {
                                onDismiss()
                                onOpenLink(link.trim())
                            }
                        },
                        enabled = DownloadsViewModel.isValidHttpUrl(link.trim()),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.OpenInNew,
                            contentDescription = "Open link in browser",
                            tint = FourDmColors.PurpleAction,
                        )
                    }
                }

                val errorMessage = error
                if (errorMessage != null) {
                    Text(
                        text = errorMessage,
                        color = FourDmColors.DialogWarning,
                        fontSize = 14.sp,
                        modifier = Modifier
                            .clickable(enabled = DownloadsViewModel.isValidHttpUrl(link.trim())) {
                                onDismiss()
                                onOpenLink(link.trim())
                            }
                            .padding(vertical = 4.dp),
                    )
                }

                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Link:",
                        color = FourDmColors.TextPrimary,
                        fontSize = 14.sp,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(link))
                        },
                        enabled = link.isNotBlank(),
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            Icons.Rounded.ContentCopy,
                            contentDescription = "Copy link",
                            tint = FourDmColors.Icon,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    IconButton(
                        onClick = { shareText(context, link) },
                        enabled = link.isNotBlank(),
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            Icons.Rounded.Share,
                            contentDescription = "Share link",
                            tint = FourDmColors.Icon,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                UnderlinedField(
                    value = link,
                    onValueChange = {
                        link = it
                        error = null
                        connected = false
                    },
                    hint = "https://example.com/file.zip",
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Go,
                    onImeAction = { connect() },
                )

                Spacer(Modifier.height(14.dp))
                Text(
                    text = "Referrer page link",
                    color = FourDmColors.TextPrimary,
                    fontSize = 14.sp,
                )
                UnderlinedField(
                    value = referrer,
                    onValueChange = { referrer = it },
                    hint = "leave empty if not sure",
                    keyboardType = KeyboardType.Uri,
                )

                Spacer(Modifier.height(14.dp))
                Text(
                    text = "Save as:",
                    color = FourDmColors.TextPrimary,
                    fontSize = 14.sp,
                )
                Row(verticalAlignment = Alignment.Bottom) {
                    UnderlinedField(
                        value = fileName,
                        onValueChange = { fileName = it },
                        hint = "file name",
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(12.dp))
                    UnderlinedField(
                        value = extension,
                        onValueChange = { extension = it },
                        hint = "ext",
                        modifier = Modifier.width(72.dp),
                    )
                }

                Spacer(Modifier.height(14.dp))
                Text(
                    text = "Size: ${size?.let { Format.bytes(it) } ?: "Unknown"}",
                    color = FourDmColors.TextPrimary,
                    fontSize = 14.sp,
                )
                Row {
                    Text("Storage: ", color = FourDmColors.TextSecondary, fontSize = 14.sp)
                    Text(
                        text = Format.bytes(storage.first),
                        color = FourDmColors.DialogWarning,
                        fontSize = 14.sp,
                    )
                    Text(
                        text = " / ${Format.bytes(storage.second)}, ${storage.third}% free",
                        color = FourDmColors.TextSecondary,
                        fontSize = 14.sp,
                    )
                }

                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Folder,
                        contentDescription = null,
                        tint = FourDmColors.Icon,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = folder.absolutePath,
                        color = FourDmColors.TextSecondary,
                        fontSize = 13.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { showFolderPicker = true }) {
                        Icon(
                            imageVector = Icons.Rounded.Folder,
                            contentDescription = "Choose save folder",
                            tint = FourDmColors.PurpleAction,
                        )
                    }
                }
                if (!hasStorageAccess) {
                    TextButton(onClick = onRequestStorageAccess) {
                        Text("Allow file access to use Downloads", color = FourDmColors.PurpleAction)
                    }
                }

                Spacer(Modifier.height(6.dp))
                SettingCheck("Wi-Fi only", wifiOnly) { wifiOnly = it }
                SettingCheck("Retry", retry) { retry = it }
                SettingCheck("Use proxy", useProxy) { useProxy = it }
                SettingCheck("Advanced options", advanced) { advanced = it }

                AnimatedVisibility(visible = advanced) {
                    Column {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Parts: $parts",
                            color = FourDmColors.TextPrimary,
                            fontSize = 14.sp,
                        )
                        Slider(
                            value = parts.toFloat(),
                            onValueChange = { parts = it.toInt() },
                            valueRange = 1f..32f,
                            steps = 30,
                        )
                        Text(
                            text = "Speed limit: ${
                                if (speedLimit <= 0L) "Unlimited" else Format.speed(speedLimit)
                            }",
                            color = FourDmColors.TextPrimary,
                            fontSize = 14.sp,
                        )
                        Slider(
                            value = speedLimit.toFloat(),
                            onValueChange = { speedLimit = it.toLong() },
                            valueRange = 0f..10_485_760f,
                            steps = 39,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "If a file already exists",
                            color = FourDmColors.TextPrimary,
                            fontSize = 14.sp,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = policy == ConflictPolicy.RENAME,
                                onClick = { policyName = ConflictPolicy.RENAME.name },
                                label = { Text("Rename") },
                            )
                            FilterChip(
                                selected = policy == ConflictPolicy.OVERWRITE,
                                onClick = { policyName = ConflictPolicy.OVERWRITE.name },
                                label = { Text("Overwrite") },
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        enabled = DownloadsViewModel.isValidHttpUrl(link.trim()),
                        onClick = {
                            onAdd(buildRequest(), false)
                            onDismiss()
                        },
                    ) {
                        Text("ADD", color = FourDmColors.PurpleAction)
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onDismiss) {
                        Text("CANCEL", color = FourDmColors.PurpleAction)
                    }
                    TextButton(
                        enabled = DownloadsViewModel.isValidHttpUrl(link.trim()) && !connecting,
                        onClick = {
                            if (connected) {
                                onAdd(buildRequest(), true)
                                onDismiss()
                            } else {
                                connect()
                            }
                        },
                    ) {
                        Text(
                            text = when {
                                connecting -> "CONNECTING…"
                                connected -> "START"
                                else -> "CONNECT"
                            },
                            color = FourDmColors.PurpleAction,
                        )
                    }
                }
            }
        }
    }

    if (showFolderPicker) {
        FolderPickerDialog(
            start = folder,
            onPick = {
                folder = it
                showFolderPicker = false
            },
            onDismiss = { showFolderPicker = false },
        )
    }
}

@Composable
private fun UnderlinedField(
    value: String,
    onValueChange: (String) -> Unit,
    hint: String,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    onImeAction: () -> Unit = {},
) {
    Column(modifier = modifier) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                color = FourDmColors.TextPrimary,
                fontSize = 16.sp,
            ),
            cursorBrush = SolidColor(FourDmColors.Purple),
            keyboardOptions = KeyboardOptions(
                keyboardType = keyboardType,
                imeAction = imeAction,
            ),
            keyboardActions = KeyboardActions(
                onGo = { onImeAction() },
                onDone = { onImeAction() },
                onNext = { onImeAction() },
            ),
            decorationBox = { inner ->
                if (value.isEmpty()) {
                    Text(
                        text = hint,
                        color = FourDmColors.TextSecondary,
                        fontSize = 16.sp,
                    )
                }
                inner()
            },
        )
        HorizontalDivider(thickness = 1.dp, color = FourDmColors.Divider)
    }
}

@Composable
private fun SettingCheck(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = null,
            colors = CheckboxDefaults.colors(
                checkedColor = FourDmColors.PurpleAction,
                checkmarkColor = FourDmColors.OnAccent,
                uncheckedColor = FourDmColors.Icon,
            ),
        )
        Text(
            text = label,
            color = FourDmColors.TextPrimary,
            fontSize = 16.sp,
        )
    }
}

@Composable
internal fun FolderPickerDialog(
    start: File,
    onPick: (File) -> Unit,
    onDismiss: () -> Unit,
) {
    var current by remember { mutableStateOf(start) }
    val children = remember(current) {
        current.listFiles { file -> file.isDirectory }
            ?.sortedBy { it.name.lowercase(Locale.ROOT) }
            ?: emptyList()
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .width(310.dp)
                .then(rememberDialogMotionModifier()),
            shape = RoundedCornerShape(4.dp),
            color = FourDmColors.DialogSurface,
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text(
                    text = "Choose folder",
                    color = FourDmColors.TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = current.absolutePath,
                    color = FourDmColors.TextSecondary,
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(8.dp))
                Column(
                    modifier = Modifier
                        .heightIn(max = 300.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    val parent = current.parentFile
                    if (parent != null && parent.canRead()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { current = parent }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Rounded.Folder,
                                contentDescription = null,
                                tint = FourDmColors.Icon,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Text("..", color = FourDmColors.TextPrimary, fontSize = 16.sp)
                        }
                    }
                    children.forEach { child ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { current = child }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Rounded.Folder,
                                contentDescription = null,
                                tint = FourDmColors.Icon,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = child.name,
                                color = FourDmColors.TextPrimary,
                                fontSize = 16.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("CANCEL", color = FourDmColors.PurpleAction)
                    }
                    TextButton(onClick = { onPick(current) }) {
                        Text("USE FOLDER", color = FourDmColors.PurpleAction)
                    }
                }
            }
        }
    }
}

private val LINK_CLIENT = OkHttpClient.Builder()
    .connectTimeout(20, TimeUnit.SECONDS)
    .readTimeout(20, TimeUnit.SECONDS)
    .followRedirects(true)
    .followSslRedirects(true)
    .build()

private fun fetchLinkInfo(url: String, referrer: String): Result<LinkInfo> = runCatching {
    val base = Request.Builder()
        .url(url)
        .header("User-Agent", DownloadEngine.DEFAULT_USER_AGENT)
        .apply {
            if (referrer.isNotBlank()) header("Referer", referrer)
        }

    var response = LINK_CLIENT.newCall(base.head().build()).execute()
    val headLength = response.body?.contentLength() ?: -1L
    if (!response.isSuccessful || headLength <= 0L) {
        response.close()
        response = LINK_CLIENT.newCall(
            base.header("Range", "bytes=0-0").build(),
        ).execute()
    }

    response.use { resp ->
        if (!resp.isSuccessful && resp.code != 206) {
            throw IOException("Server returned HTTP ${resp.code}")
        }
        val name = DownloadEngine.fileNameFromContentDisposition(
            resp.header("Content-Disposition"),
        )
        val type = resp.header("Content-Type")
            ?.substringBefore(';')
            ?.trim()
            ?.takeIf { it.isNotBlank() }
        val size = DownloadEngine.parseContentRangeTotal(resp.header("Content-Range"))
            ?: resp.body?.contentLength()?.takeIf { it > 0L }
        LinkInfo(size = size, fileName = name, mimeType = type)
    }
}

private fun shareText(context: Context, text: String) {
    if (text.isBlank()) return
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    runCatching {
        context.startActivity(Intent.createChooser(intent, "Share link"))
    }
}
