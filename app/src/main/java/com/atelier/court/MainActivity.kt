package com.atelier.court

import android.content.Intent
import android.graphics.Color
import android.view.WindowManager
import kotlinx.coroutines.flow.MutableStateFlow
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.atelier.court.ui.AtelierCourtApp
import com.atelier.court.ui.Phase5ViewModel
import com.atelier.court.ui.Phase4ViewModel
import com.atelier.court.ui.launch.LaunchViewModel
import com.atelier.court.ui.theme.AtelierCourtTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val nutritionRequest = MutableStateFlow(false)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        readNotification(intent)
    }

    private fun readNotification(intent: Intent) {
        if (intent.getBooleanExtra("nutrition", false)) {
            intent.removeExtra("nutrition")
            nutritionRequest.value = true
        }
    }

    internal fun setWorkoutWindow(keepOn: Boolean, dark: Boolean) {
        if (keepOn) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        androidx.core.view.WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = !dark
        androidx.core.view.WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightNavigationBars = !dark
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val canvas = getColor(R.color.canvas_gallery)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(canvas, canvas),
        )
        val viewModel = ViewModelProvider(this)[LaunchViewModel::class.java]
        val phase4 = ViewModelProvider(this)[Phase4ViewModel::class.java]
        val phase5 = ViewModelProvider(this)[Phase5ViewModel::class.java]
        readNotification(intent)
        setContent {
            AtelierCourtTheme {
                AtelierCourtApp(viewModel, phase4, phase5, nutritionRequest, { nutritionRequest.value = false }, ::setWorkoutWindow)
            }
        }
    }
}
