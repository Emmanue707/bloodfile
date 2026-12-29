package com.waghitech.bloodfile.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.waghitech.bloodfile.util.StoragePermission

@Composable
fun AllFilesAccessCard(modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    if (StoragePermission.hasAllFilesAccess()) return
    Card(modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Text("Broader storage access", style = MaterialTheme.typography.titleSmall)
            Text(
                "Grant All Files Access for full device browsing and analysis. Basic import still works via the system picker.",
                style = MaterialTheme.typography.bodySmall,
            )
            TextButton(
                onClick = {
                    runCatching { ctx.startActivity(StoragePermission.allFilesAccessIntent(ctx)) }
                },
            ) { Text("Open settings") }
        }
    }
}