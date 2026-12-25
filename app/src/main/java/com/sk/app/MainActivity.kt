package com.sk.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.sk.app.ui.App

/**
 * The status bar is always dark grey with light icons: the app is light-only
 * and the top of the screen is a near-white gradient, so a translucent strip
 * would either be invisible or unreadable depending on the background.
 */
private const val StatusBarColor = 0xFF3A3A3A.toInt()

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            // `dark` = dark bar background -> light (white) status bar icons.
            statusBarStyle = SystemBarStyle.dark(StatusBarColor),
        )
        setContent {
            App()
        }
    }
}
