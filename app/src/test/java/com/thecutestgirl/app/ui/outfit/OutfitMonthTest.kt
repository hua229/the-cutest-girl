package com.thecutestgirl.app.ui.outfit

import com.thecutestgirl.app.data.OutfitRecord
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class OutfitMonthTest {
    private fun photo(id: String, date: String) = OutfitRecord(id, date, "$id.jpg")

    @Test fun oddDaysNeverShareARowAndNotificationLandsOnHeader() {
        val days = groupOutfitsByDay(
            listOf(
                photo("a", "2026-12-12"), photo("b", "2026-12-12"), photo("c", "2026-12-12"),
                photo("d", "2026-12-11"), photo("e", "2026-12-10")
            )
        )
        assertEquals(listOf(12, 11, 10), days.map { it.date.dayOfMonth })
        assertEquals(listOf(listOf("a", "b"), listOf("c")), days.first().rows.map { row -> row.map { it.id } })
        assertEquals(3, days.headerIndex(LocalDate.of(2026, 12, 11)))
        assertEquals(5, days.headerIndex(LocalDate.of(2026, 12, 10)))
        assertEquals(0, days.headerIndex(LocalDate.of(2026, 12, 9)))
    }

    @Test fun malformedDatesAreSkippedAndEmptyMonthsHaveNoSections() {
        assertEquals(emptyList<OutfitDay>(), groupOutfitsByDay(emptyList()))
        val days = groupOutfitsByDay(listOf(photo("x", "2024-02-30"), photo("y", "2024-02-29")))
        assertEquals(LocalDate.of(2024, 2, 29), days.single().date)
    }

    @Test fun newPhotosDefaultToTodayOrFirstOfSelectedMonth() {
        val today = LocalDate.of(2026, 12, 31)
        val month = YearMonth.from(today)
        assertEquals(today, month.defaultOutfitDate(today))
        assertEquals(LocalDate.of(2027, 1, 1), month.plusMonths(1).defaultOutfitDate(today))
        assertEquals(LocalDate.of(2026, 2, 1), YearMonth.of(2026, 2).defaultOutfitDate(today))
    }
}
