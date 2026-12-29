package com.waghitech.bloodfile.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import android.widget.Toast
import androidx.lifecycle.viewmodel.compose.viewModel
import com.waghitech.bloodfile.provider.DocumentIds
import com.waghitech.bloodfile.shrink.SmartShrinkImporter
import com.waghitech.bloodfile.shrink.SmartShrinkPrefs
import com.waghitech.bloodfile.vault.Formatters
import com.waghitech.bloodfile.vault.MimeTypes
import com.waghitech.bloodfile.vault.VaultEntry
import com.waghitech.bloodfile.vault.VaultRepository

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultTab(
    vm: VaultViewModel = viewModel(),
    embedded: Boolean = true,
    hideInlineSearch: Boolean = false,
) {
    val ctx = LocalContext.current
    val stats by vm.stats.collectAsState()
    val entries by vm.entries.collectAsState()
    val crumbs by vm.breadcrumbs.collectAsState()
    val query by vm.searchQuery.collectAsState()

    var renameTarget by remember { mutableStateOf<VaultEntry?>(null) }
    var renameText by remember { mutableStateOf("") }
    var menuEntry by remember { mutableStateOf<VaultEntry?>(null) }
    var exportTarget by remember { mutableStateOf<VaultEntry?>(null) }
    var newFolderDialog by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }
    val shrinkPrefs = remember { SmartShrinkPrefs(ctx) }
    var smartShrinkOn by remember { mutableStateOf(shrinkPrefs.enabled) }
    var smartShrinkInfo by remember { mutableStateOf(false) }
    val importer = remember { SmartShrinkImporter.get() }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNullOrEmpty()) return@rememberLauncherForActivityResult
        val parent = vm.currentParentId()
        uris.forEach { uri ->
            val name = uri.lastPathSegment?.substringAfterLast('/') ?: "import-${System.currentTimeMillis()}"
            runCatching {
                importer.importFromUri(ctx, parent, name, uri, smartShrinkOn)
            }.onSuccess { outcome ->
                outcome.feedback?.let { msg ->
                    Toast.makeText(ctx, "$name: $msg", Toast.LENGTH_SHORT).show()
                }
            }
        }
        vm.refresh()
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { uri ->
        val target = exportTarget ?: return@rememberLauncherForActivityResult
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching { VaultRepository.exportToUri(ctx, target.id, uri) }
        exportTarget = null
        vm.refresh()
    }

    Scaffold(
        topBar = {
            if (!embedded) {
                TopAppBar(
                    title = { Text("Compressed Vault") },
                    actions = { VaultToolbarActions(smartShrinkOn, shrinkPrefs, { smartShrinkOn = it }, { smartShrinkInfo = true }) },
                )
            }
        },
        floatingActionButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FloatingActionButton(onClick = { newFolderDialog = true }) {
                    Icon(Icons.Default.CreateNewFolder, contentDescription = "New folder")
                }
                FloatingActionButton(onClick = { importLauncher.launch(arrayOf("*/*")) }) {
                    Icon(Icons.Default.Upload, contentDescription = "Import")
                }
            }
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
        ) {
            if (embedded) {
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    VaultToolbarActions(smartShrinkOn, shrinkPrefs, { smartShrinkOn = it }, { smartShrinkInfo = true })
                }
            }
            stats?.let { st ->
                Card(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Space saved", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${Formatters.humanBytes(st.totalOriginalBytes)} original → " +
                                "${Formatters.humanBytes(st.totalStoredBytes)} stored · ${st.percentSaved}% saved",
                        )
                        Text(
                            "Dedup: ${Formatters.humanBytes(st.dedupSavedBytes)} · ${st.uniqueChunks} unique chunks",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
            if (!hideInlineSearch) {
                OutlinedTextField(
                    value = query,
                    onValueChange = vm::setSearchQuery,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Search vault…") },
                    singleLine = true,
                )
            }
            Row(
                Modifier.fillMaxWidth().padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                crumbs.forEachIndexed { i, c ->
                    Text(
                        text = if (i == 0) c.name else " / ${c.name}",
                        modifier = Modifier.clickable { vm.navigateToBreadcrumb(i) },
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            LazyColumn(Modifier.weight(1f)) {
                items(entries, key = { it.id }) { entry ->
                    VaultEntryRow(
                        entry = entry,
                        onOpen = {
                            if (entry.isDir) vm.openFolder(entry) else {
                                val docUri = Uri.parse(
                                    "content://com.waghitech.bloodfile.documents/document/" +
                                        DocumentIds.encode(entry.id),
                                )
                                val intent = Intent(Intent.ACTION_VIEW).apply {
                                    setDataAndType(docUri, MimeTypes.forFileName(entry.name))
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
                                }
                                ctx.startActivity(Intent.createChooser(intent, "Open with"))
                            }
                        },
                        onMenu = { menuEntry = entry },
                    )
                }
            }
        }
    }

    menuEntry?.let { entry ->
        DropdownMenu(expanded = true, onDismissRequest = { menuEntry = null }) {
            DropdownMenuItem(
                text = { Text("Rename") },
                onClick = {
                    renameTarget = entry
                    renameText = entry.name
                    menuEntry = null
                },
            )
            if (!entry.isDir) {
                DropdownMenuItem(
                    text = { Text("Export uncompressed") },
                    onClick = {
                        exportTarget = entry
                        exportLauncher.launch(entry.name)
                        menuEntry = null
                    },
                )
            }
            DropdownMenuItem(
                text = { Text("Delete") },
                onClick = {
                    VaultRepository.delete(ctx, entry.id)
                    menuEntry = null
                    vm.refresh()
                },
            )
        }
    }

    if (renameTarget != null) {
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename") },
            text = {
                OutlinedTextField(value = renameText, onValueChange = { renameText = it }, singleLine = true)
            },
            confirmButton = {
                TextButton(onClick = {
                    renameTarget?.let { VaultRepository.rename(ctx, it.id, renameText) }
                    renameTarget = null
                    vm.refresh()
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { renameTarget = null }) { Text("Cancel") } },
        )
    }

    if (smartShrinkInfo) {
        AlertDialog(
            onDismissRequest = { smartShrinkInfo = false },
            title = { Text("Smart Shrink") },
            text = {
                Text(
                    "Optional pre-compression on import: photos to WebP and videos to HEVC/H.264 " +
                        "(max 1080p). The vault keeps the smaller of the original and shrunk file. " +
                        "Off by default — Blood chunking stays lossless.",
                )
            },
            confirmButton = {
                TextButton(onClick = { smartShrinkInfo = false }) { Text("OK") }
            },
        )
    }

    if (newFolderDialog) {
        AlertDialog(
            onDismissRequest = { newFolderDialog = false },
            title = { Text("New folder") },
            text = {
                OutlinedTextField(value = newFolderName, onValueChange = { newFolderName = it }, singleLine = true)
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newFolderName.isNotBlank()) {
                        VaultRepository.mkdir(ctx, vm.currentParentId(), newFolderName.trim())
                        newFolderName = ""
                        newFolderDialog = false
                        vm.refresh()
                    }
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { newFolderDialog = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun VaultToolbarActions(
    smartShrinkOn: Boolean,
    shrinkPrefs: SmartShrinkPrefs,
    onSmartShrinkChange: (Boolean) -> Unit,
    onInfo: () -> Unit,
) {
    IconButton(onClick = onInfo) {
        Icon(Icons.Default.Info, contentDescription = "About Smart Shrink")
    }
    FilterChip(
        selected = smartShrinkOn,
        onClick = {
            val next = !smartShrinkOn
            onSmartShrinkChange(next)
            shrinkPrefs.enabled = next
        },
        label = { Text("Smart Shrink") },
    )
}

@Composable
private fun VaultEntryRow(entry: VaultEntry, onOpen: () -> Unit, onMenu: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onOpen).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(entryIcon(entry), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(entry.name, style = MaterialTheme.typography.bodyLarge)
            val badge = if (entry.isDir) {
                "${entry.rawChunks + entry.compressedChunks} items"
            } else {
                Formatters.compressionBadge(entry.originalSize, entry.storedSize)
            }
            Text(badge, style = MaterialTheme.typography.bodySmall)
        }
        IconButton(onClick = onMenu) {
            Icon(Icons.Default.MoreVert, contentDescription = "Menu")
        }
    }
}

@Composable
private fun entryIcon(entry: VaultEntry) = when {
    entry.isDir -> Icons.Default.Folder
    entry.name.endsWith(".pdf", true) -> Icons.Default.PictureAsPdf
    listOf("jpg", "jpeg", "png", "gif", "webp").any { entry.name.endsWith(".$it", true) } -> Icons.Default.Image
    listOf("mp4", "mkv", "mov", "webm").any { entry.name.endsWith(".$it", true) } -> Icons.Default.Movie
    listOf("mp3", "wav", "flac", "aac").any { entry.name.endsWith(".$it", true) } -> Icons.Default.AudioFile
    else -> Icons.AutoMirrored.Filled.InsertDriveFile
}