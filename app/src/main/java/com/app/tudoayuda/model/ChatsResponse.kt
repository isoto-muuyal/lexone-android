package com.app.tudoayuda.model

import com.google.gson.annotations.SerializedName
import com.app.tudoayuda.utils.Constants
import java.io.Serializable

data class ChatsResponse(
    @SerializedName("status_code")
    val statusCode: Int,
    @SerializedName("message")
    val message: String,
    @SerializedName("chats")
    var chats: MutableList<Chats>
) : Serializable {

    data class Chats(
        @SerializedName("user_id")
        val userId: String,
        @SerializedName("chat_id")
        val chatId: String,
        @SerializedName("chat_type")
        val chatType: String,
        @SerializedName(Constants.TAG_BOOKING_ID)
        val bookingId: String,
        @SerializedName("booking_status")
        val bookingStatus: String,
        @SerializedName("reference_id")
        val referenceId: String,
        @SerializedName("name")
        val name: String,
        @SerializedName("user_image")
        val userImage: String,
        @SerializedName("date")
        val date: String,
        @SerializedName("booking_date")
        val bookingDate: String,
        @SerializedName("location")
        val location: String,
        @SerializedName("unread_count")
        val unreadCount: String,
        @SerializedName("status")
        val status: String,
        @SerializedName("booking_type")
        val bookingType: String,
        @SerializedName("block")
        val block: Boolean,
        @SerializedName("blocked_by")
        val blockedBy: String,
        @SerializedName("report")
        val report: Boolean,
        @SerializedName("service")
        val service: Service,
        @SerializedName("message")
        val message: Message,
    ) : Serializable {
        data class Service(
            @SerializedName(Constants.TAG_BOOKING_ID)
            val bookingId: String,
            @SerializedName("booking_status")
            val bookingStatus: String,
            @SerializedName("image")
            val image: String,
            @SerializedName(Constants.TAG_DESCRIPTION)
            val description: String,
            @SerializedName(Constants.TAG_TOTAL)
            val total: Double
        ) : Serializable

        data class Message(
            @SerializedName("message")
            val message: String,
            @SerializedName("type")
            val type: String,
            @SerializedName("attachment")
            val attachment: String,
            @SerializedName("lat")
            val lat: String,
            @SerializedName("lon")
            val lon: String,
            @SerializedName("booking_id")
            val bookingId: String,
            @SerializedName("quote_price")
            val quotePrice: String,
        ) : Serializable
    }
}