package com.app.tudoayuda.model

import com.google.gson.annotations.SerializedName

data class MyServiceCategoryResponse(
    @SerializedName("status_code")
    var statusCode: Int,
    @SerializedName("message")
    var message: String,
    @SerializedName("servicecategories")
    var serviceCategory: List<CategoryResponse.Category>
)