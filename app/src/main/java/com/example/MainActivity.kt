package com.example

import android.app.Application
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.SettingsStore
import com.example.data.StudyDatabase
import com.example.data.StudyRepository
import com.example.ui.StudyTrackerApp
import com.example.ui.theme.StudyThemes
import com.example.ui.theme.StudyTimerTheme
import com.example.viewmodel.StudyViewModel

class MainActivity : ComponentActivity() {

    private lateinit var viewModel: StudyViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val db = StudyDatabase.getInstance(applicationContext)
        val settingsStore = SettingsStore(applicationContext)
        val repository = StudyRepository(db.studyDao(), settingsStore)

        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return StudyViewModel(applicationContext as Application, repository) as T
            }
        }
        viewModel = ViewModelProvider(this, factory)[StudyViewModel::class.java]

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val palette = StudyThemes.byId(state.settings.themeId)

            // Match status/nav bar icon contrast with active dark or light theme
            LaunchedEffect(palette.isDark) {
                val controller = WindowInsetsControllerCompat(window, window.decorView)
                controller.isAppearanceLightStatusBars = !palette.isDark
                controller.isAppearanceLightNavigationBars = !palette.isDark
            }

            // Native Keep Screen Awake flag while timer or break countdown is active
            DisposableEffect(state.shouldKeepScreenAwake) {
                if (state.shouldKeepScreenAwake) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
                onDispose {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            StudyTimerTheme(palette = palette) {
                StudyTrackerApp(viewModel = viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (::viewModel.isInitialized) {
            viewModel.checkMidnightRollover()
        }
    }
}
