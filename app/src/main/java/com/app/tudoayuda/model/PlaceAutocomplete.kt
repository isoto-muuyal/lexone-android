package com.app.tudoayuda.model

import com.google.gson.annotations.SerializedName
import java.io.Serializable

data class PlaceAutocomplete(
    @SerializedName("google_place_id")
    val placeId: String,
    @SerializedName("place_name")
    val placeName: String,
    @SerializedName("place_full_address")
    val placeFullAddress: String
) : Serializable 