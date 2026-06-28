package com.app.lexone.model

import com.google.gson.annotations.SerializedName

data class LanguageModel(
    @SerializedName("language_name")
    var languageName: String,
    @SerializedName("language_code")
    var languageCode: String
)
