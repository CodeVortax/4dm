package com.fourdm.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle

private enum class HomeTab {
    DOWNLOADS,
    SETTINGS,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FourDmRoot(viewModel: DownloadsViewModel) {
    var tab by rememberSaveable { mutableStateOf(HomeTab.DOWNLOADS) }
    var showAddSheet by rememberSaveable { mutableStateOf(false) }

    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            when (tab) {
                HomeTab.DOWNLOADS -> TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = "4DM",
                                style = MaterialTheme.typography.titleLarge,
                            )
                            val count = downloads.size
                            Text(
                                text = if (count == 1) "1 download" else "$count downloads",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                )

                HomeTab.SETTINGS -> TopAppBar(
                    title = {
                        Text(
                            text = "Settings",
                            style = MaterialTheme.typography.titleLarge,
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                )
            }
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                NavigationBarItem(
                    selected = tab == HomeTab.DOWNLOADS,
                    onClick = { tab = HomeTab.DOWNLOADS },
                    icon = { Icon(Icons.Rounded.Download, contentDescription = null) },
                    label = { Text("Downloads") },
                )
                NavigationBarItem(
                    selected = tab == HomeTab.SETTINGS,
                    onClick = { tab = HomeTab.SETTINGS },
                    icon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
                    label = { Text("Settings") },
                )
            }
        },
        floatingActionButton = {
            if (tab == HomeTab.DOWNLOADS) {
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
        when (tab) {
            HomeTab.DOWNLOADS -> DownloadsScreen(
                downloads = downloads,
                filter = filter,
                onFilterChange = viewModel::setFilter,
                onPause = viewModel::pause,
                onResume = viewModel::resume,
                onRetry = viewModel::retry,
                onDelete = viewModel::delete,
                onAddClick = { showAddSheet = true },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            )

            HomeTab.SETTINGS -> SettingsScreen(
                themeMode = themeMode,
                onThemeChange = viewModel::setThemeMode,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            )
        }
    }

    if (showAddSheet) {
        AddDownloadSheet(
            onDismiss = { showAddSheet = false },
            onAdd = { url ->
                viewModel.addDownload(url)
                showAddSheet = false
            },
        )
    }
}
