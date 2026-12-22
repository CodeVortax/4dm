package com.fourdm.app.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fourdm.app.ui.theme.FourDmPalette

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun BrowserToolbar(
    tabCount: Int,
    address: String,
    onAddressChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onReload: () -> Unit,
    reloadEnabled: Boolean,
    onOpenTabs: () -> Unit,
    onTabLongPress: () -> Unit,
    onDownload: () -> Unit,
    downloadEnabled: Boolean,
    onOverflow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = FourDmPalette.White,
        shadowElevation = 1.dp,
    ) {
        Row(
            modifier = Modifier
                .statusBarsPadding()
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .combinedClickable(
                        onClick = onOpenTabs,
                        onLongClick = onTabLongPress,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .border(2.dp, FourDmPalette.Icon, RoundedCornerShape(2.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = tabCount.toString(),
                        color = FourDmPalette.TextSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp),
                shape = CircleShape,
                color = androidx.compose.ui.graphics.Color(0xFFF8F8F8),
            ) {
                Row(
                    modifier = Modifier.padding(start = 16.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicTextField(
                        value = address,
                        onValueChange = onAddressChange,
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        textStyle = androidx.compose.material3.MaterialTheme.typography.bodyMedium.copy(
                            color = FourDmPalette.TextPrimary,
                            fontSize = 15.sp,
                        ),
                        cursorBrush = SolidColor(FourDmPalette.Purple),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Uri,
                            imeAction = ImeAction.Go,
                        ),
                        keyboardActions = KeyboardActions(onGo = { onSubmit() }),
                        decorationBox = { inner ->
                            if (address.isEmpty()) {
                                Text(
                                    text = "Search",
                                    color = FourDmPalette.TextSecondary,
                                    fontSize = 15.sp,
                                )
                            }
                            inner()
                        },
                    )
                    IconButton(
                        onClick = onReload,
                        enabled = reloadEnabled,
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Reload",
                            tint = FourDmPalette.TextSecondary.copy(
                                alpha = if (reloadEnabled) 1f else 0.35f,
                            ),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            ToolbarIcon(
                icon = Icons.Rounded.Download,
                description = "Download this page",
                enabled = downloadEnabled,
                onClick = onDownload,
            )
            ToolbarIcon(
                icon = Icons.Rounded.MoreVert,
                description = "Browser menu",
                onClick = onOverflow,
            )
        }
    }
}

@Composable
private fun ToolbarIcon(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = FourDmPalette.Icon.copy(alpha = if (enabled) 1f else 0.35f),
            modifier = Modifier.size(24.dp),
        )
    }
}

@Composable
internal fun BrowserHomePage(
    query: String,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(FourDmPalette.BrowserPage),
    ) {
        val logoTop = maxHeight * 0.30f
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(logoTop))
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .background(FourDmPalette.PurpleAction, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = FourDmPalette.White,
                    modifier = Modifier.size(36.dp),
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = "4DM Search",
                color = FourDmPalette.TextPrimary,
                fontSize = 24.sp,
            )
            Spacer(Modifier.height(24.dp))
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(56.dp),
                shape = CircleShape,
                color = FourDmPalette.White,
                shadowElevation = 6.dp,
            ) {
                Row(
                    modifier = Modifier.padding(start = 20.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        textStyle = androidx.compose.material3.MaterialTheme.typography.bodyLarge.copy(
                            color = FourDmPalette.TextPrimary,
                            fontSize = 16.sp,
                        ),
                        cursorBrush = SolidColor(FourDmPalette.Purple),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Text,
                            imeAction = ImeAction.Search,
                        ),
                        keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
                        decorationBox = { inner ->
                            if (query.isEmpty()) {
                                Text(
                                    text = "Search or enter address",
                                    color = FourDmPalette.TextSecondary,
                                    fontSize = 16.sp,
                                )
                            }
                            inner()
                        },
                    )
                    IconButton(onClick = onSubmit, modifier = Modifier.size(40.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search",
                            tint = FourDmPalette.TextSecondary,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }
        }
    }
}
