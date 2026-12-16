package io.github.wetwicky.gardeno.core

import java.time.LocalDate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SeasonPreviewTest {
    @Test
    fun previewSurvivesReopeningButResetsWhenTheCurrentYearChanges() {
        var today = LocalDate.of(2026, 12, 31)
        val preview = SeasonPreview(Clock { today })

        assertEquals(2026, preview.season)
        preview.next()
        preview.refresh()
        assertEquals(2027, preview.season)
        assertTrue(preview.isNext)

        today = LocalDate.of(2027, 1, 1)
        preview.refresh()
        assertEquals(2027, preview.season)
        assertFalse(preview.isNext)

        preview.next()
        assertEquals(2028, preview.season)
        preview.current()
        assertEquals(2027, preview.season)
    }
}
