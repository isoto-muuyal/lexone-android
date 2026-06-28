package com.app.lexone.helper.callback

import android.content.Context

interface GetAddressListener {
    fun onGetAddress(mContext: Context, location: String, lat: Double, lng: Double)
}