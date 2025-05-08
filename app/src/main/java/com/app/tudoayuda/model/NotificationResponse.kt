package com.app.tudoayuda.model

import com.google.gson.annotations.SerializedName
import com.app.tudoayuda.utils.Constants
import java.io.Serializable

data class NotificationResponse(
    @SerializedName("status_code")
    val statusCode: Int,
    @SerializedName("message")
    val message: String,
    @SerializedName("items")
    var items: List<Items>,
) : Serializable {
    data class Items(
        @SerializedName("user_id")
        val statusCode: String,
        @SerializedName("item_id")
        val itemId: String,
        @SerializedName("item_type")
        val itemType: String,
        @SerializedName("log_type")
        val logType: String,
        @SerializedName("name")
        val name: String,
        @SerializedName("user_image")
        val userImage: String,
        @SerializedName(Constants.TAG_BOOKING_ID)
        val bookingId: String,
        @SerializedName("booking_date")
        val bookingDate: String,
        @SerializedName("reference_id")
        val referenceId: String,
        @SerializedName("description")
        val description: String,
        @SerializedName("date")
        val date: String,
        @SerializedName("location")
        val location: String,
        @SerializedName("service_names")
        val serviceNames: List<String>,
    )  : Serializable
}