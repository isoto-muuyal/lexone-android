/*
package com.app.freelancerme.ui.home.user

import com.app.freelancerme.model.HomeItemResponse

sealed class DataItem {
    abstract val itemId: String
    abstract val itemName: String
    abstract val items: HomeItemResponse.FeatureItems

    data class SleepNightItem(val sleepNight: HomeItemResponse.FeatureCategory) : DataItem() {
        override val itemId = sleepNight.itemId
        override val itemName = sleepNight.itemName
        override val items = sleepNight.featureItems
    }

    object Header : DataItem() {
        override val itemId = ""
        override val itemName = ""
        override val items = ""
    }
}*/
