package com.app.tudoayuda.model

import com.google.gson.annotations.SerializedName
import com.app.tudoayuda.utils.Constants
import java.io.Serializable

data class MessageResponse(
    @SerializedName("status_code")
    val statusCode: Int,
    @SerializedName("message")
    val message: String,
    @SerializedName("messages")
    val messages: List<Messages>
) : Serializable {
    data class Messages(
        @SerializedName("service")
        val service: Service?,
        @SerializedName("user_id")
        val userId: String,
        @SerializedName("user_name")
        val userName: String,
        @SerializedName("user_image")
        val userImage: String,
        @SerializedName("receiver_id")
        val receiverId: String,
        @SerializedName("chat_id")
        val chatId: String,
        @SerializedName("message_id")
        val messageId: String,
        @SerializedName("date")
        val date: String,
        @SerializedName("message_type")
        var messageType: String,
        @SerializedName("message")
        val message: Message,
    ) : Serializable{
        override fun equals(other: Any?): Boolean {
            var result = false
            if (other == null || other.javaClass != javaClass) {
                result = false
            } else {
                val method: Messages = other as Messages
                if (this.messageId.equals(method.message)) {
                    result = true
                }
            }
            return result
        }

        override fun hashCode(): Int {
            var hash = 3
            hash = 7 * hash + this.messageId.hashCode()
            return hash
        }
    }

    data class Service(
        @SerializedName("booking_id")
        var bookingId: String,
        @SerializedName("booking_status")
        var bookingStatus: String,
        @SerializedName("total")
        var total: Double,
        @SerializedName("image")
        var userImage: String,
        @SerializedName(Constants.TAG_DESCRIPTION)
        var description: String,
    ) : Serializable {}

    data class Message(
        @SerializedName("message")
        var message: String,
        @SerializedName("description")
        var description: String?,
        @SerializedName("attachment")
        var attachment: String,
        @SerializedName("lat")
        var lat: String,
        @SerializedName("lon")
        var lon: String,
        @SerializedName("isActive")
        var isActive: Boolean,
        @SerializedName("booking_id")
        var bookingId: String,
        @SerializedName("quote_price")
        var quotePrice: String,
        @SerializedName("type")
        var type: String,
    ) : Serializable
}