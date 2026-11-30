package com.app.lexone

import com.app.lexone.model.SubscriptionMeResponse
import com.app.lexone.utils.AppUtils
import com.google.gson.Gson
import org.junit.Assert.*
import org.junit.Test

class LawyerWordingAndSubscriptionTest {

    private val gson = Gson()

    @Test
    fun testLawyerWording_ReplacesTaskerWithLawyer() {
        assertEquals("Lawyer profile approved", AppUtils.lawyerWording("Tasker profile approved"))
        assertEquals("Contact your lawyer", AppUtils.lawyerWording("Contact your tasker"))
        assertEquals("Lawyers near you", AppUtils.lawyerWording("Taskers near you"))
        assertEquals("lawyer account deleted", AppUtils.lawyerWording("tasker account deleted"))
        assertEquals("No lawyers or lawyers modified", AppUtils.lawyerWording("No taskers or taskers modified"))
        assertEquals("", AppUtils.lawyerWording(""))
        assertEquals("", AppUtils.lawyerWording(null))
    }

    @Test
    fun testSubscriptionStatusMapping_ActiveAndCanceled() {
        val jsonActive = """
            {
                "status_code": 200,
                "subscription": {
                    "plan": "pro",
                    "status": "active",
                    "current_period_end": "2026-12-31T23:59:59Z",
                    "cancel_at_period_end": true
                },
                "authorized": true
            }
        """.trimIndent()

        val response = gson.fromJson(jsonActive, SubscriptionMeResponse::class.java)

        assertNotNull(response)
        assertEquals(200, response.statusCode)
        assertNotNull(response.subscription)
        assertEquals("pro", response.subscription?.plan)
        assertEquals("active", response.subscription?.status)
        assertEquals("2026-12-31", response.subscription?.currentPeriodEnd?.substring(0, 10))
        assertEquals(true, response.subscription?.cancelAtPeriodEnd)

        val jsonNullSub = """
            {
                "status_code": 200,
                "subscription": null,
                "authorized": true
            }
        """.trimIndent()

        val nullResponse = gson.fromJson(jsonNullSub, SubscriptionMeResponse::class.java)
        assertNotNull(nullResponse)
        assertNull(nullResponse.subscription)
    }
}
