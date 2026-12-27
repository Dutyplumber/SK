package com.sc.app.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.sc.app.ui.theme.ScStampInk
import com.sc.app.ui.theme.ScText
import java.util.Calendar

/**
 * Штамп авторской подписи «ANVstudio.SmallyCook» — одна и та же надпись внизу
 * стартовой карточки и в подвале шторки меню.
 *
 * Отдельным компонентом, а не строкой `Text` в двух местах, по трём причинам.
 *
 * 1. **Начертание.** Надпись набрана латиницей, а у вариативного Wix Madefor
 *    Display латинские глифы легче и уже кириллических. Штамп поэтому набирается
 *    [StampWeight] (обычное, не жирное) — подпись не должна спорить с
 *    содержимым экрана.
 * 2. **Тон.** Цвет у штампа свой — [ScStampInk], много светлее остальных
 *    подписей: надпись должна быть едва заметна, как выдавленный штамп
 *    на карточке, а не строка текста.
 * 3. **Межстрочный интервал.** У `caption` множитель 1.4: под глифами остаётся
 *    ~3 dp пустого шага, который выглядит куда большим отступом, чем говорит
 *    токен. Штамп сжимает интервал до размера шрифта — строка занимает ровно
 *    столько, сколько видно.
 *
 * Ширина — во всю доступную, текст по центру.
 *
 * По умолчанию [text] — две строки: подпись и год приложения под ней
 * (см. [stampText]). Год берётся из системных часов при входе в экран, поэтому,
 * когда наступит новый, штамп сам покажет его — пересобирать приложение не надо.
 */
@Composable
fun ScStamp(
    modifier: Modifier = Modifier,
    text: String = stampText(),
) {
    val caption = ScText.caption
    Text(
        text = text,
        style = caption.copy(
            fontWeight = StampWeight,
            lineHeight = caption.fontSize,
        ),
        color = ScStampInk,
        textAlign = TextAlign.Center,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.fillMaxWidth(),
    )
}

/**
 * Сама надпись штампа. Константа, чтобы старт, меню и любой будущий экран
 * показывали одну и ту же строку, а не три её копии.
 */
const val StampText: String = "ANVstudio.SmallyCook"

/**
 * Год, с которого приложение живёт.
 *
 * Первый штамп — [StampText], второй — «с этого года» по текущий: «2025–2026».
 * Год берётся из системных часов в момент вызова, а не зашит в ресурс: файл
 * `strings.xml` не умеет смотреть на календарь, и год в нём пришлось бы
 * править вручную каждый январь.
 */
private const val StampSinceYear: Int = 2025

/**
 * Две строки штампа: подпись и год.
 *
 * Второй год — текущий по системным часам ([Calendar]). Год не может быть
 * раньше [StampSinceYear] — если часы устройства убежали назад, период всё
 * равно читается как «2025–2025», а не «2025–1999».
 */
fun stampText(now: Calendar = Calendar.getInstance()): String {
    val year = maxOf(now.get(Calendar.YEAR), StampSinceYear)
    return "$StampText\n$StampSinceYear–$year"
}

/**
 * Начертание штампа — обычное. Жирная подпись в углу карточки спорила
 * с содержимым экрана: штамп должен быть виден, только если его искать.
 */
private val StampWeight: FontWeight = FontWeight.Normal
