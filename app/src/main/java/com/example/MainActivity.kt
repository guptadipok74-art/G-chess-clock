package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.ui.screens.ChessClockScreen
import com.example.ui.theme.ChessClockTheme
import com.example.viewmodel.ChessClockViewModel

class MainActivity : ComponentActivity() {

    private val clockViewModel: ChessClockViewModel by viewModels {
        ChessClockViewModel.Factory(application)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            ChessClockTheme {
                ChessClockScreen(viewModel = clockViewModel)
            }
        }
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            clockViewModel.pauseIfRunning()
        }
    }
}
