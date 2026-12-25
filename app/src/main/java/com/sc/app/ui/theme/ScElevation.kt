package com.sc.app.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RippleConfiguration
import androidx.compose.material3.RippleThemeConfiguration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Одна шкала высот на весь экран. Все приподнятые элементы читают одни и те же
 * числа, чтобы страница не выглядела собранной из двух разных дизайнов.
 */
val ScElevationRaised: Dp = 16.dp
val ScElevationPressed: Dp = 6.dp

/**
 * Тень приложения: платформенная тень высоты, один вызов на все приподнятые
 * поверхности, чтобы все они отбрасывали одну и ту же.
 *
 * Цвет отдаётся системе (она всё равно рисует тень высоты чёрной);
 * единственная ручка — сама высота.
 */
fun Modifier.scShadow(elevation: Dp, shape: Shape): Modifier = shadow(
    elevation = elevation,
    shape = shape,
    clip = false,
)

/**
 * Форма чипа (фильтра в строке категорий) и кнопок на «Опции»: скруглённый
 * прямоугольник, радиус которого меньше, чем у карточки, — [ScDimens.ChipRadius].
 * Угол должен выглядеть одинаково круглым и на маленьком элементе, и на большой
 * карточке, поэтому радиус следует размеру элемента, а не копирует 12 dp карточек.
 */
val ChipShape: Shape = RoundedCornerShape(ScDimens.ChipRadius)

/**
 * Отклик на нажатие = никакой ряби. На касание приложение отвечает тем, что
 * *вдавливает поверхность*, а не рисует волну поверх неё:
 *
 *  - высота падает с [ScElevationRaised] до [ScElevationPressed];
 *  - нажатая поверхность становится ярко-белой — см. [ScPressedContainer].
 *
 * Рябь пробовали (тоже белую) и убрали: она рисуется *поверх* подписи и, пока
 * палец зажат, вымывает текст в серый. Заливка уже говорит «нажато».
 *
 * [ScRipple] — это null-конфигурация, задокументированный способ отключить
 * рябь для всего, что ниже [ScTheme].
 */

/**
 * Заливка поверхности, пока её нажимают: чистый белый, самый яркий тон
 * палитры. Выбранные чипы и кнопки-опции используют тот же тон, поэтому
 * «ярко» всегда значит «это то, с чем сейчас работает пользователь».
 */
val ScPressedContainer: Color = ScPressedPeach

/**
 * Локальный для композиции оверрайд, который один раз ставит [ScTheme]: `null`
 * полностью убирает рябь, так что ни один встроенный компонент её не рисует и
 * слой состояния нажатия никогда не ложится поверх подписи.
 */
val ScRipple: RippleConfiguration? = null

/**
 * Индикация фокуса остаётся на основе прозрачности (дефолт Material);
 * внутренние кольца фокуса в приложении не используются нигде.
 */
val ScRippleTheme: RippleThemeConfiguration =
    RippleThemeConfiguration(RippleThemeConfiguration.Focus.Opacity)

/**
 * Карточка, едва светлее страницы: она берёт `surface` (всего на шаг выше
 * середины градиента) плюс мягкую тень, так что читается как приподнятый лист
 * и при этом не ломает серую гамму.
 *
 * Передайте [onClick], чтобы вся карточка стала нажимаемой: она получит
 * отклик приложения — карточка тонет ([ScElevationPressed]) и белеет, пока
 * палец зажат. Рябь не рисуется.
 */
@Composable
fun ScCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color? = null,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(ScDimens.CardRadius)
    val idleColor = containerColor ?: MaterialTheme.colorScheme.surface

    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    Box(
        modifier = modifier
            .scShadow(
                elevation = if (pressed) ScElevationPressed else ScElevationRaised,
                shape = shape,
            )
            .clip(shape)
            .background(
                color = if (pressed) ScPressedContainer else idleColor,
                shape = shape,
            )
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        // Без ряби: нажатие выражается высотой + заливкой.
                        indication = null,
                        onClick = onClick,
                    )
                } else {
                    Modifier
                },
            ),
    ) { content() }
}

/**
 * Настройки клавиатуры для всех полей приложения: без системной проверки
 * орфографии и автозамены.
 *
 * Android подчёркивает слово под курсором кривым красным (или чёрным) росчерком
 * и молча правит «ошибки» — в рецептах это только мешает: названия блюд и
 * продуктов по словарю не проверить. Поэтому — на каждом поле ввода.
 */
val ScKeyboardOptions: KeyboardOptions = KeyboardOptions(autoCorrectEnabled = false)
