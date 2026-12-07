package com.atelier.court

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.atelier.court.ui.gallery.Phase3GalleryScreen
import com.atelier.court.ui.launch.LaunchViewModel
import com.atelier.court.ui.theme.AtelierCourtTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val canvas = getColor(R.color.canvas_gallery)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(canvas, canvas),
        )
        val viewModel = ViewModelProvider(this)[LaunchViewModel::class.java]
        setContent {
            AtelierCourtTheme {
                Phase3GalleryScreen(viewModel.state.collectAsStateWithLifecycle().value, viewModel::prepare)
            }
        }
    }
}
