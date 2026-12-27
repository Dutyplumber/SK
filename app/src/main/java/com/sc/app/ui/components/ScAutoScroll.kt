package com.sc.app.ui.components

import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Держит курсор многострочного поля в зоне видимости: при постановке курсора,
 * при наборе текста и при появлении клавиатуры.
 *
 * Изнутри Compose делает это сам (`CoreTextField.bringSelectionEndIntoView`),
 * но его запрос адресован прямоугольнику курсора и поднимается по дереву
 * только до ближайшего скролл-контейнера (`verticalScroll`). А тот берёт
 * **самый большой** запрос, который помещается в вьюпорт — у нас это
 * прямоугольник всей карточки описания, а не курсора. Поэтому поле «пропадает»
 * за краем, когда курсор внутри длинного текста.
 *
 * Здесь: пока прямоугольник курсора не в кадре — просим скролл-контейнер
 * показать именно его через [BringIntoViewRequester] с нашим отступом.
 *
 * [layout] — `TextLayoutResult` поля (получаем из `onTextLayout`), [selection] —
 * позиция курсора. [correction] — отступ вокруг курсора (запас под строку и
 * панель), [bottomInset] — сколько снизу закрывает клавиатура.
 *
 * [focused] — особенно важно: пока поле **не** в фокусе, оно не должно крутить
 * экран к себе. Без этого, когда фокус уходит в другое поле, клавиатура
 * меняет [bottomInset] → эффект перезапускается → просит показать курсор
 * описания, хотя пользователь уже в другом поле.
 */
@Composable
fun Modifier.scBringCursorIntoView(
    layout: TextLayoutResult?,
    selection: TextRange,
    correction: Float = ScCursorGap,
    bottomInset: Float = 0f,
    focused: Boolean = true,
): Modifier {
    val requester = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(layout, selection, bottomInset, focused) {
        val layoutResult = layout ?: return@LaunchedEffect
        // Поле не в фокусе — не трогаем скролл: экран крутит то поле, где
        // пользователь реально набирает.
        if (!focused) return@LaunchedEffect
        // Даём компоновке устояться: курсор и клавиатура меняются по кадрам.
        delay(ScCursorSettleMillis)

        val cursorOffset = selection.max.coerceIn(0, layoutResult.layoutInput.text.length)
        val cursor = layoutResult.getCursorRect(cursorOffset)
        // Прямоугольник курсора в координатах поля; отступ снизу — на строку
        // и на клавиатуру, чтобы курсор не встал впритык к краю.
        val rect = Rect(
            left = cursor.left,
            top = (cursor.top - correction).coerceAtLeast(0f),
            right = cursor.right,
            bottom = cursor.bottom + correction + bottomInset,
        )
        // Скролл-контейнер сам решит, куда ехать.
        scope.launch { requester.bringIntoView(rect) }
    }

    return this.bringIntoViewRequester(requester)
}

/**
 * Показывает поле, когда в него встаёт фокус: однострочные поля
 * (`OutlinedTextField`) своего автодоскролла к курсору не имеют — когда
 * поле с краю экрана получает фокус, клавиатура его закрывает.
 *
 * Работает через тот же [BringIntoViewRequester], что и
 * [scBringCursorIntoView]: скролл-контейнер (`verticalScroll`) сам решит, куда
 * ехать, чтобы прямоугольник поля попал в кадр.
 */
@Composable
fun Modifier.scBringIntoViewOnFocus(): Modifier {
    val requester = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()

    return this
        .onFocusChanged { state ->
            if (state.isFocused) scope.launch { requester.bringIntoView() }
        }
        .bringIntoViewRequester(requester)
}

/** Запас вокруг курсора: строка подписи + немного воздуха. */
private const val ScCursorGap = 24f

/** Пауза перед просьбой: даёт клавиатуре и полю улечься. */
private const val ScCursorSettleMillis = 80L

/**
 * Снимает фокус с поля, когда клавиатура ушла (смахнули, нажали «назад»):
 * иначе поле остаётся сфокусированным, само тянет к себе прокрутку при каждом
 * перестроении — и экран «не возвращается» вверх вручную.
 *
 * Срабатывает только в момент закрытия клавиатуры: при старте экрана
 * `imeVisible` = false, и лишний раз фокус не трогаем (снимать всё равно
 * нечего).
 *
 * **Ждём и переспрашиваем.** При переходе с поля на поле (тап по другому
 * полю) клавиатура на кадр «мигает»: `true → false → true`. Без задержки
 * эффект ловил бы этот провал и снимал фокус с поля, куда пользователь как
 * раз перешёл — клавиатура возвращалась, а фокус нет, и приходилось тапать
 * второй раз. Поэтому сначала ждём [IME_HIDE_SETTLE_MILLIS], и только если
 * клавиатура так и не вернулась — снимаем фокус.
 */
@Composable
fun ImplicitBlurOnImeHide(
    imeVisible: Boolean,
    onBlur: () -> Unit,
) {
    // Только переход «была → нет», а не изначальное false.
    var wasVisible by remember { mutableStateOf(false) }
    // Свежее значение для чтения после задержки: к тому моменту
    // `imeVisible` в замыкании LaunchedEffect — уже прошлое.
    val imeNow by rememberUpdatedState(imeVisible)
    LaunchedEffect(imeVisible) {
        if (wasVisible && !imeVisible) {
            delay(IME_HIDE_SETTLE_MILLIS)
            // Клавиатура вернулась (переход между полями) — фокус не трогаем:
            // он нужен тому полю, куда пользователь только что перешёл.
            if (!imeNow) onBlur()
        }
        wasVisible = imeVisible
    }
}

/** Сколько ждём, прежде чем считать уход клавиатуры настоящим. */
private const val IME_HIDE_SETTLE_MILLIS = 120L

/**
 * Показывать ли клавиатуру (IME visible) и на сколько она поднята.
 *
 * Читаем через [androidx.compose.foundation.layout.WindowInsets] в Compose
 * (`WindowInsets.isImeVisible`), а не через `ViewCompat.setOnApplyWindowInsetsListener`:
 * тот подменяет listener у ComposeView и ломает собственные инсеты Compose —
 * из-за этого содержимое экрана съезжало под шапку.
 */
@Composable
fun rememberImeVisible(): Boolean {
    return WindowInsets.isImeVisible
}

/**
 * На сколько снизу окно закрыто клавиатурой, в пикселях.
 */
@Composable
fun rememberImeBottomPx(): Float {
    val density = LocalDensity.current
    return WindowInsets.ime.getBottom(density).toFloat()
}
