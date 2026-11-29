package com.app.lexone

import com.app.lexone.api.PaywallHandler
import com.app.lexone.api.PaywallInterceptor
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import java.util.concurrent.TimeUnit

class PaywallInterceptorTest {

    @Before
    fun setUp() {
        PaywallHandler.resetState()
    }

    @After
    fun tearDown() {
        PaywallHandler.resetState()
    }

    private fun createChain(
        request: Request,
        responseCode: Int = 200,
        responseBodyJson: String = "",
        headersMap: Map<String, String> = emptyMap()
    ): Interceptor.Chain {
        return object : Interceptor.Chain {
            override fun request(): Request = request

            override fun proceed(request: Request): Response {
                val builder = Response.Builder()
                    .request(request)
                    .protocol(Protocol.HTTP_1_1)
                    .code(responseCode)
                    .message("OK")
                    .body(responseBodyJson.toResponseBody("application/json".toMediaType()))

                headersMap.forEach { (name, value) ->
                    builder.addHeader(name, value)
                }

                return builder.build()
            }

            override fun connection() = null
            override fun call() = throw UnsupportedOperationException()
            override fun connectTimeoutMillis() = 0
            override fun withConnectTimeout(timeout: Int, unit: TimeUnit) = this
            override fun readTimeoutMillis() = 0
            override fun withReadTimeout(timeout: Int, unit: TimeUnit) = this
            override fun writeTimeoutMillis() = 0
            override fun withWriteTimeout(timeout: Int, unit: TimeUnit) = this
        }
    }

    @Test
    fun test402PaywallResponse_TriggersHandlerAndSetsFeature() {
        var triggeredStatusCode: Int? = null
        var triggeredMessage: String? = null
        var triggeredFeature: String? = null
        var triggeredIsDeniedHeader = false

        PaywallHandler.onPaywallTriggeredListener = { statusCode, message, feature, isDeniedHeader ->
            triggeredStatusCode = statusCode
            triggeredMessage = message
            triggeredFeature = feature
            triggeredIsDeniedHeader = isDeniedHeader
        }

        val json402 = """
            {
                "status_code": 402,
                "authorized": false,
                "feature": "documents.upload",
                "message": "Upgrade to Pro to upload unlimited documents."
            }
        """.trimIndent()

        val request = Request.Builder().url("https://lex-one.online/api/v1/cases/doc").build()
        val chain = createChain(request = request, responseCode = 200, responseBodyJson = json402)

        val interceptor = PaywallInterceptor(PaywallHandler)
        val response = interceptor.intercept(chain)

        assertNotNull(response)
        assertEquals(402, triggeredStatusCode)
        assertEquals("documents.upload", triggeredFeature)
        assertEquals("Upgrade to Pro to upload unlimited documents.", triggeredMessage)
        assertFalse(triggeredIsDeniedHeader)
        assertEquals("documents.upload", PaywallHandler.getDeniedFeature())
    }

    @Test
    fun testDeniedHeaderResponse_TriggersHandler() {
        var triggeredStatusCode: Int? = null
        var triggeredIsDeniedHeader = false

        PaywallHandler.onPaywallTriggeredListener = { statusCode, _, _, isDeniedHeader ->
            triggeredStatusCode = statusCode
            triggeredIsDeniedHeader = isDeniedHeader
        }

        val request = Request.Builder().url("https://lex-one.online/api/v1/cases").build()
        val chain = createChain(
            request = request,
            responseCode = 200,
            responseBodyJson = "{}",
            headersMap = mapOf("X-Feature-Access" to "denied")
        )

        val interceptor = PaywallInterceptor(PaywallHandler)
        val response = interceptor.intercept(chain)

        assertNotNull(response)
        assertTrue(triggeredIsDeniedHeader)
        assertEquals(200, triggeredStatusCode)
    }

    @Test
    fun testBare403Response_DoesNotTriggerPaywall() {
        var wasTriggered = false
        PaywallHandler.onPaywallTriggeredListener = { _, _, _, _ ->
            wasTriggered = true
        }

        val jsonBare403 = """
            {
                "status_code": 403,
                "authorized": true,
                "message": "You cannot delete this account"
            }
        """.trimIndent()

        val request = Request.Builder().url("https://lex-one.online/api/v1/user/account").build()
        val chain = createChain(request = request, responseCode = 200, responseBodyJson = jsonBare403)

        val interceptor = PaywallInterceptor(PaywallHandler)
        val response = interceptor.intercept(chain)

        assertNotNull(response)
        assertFalse("Bare 403 without paywall denial must NOT trigger paywall", wasTriggered)
        assertNull(PaywallHandler.getDeniedFeature())
    }

    @Test
    fun test403AccountFrozenWithPaywallDenial_TriggersAccountFrozenHandler() {
        var triggeredStatusCode: Int? = null
        var triggeredMessage: String? = null

        PaywallHandler.onPaywallTriggeredListener = { statusCode, message, _, _ ->
            triggeredStatusCode = statusCode
            triggeredMessage = message
        }

        val json403Frozen = """
            {
                "status_code": 403,
                "authorized": false,
                "message": "Your account is frozen or inactive."
            }
        """.trimIndent()

        val request = Request.Builder().url("https://lex-one.online/api/v1/user/profile").build()
        val chain = createChain(request = request, responseCode = 200, responseBodyJson = json403Frozen)

        val interceptor = PaywallInterceptor(PaywallHandler)
        val response = interceptor.intercept(chain)

        assertNotNull(response)
        assertEquals(403, triggeredStatusCode)
        assertEquals("Your account is frozen or inactive.", triggeredMessage)
    }

    @Test
    fun testNormalAuthorizedResponse_DoesNotTriggerHandler() {
        var wasTriggered = false
        PaywallHandler.onPaywallTriggeredListener = { _, _, _, _ ->
            wasTriggered = true
        }

        val json200 = """
            {
                "status_code": 200,
                "authorized": true
            }
        """.trimIndent()

        val request = Request.Builder().url("https://lex-one.online/api/v1/cases").build()
        val chain = createChain(
            request = request,
            responseCode = 200,
            responseBodyJson = json200,
            headersMap = mapOf("X-Feature-Access" to "allowed")
        )

        val interceptor = PaywallInterceptor(PaywallHandler)
        val response = interceptor.intercept(chain)

        assertNotNull(response)
        assertFalse(wasTriggered)
        assertNull(PaywallHandler.getDeniedFeature())
    }
}
