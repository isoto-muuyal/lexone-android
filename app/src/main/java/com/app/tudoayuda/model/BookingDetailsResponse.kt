package com.app.tudoayuda.model

import com.google.gson.annotations.SerializedName
import com.app.tudoayuda.utils.Constants
import java.io.Serializable

data class BookingDetailsResponse(
    @SerializedName("status_code")
    val statusCode: Int,
    @SerializedName("message")
    val message: String,
    @SerializedName("chat_id")
    val chatId: String,
    @SerializedName("settlement")
    val settlement: String,
    @SerializedName(Constants.TAG_PARENT_CATEGORY_ID)
    val categoryId: String,
    @SerializedName(Constants.TAG_PARENT_CATEGORY_NAME)
    val categoryName: String,
    @SerializedName(Constants.TAG_PARENT_CATEGORY_IMAGE)
    val categoryImage: String,
    @SerializedName(Constants.TAG_PARENT_CATEGORY_TYPE)
    val categoryType: String,
    @SerializedName(Constants.TAG_SUBCATEGORY_ID)
    val subCategoryId: String,
    @SerializedName(Constants.TAG_SUBCATEGORY_NAME)
    val subCategoryName: String,
    @SerializedName(Constants.TAG_SUBCATEGORY_IMAGE)
    val subCategoryImage: String,
    @SerializedName(Constants.TAG_DATE)
    val date: String,
    @SerializedName("location_type")
    val locationType: String,
    @SerializedName("source_location")
    val sourceLocation: String,
    @SerializedName("source_lat")
    val sourceLat: String,
    @SerializedName("source_lon")
    val sourceLng: String,
    @SerializedName("dest_location")
    val destLocation: String,
    @SerializedName("dest_lat")
    val destLat: String,
    @SerializedName("dest_lon")
    val destLng: String,
    @SerializedName(Constants.TAG_OTP)
    val otp: String,
    @SerializedName("services")
    val serviceList: List<ServiceResponse.Service>,
    @SerializedName(Constants.TAG_DESCRIPTION)
    val description: String,
    @SerializedName("commission")
    val commission: Double,
    @SerializedName("tax")
    val tax: Double,
    @SerializedName("price")
    val price: Double,
    @SerializedName("total")
    val total: Double,
    @SerializedName("payment_id")
    val paymentId: String,
    @SerializedName("booking_status")
    var bookingStatus: String,
    @SerializedName("reference_id")
    var referenceId: String,
    @SerializedName("booking_type")
    var bookingType: String,
    @SerializedName("paid")
    val paid: Boolean,
    @SerializedName("tasker")
    val tasker: Tasker,
    @SerializedName("user")
    val user: User,
    @SerializedName("review")
    val review: Review,
    @SerializedName("reward")
    val reward: Reward,
) : Serializable {
    data class Tasker(
        @SerializedName("id")
        val userId: String,
        @SerializedName(Constants.TAG_NAME)
        val name: String,
        @SerializedName("image")
        val userImage: String,
        @SerializedName("phone")
        val phone: String,
        @SerializedName(Constants.TAG_RATING)
        val rating: Float,
        @SerializedName("reviews")
        val reviews: Int,
        @SerializedName("completed_tasks")
        val completedTasks: Long
    ) : Serializable

    data class User(
        @SerializedName("id")
        val userId: String,
        @SerializedName(Constants.TAG_NAME)
        val name: String,
        @SerializedName("image")
        val userImage: String,
        @SerializedName("phone")
        val phone: String
    ) : Serializable

    data class Review(
        @SerializedName("status")
        val status: Boolean,
        @SerializedName("review_id")
        val reviewId: String,
        @SerializedName("review_description")
        val description: String,
        @SerializedName(Constants.TAG_RATING)
        val rating: Float,
    ) : Serializable

    data class Reward(
        @SerializedName("status")
        val status: Boolean,
        @SerializedName("amount")
        val amount: Double,
    ) : Serializable

}