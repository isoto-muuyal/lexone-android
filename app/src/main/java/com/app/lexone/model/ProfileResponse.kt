package com.app.lexone.model

import com.google.gson.annotations.SerializedName
import com.app.lexone.utils.Constants

data class ProfileResponse(
    @SerializedName("status_code")
    var statusCode: Int,
    @SerializedName("error_code")
    var errorCode: String? = null,
    @SerializedName("account_exists")
    var accountExists: Int,
    @SerializedName("user_id")
    var userId: String,
    @SerializedName("name")
    var name: String,
    @SerializedName("email")
    var email: String,
    @SerializedName("mobile")
    var mobile: String?,
    @SerializedName("user_image")
    var userImage: String?,
    @SerializedName("about")
    var about: String,
    @SerializedName("profile_verified")
    var profileVerified: Boolean,
    @SerializedName("payment_verified")
    var paymentVerified: Boolean,
    @SerializedName("access_token")
    var accessToken: String,
    @SerializedName("location")
    var location: String,
    @SerializedName("lat")
    var lat: String?,
    @SerializedName("lon")
    var lng: String?,
    @SerializedName("rating")
    var rating: Float,
    @SerializedName("message")
    var message: String,
    @SerializedName("type")
    var type: String,
    @SerializedName("stripe_public_key")
    var stripePublicKey: String,
    @SerializedName("stripe_private_key")
    var stripePrivateKey: String,
    @SerializedName("work_mode")
    var workMode: Boolean,
    @SerializedName(Constants.TAG_CHAT_NOTIFICATION)
    var chatNotification: Boolean,
    @SerializedName(Constants.TAG_BOOKING_NOTIFICATION)
    var bookingNotification: Boolean,
    @SerializedName(Constants.TAG_BOOKING_EMAIL)
    var bookingEmail: Boolean,
    @SerializedName(Constants.TAG_PAYMENT_EMAIL)
    var paymentEmail: Boolean,
    @SerializedName("password_less_login")
    var passwordlessLogin: Boolean,
    @SerializedName("new_account")
    var newAccount: Boolean,
    @SerializedName("stripe_url")
    var stripeUrl: String?,
    @SerializedName("plan")
    var plan: String?,
    @SerializedName("must_change_password")
    var mustChangePassword: Boolean = false,
) {
}
