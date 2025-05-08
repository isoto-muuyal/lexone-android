package com.app.tudoayuda.model

import com.google.gson.annotations.SerializedName
import com.app.tudoayuda.api.ApiConstants

data class HelpResponse(
    @SerializedName(ApiConstants.TAG_STATUS_CODE)
    val statusCode: Int,
    @SerializedName("items")
    val items: List<Items>
) {

    data class Items(
        @SerializedName("name")
        val name: String,
        @SerializedName("description")
        val description: String
    ) {

    }
}