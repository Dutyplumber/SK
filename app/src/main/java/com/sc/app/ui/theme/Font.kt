package com.sc.app.ui.theme

import android.os.Build
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.sc.app.R

/**
 * Wix Madefor Display bundled into the app (`res/font/wix_madefor_variable.ttf`),
 * so the typeface is available offline, on first frame, and without any system
 * font involved.
 *
 * The file is a variable font with a single `wght` axis, 400..800: any weight
 * in that range can be asked for through [FontVariation.weight]. Variable fonts
 * need Android 8 (API 26); on older versions (the app goes down to API 24) the
 * same file is used as a plain static face at its default weight.
 *
 * The Display cut has a large x-height and tight spacing, so at the same weight
 * it reads heavier than body-oriented fonts.
 */
@OptIn(ExperimentalTextApi::class)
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
