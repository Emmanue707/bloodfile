package com.waghitech.bloodfile.ui

import android.os.Environment
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.FilterChip
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import android.widget.Toast
import com.waghitech.bloodfile.shrink.SmartShrinkImporter
import com.waghitech.bloodfile.shrink.SmartShrinkPrefs
import com.waghitech.bloodfile.vault.ROOT_ENTRY_ID
import com.waghitech.bloodfile.util.PinnedFoldersPrefs
import java.io.File

@Composable
fun DeviceTab(
    onImported: () -> Unit = {},
    searchQuery: String = "",
    initialDir: File? = null,
    onPinnedChange: () -> Unit = {},
) {
    val ctx = LocalContext.current
    val pinPrefs = remember { PinnedFoldersPrefs(ctx) }
    var pinTick by remember { mutableStateOf(0) }
    var currentDir by remember(initialDir) {
        mutableStateOf(initialDir ?: Environment.getExternalStorageDirectory())
    }
    val shrinkPrefs = remember { SmartShrinkPrefs(ctx) }
    val importer = remember { SmartShrinkImporter.get() }

    val pickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNullOrEmpty()) return@rememberLauncherForActivityResult
        val smartShrinkOn = shrinkPrefs.enabled
        uris.forEach { uri ->
            val name = uri.lastPathSegment?.substringAfterLast('/') ?: "file"
            runCatching {
                importer.importFromUri(ctx, ROOT_ENTRY_ID, name, uri, smartShrinkOn)
            }.onSuccess { outcome ->
                outcome.feedback?.let { msg ->
                    Toast.makeText(ctx, "$name: $msg", Toast.LENGTH_SHORT).show()
                }
            }
        }
        onImported()
    }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Card(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
            Column(Modifier.padding(16.dp)) {
                Text("Import via System Picker", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Works on Android 11–15 without broad storage permissions.",
                    style = MaterialTheme.typography.bodySmall,
                )
                TextButton(onClick = { pickerLauncher.launch(arrayOf("*/*")) }) {
                    Text("Choose files to compress")
                }
            }
        }
        val shortcuts = listOf(
            Environment.DIRECTORY_DOWNLOADS,
            Environment.DIRECTORY_DOCUMENTS,
            Environment.DIRECTORY_DCIM,
            Environment.DIRECTORY_MOVIES,
        ).mapNotNull { dir ->
            Environment.getExternalStoragePublicDirectory(dir).takeIf { it.exists() }
        }
        Row(
            Modifier.horizontalScroll(rememberScrollState()).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            shortcuts.forEach { dir ->
                FilterChip(
                    selected = currentDir == dir,
                    onClick = { currentDir = dir },
                    label = { Text(dir.name) },
                )
            }
        }
        Text("Browse: ${currentDir.path}", style = MaterialTheme.typography.labelLarge)
        if (currentDir.parentFile != null) {
            TextButton(onClick = { currentDir = currentDir.parentFile!! }) { Text("Up") }
        }
        val q = searchQuery.trim().lowercase()
        val entries = remember(currentDir, q) {
            val list = currentDir.listFiles()?.sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() }))
                ?: emptyList()
            if (q.isEmpty()) list
            else list.filter {
                it.name.lowercase().contains(q) || it.absolutePath.lowercase().contains(q)
            }
        }
        LazyColumn(Modifier.weight(1f)) {
            val _pins = pinTick
            items(entries, key = { it.absolutePath }) { file ->
                val pinned = file.isDirectory &&
                    pinPrefs.isPinned(PinnedFoldersPrefs.PinnedItem.folderKey(file.absolutePath))
                DeviceFileRow(
                    file,
                    pinned = pinned,
                    onNavigate = { currentDir = it },
                    onTogglePin = {
                        if (file.isDirectory) {
                            pinPrefs.toggleFolderPin(file.absolutePath, file.name)
                            pinTick++
                            onPinnedChange()
                        }
                    },
                    onCompress = {
                    val parent = ROOT_ENTRY_ID
                    runCatching {
                        importer.importFromPath(ctx, parent, file.name, file, shrinkPrefs.enabled)
                    }.onSuccess { outcome ->
                        outcome.feedback?.let { msg ->
                            Toast.makeText(ctx, "${file.name}: $msg", Toast.LENGTH_SHORT).show()
                        }
                    }
                    onImported()
                },
                )
            }
        }
    }
}

@Composable
private fun DeviceFileRow(
    file: File,
    pinned: Boolean,
    onNavigate: (File) -> Unit,
    onTogglePin: () -> Unit,
    onCompress: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().clickable {
            if (file.isDirectory) onNavigate(file) else onCompress()
        }.padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(Modifier.weight(1f)) {
            Text(if (file.isDirectory) "📁 ${file.name}" else file.name, style = MaterialTheme.typography.bodyLarge)
            if (!file.isDirectory) {
                Text("Tap to compress into vault", style = MaterialTheme.typography.bodySmall)
            }
        }
        if (file.isDirectory) {
            TextButton(onClick = onTogglePin) {
                Text(if (pinned) "Unpin" else "Pin")
            }
        }
    }
}