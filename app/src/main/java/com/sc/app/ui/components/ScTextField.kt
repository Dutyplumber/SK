package com.sc.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.sc.app.ui.theme.ScInputBackground
import com.sc.app.ui.theme.ScKeyboardOptions
import com.sc.app.ui.theme.ScPlaceholder

/**
 * Поле ввода приложения — своё, на `BasicTextField` + `decorationBox`,
 * а не M3 `OutlinedTextField`.
 *
 * Зачем: у `OutlinedTextField` высота 56 dp зашита внутри (её `minHeight` не
 * переопределить) — жёсткий `Modifier.height` обрезал текст и сдвигал его.
 * Здесь высоту, паддинги и центрирование текста считаем сами: одно белое
 * окно [ScInputBackground] со скруглением [ScDimens.InputFieldRadius], текст —
 * по вертикальному центру окна.
 *
 * Высота — [ScDimens.FieldHeight]; если [singleLine] = false, окно может
 * вырасти, вмещая перенос строки (до [maxLines]).
 *
 * [textStyle] — роль ввода (см. «Роли текста по экранам»), [placeholder] —
 * текст до ввода, цветом [placeholderColor] (по умолчанию `onSurfaceVariant`);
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
) {
    // Пока поле в фокусе, подсказка убирается: как у M3-поля — она не мешает
    // набирать и не путается с пустым значением.
    var focused by remember { mutableStateOf(false) }

    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        enabled = enabled,
        singleLine = singleLine,
        maxLines = maxLines,
        textStyle = textStyle.copy(color = MaterialTheme.colorScheme.onSurface),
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
                    .background(
                        color = ScInputBackground,
                        shape = RoundedCornerShape(ScDimens.InputFieldRadius),
                    )
                    .padding(
                        horizontal = ScDimens.FieldInnerPaddingH,
                        vertical = ScDimens.FieldInnerPaddingV,
                    ),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (value.isEmpty() && !focused && placeholder != null) {
                    Text(
                        text = placeholder,
                        style = textStyle,
                        color = placeholderColor,
                    )
                }
                innerTextField()
            }
        },
    )
}
