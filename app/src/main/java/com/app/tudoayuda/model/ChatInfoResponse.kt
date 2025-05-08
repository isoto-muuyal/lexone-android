package com.app.tudoayuda.model

import com.google.gson.annotations.SerializedName
import java.io.Serializable

data class ChatInfoResponse(
    @SerializedName("status_code")
    val statusCode: Int,
    @SerializedName("user_id")
    val userId: String,
    @SerializedName("chat_id")
    val chatId: String,
    @SerializedName("chat_type")
    val chatType: String,
    @SerializedName("name")
    val name: String,
    @SerializedName("user_image")
    val userImage: String,
    @SerializedName("date")
    val date: String,
    @SerializedName("location")
    val location: String,
    @SerializedName("booking_id")
    val bookingId: String,
    @SerializedName("booking_type")
    val bookingType: String,
    @SerializedName("unread_count")
    val unreadCount: String,
    @SerializedName("status")
    val status: String,
    @SerializedName("due_status")
    val dueStatus: String,
    @SerializedName("block")
    val block: Boolean,
    @SerializedName("blocked_by")
    val blockedBy: String,
    @SerializedName("report")
    val report: Boolean,
) : Serializable {}