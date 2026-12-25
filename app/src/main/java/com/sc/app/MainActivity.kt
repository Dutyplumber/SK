package com.sc.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.sc.app.ui.App

/**
 * Статус-бар всегда тёмно-серый со светлыми иконками: приложение только светлое,
 * а верх экрана — почти белый градиент, так что полупрозрачная полоса была бы
 * либо невидимой, либо нечитаемой — смотря по фону.
 */
private const val StatusBarColor = 0xFF3A3A3A.toInt()

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            // `dark` = тёмный фон полосы -> светлые (белые) иконки статус-бара.
            statusBarStyle = SystemBarStyle.dark(StatusBarColor),
        )
        setContent {
            App()
        }
    }
}
