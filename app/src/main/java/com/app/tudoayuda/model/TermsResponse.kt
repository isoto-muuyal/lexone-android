package com.app.tudoayuda.model

import com.google.gson.annotations.SerializedName

data class TermsResponse(
    @SerializedName("status")
    val status: String?,
    @SerializedName("terms")
    val terms: Terms?,
    @SerializedName("faq")
    val faqList: List<FAQ>?
) {
    data class Terms(
        @SerializedName("_id")
        val _id: String,

        @SerializedName("created_at")
        val createdAt: String,

        @SerializedName("help_descrip")
        val helpDescription: String,

        @SerializedName("help_title")
        val helpTitle: String,

        @SerializedName("updated_at")
        val updatedAt: String
    )

    data class FAQ(
        @SerializedName("_id")
        val _id: String,

        @SerializedName("created_at")
        val createdAt: String,

        @SerializedName("faq_descrip")
        val faqDesc: String,

        @SerializedName("faq_title")
        val faqTitle: String,

        @SerializedName("updated_at")
        val updatedAt: String
    )
}