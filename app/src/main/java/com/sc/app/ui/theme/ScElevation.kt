package com.sc.app.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.innerShadow
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Одна шкала высот на весь экран. Все приподнятые элементы читают одни и те же
 * числа, чтобы страница не выглядела собранной из двух разных дизайнов.
 */
val ScElevationRaised: Dp = 16.dp
val ScElevationPressed: Dp = 6.dp

/**
 * Толщина и яркость фасок (бевела) — см. [scBevel].
 *
 * Сначала на карточках выдачи (`ScListItem`), потом — при желании — на всём,
 * что рисует `ScCard`: бевел включается параметром `bevel = true`.
 *
 * [ScBevelWidth] — ширина скоса (толщина грани), [ScBevelLightAlpha] и
 * [ScBevelDarkAlpha] — насколько светлая и тёмная грани видны: бевел — это
 * игра полутонов, по темной грани сила и регулируется.
 */
val ScBevelWidth: Dp = 3.dp
const val ScBevelLightAlpha: Float = 0.5f
const val ScBevelDarkAlpha: Float = 0.1f

/**
 * С какого места (доля стороны) тёмная грань начинает набирать силу.
 *
 * 0.5 — градиент идёт с середины к краю; если стык со светлой гранью всё ещё
 * виден — увеличь (0.6, 0.7): тень начнётся позже и плавнее.
 */
const val ScBevelGradientStart: Float = 0.45f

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
 * Выпуклый бевел (фаска) по контуру карточки: карточка кажется чуть
 * выдавленной из страницы, а не просто лежащей на ней плоским листом.
 *
 * Как рисуется: по внутреннему краю фигуры идёт тонкий светлый цвет — это
 * грань, на которую падает свет (сверху и слева), и тонкий тёмный — грань в тени
 * (снизу и справа). Оба цвета получены от фонового `outline` с прозрачностью:
 * светлая — белый с [ScBevelLightAlpha], тёмная — чёрный с [ScBevelDarkAlpha].
 * Цвета нейтральные, поэтому бевел работает на любой палитре и на любой
 * карточке (и на серой, и на белой).
 *
 * Рисуется через `drawBehind` и `Stroke` по `Outline` формы, поэтому
 * повторяет скруглённые углы карточки без ручной геометрии. Ставить **после**
 * `background`: тогда светлая грань рисуется поверх заливки, как и должна.
 *
 * Светлая обводка идёт по **всему** контуру, тёмная — только по нижней и
 * правой кромке. Граница между ними **не резкая**: тёмная гранить рисуется
 * градиентом, который в верхней половине (левой) прозрачен и только к низу
 * (праву) набирает [ScBevelDarkAlpha] — стыка «ступенькой» по середине нет.
 */
fun Modifier.scBevel(shape: Shape): Modifier = this.drawBehind {
    val outline = shape.createOutline(size, layoutDirection, this)
    val stroke = ScBevelWidth.toPx()
    // Светлая грань — по всему контуру (блик сверху и слева, чуть по краям).
    drawOutline(
        outline = outline,
        color = Color.White.copy(alpha = ScBevelLightAlpha),
        style = Stroke(width = stroke),
    )
    // Тёмная грань — градиентом: прозрачно в верхней/левой половине,
    // набирает силу к низу/праву. Так граница со светлой гранью размыта.
    drawOutline(
        outline = outline,
        brush = Brush.verticalGradient(
            colors = listOf(Color.Transparent, Color.Black.copy(alpha = ScBevelDarkAlpha)),
            startY = size.height * ScBevelGradientStart,
            endY = size.height,
        ),
        style = Stroke(width = stroke),
    )
    drawOutline(
        outline = outline,
        brush = Brush.horizontalGradient(
            colors = listOf(Color.Transparent, Color.Black.copy(alpha = ScBevelDarkAlpha)),
            startX = size.width * ScBevelGradientStart,
            endX = size.width,
        ),
        style = Stroke(width = stroke),
    )
}

/**
 * Окно поля ввода — белая «прорезанная» плашка с внутренней тенью.
 *
 * Одно определение на всё поле: и [com.sc.app.ui.components.ScTextField], и
 * поле описания в редакторе (у него свой `BasicTextField` ради `onTextLayout`).
 * Крутить вид полей — в одном месте: [ScDimens.InputFieldRadius],
 * [ScDimens.FieldInnerShadowRadius] и родня, [ScDimens.FieldInnerPaddingH]/V.
 *
 * Порядок в цепочке важен: сначала `background`, потом `innerShadow` —
 * `Modifier.innerShadow` рисует поверх всего, что уже нарисовано, поэтому
 * белое окно должно быть ПОД тенью (иначе она закрасится фоном).
 *
 * Верхние/нижние отступы по желанию переопределяются: у однострочных полей
 * (`ScTextField`) на высоту накладывается `heightIn`, у многострочного
 * описания — нет.
 */
fun Modifier.scFieldWindow(
    paddingH: Dp = ScDimens.FieldInnerPaddingH,
    paddingV: Dp = ScDimens.FieldInnerPaddingV,
): Modifier = this
    .background(
        color = ScInputBackground,
        shape = RoundedCornerShape(ScDimens.InputFieldRadius),
    )
    .innerShadow(
        shape = RoundedCornerShape(ScDimens.InputFieldRadius),
        block = {
            // Сверху-слева: свет как бы падает в отверстие.
            radius = ScDimens.FieldInnerShadowRadius.toPx()
            offset = Offset(
                x = ScDimens.FieldInnerShadowOffsetX.toPx(),
                y = ScDimens.FieldInnerShadowOffsetY.toPx(),
            )
            color = Color.Black
            alpha = ScDimens.FIELD_INNER_SHADOW_ALPHA
        },
    )
    .padding(horizontal = paddingH, vertical = paddingV)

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
 *  - нажатая поверхность теплеет — см. [ScPressedContainer].
 *
 * Рябь пробовали (тоже белую) и убрали: она рисуется *поверх* подписи и, пока
 * палец зажат, вымывает текст в серый. Заливка уже говорит «нажато».
 *
 * [ScRipple] — это null-конфигурация, задокументированный способ отключить
 * рябь для всего, что ниже [ScTheme].
 */

/**
 * Заливка поверхности, пока её нажимают (или пока она выбрана): молочный
 * кирпич [ScPressedPeach] — тёплый, но очень светлый, чтобы чёрный `onSurface`
 * на нём оставался читаемым. Выбранные чипы и кнопки-опции используют тот же
 * тон, поэтому «тёплое» всегда значит «это то, с чем сейчас работает пользователь».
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
 *
 * [bevel] — выпуклая фаска по контуру ([scBevel]). Включена по умолчанию
 * (у всех карточек приложения); выключить стоит там, где поверх карточки
 * лежит картинка на всю площадь (логотип на «Старте») — бевел обрежется ею.
 */
@Composable
fun ScCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color? = null,
    bevel: Boolean = true,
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
            // Бевел — ПОСЛЕ фона: светлая грань ложится поверх заливки.
            // По умолчанию включён — фаска у всех карточек приложения.
            .then(if (bevel) Modifier.scBevel(shape) else Modifier)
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
