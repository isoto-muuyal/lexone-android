package com.app.lexone.ui.booking

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** lexone-web#52: available-slots needs plain "yyyy-MM-dd" days, not ISO timestamps. */
class SlotDayTest {
    @Test
    fun isoTimestampBecomesPlainDay() {
        assertEquals("2026-12-16", ProfessionalBookingActivity.slotDay("2026-12-16T00:00:00.000Z"))
    }

    @Test
    fun plainDayIsKept() {
        assertEquals("2026-12-16", ProfessionalBookingActivity.slotDay("2026-12-16"))
    }

    @Test
    fun garbageIsRejected() {
        assertNull(ProfessionalBookingActivity.slotDay(null))
        assertNull(ProfessionalBookingActivity.slotDay("16/12/2026"))
    }
}
