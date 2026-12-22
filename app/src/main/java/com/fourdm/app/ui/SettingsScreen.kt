package com.fourdm.app.ui

import android.app.TimePickerDialog
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FileCopy
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tab
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import com.fourdm.app.BuildConfig
import com.fourdm.app.data.BrowserQuickAction
import com.fourdm.app.data.ConflictPolicy
import com.fourdm.app.data.SettingsRepository
import com.fourdm.app.storage.StorageAccess
import com.fourdm.app.ui.theme.FourDmPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    themeMode: String,
    onThemeChange: (String) -> Unit,
    conflictPolicy: ConflictPolicy,
    onConflictPolicyChange: (ConflictPolicy) -> Unit,
    quickAction: BrowserQuickAction,
    onQuickActionChange: (BrowserQuickAction) -> Unit,
    hasStorageAccess: Boolean,
    onRequestStorageAccess: () -> Unit,
    wifiOnly: Boolean,
    onWifiOnlyChange: (Boolean) -> Unit,
    proxyHost: String,
    onProxyHostChange: (String) -> Unit,
    proxyPort: Int,
    onProxyPortChange: (Int) -> Unit,
    scheduleEnabled: Boolean,
    onScheduleEnabledChange: (Boolean) -> Unit,
    scheduleStart: String,
    onScheduleStartChange: (String) -> Unit,
    scheduleStop: String,
    onScheduleStopChange: (String) -> Unit,
    updateState: UpdateState,
    onCheckForUpdates: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val storagePath = remember(hasStorageAccess) {
        StorageAccess.downloadDirectory(context).absolutePath
    }
    var portText by remember(proxyPort) { mutableStateOf(proxyPort.toString()) }

    fun pickTime(current: String, onPicked: (String) -> Unit) {
        val parts = current.split(':')
        val hour = parts.getOrNull(0)?.toIntOrNull() ?: 0
        val minute = parts.getOrNull(1)?.toIntOrNull() ?: 0
        TimePickerDialog(
            context,
            { _, pickedHour, pickedMinute ->
                onPicked(String.format(Locale.US, "%02d:%02d", pickedHour, pickedMinute))
            },
            hour,
            minute,
            true,
        ).show()
    }

    Column(modifier = modifier.fillMaxSize()) {
        Surface(color = FourDmPalette.Purple) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .height(56.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = FourDmPalette.White,
                    )
                }
                Text(
                    text = "Settings",
                    color = FourDmPalette.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
        item {
            SectionHeader(title = "Appearance")
        }
        item {
            SettingsCard(icon = Icons.Rounded.Palette) {
                Text(
                    text = "Theme",
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "On Android 12+ 4DM follows your wallpaper colors.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(14.dp))
                val options = listOf(
                    "System" to SettingsRepository.THEME_SYSTEM,
                    "Light" to SettingsRepository.THEME_LIGHT,
                    "Dark" to SettingsRepository.THEME_DARK,
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    options.forEachIndexed { index, (label, value) ->
                        SegmentedButton(
                            selected = themeMode == value,
                            onClick = { onThemeChange(value) },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(label, maxLines = 1)
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(title = "Storage")
        }
        item {
            SettingsCard(icon = Icons.Rounded.Folder) {
                Text(
                    text = "Download location",
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = storagePath,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = if (hasStorageAccess) {
                        "Public Downloads folder. New files appear here by default and can be opened by other apps."
                    } else {
                        "Private app storage is being used for now. Allow file access to save directly into your public Downloads folder."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (!hasStorageAccess) {
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(onClick = onRequestStorageAccess) {
                        Text("Allow file access")
                    }
                }
            }
        }

        item {
            SectionHeader(title = "File conflicts")
        }
        item {
            SettingsCard(icon = Icons.Rounded.FileCopy) {
                Text(
                    text = "When a file already exists",
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "This default applies to links opened from the browser. You can still change it for each manual download.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(14.dp))
                val options = listOf(
                    "Rename" to ConflictPolicy.RENAME,
                    "Overwrite" to ConflictPolicy.OVERWRITE,
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    options.forEachIndexed { index, (label, value) ->
                        SegmentedButton(
                            selected = conflictPolicy == value,
                            onClick = { onConflictPolicyChange(value) },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(label, maxLines = 1)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = if (conflictPolicy == ConflictPolicy.OVERWRITE) {
                        "A new download replaces an existing file with the same name."
                    } else {
                        "Existing files are kept and the new download gets a numbered name."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item {
            SectionHeader(title = "Browser")
        }
        item {
            SettingsCard(icon = Icons.Rounded.Tab) {
                Text(
                    text = "Tab counter long-press",
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "A short press on the browser tab counter opens tabs. Choose what a long press does.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BrowserQuickAction.entries.forEach { action ->
                        FilterChip(
                            selected = quickAction == action,
                            onClick = { onQuickActionChange(action) },
                            label = { Text(quickActionLabel(action)) },
                        )
                    }
                }
            }
        }

        item {
            SectionHeader(title = "Network")
        }
        item {
            SettingsCard(icon = Icons.Rounded.Wifi) {
                Text(
                    text = "Connection",
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onWifiOnlyChange(!wifiOnly) }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Wi-Fi only", fontSize = 16.sp)
                        Text(
                            text = "Pause downloads on mobile data and resume on Wi-Fi.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = wifiOnly, onCheckedChange = null)
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = proxyHost,
                    onValueChange = onProxyHostChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("HTTP proxy host") },
                    placeholder = { Text("leave empty for direct") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = portText,
                    onValueChange = { value ->
                        val digits = value.filter(Char::isDigit).take(5)
                        portText = digits
                        digits.toIntOrNull()?.takeIf { it in 1..65535 }?.let(onProxyPortChange)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Proxy port") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
            }
        }

        item {
            SectionHeader(title = "Schedule")
        }
        item {
            SettingsCard(icon = Icons.Rounded.Schedule) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onScheduleEnabledChange(!scheduleEnabled) },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Scheduled queue", fontSize = 16.sp)
                        Text(
                            text = "Start and stop downloads at chosen times.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = scheduleEnabled, onCheckedChange = null)
                }
                if (scheduleEnabled) {
                    Spacer(Modifier.height(8.dp))
                    ScheduleTimeRow("Start time", scheduleStart) {
                        pickTime(scheduleStart, onScheduleStartChange)
                    }
                    ScheduleTimeRow("Stop time", scheduleStop) {
                        pickTime(scheduleStop, onScheduleStopChange)
                    }
                }
            }
        }

        item {
            SectionHeader(title = "Updates")
        }
        item {
            SettingsCard(icon = Icons.Rounded.SystemUpdate) {
                Text(
                    text = "App updates",
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Check GitHub Releases for a newer beta build of 4DM.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                val checking = updateState is UpdateState.Checking
                Button(
                    onClick = onCheckForUpdates,
                    enabled = !checking,
                ) {
                    Text(if (checking) "Checking…" else "Check for updates")
                }
                when (updateState) {
                    UpdateState.UpToDate -> {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "You're on the latest version.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }

                    is UpdateState.Failed -> {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Couldn't check: ${updateState.message}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    is UpdateState.Available -> {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Version ${updateState.info.version} is available.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }

                    UpdateState.Idle, UpdateState.Checking -> Unit
                }
            }
        }

        item {
            SectionHeader(title = "About")
        }
        item {
            SettingsCard(icon = Icons.Rounded.Info) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(30.dp),
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "4DM",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = "Version ${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "A fast, private, open-source download manager with a built-in browser.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Licensed under GNU AGPL-3.0-only",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "© 2026 MR.English2008",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "github.com/CodeVortax/4dm",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp, top = 8.dp),
    )
}

@Composable
private fun ScheduleTimeRow(
    label: String,
    value: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            fontSize = 15.sp,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            color = FourDmPalette.PurpleAction,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun SettingsCard(
    icon: ImageVector,
    content: @Composable () -> Unit,
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}
