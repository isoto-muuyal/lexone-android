package com.app.tudoayuda.model

import com.google.gson.annotations.SerializedName

data class HomeItemResponse(
    @SerializedName("status_code")
    var statusCode: Int,
    @SerializedName("message")
    var message: String?,
    @SerializedName("banner_items")
    var bannerItems: List<BannerItems>,
    @SerializedName("category_items")
    var categoryItems: List<CategoryItems>,
    @SerializedName("recent_items")
    var recentTasks: List<RecentTasks>,
    @SerializedName("feature_items")
    var featureItems: List<FeatureCategory>,
) {

    data class BannerItems(
        @SerializedName("item_id")
        val itemId: String,
        @SerializedName("item_image")
        val itemImage: String,
        @SerializedName("item_link")
        val itemLink: String,
    )

    data class CategoryItems(
        @SerializedName("item_id")
        var itemId: String,
        @SerializedName("item_name")
        var itemName: String,
        @SerializedName("item_image")
        var itemImage: String,
        @SerializedName("item_type")
        var itemType: String,
        @SerializedName("location_type")
        var locationType: String
    )

    data class RecentTasks(
        @SerializedName("item_id")
        var itemId: String,
        @SerializedName("item_image")
        var itemImage: String,
        @SerializedName("category_id")
        var categortid: String,
        @SerializedName("category_name")
        var categoryName: String,
        @SerializedName("subcategory_id")
        var subcategoryId: String,
        @SerializedName("subcategory_name")
        var subcategoryName: String,
        @SerializedName("description")
        var description: String,
        @SerializedName("price")
        var price: String
    )

    data class Items(
        @SerializedName("item_id")
        var itemId: String,
        @SerializedName("item_name")
        var itemName: String,
        @SerializedName("item_image")
        var itemImage: String,
        @SerializedName("item_link")
        var itemLink: String,
        @SerializedName("user_id")
        var userId: String,
        @SerializedName("user_name")
        var userName: String,
        @SerializedName("user_image")
        var userImage: String,
        @SerializedName("description")
        var description: String,
        @SerializedName("price")
        var price: String,
        @SerializedName("type")
        var type: String,
        @SerializedName("items")
        var featureItems: List<Items>
    )

    data class FeatureCategory(
        @SerializedName("item_id")
        var itemId: String,
        @SerializedName("item_name")
        var itemName: String,
        @SerializedName("item_type")
        var itemType: String,
        @SerializedName("location_type")
        var locationType: String,
        @SerializedName("items")
        var featureItems: List<FeatureItems>
    )

    data class FeatureItems(
        @SerializedName("item_id")
        val itemId: String,
        @SerializedName("item_name")
        val itemName: String,
        @SerializedName("item_image")
        val itemImage: String,
        @SerializedName("description")
        val itemDescription: String,
    )

}