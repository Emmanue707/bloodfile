package com.waghitech.bloodfile.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.waghitech.bloodfile.storage.StorageScanner
import com.waghitech.bloodfile.ui.home.HomeScreen
import com.waghitech.bloodfile.ui.home.HomeTileStats
import com.waghitech.bloodfile.ui.navigation.AppScreen
import com.waghitech.bloodfile.ui.navigation.DrawerListTab
import com.waghitech.bloodfile.ui.storage.CategoryFilesScreen
import com.waghitech.bloodfile.ui.storage.DuplicateListScreen
import com.waghitech.bloodfile.ui.storage.FileSearchScreen
import com.waghitech.bloodfile.ui.storage.LargeFilesListScreen
import com.waghitech.bloodfile.ui.storage.RecycleBinScreen
import com.waghitech.bloodfile.ui.storage.StorageAnalysisScreen
import com.waghitech.bloodfile.ui.storage.rememberLargeFileActionHandlers
import com.waghitech.bloodfile.ui.theme.TopBarDark
import com.waghitech.bloodfile.ui.theme.TealAccent
import com.waghitech.bloodfile.util.PinnedFoldersPrefs
import com.waghitech.bloodfile.vault.Formatters
import com.waghitech.bloodfile.storage.StorageCategory
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BloodFileApp() {
    var screen by remember { mutableStateOf(AppScreen.Home) }
    var drawerTab by remember { mutableStateOf(DrawerListTab.Folders) }
    var searchOpen by remember { mutableStateOf(false) }
    var appSearchQuery by remember { mutableStateOf("") }
    var mainStorageDir by remember { mutableStateOf<File?>(null) }
    var favoritesVersion by remember { mutableIntStateOf(0) }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val vaultVm: VaultViewModel = viewModel()
    val homeVm: HomeViewModel = viewModel()
    val storageVm: StorageAnalysisViewModel = viewModel()
    val homeStats by homeVm.stats.collectAsState()
    val storageState by storageVm.state.collectAsState()
    val showBack = screen != AppScreen.Home

    val onSnackbar: (String) -> Unit = { msg ->
        scope.launch { snackbarHostState.showSnackbar(msg) }
    }
    val largeFileActions = rememberLargeFileActionHandlers(
        onSnackbar = onSnackbar,
        onVaultRefresh = { vaultVm.refresh() },
        onHomeRefresh = { homeVm.refresh() },
    )

    LaunchedEffect(screen, appSearchQuery, searchOpen) {
        if (searchOpen && screen == AppScreen.Vault) {
            vaultVm.setSearchQuery(appSearchQuery)
        }
        if (!searchOpen && screen == AppScreen.Vault) {
            vaultVm.setSearchQuery("")
        }
    }

  val catalogForSearch = if (storageState.allFiles.isNotEmpty()) {
        storageState.allFiles
    } else {
        homeStats.catalog
    }

    val recentForDrawer = if (storageState.allFiles.isNotEmpty()) {
        StorageScanner.recentFiles(storageState.allFiles, 25)
    } else {
        homeStats.recentFiles
    }

    val ctx = androidx.compose.ui.platform.LocalContext.current
    val pinPrefs = remember { PinnedFoldersPrefs(ctx) }
    val favorites = remember(favoritesVersion) { pinPrefs.allPins() }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                DrawerTabRow(drawerTab) { drawerTab = it }
                when (drawerTab) {
                    DrawerListTab.Folders -> {
                        DrawerNavItem("Home", AppScreen.Home, screen) {
                            screen = AppScreen.Home
                            scope.launch { drawerState.close() }
                        }
                        DrawerVaultItem(homeStats, screen) {
                            screen = AppScreen.Vault
                            scope.launch { drawerState.close() }
                        }
                        DrawerStorageItem(homeStats, screen) {
                            screen = AppScreen.MainStorage
                            mainStorageDir = null
                            scope.launch { drawerState.close() }
                        }
                        DrawerNavItem(
                            "Recycle Bin · ${Formatters.humanBytes(homeStats.recycleBytes)}",
                            AppScreen.RecycleBin,
                            screen,
                        ) {
                            screen = AppScreen.RecycleBin
                            scope.launch { drawerState.close() }
                        }
                    }
                    DrawerListTab.Favorites -> {
                        favorites.forEach { item ->
                            DrawerFavoriteRow(
                                label = item.label,
                                onOpen = {
                                    when (item) {
                                        PinnedFoldersPrefs.PinnedItem.Vault -> screen = AppScreen.Vault
                                        PinnedFoldersPrefs.PinnedItem.Downloads -> screen = AppScreen.Downloads
                                        is PinnedFoldersPrefs.PinnedItem.Folder -> {
                                            mainStorageDir = File(item.path)
                                            screen = AppScreen.MainStorage
                                        }
                                    }
                                    scope.launch { drawerState.close() }
                                },
                                onUnpin = {
                                    pinPrefs.unpin(item.storageKey)
                                    favoritesVersion++
                                },
                            )
                        }
                        Text(
                            "Pin folders from Main storage · Defaults: Vault & Downloads",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                    DrawerListTab.Recent -> {
                        if (recentForDrawer.isEmpty()) {
                            Text("Run a home refresh to list recent files.", Modifier.padding(16.dp))
                        } else {
                            recentForDrawer.forEach { file ->
                                NavigationDrawerItem(
                                    label = {
                                        Column {
                                            Text(file.name)
                                            Text(
                                                Formatters.humanBytes(file.sizeBytes),
                                                style = MaterialTheme.typography.bodySmall,
                                            )
                                        }
                                    },
                                    selected = false,
                                    onClick = {
                                        screen = AppScreen.NewFiles
                                        scope.launch { drawerState.close() }
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Recent: ${file.name}")
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }
        },
    ) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        if (searchOpen) {
                            OutlinedTextField(
                                value = appSearchQuery,
                                onValueChange = { appSearchQuery = it },
                                modifier = Modifier.fillMaxWidth(),
                                placeholder = { Text("Search…", color = Color.White.copy(alpha = 0.7f)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(),
                                colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    cursorColor = TealAccent,
                                    focusedBorderColor = TealAccent,
                                    unfocusedBorderColor = Color.White.copy(alpha = 0.5f),
                                ),
                            )
                        } else {
                            Text(if (screen == AppScreen.Home) "BloodFile" else screen.title)
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = {
                                if (searchOpen) {
                                    searchOpen = false
                                    appSearchQuery = ""
                                } else if (showBack) {
                                    screen = AppScreen.Home
                                } else {
                                    scope.launch { drawerState.open() }
                                }
                            },
                        ) {
                            Icon(
                                when {
                                    searchOpen -> Icons.Default.Close
                                    showBack -> Icons.AutoMirrored.Filled.ArrowBack
                                    else -> Icons.Default.Menu
                                },
                                contentDescription = null,
                            )
                        }
                    },
                    actions = {
                        if (!searchOpen) {
                            IconButton(onClick = { searchOpen = true }) {
                                Icon(Icons.Default.Search, contentDescription = "Search")
                            }
                        }
                        IconButton(
                            onClick = {
                                homeVm.refresh()
                                vaultVm.refresh()
                                storageVm.refreshLight()
                            },
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = TopBarDark,
                        titleContentColor = Color.White,
                        navigationIconContentColor = Color.White,
                        actionIconContentColor = Color.White,
                    ),
                )
            },
        ) { padding ->
            Box(Modifier.padding(padding)) {
                val activeSearch = searchOpen && appSearchQuery.isNotBlank()
                when {
                    activeSearch && screen == AppScreen.Home -> {
                        FileSearchScreen(
                            query = appSearchQuery,
                            files = catalogForSearch,
                            onFileTapped = {
                                screen = AppScreen.NewFiles
                                scope.launch { snackbarHostState.showSnackbar(it.name) }
                            },
                        )
                    }
                    else -> when (screen) {
                        AppScreen.Home -> HomeScreen(onNavigate = { screen = it })
                        AppScreen.Vault -> VaultTab(vaultVm, hideInlineSearch = searchOpen)
                        AppScreen.MainStorage -> DeviceTab(
                            onImported = { vaultVm.refresh(); homeVm.refresh() },
                            searchQuery = if (searchOpen) appSearchQuery else "",
                            initialDir = mainStorageDir,
                            onPinnedChange = { favoritesVersion++ },
                        )
                        AppScreen.Downloads -> CategoryFilesScreen(
                            category = null,
                            downloadsOnly = true,
                            searchQuery = if (searchOpen) appSearchQuery else "",
                        )
                        AppScreen.StorageAnalysis -> StorageAnalysisScreen(
                            onNavigate = { screen = it },
                            largeFileActions = largeFileActions,
                        )
                        AppScreen.Images -> CategoryFilesScreen(
                            StorageCategory.Images,
                            searchQuery = if (searchOpen) appSearchQuery else "",
                        )
                        AppScreen.Audio -> CategoryFilesScreen(
                            StorageCategory.Audio,
                            searchQuery = if (searchOpen) appSearchQuery else "",
                        )
                        AppScreen.Videos -> CategoryFilesScreen(
                            StorageCategory.Videos,
                            searchQuery = if (searchOpen) appSearchQuery else "",
                        )
                        AppScreen.Documents -> CategoryFilesScreen(
                            StorageCategory.Documents,
                            searchQuery = if (searchOpen) appSearchQuery else "",
                        )
                        AppScreen.Apps -> CategoryFilesScreen(
                            category = null,
                            apkOnly = true,
                            searchQuery = if (searchOpen) appSearchQuery else "",
                        )
                        AppScreen.NewFiles -> CategoryFilesScreen(
                            category = null,
                            newOnly = true,
                            searchQuery = if (searchOpen) appSearchQuery else "",
                        )
                        AppScreen.RecycleBin -> RecycleBinScreen()
                        AppScreen.LargeFiles -> LargeFilesListScreen(
                            searchQuery = if (searchOpen) appSearchQuery else "",
                            actions = largeFileActions,
                        )
                        AppScreen.DuplicateDownloads -> DuplicateListScreen(downloadsOnly = true)
                        AppScreen.DuplicateFiles -> DuplicateListScreen(downloadsOnly = false)
                    }
                }
            }
        }
    }
}

@Composable
private fun DrawerTabRow(selected: DrawerListTab, onSelect: (DrawerListTab) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(8.dp)) {
        DrawerListTab.entries.forEach { tab ->
            FilterChip(
                selected = tab == selected,
                onClick = { onSelect(tab) },
                label = { Text(tab.name) },
                modifier = Modifier.padding(end = 4.dp),
            )
        }
    }
}

@Composable
private fun DrawerNavItem(
    label: String,
    target: AppScreen,
    current: AppScreen,
    onClick: () -> Unit,
) {
    NavigationDrawerItem(
        label = { Text(label) },
        selected = current == target,
        onClick = onClick,
    )
}

@Composable
private fun DrawerFavoriteRow(
    label: String,
    onOpen: () -> Unit,
    onUnpin: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
    ) {
        Text(label, modifier = Modifier.weight(1f))
        TextButton(onClick = onOpen) { Text("Open") }
        TextButton(onClick = onUnpin) { Text("Unpin") }
    }
}

@Composable
private fun DrawerVaultItem(
    stats: HomeStats,
    current: AppScreen,
    onClick: () -> Unit,
) {
    val vst = stats.vault
    val pct = HomeTileStats.vaultPercentSaved(vst?.totalOriginalBytes ?: 0L, vst?.totalStoredBytes ?: 0L)
    val label = "Compressed Vault · ${Formatters.humanBytes(vst?.totalStoredBytes ?: 0L)} · $pct% saved"
    NavigationDrawerItem(
        label = { Text(label) },
        selected = current == AppScreen.Vault,
        onClick = onClick,
    )
}

@Composable
private fun DrawerStorageItem(stats: HomeStats, current: AppScreen, onClick: () -> Unit) {
    Column {
        NavigationDrawerItem(
            label = { Text("Main storage · ${stats.volume.usedPercent}%") },
            selected = current == AppScreen.MainStorage,
            onClick = onClick,
        )
        LinearProgressIndicator(
            progress = { stats.volume.usedPercent / 100f },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            color = TealAccent,
        )
    }
}