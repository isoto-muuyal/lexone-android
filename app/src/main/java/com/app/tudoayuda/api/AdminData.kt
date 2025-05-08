package com.app.tudoayuda.api

import com.app.tudoayuda.model.AppDefaultResponse

object AdminData {
    var currencyCode: String? = null
    var currencySymbol: String? = null
    var userTerms: AppDefaultResponse.UserTerms? = null
    var taskerTerms: AppDefaultResponse.TaskerTerms? = null
    var cityList: MutableList<String> = ArrayList()
    var taskerVerification: String? = null
    var stripePublicKey: String? = null
    var taskerDocLimit: Int = 5
    var taskerPortfolioLimit: Int = 5
    var userServiceLimit: Int = 10
    var maxWorkingHours: Int = 8
    var siteCommission: Float = 0F
    var siteTax: Float = 0F
    var beforeDecimal: Long = 6
    var afterDecimal: Long = 2
    var minimumPaymentPrice: Float = 0F
    var inviteLink: String? = null
    var maxRideDistance: Double = 5.0
    var LIVE_TRACKING = true
}