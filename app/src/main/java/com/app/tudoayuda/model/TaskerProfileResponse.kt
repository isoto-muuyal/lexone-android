package com.app.tudoayuda.model

import com.google.gson.annotations.SerializedName
import java.io.Serializable

data class TaskerProfileResponse(
    @SerializedName("status_code")
    var statusCode: Int,
    @SerializedName("message")
    var message: String,
    @SerializedName("account_exists")
    var accountExists: Int,
    @SerializedName("user_id")
    var userId: String,
    @SerializedName("name")
    var name: String,
    @SerializedName("email")
    var email: String,
    @SerializedName("mobile")
    var mobile: String,
    @SerializedName("user_image")
    var userImage: String,
    @SerializedName("about")
    var about: String,
    @SerializedName("location")
    var location: String,
    @SerializedName("rating")
    var rating: Float,
    @SerializedName("reviews")
    var reviews: Long,
    @SerializedName("completed_jobs")
    var completedJobs: Long,
    @SerializedName("recent_reviews")
    var recentReviews: List<ReviewsResponse.Reviews>,
    /*Tasker profile Api*/
    @SerializedName("portfolio")
    var portfolio: List<Portfolio>,
    /*Media Api*/
    @SerializedName("items")
    var items: List<Portfolio>
) : Serializable {
    data class Portfolio(
        @SerializedName("item_id")
        var itemId: String,
        @SerializedName("item_name")
        var itemName: String,
        @SerializedName("item_url")
        var itemUrl: String
    ) : Serializable
}