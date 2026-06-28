package com.app.lexone.helper.callback

interface OnItemClicked {
    fun onItemClicked(obj: Any?, itemType: String, position: Int)
}