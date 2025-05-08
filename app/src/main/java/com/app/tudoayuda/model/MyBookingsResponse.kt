package com.app.tudoayuda.model

import com.google.gson.annotations.SerializedName
import java.io.Serializable

data class MyBookingsResponse(
    @SerializedName("status_code")
    val statusCode: Int,
    @SerializedName("message")
    val message: String,
    @SerializedName("items")
    val bookingList: List<BookingList>,
) : Serializable {
    data class BookingList(
        @SerializedName("item_id")
        val itemId: String,
        @SerializedName("item_name")
        val itemName: String,
        @SerializedName("description")
        val itemDescription: String,
        @SerializedName("item_image")
        val itemImage: String,
        @SerializedName("date")
        val date: String,
        @SerializedName("otp")
        val otp: String,
        @SerializedName("status")
        val status: String,
        @SerializedName("location")
        val location: String,
        @SerializedName("price")
        val price: String,
        @SerializedName("reference_id")
        val referenceId: String
    ) : Serializable
}