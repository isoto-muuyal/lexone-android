package com.app.tudoayuda.model

import com.google.gson.annotations.SerializedName
import com.app.tudoayuda.api.ApiConstants
import com.app.tudoayuda.utils.Constants
import java.io.Serializable

data class SubCategoryResponse(
    @SerializedName(ApiConstants.TAG_STATUS_CODE)
    val statusCode: Int,
    @SerializedName(Constants.TAG_MESSAGE)
    val message: String,
    @SerializedName("subcategory")
    val subCategoryList: List<SubCategory>,
    @SerializedName("how_it_works")
    val howItWorks: String,
    @SerializedName("about_task")
    val about: String,
    @SerializedName("faq")
    val faq: String
) : Serializable {
    data class SubCategory(
        @SerializedName(Constants.TAG_SUBCATEGORY_ID)
        val subCategoryId: String,
        @SerializedName(Constants.TAG_SUBCATEGORY_NAME)
        val subCategoryName: String,
        @SerializedName(Constants.TAG_SUBCATEGORY_IMAGE)
        val subCategoryImage: String,
        @SerializedName(Constants.TAG_DESCRIPTION)
        val description: String,
    ) : Serializable
}