package com.app.tudoayuda.model

import com.google.gson.annotations.SerializedName
import java.io.Serializable

data class BookingResponse(
    @SerializedName("status_code")
    val statusCode: Int,
    @SerializedName("message")
    val message: String,
    @SerializedName("availability")
    val availability: String,
    @SerializedName("booking_id")
    val bookingId: String,
    @SerializedName("chat_id")
    val chatId: String,
    @SerializedName("unavailable_services")
    val unavailableServices: ArrayList<String>,
) : Serializable