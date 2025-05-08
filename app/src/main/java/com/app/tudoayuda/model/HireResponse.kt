package com.app.tudoayuda.model

import com.google.gson.annotations.SerializedName
import com.app.tudoayuda.api.ApiConstants
import com.app.tudoayuda.utils.Constants
import java.io.Serializable

data class HireResponse(
    @SerializedName(ApiConstants.TAG_STATUS_CODE)
    val statusCode: Int,
    @SerializedName(ApiConstants.TAG_MESSAGE)
    val message: String?,
    @SerializedName("items")
    val items: List<Items>,
) : Serializable {
    data class Items(
        @SerializedName(Constants.TAG_USER_ID)
        val userId: String,
        @SerializedName(Constants.TAG_NAME)
        val name: String,
        @SerializedName(Constants.TAG_USER_IMAGE)
        val userImage: String,
        @SerializedName(Constants.TAG_RATING)
        val rating: Double,
        @SerializedName("reviews")
        val noOfRating: Int,
        @SerializedName("completed_tasks")
        val completedTasks: Long,
        @SerializedName(Constants.TAG_PRICE)
        val price: Double
    ) : Serializable
}