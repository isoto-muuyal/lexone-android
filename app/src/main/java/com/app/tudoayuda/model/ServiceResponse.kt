package com.app.tudoayuda.model

import com.google.gson.annotations.SerializedName
import com.app.tudoayuda.utils.Constants
import java.io.Serializable

data class ServiceResponse(
    @SerializedName("status_code")
    val statusCode: Int,
    @SerializedName("message")
    val message: String,
    @SerializedName("services")
    val serviceList: List<Service>
) : Serializable {
    data class Service(
        @SerializedName(Constants.TAG_SERVICE_ID)
        val serviceId: String,
        @SerializedName(Constants.TAG_SERVICE_NAME)
        val serviceName: String,
        @SerializedName(Constants.TAG_SERVICE_IMAGE)
        val serviceImage: String,
        @SerializedName(Constants.TAG_SERVICE_STATUS)
        val serviceStatus: String?,
        @SerializedName("service_pricing")
        var servicePricing: String,
        @SerializedName(Constants.TAG_SERVICE_PRICE)
        var servicePrice: String,
        @SerializedName(Constants.TAG_SUBCATEGORY_ID)
        val subCategoryId: String,
        @SerializedName(Constants.TAG_SUBCATEGORY_NAME)
        val subCategoryName: String,
        @SerializedName(Constants.TAG_SUBCATEGORY_IMAGE)
        val subCategoryImage: String,
        @SerializedName(Constants.TAG_IS_NEW)
        var isNew: Boolean,
        /*ProfessionalService*/
        @SerializedName(Constants.TAG_RATING)
        val rating: String,
        @SerializedName(Constants.TAG_REVIEWS)
        val reviews: String,
        @SerializedName(Constants.TAG_SERVICE_QUANTITY)
        var serviceQuantity: String,
        @SerializedName("service_total_price")
        var serviceTotalPrice: String,
        /*Check the service is available or not*/
        @SerializedName("isNotAvailable")
        var isNotAvailable: Boolean? = false,
    ) : Serializable
}