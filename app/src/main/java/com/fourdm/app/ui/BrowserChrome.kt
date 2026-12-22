package com.fourdm.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animate
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.List
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fourdm.app.ui.theme.FourDmPalette
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun BrowserToolbar(
    toolbarVisible: Boolean,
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
        Column(modifier = Modifier.statusBarsPadding()) {
            AnimatedVisibility(
                visible = toolbarVisible,
                enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
            ) {
                Row(
                    modifier = Modifier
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
internal fun TabsDrawer(
    tabs: List<BrowserTab>,
    activeTabId: Long,
    canGoBack: Boolean,
    canGoForward: Boolean,
    onSelect: (Long) -> Unit,
    onClose: (Long) -> Unit,
    onNewTab: () -> Unit,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onHome: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    drawerModifier: Modifier = Modifier,
) {
    var searchActive by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val drawerWidthPx = with(LocalDensity.current) { 260.dp.toPx() }
    val scope = rememberCoroutineScope()
    val filtered = remember(tabs, query) {
        if (query.isBlank()) {
            tabs
        } else {
            tabs.filter {
                it.title.contains(query, true) || it.url.contains(query, true)
            }
        }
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
                .then(drawerModifier),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .background(FourDmPalette.DrawerHeader)
                    .padding(start = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.List,
                    contentDescription = null,
                    tint = FourDmPalette.Icon,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(Modifier.width(8.dp))
                if (searchActive) {
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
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
                        decorationBox = { inner ->
                            if (query.isEmpty()) {
                                Text(
                                    text = "Search tabs",
                                    color = FourDmPalette.TextSecondary,
                                    fontSize = 16.sp,
                                )
                            }
                            inner()
                        },
                    )
                } else {
                    Text(
                        text = "Tabs",
                        color = FourDmPalette.TextPrimary,
                        fontSize = 22.sp,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Light,
                        modifier = Modifier.weight(1f),
                    )
                }
                IconButton(
                    onClick = {
                        searchActive = !searchActive
                        if (!searchActive) query = ""
                    },
                ) {
                    Icon(
                        imageVector = if (searchActive) Icons.Rounded.Close else Icons.Rounded.Search,
                        contentDescription = if (searchActive) "Close tab search" else "Search tabs",
                        tint = FourDmPalette.Icon,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }

            LazyColumn(modifier = Modifier.weight(1f)) {
                itemsIndexed(filtered, key = { _, tab -> tab.id }) { _, tab ->
                    val number = tabs.indexOfFirst { it.id == tab.id } + 1
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .background(
                                if (tab.id == activeTabId) {
                                    FourDmPalette.DrawerActive
                                } else {
                                    FourDmPalette.White
                                },
                            )
                            .clickable { onSelect(tab.id) }
                            .padding(start = 12.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "$number.",
                            color = FourDmPalette.TextSecondary,
                            fontSize = 14.sp,
                            textAlign = TextAlign.End,
                            modifier = Modifier.width(26.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Rounded.Public,
                            contentDescription = null,
                            tint = FourDmPalette.Icon,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = tab.title.ifBlank {
                                if (tab.isHome) "New tab" else tab.url
                            },
                            color = FourDmPalette.TextPrimary,
                            fontSize = 16.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clickable { onClose(tab.id) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close tab",
                                tint = FourDmPalette.Icon,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .background(FourDmPalette.DrawerHeader),
            ) {
                DrawerFooterAction(
                    icon = Icons.Rounded.PowerSettingsNew,
                    description = "Close tabs",
                    enabled = true,
                    onClick = onDismiss,
                )
                DrawerFooterAction(
                    icon = Icons.Rounded.ArrowBack,
                    description = "Back",
                    enabled = canGoBack,
                    onClick = onBack,
                )
                DrawerFooterAction(
                    icon = Icons.Rounded.Home,
                    description = "Home",
                    enabled = true,
                    onClick = onHome,
                )
                DrawerFooterAction(
                    icon = Icons.Rounded.ArrowForward,
                    description = "Forward",
                    enabled = canGoForward,
                    onClick = onForward,
                )
                DrawerFooterAction(
                    icon = Icons.Rounded.Add,
                    description = "New tab",
                    enabled = true,
                    onClick = onNewTab,
                )
            }
        }
    }
}

@Composable
private fun RowScope.DrawerFooterAction(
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
                    IconButton(
                        onClick = onSubmit,
                        enabled = query.isNotBlank(),
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search",
                            tint = FourDmPalette.TextSecondary.copy(
                                alpha = if (query.isNotBlank()) 1f else 0.35f,
                            ),
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }
        }
    }
}
