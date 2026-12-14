package com.packinglist

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.packinglist.core.designsystem.theme.PackingListTheme
import com.packinglist.core.ui.SnackbarController
import com.packinglist.ui.PackingListApp
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject
    lateinit var snackbarController: SnackbarController

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            PackingListTheme {
                PackingListApp(snackbarController = snackbarController)
            }
        }
    }
}
