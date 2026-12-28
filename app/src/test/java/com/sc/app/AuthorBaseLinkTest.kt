package com.sc.app

import com.sc.app.data.authorBaseUrlFromId
import com.sc.app.data.authorBaseUrlFromLink
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Ссылка, которую вставил человек, → URL для скачивания.
 *
 * Принимается **любая** ссылка: база — это CSV, лежать он может на любом
 * хостинге. Ссылку Google Диска переводим в прямую на скачивание (форма
 * `/file/d/<id>/view` отдаёт HTML-просмотрщик, а не файл), прочее — как есть.
 */
class AuthorBaseLinkTest {

    private val id = "1fkZzgNZq8jV23agUiZJeyyetanvBJ3vn"
    private val direct = "https://drive.google.com/uc?export=download&id=$id"

    @Test
    fun drive_view_link_becomes_direct_download() {
        // Такую даёт «Скопировать ссылку» в Диске.
        assertEquals(
            direct,
            authorBaseUrlFromLink("https://drive.google.com/file/d/$id/view?usp=drive_link"),
        )
    }

    @Test
    fun drive_short_d_path_becomes_direct_download() {
        assertEquals(direct, authorBaseUrlFromLink("https://drive.google.com/d/$id/view"))
    }

    @Test
    fun drive_open_link_becomes_direct_download() {
        assertEquals(direct, authorBaseUrlFromLink("https://drive.google.com/open?id=$id"))
    }

    @Test
    fun bare_id_becomes_direct_download() {
        assertEquals(direct, authorBaseUrlFromLink(id))
    }

    @Test
    fun direct_download_link_stays_as_is() {
        assertEquals(direct, authorBaseUrlFromLink(direct))
    }

    @Test
    fun any_other_url_is_accepted_as_is() {
        // Не Диск — берём как есть: база может лежать на любом хостинге.
        val url = "https://example.com/recipes/sc_base.csv"
        assertEquals(url, authorBaseUrlFromLink(url))
    }

    @Test
    fun trims_surrounding_whitespace() {
        assertEquals(
            direct,
            authorBaseUrlFromLink("  https://drive.google.com/file/d/$id/view  "),
        )
    }

    @Test
    fun empty_string_gives_null() {
        assertNull(authorBaseUrlFromLink(""))
        assertNull(authorBaseUrlFromLink("   "))
    }

    @Test
    fun url_from_id_round_trips_through_parser() {
        assertEquals(direct, authorBaseUrlFromId(id))
        assertEquals(direct, authorBaseUrlFromLink(authorBaseUrlFromId(id)))
    }
}
