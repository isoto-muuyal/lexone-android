package com.app.lexone.model

import com.google.gson.annotations.SerializedName

data class AppDefaultResponse(
    @SerializedName("status_code")
    val statusCode: Int,
    @SerializedName("authorized")
    val authorized: Boolean? = null,
    @SerializedName("feature")
    val feature: String? = null,
    @SerializedName("message")
    val message: String,
    @SerializedName("currency_symbol")
    val currencySymbol: String,
    @SerializedName("currency_code")
    val currencyCode: String,
    @SerializedName("user_terms")
    val userTerms: UserTerms?,
    @SerializedName("tasker_terms")
    val taskerTerms: TaskerTerms?,
    @SerializedName("cities")
    val cityList: List<String>,
    @SerializedName("tasker_verification_guide")
    val taskerVerification: String,
    @SerializedName("tasker_documents_limit")
    val taskerDocLimit: Int,
    @SerializedName("tasker_portfolio_limit")
    val taskerPortFolioLimit: Int,
    @SerializedName("site_commission")
    val siteCommission: Float,
    @SerializedName("site_tax")
    val siteTax: Float,
    @SerializedName("stripe_public_key")
    val stripePublicKey: String,
    @SerializedName("minimum_payment_price")
    val minimumPaymentPrice: Float,
    @SerializedName("app_update")
    val appUpdate: AppUpdate,
    @SerializedName("invite_link")
    val inviteLink: String,
    @SerializedName("instant_location")
    val instantLocation: Boolean,
    @SerializedName("max_ride_distance")
    val maxRideDistance: Double
) {

    data class UserTerms(
        @SerializedName("name")
        val name: String,
        @SerializedName("description")
        val description: String,
        @SerializedName("type")
        val type: String,
    )

    data class TaskerTerms(
        @SerializedName("name")
        val name: String,
        @SerializedName("description")
        val description: String,
        @SerializedName("type")
        val type: String,
    )

    data class AppUpdate(
        @SerializedName("status") val status: String,
        @SerializedName("android_force_update") val androidForceUpdate: Boolean,
        @SerializedName("android_version") val androidVersion: String
    )
}