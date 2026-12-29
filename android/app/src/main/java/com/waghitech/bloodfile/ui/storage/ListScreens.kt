package com.waghitech.bloodfile.ui.storage

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.waghitech.bloodfile.recycle.RecycleBinItem
import com.waghitech.bloodfile.storage.DuplicateFinder
import com.waghitech.bloodfile.storage.DuplicateGroup
import com.waghitech.bloodfile.storage.ScannedFile
import com.waghitech.bloodfile.storage.StorageCategory
import com.waghitech.bloodfile.ui.StorageAnalysisViewModel
import com.waghitech.bloodfile.ui.components.LargeFileRow
import com.waghitech.bloodfile.vault.Formatters
import java.io.File

@Composable
fun CategoryFilesScreen(
    category: StorageCategory?,
    downloadsOnly: Boolean = false,
    newOnly: Boolean = false,
    apkOnly: Boolean = false,
    searchQuery: String = "",
) {
    val vm: StorageAnalysisViewModel = viewModel()
    val state by vm.state.collectAsState()
    var files = state.allFiles
    if (downloadsOnly) {
        val dl = com.waghitech.bloodfile.storage.StorageScanner.downloadFolder().absolutePath
        files = files.filter { it.path.startsWith(dl) }
    }
    if (category != null) {
        files = files.filter { it.category == category }
    }
    if (apkOnly) {
        files = files.filter { it.name.endsWith(".apk", ignoreCase = true) }
    }
    if (newOnly) {
        files = files.sortedByDescending { it.lastModified }
    }
    if (searchQuery.isNotBlank()) {
        files = files.filter { it.matchesQuery(searchQuery) }
    }
    FileListScreen(files)
}

@Composable
fun LargeFilesListScreen(
    searchQuery: String = "",
    actions: LargeFileActionHandlers,
) {
    val vm: StorageAnalysisViewModel = viewModel()
    val state by vm.state.collectAsState()
    val files = state.largeFiles.filter { it.matchesQuery(searchQuery) }
    LazyColumn(Modifier.fillMaxSize()) {
        items(files, key = { it.path }) { f ->
            LargeFileRow(
                file = f,
                onCompressToVault = { actions.onCompress(f) },
                onSmartShrink = { actions.onSmartShrink(f) },
                onMoveToRecycleBin = { actions.onRecycle(f) },
            )
        }
    }
}

@Composable
fun DuplicateListScreen(downloadsOnly: Boolean) {
    val vm: StorageAnalysisViewModel = viewModel()
    val state by vm.state.collectAsState()
    val groups = if (downloadsOnly) {
        state.duplicateResult?.duplicateDownloads.orEmpty()
    } else {
        state.duplicateResult?.duplicateFiles.orEmpty()
    }
    var confirm by remember { mutableStateOf<DuplicateGroup?>(null) }
    LazyColumn(Modifier.fillMaxSize()) {
        items(groups, key = { it.hashKey }) { group ->
            Column(Modifier.fillMaxWidth().padding(12.dp).clickable { confirm = group }) {
                Text("Reclaim ${Formatters.humanBytes(group.reclaimableBytes)}")
                group.paths.forEach { p -> Text(p, style = androidx.compose.material3.MaterialTheme.typography.bodySmall) }
            }
        }
    }
    confirm?.let { g ->
        AlertDialog(
            onDismissRequest = { confirm = null },
            title = { Text("Clear duplicates?") },
            text = { Text("Keeps one copy and moves extras to Recycle Bin.") },
            confirmButton = {
                TextButton(onClick = {
                    val bin = vm.recycleManager()
                    DuplicateFinder.pathsToClearKeepingOneCopy(g).forEach { path ->
                        bin.moveToBin(File(path), path)
                    }
                    confirm = null
                    vm.startFullScan()
                }) { Text("CLEAR") }
            },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text("Cancel") } },
        )
    }
}

@Composable
fun RecycleBinScreen() {
    val vm: StorageAnalysisViewModel = viewModel()
    val bin = remember { vm.recycleManager() }
    var items by remember { mutableStateOf(bin.list()) }
    fun reload() { items = bin.list() }
    LazyColumn(Modifier.fillMaxSize()) {
        items(items, key = { it.id }) { item ->
            RecycleRow(item, onRestore = { bin.restore(item); reload() }, onDelete = { bin.deletePermanently(item); reload() })
        }
    }
}

@Composable
private fun RecycleRow(item: RecycleBinItem, onRestore: () -> Unit, onDelete: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(12.dp)) {
        Text(item.displayName)
        Text(item.originalPath, style = androidx.compose.material3.MaterialTheme.typography.bodySmall)
        Text(Formatters.humanBytes(item.sizeBytes))
        TextButton(onClick = onRestore) { Text("Restore") }
        TextButton(onClick = onDelete) { Text("Delete permanently") }
    }
}

@Composable
private fun FileListScreen(files: List<ScannedFile>) {
    LazyColumn(Modifier.fillMaxSize()) {
        items(files, key = { it.path }) { f ->
            Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
                Text(f.name)
                Text(f.parentPath, style = androidx.compose.material3.MaterialTheme.typography.bodySmall)
                Text(Formatters.humanBytes(f.sizeBytes))
            }
        }
    }
}