package com.sc.app.ui.theme

import androidx.compose.ui.graphics.Color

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
 * Тон нажатия и выделения: чистый белый. Идёт и на рябь нажатого элемента,
 * и в контейнер выбранного чипа или кнопки-опции, поэтому самый светлый тон
 * в приложении всегда означает «текущий выбор пользователя».
 *
 * Имя историческое — раньше тон был тёплым терракотовым.
 */
val ScPressedPeach = Color(0xFFFFFFFF)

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
