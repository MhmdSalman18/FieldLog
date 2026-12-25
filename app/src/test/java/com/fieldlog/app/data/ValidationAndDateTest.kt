package com.fieldlog.app.data

import com.fieldlog.app.ui.state.dayWindow
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.TimeUnit

class ValidationAndDateTest {
    @Test fun blankShopAndUnknownOutcomeAreRejected() {
        assertNotNull(validateVisit("  \n", "Successful"))
        assertNotNull(validateVisit("Shop", "Unknown"))
        assertNull(validateVisit("  Shop  ", "Successful"))
    }

    @Test fun outcomesMatchRequiredOptions() {
        assertEquals(
            listOf("Successful", "Follow-up required", "Unsuccessful"),
            Outcomes.all,
        )
    }

    @Test fun dayBoundsRespectLocalCalendarAndSpringForwardDst() {
        val date = LocalDate.of(2025, 3, 9)
        val zone = ZoneId.of("America/New_York")
        val day = dayWindow(date, zone)
        assertEquals(TimeUnit.HOURS.toMillis(23), day.end - day.start)
        assertEquals(date.atStartOfDay(zone).toInstant().toEpochMilli(), day.start)
        assertEquals(date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli(), day.end)
    }

    @Test fun dayBoundsRespectFallBackDst() {
        val date = LocalDate.of(2025, 11, 2)
        val zone = ZoneId.of("America/New_York")
        val day = dayWindow(date, zone)
        assertEquals(TimeUnit.HOURS.toMillis(25), day.end - day.start)
    }
}
