package com.app.tudoayuda.model

sealed class LocationTypes {
    object LocationType : LocationTypes() {
        var home: String = "home"
        var remote: String = "remote"
        var transport: String = "transport"
    }
}
