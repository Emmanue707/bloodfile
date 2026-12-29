package com.waghitech.bloodfile.ui

import android.app.Application
import android.os.Environment
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.waghitech.bloodfile.recycle.RecycleBinManager
import com.waghitech.bloodfile.storage.ScannedFile
import com.waghitech.bloodfile.storage.StorageCategory
import com.waghitech.bloodfile.storage.StorageScanner
import com.waghitech.bloodfile.storage.StorageVolumeInfo
import com.waghitech.bloodfile.vault.VaultRepository
import com.waghitech.bloodfile.vault.VaultStats
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class HomeStats(
    val vault: VaultStats? = null,
    val volume: StorageVolumeInfo = StorageVolumeInfo(0, 0),
    val images: Pair<Int, Long> = 0 to 0L,
    val audio: Pair<Int, Long> = 0 to 0L,
    val videos: Pair<Int, Long> = 0 to 0L,
    val documents: Pair<Int, Long> = 0 to 0L,
    val downloads: Pair<Int, Long> = 0 to 0L,
    val apps: Pair<Int, Long> = 0 to 0L,
    val newFiles: Pair<Int, Long> = 0 to 0L,
    val recycleBytes: Long = 0L,
    val loading: Boolean = false,
    val recentFiles: List<ScannedFile> = emptyList(),
    val catalog: List<ScannedFile> = emptyList(),
)

class HomeViewModel(app: Application) : AndroidViewModel(app) {
    private val recycle = RecycleBinManager(File(app.filesDir, "recycle_bin"))

    private val _stats = MutableStateFlow(HomeStats(loading = true))
    val stats: StateFlow<HomeStats> = _stats.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _stats.value = _stats.value.copy(loading = true)
            withContext(Dispatchers.IO) {
                val ctx = getApplication<Application>()
                VaultRepository.ensureOpen(ctx)
                val vst = VaultRepository.stats(ctx)
                val vol = StorageScanner.volumeInfo()
                val root = Environment.getExternalStorageDirectory()
                val files = lightweightScan(root)
                fun cat(c: StorageCategory): Pair<Int, Long> {
                    val group = files.filter { it.category == c }
                    return group.size to group.sumOf { it.sizeBytes }
                }
                val dlPath = StorageScanner.downloadFolder().absolutePath
                val downloads = files.filter { it.path.startsWith(dlPath) }
                val apks = files.filter { it.name.endsWith(".apk", ignoreCase = true) }
                val recent = StorageScanner.recentFiles(files, 200)
                val recentTop = StorageScanner.recentFiles(files, 25)
                _stats.value = HomeStats(
                    vault = vst,
                    volume = vol,
                    images = cat(StorageCategory.Images),
                    audio = cat(StorageCategory.Audio),
                    videos = cat(StorageCategory.Videos),
                    documents = cat(StorageCategory.Documents),
                    downloads = downloads.size to downloads.sumOf { it.sizeBytes },
                    apps = apks.size to apks.sumOf { it.sizeBytes },
                    newFiles = recent.size to recent.sumOf { it.sizeBytes },
                    recycleBytes = recycle.totalSizeBytes(),
                    loading = false,
                    recentFiles = recentTop,
                    catalog = files,
                )
            }
        }
    }

    private fun lightweightScan(root: File): List<ScannedFile> {
        if (!root.canRead()) return emptyList()
        return try {
            StorageScanner.scanTree(listOf(root), onProgress = {})
        } catch (_: SecurityException) {
            emptyList()
        }
    }
}