package com.waghitech.bloodfile.ui

import android.app.Application
import android.os.Environment
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.waghitech.bloodfile.recycle.RecycleBinManager
import com.waghitech.bloodfile.storage.CacheCleaner
import com.waghitech.bloodfile.storage.DuplicateScanResult
import com.waghitech.bloodfile.storage.LargeFileFinder
import com.waghitech.bloodfile.storage.ScannedFile
import com.waghitech.bloodfile.storage.StorageCategory
import com.waghitech.bloodfile.storage.StorageScanner
import com.waghitech.bloodfile.storage.StorageStatsAggregator
import com.waghitech.bloodfile.storage.StorageVolumeInfo
import com.waghitech.bloodfile.storage.DuplicateFinder
import com.waghitech.bloodfile.storage.BloodFileHasher
import com.waghitech.bloodfile.shrink.SmartShrinkImporter
import com.waghitech.bloodfile.vault.ROOT_ENTRY_ID
import com.waghitech.bloodfile.vault.VaultRepository
import com.waghitech.bloodfile.vault.VaultStats
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class StorageAnalysisState(
    val scanning: Boolean = false,
    val scanPath: String = "",
    val volume: StorageVolumeInfo = StorageVolumeInfo(0, 0),
    val categoryStats: Map<StorageCategory, com.waghitech.bloodfile.storage.CategoryStats> = emptyMap(),
    val largeFiles: List<ScannedFile> = emptyList(),
    val duplicateResult: DuplicateScanResult? = null,
    val recycleSizeBytes: Long = 0L,
    val cacheBytes: Long = 0L,
    val vaultStats: VaultStats? = null,
    val allFiles: List<ScannedFile> = emptyList(),
)

class StorageAnalysisViewModel(app: Application) : AndroidViewModel(app) {
    private val recycleBin = RecycleBinManager(File(app.filesDir, "recycle_bin"))

    private val _state = MutableStateFlow(StorageAnalysisState())
    val state: StateFlow<StorageAnalysisState> = _state.asStateFlow()

