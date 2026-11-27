package com.app.lexone.model

import com.google.gson.annotations.SerializedName

data class PaywallResponse(
    @SerializedName("status_code") val statusCode: Int? = null,
    @SerializedName("authorized") val authorized: Boolean? = null,
    @SerializedName("feature") val feature: String? = null,
    @SerializedName("message") val message: String? = null
)
