package com.waghitech.bloodfile.ui.storage

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.waghitech.bloodfile.storage.ScannedFile
import com.waghitech.bloodfile.vault.Formatters

@Composable
fun FileSearchScreen(
    query: String,
    files: List<ScannedFile>,
    onFileTapped: (ScannedFile) -> Unit,
) {
    val q = query.trim().lowercase()
    val hits = if (q.isEmpty()) {
        emptyList()
    } else {
        files.filter { f ->
            f.name.lowercase().contains(q) || f.path.lowercase().contains(q)
        }.take(200)
    }
    if (q.isEmpty()) {
        Text("Type in the top bar to search files", Modifier.padding(16.dp))
        return
    }
    LazyColumn(Modifier.fillMaxSize()) {
        item {
            Text(
                "${hits.size} matches",
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(12.dp),
            )
        }
        items(hits, key = { it.path }) { f ->
            Column(
                Modifier
                    .fillMaxWidth()
                    .clickable { onFileTapped(f) }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Text(f.name)
                Text(f.parentPath, style = MaterialTheme.typography.bodySmall)
                Text(Formatters.humanBytes(f.sizeBytes), style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}