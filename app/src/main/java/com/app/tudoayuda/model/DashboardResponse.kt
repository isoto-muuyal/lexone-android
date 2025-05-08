package com.app.tudoayuda.model

import com.google.gson.annotations.SerializedName
import com.app.tudoayuda.utils.Constants

data class DashboardResponse(
    @SerializedName("status_code")
    val statusCode: Int,
    @SerializedName("message")
    val message: String,
    @SerializedName("total_tasks")
    val totalTasks: Int,
    @SerializedName("upcoming_tasks")
    val upcomingTasks: Double,
    @SerializedName("total_earnings")
    val totalEarnings: Double,
    @SerializedName("completed_tasks")
    val completedTasks: Int,
    @SerializedName("pending_earnings")
    val pendingEarnings: Double,
    @SerializedName("earn")
    val earn: Earn,
    @SerializedName("upcoming")
    val upcomingList: List<UpcomingTask>
) {
    data class Earn(
        @SerializedName("week")
        val weekList: List<Count>,
        @SerializedName("month")
        val monthList: List<Count>,
    )

    data class Count(
        @SerializedName("id")
        val itemId: String,
        @SerializedName("duration")
        val duration: String,
        @SerializedName("earns")
        val earns: Double,
    )

    data class UpcomingTask(
        @SerializedName("item_id")
        val itemId: String,
        @SerializedName("item_name")
        val itemName: String,
        @SerializedName("item_image")
        val itemImage: String,
        @SerializedName("images")
        val images: List<String>,
        @SerializedName("time")
        val time: String,
        @SerializedName("location")
        val location: String,
        @SerializedName(Constants.TAG_PARENT_CATEGORY_ID)
        val categoryId: String,
        @SerializedName("subcategory_id")
        val subCategoryId: String,
        @SerializedName("category_name")
        val categoryName: String,
        @SerializedName("subcategory_name")
        val subCategoryName: String,
        @SerializedName("child_category_name")
        val childCategoryName: String,
        @SerializedName("description")
        val description: String,
        @SerializedName("price")
        val price: String,
        @SerializedName("currency_code")
        val currencyCode: String,
        @SerializedName("currency_symbol")
        val currencySymbol: String,
        @SerializedName("status")
        val status: String,
    )

}