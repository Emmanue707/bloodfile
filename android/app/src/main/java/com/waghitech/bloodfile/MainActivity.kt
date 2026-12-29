package com.waghitech.bloodfile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.waghitech.bloodfile.ui.BloodFileApp
import com.waghitech.bloodfile.ui.theme.BloodFileTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BloodFileTheme {
                BloodFileApp()
            }
        }
    }
}