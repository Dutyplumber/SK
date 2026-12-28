package com.sc.app

import android.graphics.Color
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.sc.app.ui.App

/**
 * Обе системные панели — плотный тёмный тон из нашей гаммы (`onSurface`,
 * `#1F1F1F`), значки на них светлые (`dark` = тёмный фон полосы).
 *
 * Почему не прозрачные: прозрачность работает только на API 29+, а с
 * Android 15 приложениям вообще запрещено красить системные панели.
 * Непрозрачный цвет из палитры даёт предсказуемый вид на всех версиях и
 * одинаково читается и на градиенте, и поверх белого поля ввода.
 *
 * Один цвет на верх и низ: палитра монохромная, приложение только светлое,
 * поэтому верхняя и нижняя полосы выглядят как одна деталь.
 */
private val BarColor = Color.parseColor("#1F1F1F")

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val barStyle = SystemBarStyle.dark(BarColor)
        enableEdgeToEdge(
            statusBarStyle = barStyle,
            navigationBarStyle = barStyle,
        )
        // Экран не гаснет, пока окно приложения на виду: на кухне руки заняты,
        // а рецепт нужно читать — не будить же телефон каждые полминуты.
        // Флаг живёт у окна: ушёл из приложения — экран снова гасится как обычно.
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent {
            App()
        }
    }
}
