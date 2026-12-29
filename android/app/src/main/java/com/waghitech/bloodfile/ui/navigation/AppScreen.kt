package com.waghitech.bloodfile.ui.navigation

enum class AppScreen(val title: String) {
    Home("BloodFile"),
    Vault("Compressed Vault"),
    MainStorage("Main storage"),
    Downloads("Downloads"),
    StorageAnalysis("Storage Analysis"),
    Images("Images"),
    Audio("Audio"),
    Videos("Videos"),
    Documents("Documents"),
    Apps("Apps"),
    NewFiles("New files"),
    RecycleBin("Recycle Bin"),
    LargeFiles("Large files"),
    DuplicateDownloads("Duplicate downloads"),
    DuplicateFiles("Duplicate files"),
}

enum class DrawerListTab {
    Folders,
    Favorites,
    Recent,
}