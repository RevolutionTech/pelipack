package com.revolutiontech.pelipack

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.revolutiontech.pelipack.core.designsystem.theme.PelipackTheme
import com.revolutiontech.pelipack.core.ui.SnackbarController
import com.revolutiontech.pelipack.ui.PelipackApp
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject
    lateinit var snackbarController: SnackbarController

    override fun onCreate(savedInstanceState: Bundle?) {
        // Before super.onCreate: shows the splash, then switches to the post-splash theme (B-2).
        installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            PelipackTheme {
                PelipackApp(snackbarController = snackbarController)
            }
        }
    }
}
