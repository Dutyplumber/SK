package com.sc.app

import com.sc.app.ui.components.StampText
import com.sc.app.ui.components.stampText
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar

/**
 * Штамп подписи: подпись и год приложения под ней.
 *
 * Год берётся из системных часов в момент вызова, поэтому штамп сам следует
 * за календарём, когда год растёт, — эти случаи тест и проверяет.
 */
class StampTextTest {

    @Test
    fun stamp_has_signature_and_period() {
        val now = Calendar.getInstance().apply { set(Calendar.YEAR, 2026) }

        assertEquals("$StampText\n2025–2026", stampText(now))
    }

    @Test
    fun stamp_shows_single_year_when_it_is_the_first() {
        val now = Calendar.getInstance().apply { set(Calendar.YEAR, 2025) }

        assertEquals("$StampText\n2025–2025", stampText(now))
    }

    @Test
    fun stamp_does_not_go_back_before_the_first_year() {
        // Часы устройства убежали назад — период всё равно начинается с 2025.
        val now = Calendar.getInstance().apply { set(Calendar.YEAR, 1999) }

        assertEquals("$StampText\n2025–2025", stampText(now))
    }

    @Test
    fun stamp_follows_the_current_year() {
        val now = Calendar.getInstance().apply { set(Calendar.YEAR, 2031) }

        assertEquals("$StampText\n2025–2031", stampText(now))
    }
}
