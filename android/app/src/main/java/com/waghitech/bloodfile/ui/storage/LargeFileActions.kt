package com.waghitech.bloodfile.ui.storage

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import com.waghitech.bloodfile.storage.ScannedFile
import com.waghitech.bloodfile.ui.StorageAnalysisViewModel

@Composable
fun rememberLargeFileActionHandlers(
    onSnackbar: (String) -> Unit,
    onVaultRefresh: () -> Unit,
    onHomeRefresh: () -> Unit,
): LargeFileActionHandlers {
    val vm: StorageAnalysisViewModel = viewModel()
    return LargeFileActionHandlers(
        onCompress = { file ->
            vm.compressToVault(file, onVaultRefresh, onHomeRefresh, onSnackbar)
        },
        onSmartShrink = { file ->
            vm.smartShrinkToVault(file, onVaultRefresh, onHomeRefresh, onSnackbar)
        },
        onRecycle = { file ->
            vm.moveLargeFileToRecycleBin(file, onHomeRefresh, onSnackbar)
        },
    )
}

class LargeFileActionHandlers(
    val onCompress: (ScannedFile) -> Unit,
    val onSmartShrink: (ScannedFile) -> Unit,
    val onRecycle: (ScannedFile) -> Unit,
)

fun ScannedFile.matchesQuery(query: String): Boolean {
    val q = query.trim().lowercase()
    if (q.isEmpty()) return true
    return name.lowercase().contains(q) || path.lowercase().contains(q)
}