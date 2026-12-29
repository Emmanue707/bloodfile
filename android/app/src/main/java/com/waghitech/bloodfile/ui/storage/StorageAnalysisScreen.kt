package com.waghitech.bloodfile.ui.storage

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.waghitech.bloodfile.storage.StorageCategory
import com.waghitech.bloodfile.ui.StorageAnalysisViewModel
import com.waghitech.bloodfile.ui.components.AllFilesAccessCard
import com.waghitech.bloodfile.ui.components.LargeFileRow
import com.waghitech.bloodfile.ui.storage.LargeFileActionHandlers
import com.waghitech.bloodfile.ui.navigation.AppScreen
import com.waghitech.bloodfile.ui.theme.TealAccent
import com.waghitech.bloodfile.vault.Formatters
import androidx.compose.ui.graphics.Color

@Composable
fun StorageAnalysisScreen(
    onNavigate: (AppScreen) -> Unit,
    largeFileActions: LargeFileActionHandlers,
    vm: StorageAnalysisViewModel = viewModel(),
) {
    val state by vm.state.collectAsState()
    LaunchedEffect(Unit) {
        if (state.allFiles.isEmpty() && !state.scanning) vm.startFullScan()
    }
    if (state.scanning) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(color = TealAccent)
                Text("Analyzing storage...", Modifier.padding(top = 16.dp))
                Text(
                    state.scanPath,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                )
            }
        }
        return
    }
    val vol = state.volume
    val vst = state.vaultStats
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AllFilesAccessCard()
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Main storage", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${Formatters.humanBytes(vol.freeBytes)} free",
                        color = TealAccent,
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
                Text(
                    "${vol.usedPercent}%",
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
                LinearProgressIndicator(
                    progress = { vol.usedPercent / 100f },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    color = TealAccent,
                    trackColor = Color.LightGray,
                )
                CategoryGrid(state.categoryStats)
                vst?.let {
                    Text(
                        "Compressed Vault saved: ${Formatters.humanBytes(it.bytesSaved)} (${it.percentSaved}%)",
                        Modifier.padding(top = 8.dp),
                    )
                }
            }
        }
        LargeFilesCard(state.largeFiles, largeFileActions, onMore = { onNavigate(AppScreen.LargeFiles) })
        RecycleCard(state.recycleSizeBytes, vm, onMore = { onNavigate(AppScreen.RecycleBin) })
        CacheCard(state.cacheBytes) { vm.clearCache() }
        state.duplicateResult?.let { dup ->
            DuplicateCard(
                title = "Duplicate downloads",
                reclaimable = dup.downloadsReclaimable,
                onMore = { onNavigate(AppScreen.DuplicateDownloads) },
            )
            DuplicateCard(
                title = "Duplicate files",
                reclaimable = dup.filesReclaimable,
                onMore = { onNavigate(AppScreen.DuplicateFiles) },
            )
        }
        Button(onClick = { vm.startFullScan() }, modifier = Modifier.fillMaxWidth()) {
            Text("Rescan storage")
        }
    }
}

@Composable
private fun CategoryGrid(stats: Map<StorageCategory, com.waghitech.bloodfile.storage.CategoryStats>) {
    val labels = listOf(
        StorageCategory.Images to "Images",
        StorageCategory.Audio to "Audio",
        StorageCategory.Videos to "Videos",
        StorageCategory.Documents to "Documents",
        StorageCategory.Archives to "Archives",
        StorageCategory.Others to "Others",
    )
    Column {
        labels.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                row.forEach { (cat, label) ->
                    val s = stats[cat] ?: com.waghitech.bloodfile.storage.CategoryStats()
                    Text("$label: ${Formatters.humanBytes(s.bytes)}", Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun LargeFilesCard(
    files: List<com.waghitech.bloodfile.storage.ScannedFile>,
    actions: LargeFileActionHandlers,
    onMore: () -> Unit,
) {
    val total = files.sumOf { it.sizeBytes }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text("Large files (>10 MB)", style = MaterialTheme.typography.titleMedium)
            Text("Total: ${Formatters.humanBytes(total)}", color = TealAccent)
            files.take(5).forEach { f ->
                LargeFileRow(
                    file = f,
                    onCompressToVault = { actions.onCompress(f) },
                    onSmartShrink = { actions.onSmartShrink(f) },
                    onMoveToRecycleBin = { actions.onRecycle(f) },
                )
            }
            TextButton(onClick = onMore) { Text("MORE") }
        }
    }
}

@Composable
private fun RecycleCard(
    bytes: Long,
    vm: StorageAnalysisViewModel,
    onMore: () -> Unit,
) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text("Recycle Bin", style = MaterialTheme.typography.titleMedium)
            Text(Formatters.humanBytes(bytes), color = TealAccent)
            Row {
                TextButton(onClick = { vm.recycleManager().emptyAll() }) { Text("EMPTY") }
                TextButton(onClick = onMore) { Text("MORE") }
            }
        }
    }
}

@Composable
private fun CacheCard(bytes: Long, onClear: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text("Cache files", style = MaterialTheme.typography.titleMedium)
            Text(Formatters.humanBytes(bytes))
            TextButton(onClick = onClear) { Text("CLEAR") }
        }
    }
}

@Composable
private fun DuplicateCard(title: String, reclaimable: Long, onMore: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text("Reclaimable: ${Formatters.humanBytes(reclaimable)}", color = TealAccent)
            TextButton(onClick = onMore) { Text("MORE") }
        }
    }
}