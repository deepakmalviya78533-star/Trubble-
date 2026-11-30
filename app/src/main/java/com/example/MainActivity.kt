package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.example.integrations.TrubbleFirebase
import com.example.ui.TrubbleApp
import com.example.ui.theme.TrubbleTheme
import com.example.viewmodel.TrubbleViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: TrubbleViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        TrubbleFirebase.initialize(applicationContext)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)

        setContent {
            TrubbleTheme {
                TrubbleApp(viewModel = viewModel)
            }
        }
    }

    override fun onStop() {
        viewModel.persistPlaybackStateNow()
        super.onStop()
    }

    override fun onDestroy() {
        viewModel.persistPlaybackStateNow()
        super.onDestroy()
    }
}
