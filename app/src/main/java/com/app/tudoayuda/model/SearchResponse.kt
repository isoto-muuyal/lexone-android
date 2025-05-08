package com.app.tudoayuda.model

import com.google.gson.annotations.SerializedName
import com.app.tudoayuda.utils.Constants
import java.io.Serializable

data class SearchResponse(
    @SerializedName("status_code")
    val statusCode: Int,
    @SerializedName("message")
    val message: String,
    @SerializedName("items")
    val category: List<Category>,

    ) : Serializable {
    data class Category(
        @SerializedName(Constants.TAG_PARENT_CATEGORY_ID)
        val categoryId: String,
        @SerializedName(Constants.TAG_PARENT_CATEGORY_NAME)
        val categoryName: String,
        @SerializedName(Constants.TAG_PARENT_CATEGORY_IMAGE)
        val categoryImage: String,
        @SerializedName(Constants.TAG_PARENT_CATEGORY_TYPE)
        val categoryType: String,
        @SerializedName("location_type")
        val locationType: String,
        @SerializedName(Constants.TAG_SUBCATEGORY_ID)
        val subCategoryId: String,
        @SerializedName(Constants.TAG_SUBCATEGORY_NAME)
        val subCategoryName: String,
        @SerializedName(Constants.TAG_SUBCATEGORY_IMAGE)
        val subCategoryImage: String,
        @SerializedName(Constants.TAG_SERVICE_ID)
        val serviceId: String,
        @SerializedName(Constants.TAG_SERVICE_NAME)
        val serviceName: String,
        @SerializedName(Constants.TAG_SERVICE_IMAGE)
        val serviceImage: String,
        @SerializedName(Constants.TAG_TYPE)
        val type: String
    ) : Serializable
}