package com.app.tudoayuda.model

import com.google.gson.annotations.SerializedName
import com.app.tudoayuda.api.ApiConstants
import com.app.tudoayuda.utils.Constants
import java.io.Serializable

data class FilesResponse(
    @SerializedName(ApiConstants.TAG_STATUS_CODE)
    val statusCode: Int,
    @SerializedName(Constants.TAG_MESSAGE)
    val message: String,
    @SerializedName("items")
    val items: List<Items>
) : Serializable {

    data class Items(
        @SerializedName(Constants.TAG_ITEM_ID)
        var itemId: String,
        @SerializedName(Constants.TAG_ITEM_NAME)
        var itemName: String,
        @SerializedName(Constants.TAG_ITEM_URL)
        var itemUrl: String,
        var progress: Int?,
    ) : Serializable
}