package com.app.tudoayuda.helper

import com.app.tudoayuda.model.ServiceResponse

object BookingServices {

    private var serviceList: MutableList<ServiceResponse.Service>? = ArrayList()

    public fun setBookingServices(serviceList: MutableList<ServiceResponse.Service>?) {
        this.serviceList = serviceList
    }

    public fun getBookingServices(): MutableList<ServiceResponse.Service>? {
        return serviceList
    }
}