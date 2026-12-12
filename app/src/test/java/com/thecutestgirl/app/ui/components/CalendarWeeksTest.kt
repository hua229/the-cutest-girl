package com.thecutestgirl.app.ui.components

import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CalendarWeeksTest {
    @Test fun februaryStartingMondayFitsFourRows() {
        val weeks = calendarWeeks(YearMonth.of(2021, 2))
        assertEquals(4, weeks.size)
        assertEquals(1, weeks.first().first()?.dayOfMonth)
        assertEquals(28, weeks.last().last()?.dayOfMonth)
    }

    @Test fun leapDayIsInThursdayColumn() {
        val weeks = calendarWeeks(YearMonth.of(2024, 2))
        assertEquals(5, weeks.size)
        assertNull(weeks.first()[2])
        assertEquals(29, weeks.last()[3]?.dayOfMonth)
        assertNull(weeks.last()[4])
    }

    @Test fun sixWeekMonthDoesNotLeakAdjacentDates() {
        val month = YearMonth.of(2026, 11)
        val weeks = calendarWeeks(month)
        assertEquals(6, weeks.size)
        assertEquals(1, weeks.first().last()?.dayOfMonth)
        assertEquals(30, weeks.last().first()?.dayOfMonth)
        assertEquals((1..30).map(month::atDay), weeks.flatten().filterNotNull())
    }
}
