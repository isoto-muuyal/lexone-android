package com.app.tudoayuda.utils

import android.content.Intent
import androidx.appcompat.app.AppCompatActivity
import com.app.tudoayuda.helper.SocketIO
import com.app.tudoayuda.ui.account.LoginActivity

    object GetSet {

        private var userId: String
        private var name: String
        private var email: String
        private var mobile: String
        private var userImage: String
        private var location: String
        private var about: String
        private var stripePublicKey: String
        private var stripePrivateKey: String
        private var stripeUrl: String
        private var workMode: Boolean
        private var rating: Float
        private var isLoggedIn: Boolean
        private var authToken: String
        private var profileVerified: Boolean
        private var paymentVerified: Boolean
        private var passwordlessLogin: Boolean
        private var lat: Double
        private var lng: Double

    init {
        userId = ""
        name = ""
        email = ""
        mobile = ""
        userImage = ""
        location = ""
        about = ""
        stripeUrl = ""
        rating = 0F
        isLoggedIn = false
        authToken = ""
        profileVerified = false
        paymentVerified = false
        stripePublicKey = ""
        stripePrivateKey = ""
        workMode = false
        passwordlessLogin = false
        lat = 0.0
        lng = 0.0
    }

    fun setUserId(userId: String) {
        this.userId = userId
    }

    fun getUserId(): String {
        return userId
    }

    fun setName(name: String) {
        this.name = name
    }

    fun getName(): String {
        return name
    }

    fun setEmail(email: String) {
        this.email = email
    }

    fun getEmail(): String {
        return email
    }

    fun setAuthToken(authToken: String) {
        this.authToken = authToken
    }

    fun getAuthToken(): String {
        return authToken
    }

    fun setMobile(mobile: String) {
        this.mobile = mobile
    }

    fun getMobile(): String {
        return mobile
    }

    fun setUserImage(userImage: String) {
        this.userImage = userImage
    }

    fun getUserImage(): String {
        return userImage
    }

    fun setLocation(location: String) {
        this.location = location
    }

    fun getLocation(): String {
        return location
    }

    fun setRating(rating: Float) {
        this.rating = rating
    }

    fun getRating(): Float {
        return rating
    }

    fun setLoggedIn(isLoggedIn: Boolean) {
        this.isLoggedIn = isLoggedIn
    }

    fun getLoggedIn(): Boolean {
        return isLoggedIn
    }

    fun setProfileVerified(profileVerified: Boolean) {
        this.profileVerified = profileVerified
    }

    fun getProfileVerified(): Boolean {
        return profileVerified
    }

    fun setPaymentVerified(paymentVerified: Boolean) {
        this.paymentVerified = paymentVerified
    }

    fun getPaymentVerified(): Boolean {
        return paymentVerified
    }

    fun setAbout(about: String) {
        this.about = about
    }

    fun getAbout(): String {
        return about
    }

    fun setStripePublicKey(stripePublicKey: String) {
        this.stripePublicKey = stripePublicKey
    }

    fun getStripePublicKey(): String {
        return stripePublicKey
    }

    fun setStripePrivateKey(stripePrivateKey: String) {
        this.stripePrivateKey = stripePrivateKey
    }

    fun getWorkMode(): Boolean {
        return workMode
    }

    fun setWorkMode(workMode: Boolean) {
        this.workMode = GetSet.workMode
    }

    fun getStripePrivateKey(): String {
        return stripePrivateKey
    }

    fun setPasswordlessLogin(passwordlessLogin: Boolean) {
        this.passwordlessLogin = passwordlessLogin
    }

    fun getPasswordlessLogin(): Boolean {
        return passwordlessLogin
    }

    fun setStripeUrl(stripeUrl: String) {
        this.stripeUrl = stripeUrl
    }

    fun getStripeUrl(): String {
        return stripeUrl
    }

    fun setLat(lat: Double) {
        this.lat = lat
    }

    fun getLat(): Double {
        return lat
    }

    fun setLng(lng: Double) {
        this.lng = lng
    }

    fun getLng(): Double {
        return lng
    }

    fun clearGetSet() {
        userId = ""
        name = ""
        email = ""
        mobile = ""
        authToken=""
        userImage = ""
        location = ""
        about = ""
        stripeUrl = ""
        rating = 0F
        isLoggedIn = false
        profileVerified = false
        paymentVerified = false
        workMode = false
        stripePublicKey = ""
        stripePrivateKey = ""
        passwordlessLogin = false
        lat = 0.0
        lng = 0.0
    }

    fun logout(activity: AppCompatActivity) {
        activity.finish()
        SocketIO.getInstance(activity)?.disconnect()
        PrefUtils.clear()
        clearGetSet()
        val intent: Intent = Intent(activity, LoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK
        intent.putExtra(Constants.TAG_FROM, Constants.TAG_USER)
        activity.startActivity(intent)
    }
}