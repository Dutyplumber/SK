package com.sc.app.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import com.sc.app.ui.theme.ScDimens
import com.sc.app.ui.theme.ScKeyboardOptions
import com.sc.app.ui.theme.ScPlaceholder
import com.sc.app.ui.theme.scFieldWindow

/**
 * Поле ввода приложения — своё, на `BasicTextField` + `decorationBox`,
 * а не M3 `OutlinedTextField`.
 *
 * Зачем: у `OutlinedTextField` высота 56 dp зашита внутри (её `minHeight` не
 * переопределить) — жёсткий `Modifier.height` обрезал текст и сдвигал его.
 * Здесь высоту, паддинги и центрирование текста считаем сами: одно белое
 * окно со скруглением [ScDimens.InputFieldRadius], текст — по вертикальному
 * центру окна.
 *
 * Окно «прорезано» в поверхности: по его верхнему левому краю лежит
 * внутренняя тень — см. [scFieldWindow]. Поле читается как углубление
 * в карточке, а не как нарисованный сверху прямоугольник. Тень уходит внутрь
 * и потому не спорит с общей системой внешних теней приложения
 * (`ScElevationRaised`).
 *
 * Высота — [ScDimens.FieldHeight]; если [singleLine] = false, окно может
 * вырасти, вмещая перенос строки (до [maxLines]).
 *
 * [textStyle] — роль ввода (см. «Роли текста по экранам»), [placeholder] —
 * текст до ввода, цветом [placeholderColor] (по умолчанию [ScPlaceholder]),
 * стилем [placeholderStyle] (по умолчанию — как [textStyle]);
 * пока поле в фокусе, подсказка убирается (как у M3-поля).
 */
@Suppress("DEPRECATION")
@Composable
fun ScTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    textStyle: TextStyle = TextStyle.Default,
    singleLine: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    enabled: Boolean = true,
    height: Dp = ScDimens.FieldHeight,
    keyboardType: KeyboardType = KeyboardType.Text,
    contentDescription: String? = null,
    placeholderColor: Color = ScPlaceholder,
    // Стиль подсказки: по умолчанию — тот же, что у вводимого текста;
    // переопределяют, когда подсказка — другая текстовая роль.
    placeholderStyle: TextStyle? = null,
) {
    // Пока поле в фокусе, подсказка убирается: как у M3-поля — она не мешает
    // набирать и не путается с пустым значением.
    var focused by remember { mutableStateOf(false) }
    val showPlaceholder = value.isEmpty() && !focused && placeholder != null
    val effectiveStyle = textStyle.copy(color = MaterialTheme.colorScheme.onSurface)

    BasicTextField(
        // В поле всегда идёт НАСТОЯЩЕЕ значение. Подсказка рисуется в
        // decorationBox отдельным текстом, а не подсовывается в value
        // (раньше подсказка шла в value с readOnly = true — и при получении
        // фокуса он переключался на false в тот же кадр: для BasicTextField
        // это перезапуск состояния ввода, из-за которого клавиатура
        // «моргала» и набранный текст терялся).
        value = value,
        onValueChange = onValueChange,
        enabled = enabled,
        singleLine = singleLine,
        maxLines = maxLines,
        textStyle = effectiveStyle,
        keyboardOptions = ScKeyboardOptions.copy(keyboardType = keyboardType),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.onSurface),
        modifier = modifier
            .onFocusChanged { focused = it.isFocused }
            .semantics {
                if (contentDescription != null) this.contentDescription = contentDescription
            },
        decorationBox = { innerTextField ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    // Минимум — общая высота поля; многострочное само вырастет.
                    .heightIn(min = height)
                    // Белое окно с внутренней тенью — общий вид всех полей
                    // ввода приложения (см. [scFieldWindow]).
                    .scFieldWindow(),
                contentAlignment = Alignment.CenterStart,
            ) {
                // Подсказка — обычным `Text` поверх пустого поля; пока она
                // видна, поле в фокусе ещё не было, так что курсора под ней
                // быть не может.
                if (placeholder != null && showPlaceholder) {
                    Text(
                        text = placeholder,
                        style = (placeholderStyle ?: textStyle).copy(color = placeholderColor),
                    )
                }
                innerTextField()
            }
        },
    )
}
