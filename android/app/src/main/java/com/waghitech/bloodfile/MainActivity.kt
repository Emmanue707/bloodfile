package com.waghitech.bloodfile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.SdStorage
import androidx.lifecycle.viewmodel.compose.viewModel
import com.waghitech.bloodfile.ui.DeviceTab
import com.waghitech.bloodfile.ui.VaultTab
import com.waghitech.bloodfile.ui.VaultViewModel
import com.waghitech.bloodfile.ui.theme.BloodFileTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BloodFileTheme {
                var tab by remember { mutableIntStateOf(0) }
                val vaultVm: VaultViewModel = viewModel()
                Scaffold(
                    bottomBar = {
                        NavigationBar {
                            NavigationBarItem(
                                selected = tab == 0,
                                onClick = { tab = 0 },
                                icon = { Icon(Icons.Default.Folder, null) },
                                label = { Text("Vault") },
                            )
                            NavigationBarItem(
                                selected = tab == 1,
                                onClick = { tab = 1 },
                                icon = { Icon(Icons.Default.SdStorage, null) },
                                label = { Text("Device") },
                            )
                        }
                    },
                ) { padding ->
                    androidx.compose.foundation.layout.Box(Modifier.padding(padding)) {
                        when (tab) {
                            0 -> VaultTab(vaultVm)
                            else -> DeviceTab(onImported = { vaultVm.refresh() })
                        }
                    }
                }
            }
        }
    }
}