    fun refreshLight() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                val ctx = getApplication<Application>()
                val vol = StorageScanner.volumeInfo()
                val cache = estimateCacheBytes(ctx)
                val recycle = recycleBin.totalSizeBytes()
                VaultRepository.ensureOpen(ctx)
                val vst = VaultRepository.stats(ctx)
                _state.value = _state.value.copy(
                    volume = vol,
                    cacheBytes = cache,
                    recycleSizeBytes = recycle,
                    vaultStats = vst,
                )
            }
        }
    }

    fun startFullScan() {
        if (_state.value.scanning) return
        viewModelScope.launch {
            _state.value = _state.value.copy(scanning = true, scanPath = "")
            val files = withContext(Dispatchers.IO) {
                val root = Environment.getExternalStorageDirectory()
                StorageScanner.scanTree(
                    listOf(root),
                    onProgress = { path ->
                        _state.value = _state.value.copy(scanPath = path)
                    },
                )
            }
            withContext(Dispatchers.IO) {
                val cats = StorageStatsAggregator.aggregateByCategory(files)
                val large = LargeFileFinder.filterAndSort(files)
                val dups = DuplicateFinder.findDuplicates(files, BloodFileHasher)
                val ctx = getApplication<Application>()
                val cache = estimateCacheBytes(ctx)
                val recycle = recycleBin.totalSizeBytes()
                VaultRepository.ensureOpen(ctx)
                val vst = VaultRepository.stats(ctx)
                _state.value = StorageAnalysisState(
                    scanning = false,
                    scanPath = "",
                    volume = StorageScanner.volumeInfo(),
                    categoryStats = cats,
                    largeFiles = large,
                    duplicateResult = dups,
                    recycleSizeBytes = recycle,
                    cacheBytes = cache,
                    vaultStats = vst,
                    allFiles = files,
                )
            }
        }
    }

    fun clearCache() {
        viewModelScope.launch {
            val freed = withContext(Dispatchers.IO) {
                CacheCleaner.clearAppCaches(getApplication())
            }
            refreshLight()
            _state.value = _state.value.copy(cacheBytes = (_state.value.cacheBytes - freed).coerceAtLeast(0L))
        }
    }

    fun recycleManager(): RecycleBinManager = recycleBin

    fun compressToVault(
        file: ScannedFile,
        onVaultRefresh: () -> Unit,
        onHomeRefresh: () -> Unit,
        onMessage: (String) -> Unit,
    ) {
        viewModelScope.launch {
            val ctx = getApplication<Application>()
            val message = withContext(Dispatchers.IO) {
                runCatching {
                    val src = File(file.path)
                    VaultRepository.ensureOpen(ctx)
                    VaultRepository.importFile(ctx, ROOT_ENTRY_ID, file.name, src)
                    "Imported ${file.name} into Compressed Vault"
                }.getOrElse { "Could not compress: ${it.message ?: "error"}" }
            }
            withContext(Dispatchers.IO) { mergeVaultStatsIntoState() }
            onVaultRefresh()
            onHomeRefresh()
            onMessage(message)
        }
    }

    fun smartShrinkToVault(
        file: ScannedFile,
        onVaultRefresh: () -> Unit,
        onHomeRefresh: () -> Unit,
        onMessage: (String) -> Unit,
    ) {
        viewModelScope.launch {
            val ctx = getApplication<Application>()
            val message = withContext(Dispatchers.IO) {
                runCatching {
                    val src = File(file.path)
                    val outcome = SmartShrinkImporter.get().importFromPath(
                        ctx,
                        ROOT_ENTRY_ID,
                        file.name,
                        src,
                        smartShrinkEnabled = true,
                    )
                    val extra = outcome.feedback
                    if (extra != null) "${file.name}: $extra" else "Imported ${file.name} into Compressed Vault"
                }.getOrElse { "Smart Shrink failed: ${it.message ?: "error"}" }
            }
            withContext(Dispatchers.IO) { mergeVaultStatsIntoState() }
            onVaultRefresh()
            onHomeRefresh()
            onMessage(message)
        }
    }

    fun moveLargeFileToRecycleBin(
        file: ScannedFile,
        onHomeRefresh: () -> Unit,
        onMessage: (String) -> Unit,
    ) {
        viewModelScope.launch {
            val message = withContext(Dispatchers.IO) {
                val src = File(file.path)
                val item = recycleBin.moveToRecycleBin(src, file.path)
                if (item != null) {
                    dropFileFromScanResults(file.path)
                    "Moved ${file.name} to Recycle Bin"
                } else {
                    "Could not move ${file.name}"
                }
            }
            onHomeRefresh()
            onMessage(message)
        }
    }

    private fun dropFileFromScanResults(path: String) {
        val remaining = _state.value.allFiles.filter { it.path != path }
        _state.value = _state.value.copy(
            allFiles = remaining,
            largeFiles = LargeFileFinder.filterAndSort(remaining),
            recycleSizeBytes = recycleBin.totalSizeBytes(),
        )
        viewModelScope.launch {
            withContext(Dispatchers.IO) { mergeVaultStatsIntoState() }
        }
    }

    private fun mergeVaultStatsIntoState() {
        val ctx = getApplication<Application>()
        VaultRepository.ensureOpen(ctx)
        val vst = VaultRepository.stats(ctx)
        _state.value = _state.value.copy(
            vaultStats = vst,
            recycleSizeBytes = recycleBin.totalSizeBytes(),
        )
    }

    private fun estimateCacheBytes(ctx: Application): Long {
        fun dirBytes(dir: File?): Long {
            if (dir == null || !dir.exists()) return 0L
            return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        }
        return dirBytes(ctx.cacheDir) + dirBytes(ctx.externalCacheDir)
    }
}