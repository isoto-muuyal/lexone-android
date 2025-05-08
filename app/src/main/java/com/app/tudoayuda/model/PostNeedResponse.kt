package com.app.tudoayuda.model

import com.google.gson.annotations.SerializedName
import com.app.tudoayuda.utils.Constants
import java.io.Serializable

data class PostNeedResponse(
    @SerializedName("status_code")
    val statusCode: Int,
    @SerializedName("message")
    val message: String,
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
    @SerializedName("source_location")
    var location: String,
    @SerializedName("source_lat")
    var lat: Double?,
    @SerializedName("source_lon")
    var lng: Double?,
    @SerializedName("dest_location")
    var destLocation: String,
    @SerializedName("dest_lat")
    var destLat: Double?,
    @SerializedName("dest_lon")
    var destLng: Double?,
    @SerializedName("location_type")
    var locationType: String,
    @SerializedName("description")
    var description: String,
    @SerializedName("active_status")
    var activeStatus: Boolean,
    @SerializedName("due_status")
    var dueStatus: Boolean
) : Serializable