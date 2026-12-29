package com.waghitech.bloodfile.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.waghitech.bloodfile.storage.ScannedFile
import com.waghitech.bloodfile.vault.Formatters

@Composable
fun LargeFileRow(
    file: ScannedFile,
    onCompressToVault: () -> Unit,
    onSmartShrink: () -> Unit,
    onMoveToRecycleBin: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(file.name, style = MaterialTheme.typography.bodyLarge)
            Text(file.parentPath, style = MaterialTheme.typography.bodySmall)
            Text(Formatters.humanBytes(file.sizeBytes), style = MaterialTheme.typography.labelMedium)
        }
        IconButton(onClick = { menuOpen = true }) {
            Icon(Icons.Default.MoreVert, contentDescription = "Actions")
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(
                text = { Text("Compress to Vault") },
                onClick = {
                    menuOpen = false
                    onCompressToVault()
                },
            )
            DropdownMenuItem(
                text = { Text("Smart Shrink") },
                onClick = {
                    menuOpen = false
                    onSmartShrink()
                },
            )
            DropdownMenuItem(
                text = { Text("Move to Recycle Bin") },
                onClick = {
                    menuOpen = false
                    onMoveToRecycleBin()
                },
            )
        }
    }
}