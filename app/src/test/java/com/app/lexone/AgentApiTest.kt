package com.app.lexone

import com.app.lexone.model.AgentChatMessage
import com.app.lexone.model.AgentRequest
import com.app.lexone.model.AgentResponse
import com.google.gson.Gson
import org.junit.Assert.*
import org.junit.Test

class AgentApiTest {

    private val gson = Gson()

    @Test
    fun testAgentRequestSerialization() {
        val history = listOf(
            AgentChatMessage(role = "user", text = "I need a divorce lawyer"),
            AgentChatMessage(role = "model", text = "I can help with that.")
        )
        val request = AgentRequest(
            message = "Show me lawyers in Chihuahua",
            history = history,
            location = "Chihuahua, Mexico"
        )

        val json = gson.toJson(request)
        assertTrue(json.contains("\"message\":\"Show me lawyers in Chihuahua\""))
        assertTrue(json.contains("\"role\":\"user\""))
        assertTrue(json.contains("\"role\":\"model\""))
        assertTrue(json.contains("\"location\":\"Chihuahua, Mexico\""))
    }

    @Test
    fun testAgentResponseDeserialization_ResultsType() {
        val jsonResponse = """
            {
                "status_code": 200,
                "type": "results",
                "reply": "Here are 2 lawyers that match your request:",
                "authorized": true,
                "lawyers": [
                    {
                        "user_id": "lawyer_101",
                        "name": "Lic. Maria Garcia",
                        "about": "Family Law Specialist",
                        "rating": "4.9",
                        "location": "Chihuahua, Chih.",
                        "user_image": "https://lex-one.online/uploads/lawyer_101.jpg",
                        "plan": "pro"
                    },
                    {
                        "user_id": "lawyer_102",
                        "name": "Lic. Carlos Rodriguez",
                        "about": "Civil Litigation",
                        "rating": "4.7",
                        "location": "Juarez, Chih.",
                        "user_image": "https://lex-one.online/uploads/lawyer_102.jpg",
                        "plan": "basic"
                    }
                ]
            }
        """.trimIndent()

        val response = gson.fromJson(jsonResponse, AgentResponse::class.java)

        assertNotNull(response)
        assertEquals(200, response.statusCode)
        assertEquals("results", response.type)
        assertEquals("Here are 2 lawyers that match your request:", response.reply)
        assertEquals(true, response.authorized)
        assertNotNull(response.lawyers)
        assertEquals(2, response.lawyers!!.size)

        val lawyer1 = response.lawyers!![0]
        assertEquals("lawyer_101", lawyer1.userId)
        assertEquals("Lic. Maria Garcia", lawyer1.name)
        assertEquals("Family Law Specialist", lawyer1.about)
        assertEquals("4.9", lawyer1.rating)
        assertEquals("Chihuahua, Chih.", lawyer1.location)
    }

    @Test
    fun testAgentResponseDeserialization_TextType() {
        val jsonResponse = """
            {
                "status_code": 200,
                "type": "text",
                "reply": "Could you please clarify what city you are looking for?",
                "authorized": true
            }
        """.trimIndent()

        val response = gson.fromJson(jsonResponse, AgentResponse::class.java)

        assertNotNull(response)
        assertEquals(200, response.statusCode)
        assertEquals("text", response.type)
        assertEquals("Could you please clarify what city you are looking for?", response.reply)
        assertNull(response.lawyers)
    }
}
