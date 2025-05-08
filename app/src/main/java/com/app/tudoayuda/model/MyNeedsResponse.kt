package com.app.tudoayuda.model

import com.google.gson.annotations.SerializedName
import com.app.tudoayuda.utils.Constants
import java.io.Serializable

data class MyNeedsResponse(
    @SerializedName("status_code")
    val statusCode: Int,
    @SerializedName("message")
    val message: String,
    @SerializedName("items")
    val needsList: List<PostNeedResponse>
) : Serializable {
    data class Needs(
        @SerializedName(Constants.TAG_ITEM_ID)
        val itemId: String,
        @SerializedName(Constants.TAG_USER_ID)
        val userId: String,
        @SerializedName(Constants.TAG_PARENT_CATEGORY_ID)
        val categoryId: String,
        @SerializedName(Constants.TAG_PARENT_CATEGORY_NAME)
        val categoryName: String,
        @SerializedName(Constants.TAG_PARENT_CATEGORY_IMAGE)
        val categoryImage: String,
        @SerializedName(Constants.TAG_SUBCATEGORY_ID)
        val subCategoryId: String,
        @SerializedName(Constants.TAG_SUBCATEGORY_NAME)
        val subCategoryName: String,
        @SerializedName(Constants.TAG_SERVICE_ID)
        val serviceId: String,
        @SerializedName(Constants.TAG_SERVICE_NAME)
        val serviceName: String,
        @SerializedName(Constants.TAG_SERVICE_IMAGE)
        val serviceImage: String,
        @SerializedName("name")
        var name: String,
        @SerializedName("booking_price")
        var bookingPrice: String,
        @SerializedName("date")
        var date: String,
        @SerializedName("location")
        var location: String,
        @SerializedName("description")
        var description: String,
        @SerializedName("active_status")
        var activeStatus: String,
        @SerializedName("due_status")
        var dueStatus: String
        ) : Serializable
}