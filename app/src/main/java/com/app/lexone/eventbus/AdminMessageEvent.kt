package com.app.lexone.eventbus

data class AdminMessageEvent(
    val message: String,
    val date: String,
    val messageType: String
)