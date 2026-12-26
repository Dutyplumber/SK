package com.sc.app.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

// Бренд: чистый серый, без оттенка — у каждого цвета R == G == B.
//
// Экран — вертикальный градиент: почти белый сверху, серый снизу.
// Элементы интерфейса лежат *на* этом градиенте приподнятыми поверхностями,
// поэтому роли `surface` в теме — это «приподнятый» тон, а `background` —
// середина градиента.
//
// `error` — единственное исключение: ошибка должна читаться как ошибка,
// поэтому он остаётся приглушённо-красным.

// Светлая схема ----------------------------------------------------------------

val md_theme_light_primary = Color(0xFF6E6E6E)
val md_theme_light_onPrimary = Color(0xFFFFFFFF)
val md_theme_light_primaryContainer = Color(0xFFE0E0E0)
val md_theme_light_onPrimaryContainer = Color(0xFF333333)
val md_theme_light_secondary = Color(0xFF7A7A7A)
val md_theme_light_onSecondary = Color(0xFFFFFFFF)
val md_theme_light_secondaryContainer = Color(0xFFE6E6E6)
val md_theme_light_onSecondaryContainer = Color(0xFF3A3A3A)
val md_theme_light_tertiary = Color(0xFF868686)
val md_theme_light_onTertiary = Color(0xFFFFFFFF)
val md_theme_light_tertiaryContainer = Color(0xFFECECEC)
val md_theme_light_onTertiaryContainer = Color(0xFF404040)
val md_theme_light_error = Color(0xFFB4675F)
val md_theme_light_onError = Color(0xFFFFFFFF)
val md_theme_light_errorContainer = Color(0xFFF8E4E2)
val md_theme_light_onErrorContainer = Color(0xFF5A3632)
// surface лишь чуть светлее страницы: карточки лежат на градиенте и отделяются
// от него одной только тенью.
val md_theme_light_background = Color(0xFFDCDCDC)
val md_theme_light_onBackground = Color(0xFF1F1F1F)
val md_theme_light_surface = Color(0xFFE9E9E9)
val md_theme_light_onSurface = Color(0xFF1F1F1F)
val md_theme_light_surfaceVariant = Color(0xFFE0E0E0)
val md_theme_light_onSurfaceVariant = Color(0xFF5A5A5A)
val md_theme_light_outline = Color(0xFF8E8E8E)
val md_theme_light_outlineVariant = Color(0xFFCFCFCF)
val md_theme_light_scrim = Color(0xFF1F1F1F)
val md_theme_light_inverseSurface = Color(0xFF2E2E2E)
val md_theme_light_inverseOnSurface = Color(0xFFF2F2F2)
val md_theme_light_inversePrimary = Color(0xFFC8C8C8)
val md_theme_light_surfaceTint = Color(0xFF1F1F1F)
val md_theme_light_surfaceBright = Color(0xFFF7F7F7)
val md_theme_light_surfaceDim = Color(0xFFE2E2E2)

// Опорные точки градиента фона — единственные цвета в приложении вне ролей.

/** Верх светлого градиента: почти белый. */
val ScGradientTopLight = Color(0xFFEDEDED)

/** Низ светлого градиента: явный средне-серый. */
val ScGradientBottomLight = Color(0xFFA3A3A3)

/** Заливка поля ввода — почти белая, заметно светлее серой карточки. */
val ScInputBackground = Color(0xFFFFFFFF)

/**
 * Тон подсказки (placeholder) в пустом поле ввода.
 *
 * Тёмнее `outline` и светлее `onSurface`: подсказка должна читаться,
 * но не спорить с набранным текстом.
 */
val ScPlaceholder = Color(0xFFB4B4B4)

/**
 * Тон нажатия и выделения — молочный вариант кирпичного [ScFabContainer].
 *
 * Идёт в контейнер выбранного чипа, кнопки-опции, чекбокса и всего,
 * что нажимается через `ScPressSurface`, а также на [ScCard]. Один тон на
 * два смысла — «нажато» и «выбрано» — поэтому выбор пользователя всегда
 * окрашен в один цвет.
 *
 * Берётся от кирпичного (ScFabContainer = #B57A63) примерно 20% и разводится
 * белым: #B57A63 × 0.2 + #FFFFFF × 0.8 → #F0E4E0. Тот же тёплый оттенок,
 * что у плавающей кнопки, но сильно молочный — на нём читается чёрный текст
 * (onSurface).
 *
 * Имя историческое (давно было терракотовым), но тон теперь снова тёплый.
 */
val ScPressedPeach = Color(0xFFE7D8D2)

/**
 * Заливка ненажатого чекбокса ингредиента в строке рецепта.
 *
 * Отдельно от общей `surface`: чекбокс — маленькая квадратная плашка, и на
 * фоне карточки ему нужен свой тон, не зависящий от карточек и кнопок.
 */
val ScCheckBoxIdle = Color(0xFFF2F2F2)

/**
 * Плавающая кнопка «Сброс» на экране рецепта.
 *
 * Приглушённый кирпич — единственное намеренное цветное пятно в сером
 * приложении. Это разрушительное действие, висящее над страницей, поэтому
 * его должно быть видно с первого взгляда; серый круг потерялся бы среди
 * карточек.
 */
val ScFabContainer = Color(0xFFB57A63)

/**
 * Заливка снекбара — всплывающего сообщения внизу экрана.
 *
 * Чисто белая, как окно поля ввода, а не серая `surface`: сообщение живёт
 * поверх экрана считанные секунды, и его должно быть видно сразу, боковым
 * зрением, не всматриваясь. Тень [ScElevationRaised] и бевел при этом остаются
 * общие — снекбар остаётся карточкой приложения.
 */
val ScSnackbarContainer = Color(0xFFFFFFFF)

/**
 * Тон штампа авторской подписи «ANVstudio.SmallyCook».
 *
 * Сильно светлее остальных подписей (`onSurfaceVariant` = #5A5A5A): надпись
 * должна быть едва заметна — выдавленный штамп на карточке, а не строка
 * текста. На `surface` (#E9E9E9) даёт мягкий контраст: читается, если
 * приглядеться, и не спорит с кнопками над ней.
 */
val ScStampInk = Color(0xFFE8E8E8)

/**
 * Образцы цветов для панели Compose Preview — чтобы крутить акцент
 * ([ScPressedPeach]) и сразу видеть его рядом с поверхностями приложения
 * (`surface`, `background`, поле ввода, кирпич FAB), без запуска на устройстве.
 *
 * Смотреть так: открыть этот файл → панель Compose Preview → нажать
 * **Build & Refresh**. После правки цвета — снова Build & Refresh.
 */
@Preview(name = "Цвета акцента", widthDp = 340, heightDp = 120)
@Composable
private fun AccentPreview() {
    ScTheme {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(12.dp),
        ) {
            // Акцент — молочный кирпич (выбранный чип / нажатая кнопка).
            Swatch(ScPressedPeach)
            // Поверхность — на ней лежит акцент.
            Swatch(MaterialTheme.colorScheme.surface)
            // Фон — середина градиента.
            Swatch(MaterialTheme.colorScheme.background)
            // Поле ввода — белое окно.
            Swatch(ScInputBackground)
            // Сам кирпич FAB — цвет, от которого берётся акцент.
            Swatch(ScFabContainer)
        }
    }
}

/** Один квадратик-образец с подписью цвета — для превью выше. */
@Composable
private fun Swatch(color: Color) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .background(color, RoundedCornerShape(8.dp)),
    )
}
