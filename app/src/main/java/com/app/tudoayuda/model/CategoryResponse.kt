package com.app.tudoayuda.model

import com.google.gson.annotations.SerializedName
import com.app.tudoayuda.utils.Constants
import java.io.Serializable

data class CategoryResponse(
    @SerializedName("status_code")
    val statusCode: Int,
    @SerializedName("message")
    val message: String,
    @SerializedName("category")
    val categoryList: List<Category>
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
        @SerializedName(Constants.TAG_PARENT_CATEGORY_STATUS)
        val categoryStatus: String?,
        @SerializedName("location_type")
        val locationType: String?
    ) : Serializable
}