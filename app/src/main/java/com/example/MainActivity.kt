package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.example.data.SiteStampRepository
import com.example.data.local.SiteStampDatabase
import com.example.data.preferences.StampPreferencesRepository
import com.example.ui.SiteStampNavHost
import com.example.ui.camera.SiteStampViewModel
import com.example.ui.theme.SiteStampTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )

        val db = SiteStampDatabase.getInstance(applicationContext)
        val prefs = StampPreferencesRepository(applicationContext)
        val repository = SiteStampRepository(
            context = applicationContext,
            database = db,
            preferences = prefs,
        )
        val factory = SiteStampViewModel.Factory(applicationContext, repository)
        val viewModel = ViewModelProvider(this, factory)[SiteStampViewModel::class.java]

        setContent {
            SiteStampTheme(darkTheme = true) {
                SiteStampNavHost(viewModel = viewModel)
            }
        }
    }
}
