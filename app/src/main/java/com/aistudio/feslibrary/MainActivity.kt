package com.aistudio.feslibrary

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aistudio.feslibrary.ui.FesAppScaffold
import com.aistudio.feslibrary.ui.theme.FesLibraryTheme
import com.aistudio.feslibrary.ui.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as FesLibraryApplication

        setContent {
            val windowSizeClass = calculateWindowSizeClass(this)
            val mainViewModel: MainViewModel = viewModel(
                factory = MainViewModel.Factory(app.repository)
            )
            val isDarkMode by mainViewModel.isDarkMode.collectAsStateWithLifecycle()
            val language by mainViewModel.language.collectAsStateWithLifecycle()

            FesLibraryTheme(
                darkTheme = isDarkMode,
                isBangla = language == "bn"
            ) {
                FesAppScaffold(
                    viewModel = mainViewModel,
                    widthSizeClass = windowSizeClass.widthSizeClass
                )
            }
        }
    }
}
