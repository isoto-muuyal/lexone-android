package com.app.lexone.api

import com.app.lexone.model.PaywallResponse
import com.google.gson.Gson
import okhttp3.Interceptor
import okhttp3.Response

class PaywallInterceptor(
    private val paywallHandler: PaywallHandler = PaywallHandler
) : Interceptor {

    private val gson = Gson()

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val response = chain.proceed(request)

        val headerAccess = response.header("X-Feature-Access")
        val isDeniedHeader = headerAccess?.equals("denied", ignoreCase = true) == true

        var paywallResp: PaywallResponse? = null
        try {
            val peekBody = response.peekBody(1024 * 1024)
            val bodyString = peekBody.string()
            if (bodyString.isNotBlank() && bodyString.trim().startsWith("{")) {
                paywallResp = gson.fromJson(bodyString, PaywallResponse::class.java)
            }
        } catch (_: Exception) {
            // Ignore non-JSON or parsing errors
        }

        val statusCode = paywallResp?.statusCode ?: response.code
        val authorized = paywallResp?.authorized
        val feature = paywallResp?.feature
        val message = paywallResp?.message

        val isAccountFrozenTriggered = (statusCode == 403)
        val isPaywallTriggered = !isAccountFrozenTriggered && ((statusCode == 402) || isDeniedHeader || (authorized == false))

        if (isPaywallTriggered || isAccountFrozenTriggered) {
            paywallHandler.handlePaywall(
                statusCode = statusCode,
                message = message,
                feature = feature,
                isDeniedHeader = isDeniedHeader
            )
        }

        return response
    }
}
