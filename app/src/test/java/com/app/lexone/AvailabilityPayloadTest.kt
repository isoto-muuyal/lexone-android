package com.app.lexone

import com.app.lexone.model.AvailabilityWindow
import com.app.lexone.model.LawyerAvailability
import com.app.lexone.ui.home.tasker.EditAvailabilityActivity
import com.google.gson.Gson
import org.junit.Assert.*
import org.junit.Test

class AvailabilityPayloadTest {

    private val gson = Gson()
    private val timeRegex = Regex("^([0-1][0-9]|2[0-3]):[0-5][0-9]$")

    @Test
    fun test7DaysPayloadStructureAndEnabledFlags() {
        val windows = (0..6).map { day ->
            AvailabilityWindow(
                dayOfWeek = day,
                startTime = "09:00",
                endTime = "18:00",
                enabled = (day in 1..5) // Mon-Fri enabled, Sun/Sat disabled
            )
        }

        val availability = LawyerAvailability(
            taskerId = "tasker_123",
            timezone = "America/Chihuahua",
            slotDuration = 60,
            bufferMinutes = 15,
            minNoticeMinutes = 60,
            bookingWindowDays = 30,
            isDefault = false,
            weeklyWindows = windows
        )

        assertEquals(7, availability.weeklyWindows.size)

        // Verify day of week from 0 (Sunday) to 6 (Saturday)
        for (day in 0..6) {
            val window = availability.weeklyWindows.find { it.dayOfWeek == day }
            assertNotNull("Day $day must be present in payload", window)
            if (day in 1..5) {
                assertTrue("Work day $day should be enabled", window!!.enabled)
            } else {
                assertFalse("Weekend day $day should be disabled", window!!.enabled)
            }
        }
    }

    @Test
    fun testHHmmTimeFormatInPayload() {
        val windows = listOf(
            AvailabilityWindow(dayOfWeek = 1, startTime = "08:30", endTime = "17:15", enabled = true),
            AvailabilityWindow(dayOfWeek = 2, startTime = "09:00", endTime = "18:00", enabled = true)
        )

        windows.forEach { window ->
            assertTrue("Start time '${window.startTime}' must match HH:mm format", timeRegex.matches(window.startTime))
            assertTrue("End time '${window.endTime}' must match HH:mm format", timeRegex.matches(window.endTime))
        }
    }

    @Test
    fun testEndAfterStartValidation() {
        assertTrue(EditAvailabilityActivity.isEndTimeAfterStartTime("09:00", "17:00"))
        assertTrue(EditAvailabilityActivity.isEndTimeAfterStartTime("08:30", "09:00"))
        assertTrue(EditAvailabilityActivity.isEndTimeAfterStartTime("00:00", "23:59"))

        assertFalse(EditAvailabilityActivity.isEndTimeAfterStartTime("17:00", "09:00"))
        assertFalse(EditAvailabilityActivity.isEndTimeAfterStartTime("09:00", "09:00"))
        assertFalse(EditAvailabilityActivity.isEndTimeAfterStartTime("18:00", "17:59"))
    }

    @Test
    fun testLawyerAvailabilityGsonSerialization() {
        val windows = (0..6).map { day ->
            AvailabilityWindow(dayOfWeek = day, startTime = "09:00", endTime = "17:00", enabled = day != 0)
        }
        val availability = LawyerAvailability(
            taskerId = "tasker_456",
            timezone = "America/Mexico_City",
            slotDuration = 45,
            bufferMinutes = 15,
            minNoticeMinutes = 60,
            bookingWindowDays = 30,
            isDefault = false,
            weeklyWindows = windows
        )

        val json = gson.toJson(availability)
        assertTrue(json.contains("\"tasker_id\":\"tasker_456\""))
        assertTrue(json.contains("\"timezone\":\"America/Mexico_City\""))
        assertTrue(json.contains("\"slot_duration_minutes\":45"))
        assertTrue(json.contains("\"weekly_windows\":["))

        val deserialized = gson.fromJson(json, LawyerAvailability::class.java)
        assertNotNull(deserialized)
        assertEquals("tasker_456", deserialized.taskerId)
        assertEquals("America/Mexico_City", deserialized.timezone)
        assertEquals(45, deserialized.slotDuration)
        assertEquals(7, deserialized.weeklyWindows.size)
    }
}
