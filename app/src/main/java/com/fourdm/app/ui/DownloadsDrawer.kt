package com.fourdm.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animate
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fourdm.app.data.DownloadEntity
import com.fourdm.app.download.Format
import com.fourdm.app.ui.theme.FourDmPalette
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

internal enum class DownloadType(val label: String) {
    EVERYTHING("Everything"),
    COMPRESSED("Compressed"),
    DOCUMENTS("Documents"),
    MUSIC("Music"),
    VIDEOS("Videos"),
    SUBTITLES("Subtitles"),
    PHOTOS("Photos"),
    PROGRAMS("Programs"),
    OTHERS("Others"),
    ;

    fun matches(entity: DownloadEntity): Boolean =
        this == EVERYTHING || categoryFor(entity.fileName) == this

    companion object {
        fun categoryFor(fileName: String): DownloadType {
            val ext = fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)
            return when (ext) {
                "zip", "rar", "7z", "tar", "gz", "xz", "bz2", "zst" -> COMPRESSED
                "pdf", "doc", "docx", "txt", "md", "html", "htm", "json", "xml", "csv",
                "ppt", "pptx", "xls", "xlsx", "epub" -> DOCUMENTS
                "mp3", "m4a", "aac", "flac", "ogg", "wav", "opus", "mid" -> MUSIC
                "mp4", "mkv", "webm", "avi", "mov", "3gp", "ts", "m4v", "flv" -> VIDEOS
                "srt", "vtt", "ass", "ssa", "sub" -> SUBTITLES
                "jpg", "jpeg", "png", "gif", "webp", "bmp", "svg", "heic" -> PHOTOS
                "apk", "xapk", "apks", "exe", "dmg", "deb", "rpm", "sh", "jar" -> PROGRAMS
                else -> OTHERS
            }
        }
    }
}

@Composable
internal fun DownloadsNavigationDrawer(
    downloads: List<DownloadEntity>,
    selectedType: DownloadType,
    onTypeSelected: (DownloadType) -> Unit,
    saveLocation: String,
    onSaveLocationChange: (String) -> Unit,
    maxDownloads: Int,
    onMaxDownloadsChange: (Int) -> Unit,
    maxParts: Int,
    onMaxPartsChange: (Int) -> Unit,
    speedLimit: Long,
    onSpeedLimitChange: (Long) -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val drawerWidthPx = with(LocalDensity.current) { 260.dp.toPx() }
    val scope = rememberCoroutineScope()
    var showFolderPicker by remember { mutableStateOf(false) }
    var typesExpanded by rememberSaveable { mutableStateOf(true) }
    var downloadExpanded by rememberSaveable { mutableStateOf(true) }
    val counts = remember(downloads) {
        DownloadType.entries.associateWith { type -> downloads.count { type.matches(it) } }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.45f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxHeight()
                .width(260.dp)
                .offset { IntOffset(dragOffset.roundToInt(), 0) }
                .background(FourDmPalette.White)
                .statusBarsPadding()
                .navigationBarsPadding()
                .draggable(
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState { delta ->
                        dragOffset = (dragOffset + delta).coerceIn(-drawerWidthPx, 0f)
                    },
                    onDragStopped = {
                        if (dragOffset < -drawerWidthPx * 0.33f) {
                            onDismiss()
                        } else {
                            scope.launch {
                                animate(dragOffset, 0f) { value, _ -> dragOffset = value }
                            }
                        }
                    },
                )
                .verticalScroll(rememberScrollState()),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .background(FourDmPalette.DrawerHeader)
                    .clickable {
                        onDismiss()
                        onOpenSettings()
                    }
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = null,
                    tint = FourDmPalette.Icon,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Settings",
                    color = FourDmPalette.TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                )
            }

            DrawerSection(
                label = "TYPES",
                expanded = typesExpanded,
                onToggle = { typesExpanded = !typesExpanded },
            ) {
                DownloadType.entries.forEach { type ->
                    val count = counts[type] ?: 0
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .background(
                                if (selectedType == type) {
                                    FourDmPalette.DrawerActive
                                } else {
                                    FourDmPalette.White
                                },
                            )
                            .clickable {
                                onTypeSelected(type)
                                onDismiss()
                            }
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = type.label,
                            color = FourDmPalette.TextPrimary,
                            fontSize = 16.sp,
                            modifier = Modifier.weight(1f),
                        )
                        if (count > 0) {
                            Text(
                                text = count.toString(),
                                color = FourDmPalette.TextSecondary,
                                fontSize = 12.sp,
                            )
                        }
                    }
                }
            }

            DrawerSection(
                label = "DOWNLOAD",
                expanded = downloadExpanded,
                onToggle = { downloadExpanded = !downloadExpanded },
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showFolderPicker = true }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Folder,
                        contentDescription = null,
                        tint = FourDmPalette.Icon,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Save location",
                            color = FourDmPalette.TextSecondary,
                            fontSize = 12.sp,
                        )
                        Text(
                            text = saveLocation,
                            color = FourDmPalette.TextPrimary,
                            fontSize = 13.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                DrawerSlider(
                    label = "Number of downloads",
                    valueText = maxDownloads.toString(),
                    value = maxDownloads.toFloat(),
                    valueRange = 1f..5f,
                    steps = 3,
                    onValueChange = { onMaxDownloadsChange(it.roundToInt()) },
                )
                DrawerSlider(
                    label = "Number of parts",
                    valueText = maxParts.toString(),
                    value = maxParts.toFloat(),
                    valueRange = 1f..32f,
                    steps = 30,
                    onValueChange = { onMaxPartsChange(it.roundToInt()) },
                )
                DrawerSlider(
                    label = "Speed limit",
                    valueText = if (speedLimit <= 0L) "Unlimited" else Format.speed(speedLimit),
                    value = speedLimit.toFloat(),
                    valueRange = 0f..10_485_760f,
                    steps = 39,
                    onValueChange = { onSpeedLimitChange(it.toLong()) },
                )
            }
        }
    }

    if (showFolderPicker) {
        FolderPickerDialog(
            start = runCatching { File(saveLocation) }
                .getOrDefault(File("/")),
            onPick = {
                onSaveLocationChange(it.absolutePath)
                showFolderPicker = false
            },
            onDismiss = { showFolderPicker = false },
        )
    }
}

@Composable
private fun DrawerSection(
    label: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit,
) {
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "sectionChevron",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clickable(onClick = onToggle)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = FourDmPalette.TextPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f),
        )
        Icon(
            imageVector = Icons.Rounded.KeyboardArrowDown,
            contentDescription = null,
            tint = FourDmPalette.Icon,
            modifier = Modifier
                .size(24.dp)
                .rotate(rotation),
        )
    }
    AnimatedVisibility(visible = expanded) {
        Column { content() }
    }
}

@Composable
private fun DrawerSlider(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    onValueChange: (Float) -> Unit,
) {
    var localValue by remember(value) { mutableFloatStateOf(value) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 2.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = label,
                color = FourDmPalette.TextPrimary,
                fontSize = 14.sp,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = valueText,
                color = FourDmPalette.TextSecondary,
                fontSize = 12.sp,
            )
        }
        Slider(
            value = localValue,
            onValueChange = { localValue = it },
            onValueChangeFinished = { onValueChange(localValue) },
            valueRange = valueRange,
            steps = steps,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
