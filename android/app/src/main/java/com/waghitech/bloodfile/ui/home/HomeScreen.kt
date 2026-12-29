package com.waghitech.bloodfile.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.waghitech.bloodfile.ui.HomeViewModel
import com.waghitech.bloodfile.ui.components.AllFilesAccessCard
import com.waghitech.bloodfile.ui.navigation.AppScreen
import com.waghitech.bloodfile.ui.theme.AmberFolder
import com.waghitech.bloodfile.ui.theme.BloodCrimson
import com.waghitech.bloodfile.ui.theme.BlueDoc
import com.waghitech.bloodfile.ui.theme.GreenAndroid
import com.waghitech.bloodfile.ui.theme.PurpleGallery
import com.waghitech.bloodfile.ui.theme.RedFilm
import com.waghitech.bloodfile.ui.theme.SlateGrey
import com.waghitech.bloodfile.ui.theme.TealAccent
import com.waghitech.bloodfile.vault.Formatters
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.SdStorage
import androidx.compose.material.icons.filled.Description

data class HomeTile(
    val screen: AppScreen,
    val title: String,
    val subtitle: String,
    val tint: androidx.compose.ui.graphics.Color,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
)

@Composable
fun HomeScreen(
    onNavigate: (AppScreen) -> Unit,
    modifier: Modifier = Modifier,
    vm: HomeViewModel = viewModel(),
) {
    val stats by vm.stats.collectAsState()
    val vst = stats.vault
    val pctSaved = HomeTileStats.vaultPercentSaved(
        vst?.totalOriginalBytes ?: 0L,
        vst?.totalStoredBytes ?: 0L,
    )
    val tiles = listOf(
        HomeTile(
            AppScreen.Vault,
            "Compressed Vault",
            HomeTileStats.vaultSubtitle(vst?.totalStoredBytes ?: 0L, pctSaved),
            BloodCrimson,
            Icons.Default.FolderZip,
        ),
        HomeTile(
            AppScreen.MainStorage,
            "Main storage",
            HomeTileStats.storageSubtitle(stats.volume.usedBytes, stats.volume.totalBytes),
            SlateGrey,
            Icons.Default.SdStorage,
        ),
        HomeTile(
            AppScreen.Downloads,
            "Downloads",
            HomeTileStats.countAndSize(stats.downloads.first, stats.downloads.second),
            AmberFolder,
            Icons.Default.Folder,
        ),
        HomeTile(
            AppScreen.StorageAnalysis,
            "Storage Analysis",
            HomeTileStats.percentUsed(stats.volume.usedBytes, stats.volume.totalBytes),
            TealAccent,
            Icons.Default.PieChart,
        ),
        HomeTile(
            AppScreen.Images,
            "Images",
            HomeTileStats.countAndSize(stats.images.first, stats.images.second),
            PurpleGallery,
            Icons.Default.Image,
        ),
        HomeTile(
            AppScreen.Audio,
            "Audio",
            HomeTileStats.countAndSize(stats.audio.first, stats.audio.second),
            TealAccent,
            Icons.Default.AudioFile,
        ),
        HomeTile(
            AppScreen.Videos,
            "Videos",
            HomeTileStats.countAndSize(stats.videos.first, stats.videos.second),
            RedFilm,
            Icons.Default.Movie,
        ),
        HomeTile(
            AppScreen.Documents,
            "Documents",
            HomeTileStats.countAndSize(stats.documents.first, stats.documents.second),
            BlueDoc,
            Icons.Default.Description,
        ),
        HomeTile(
            AppScreen.Apps,
            "Apps",
            HomeTileStats.countAndSize(stats.apps.first, stats.apps.second),
            GreenAndroid,
            Icons.Default.Android,
        ),
        HomeTile(
            AppScreen.NewFiles,
            "New files",
            HomeTileStats.countAndSize(stats.newFiles.first, stats.newFiles.second),
            SlateGrey,
            Icons.Default.History,
        ),
        HomeTile(
            AppScreen.RecycleBin,
            "Recycle Bin",
            Formatters.humanBytes(stats.recycleBytes),
            SlateGrey,
            Icons.Default.Delete,
        ),
    )
    Column(modifier.fillMaxSize()) {
        AllFilesAccessCard(Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            contentPadding = PaddingValues(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(tiles, key = { it.screen }) { tile ->
                HomeTileCard(tile) { onNavigate(tile.screen) }
            }
        }
    }
}