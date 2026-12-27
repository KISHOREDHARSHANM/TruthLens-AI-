package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.TruthLensApp
import com.example.ui.TruthLensViewModel
import com.example.ui.theme.TruthLensTheme

class MainActivity : ComponentActivity() {
    private val viewModel: TruthLensViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            TruthLensTheme(themePreference = settings.themePreference) {
                TruthLensApp(viewModel = viewModel)
            }
        }
    }
}
