package com.app.lexone.api

import android.util.Log
import com.google.gson.GsonBuilder
import com.app.lexone.utils.AppPref
import com.app.lexone.utils.Constants
import com.app.lexone.utils.PrefUtils
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.File
import java.util.concurrent.TimeUnit


object ApiClient {

    private val TAG = com.app.lexone.api.ApiClient::class.java.simpleName
    private lateinit var apiInterface: com.app.lexone.api.ApiInterface
    private lateinit var uploadInterface: com.app.lexone.api.ApiInterface
    private val loggingInterceptor = HttpLoggingInterceptor()

    init {
        com.app.lexone.api.ApiClient.loggingInterceptor.level = HttpLoggingInterceptor.Level.BODY
    }
    private val okHttpClient: OkHttpClient = OkHttpClient().newBuilder()
        .addInterceptor(com.app.lexone.api.ApiClient.loggingInterceptor)
        .addInterceptor(PaywallInterceptor())
        .addNetworkInterceptor(object : Interceptor {
            override fun intercept(chain: Interceptor.Chain): Response {
                var request: Request? = null
                val original: Request = chain.request()
                Log.e(com.app.lexone.api.ApiClient.TAG, "intercept: "+PrefUtils.getString(com.app.lexone.api.ApiConstants.Companion.TAG_AUTHORIZATION, "").toString())
                // Request customization: add request headers
                val requestBuilder: Request.Builder = original.newBuilder()
                    .addHeader(
                        com.app.lexone.api.ApiConstants.Companion.TAG_AUTHORIZATION,
                        PrefUtils.getString(com.app.lexone.api.ApiConstants.Companion.TAG_AUTHORIZATION, "").toString()
                    ).addHeader(
                        com.app.lexone.api.ApiConstants.Companion.TAG_ACCEPT_LANGUAGE,
                        AppPref.getString(
                            Constants.TAG_LANGUAGE_CODE,
                            Constants.DEFAULT_LANGUAGE_CODE
                        )
                            .toString()
                    )
                request = requestBuilder.build()
                return chain.proceed(request)
            }
        })
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .callTimeout(60, TimeUnit.SECONDS)
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl(Constants.API_URL)
        .addConverterFactory(GsonConverterFactory.create(GsonBuilder().create()))
        .client(com.app.lexone.api.ApiClient.okHttpClient).build()

    private val retrofitStripe = Retrofit.Builder()
        .baseUrl(Constants.API_URL_STRIPE)
        .addConverterFactory(GsonConverterFactory.create(GsonBuilder().create()))
        .client(com.app.lexone.api.ApiClient.okHttpClient).build()

    private val retrofitWeb = Retrofit.Builder()
        .baseUrl(Constants.WEB_API_URL)
        .addConverterFactory(GsonConverterFactory.create(GsonBuilder().create()))
        .client(com.app.lexone.api.ApiClient.okHttpClient).build()

    fun <T> createService(tClass: Class<T>): T {
        return com.app.lexone.api.ApiClient.retrofit.create(tClass)
    }

    fun <T> createServiceStripe(tClass: Class<T>): T {
        return com.app.lexone.api.ApiClient.retrofitStripe.create(tClass)
    }

    fun <T> createWebService(tClass: Class<T>): T {
        return com.app.lexone.api.ApiClient.retrofitWeb.create(tClass)
    }

    private val uploadRetrofit = Retrofit.Builder()
        .baseUrl(Constants.FILE_UPLOAD_URL)
        .addConverterFactory(GsonConverterFactory.create(GsonBuilder().create()))
        .client(com.app.lexone.api.ApiClient.okHttpClient).build()

    fun createUploadRequestBody(file: File, mimeType: String): RequestBody {
        return file.asRequestBody(mimeType.toMediaType())
    }

    fun createUploadRequestBody(audioBytes: ByteArray, mimeType: String, size: Int): RequestBody {
        return audioBytes.toRequestBody(mimeType.toMediaTypeOrNull(), 0, size)
    }

    fun toPlainTextBody(string: String): RequestBody {
        return string.toRequestBody("multipart/form-data".toMediaType())
    }

    fun <T> createUploadService(tClass: Class<T>): T {
        return com.app.lexone.api.ApiClient.uploadRetrofit.create(tClass)
    }
}