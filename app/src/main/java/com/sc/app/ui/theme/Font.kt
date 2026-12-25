package com.sc.app.ui.theme

import android.os.Build
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.sc.app.R

/**
 * Wix Madefor Display, вшитый в приложение (`res/font/wix_madefor_variable.ttf`),
 * чтобы шрифт был доступен офлайн, с первого кадра и без участия системных
 * шрифтов.
 *
 * Файл — вариативный шрифт с единственной осью `wght`, 400..800: любое
 * начертание в этом диапазоне можно запросить через [FontVariation.weight].
 * Вариативные шрифты требуют Android 8 (API 26); на более старых версиях
 * (приложение спускается до API 24) тот же файл используется как обычное
 * статическое начертание с начертанием по умолчанию.
 *
 * Начертание Display имеет большой x-height и плотный трекинг, поэтому при
 * том же весе читается тяжелее, чем шрифты для основного текста.
 */
val WixMadeforFamily: FontFamily =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        FontFamily(
            Font(
                resId = R.font.wix_madefor_variable,
                weight = FontWeight.Normal,
                variationSettings = FontVariation.Settings(
                    FontVariation.weight(FontWeight.Normal.weight),
                ),
            ),
            Font(
                resId = R.font.wix_madefor_variable,
                weight = FontWeight.Medium,
                variationSettings = FontVariation.Settings(
                    FontVariation.weight(FontWeight.Medium.weight),
                ),
            ),
            Font(
                resId = R.font.wix_madefor_variable,
                weight = FontWeight.SemiBold,
                variationSettings = FontVariation.Settings(
                    FontVariation.weight(FontWeight.SemiBold.weight),
                ),
            ),
            Font(
                resId = R.font.wix_madefor_variable,
                weight = FontWeight.Bold,
                variationSettings = FontVariation.Settings(
                    FontVariation.weight(FontWeight.Bold.weight),
                ),
            ),
            Font(
                resId = R.font.wix_madefor_variable,
                weight = FontWeight.ExtraBold,
                variationSettings = FontVariation.Settings(
                    FontVariation.weight(FontWeight.ExtraBold.weight),
                ),
            ),
        )
    } else {
        FontFamily(Font(R.font.wix_madefor_variable, FontWeight.Normal))
    }
