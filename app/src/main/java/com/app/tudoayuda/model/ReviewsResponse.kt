package com.app.tudoayuda.model

import com.google.gson.annotations.SerializedName

data class ReviewsResponse(
    @SerializedName("status_code")
    var statusCode: Int,
    @SerializedName("message")
    var message: String,
    @SerializedName("items")
    var reviews: List<Reviews>
) {
    data class Reviews(
        @SerializedName("user_id")
        var userId: String,
        @SerializedName("review_id")
        var reviewId: String,
        @SerializedName("name")
        var name: String,
        @SerializedName("user_image")
        var userImage: String,
        @SerializedName("description")
        var description: String,
        @SerializedName("date")
        var date: String,
        @SerializedName("rating")
        var rating: String,
        @SerializedName("location")
        var location: String,
        @SerializedName("reference_id")
        var referenceId: String,
        @SerializedName("booking_date")
        var bookingDate: String
    )
}