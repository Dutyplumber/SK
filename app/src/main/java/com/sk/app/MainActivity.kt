package com.sk.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.sk.app.ui.theme.DemoScreen
import com.sk.app.ui.theme.SkBackground
import com.sk.app.ui.theme.SkTheme
import com.sk.app.ui.theme.TextScaleStep

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            App()
        }
    }
}

@Composable
fun App() {
    // Start in light mode regardless of the system setting; the demo screen
    // carries a switch to flip it.
    var darkTheme by rememberSaveable { mutableStateOf(false) }
    var textScale by rememberSaveable { mutableStateOf(TextScaleStep.Default) }
    SkTheme(darkTheme = darkTheme, textScale = textScale) {
        SkBackground {
            DemoScreen(
                darkTheme = darkTheme,
                onDarkThemeChange = { darkTheme = it },
                textScale = textScale,
                onTextScaleChange = { textScale = it }
            )
        }
    }
}
