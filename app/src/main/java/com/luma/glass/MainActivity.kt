package com.luma.glass

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import com.luma.glass.data.AppRepository
import com.luma.glass.data.SettingsRepo
import com.luma.glass.ui.LauncherApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val settings = SettingsRepo(applicationContext)
        val apps = AppRepository(applicationContext)
        setContent { MaterialTheme(colorScheme = darkColorScheme()) { LauncherApp(settings, apps) } }
    }
}
