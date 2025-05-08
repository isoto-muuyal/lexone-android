package com.app.tudoayuda.livedata

import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.MutableLiveData
import com.app.tudoayuda.api.ApiConstants
import com.app.tudoayuda.api.ApiInterface
import com.app.tudoayuda.helper.connectivity.NetworkStatus
import com.app.tudoayuda.model.*
import com.app.tudoayuda.utils.Constants
import com.app.tudoayuda.utils.GetSet
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import timber.log.Timber


class IDemandRepository {
    private var apiInterface = com.app.tudoayuda.api.ApiClient.createService(ApiInterface::class.java)
    var searchCall: Call<SearchResponse>? = null

    internal constructor()

    companion object {
        private val TAG = IDemandRepository::class.java.simpleName
    }

    fun getHomeItems(): MutableLiveData<HomeItemResponse> {
        val homeResponseData: MutableLiveData<HomeItemResponse> =
            MutableLiveData<HomeItemResponse>()
        if (NetworkStatus.isConnected) {
            val requestMap: HashMap<String, String> = HashMap()
            requestMap[Constants.TAG_USER_ID] = GetSet.getUserId()
            Log.e("checkhhh","--"+GetSet.getUserId())
            val call: Call<HomeItemResponse> = apiInterface.getHomeItems(requestMap);
            call.enqueue(object : Callback<HomeItemResponse> {
                override fun onResponse(
                    call: Call<HomeItemResponse>,
                    response: Response<HomeItemResponse>
                ) {
                    if (response.isSuccessful) {
                        if (response.body()?.statusCode == ApiConstants.OK) {
                            homeResponseData.value = response.body()
                        }
                    }
                }

                override fun onFailure(call: Call<HomeItemResponse>, t: Throwable) {
                    homeResponseData.value = null
                    t.printStackTrace()
                }

            })
        }
        return homeResponseData
    }

    fun getDashboardItems(): MutableLiveData<DashboardResponse> {
        val dashboardResponseData: MutableLiveData<DashboardResponse> =
            MutableLiveData<DashboardResponse>()
        if (NetworkStatus.isConnected) {
            val requestMap: HashMap<String, String> = HashMap()
            requestMap[Constants.TAG_USER_ID] = GetSet.getUserId()
            val call: Call<DashboardResponse> = apiInterface.getDashboard(GetSet.getUserId())
            call.enqueue(object : Callback<DashboardResponse> {
                override fun onResponse(
                    call: Call<DashboardResponse>,
                    response: Response<DashboardResponse>
                ) {
                    if (response.isSuccessful) {
                        dashboardResponseData.value = response.body()
                    } else {
                        dashboardResponseData.value = null
                    }
                }

                override fun onFailure(call: Call<DashboardResponse>, t: Throwable) {
                    dashboardResponseData.value = null
                    Timber.tag(TAG).e("getDashboardItems: %s", t.message)
                }

            })
        } else {
            dashboardResponseData.value = null
        }
        return dashboardResponseData
    }


    fun getCategory(): MutableLiveData<CategoryResponse> {
        val categoryData: MutableLiveData<CategoryResponse> =
            MutableLiveData<CategoryResponse>()
        if (NetworkStatus.isConnected) {
            val call: Call<CategoryResponse> = apiInterface.getCategory(GetSet.getUserId())
            call.enqueue(object : Callback<CategoryResponse> {
                override fun onResponse(
                    call: Call<CategoryResponse>,
                    response: Response<CategoryResponse>
                ) {
                    if (response.isSuccessful) {
                        categoryData.value = response.body()
                    } else {
                        categoryData.value = null
                    }
                }

                override fun onFailure(call: Call<CategoryResponse>, t: Throwable) {
                    categoryData.value = null
                    Timber.tag(TAG).e("getCategory: %s", t.message)
                }
            })
        }
        return categoryData
    }

    fun getMyServiceCategory(): MutableLiveData<MyServiceCategoryResponse> {
        val categoryData: MutableLiveData<MyServiceCategoryResponse> =
            MutableLiveData<MyServiceCategoryResponse>()
        if (NetworkStatus.isConnected) {
            val call: Call<MyServiceCategoryResponse> =
                apiInterface.getMyServiceCategory(GetSet.getUserId());
            call.enqueue(object : Callback<MyServiceCategoryResponse> {
                override fun onResponse(
                    call: Call<MyServiceCategoryResponse>,
                    response: Response<MyServiceCategoryResponse>
                ) {
                    if (response.isSuccessful) {
                        categoryData.value = response.body()
                    } else {
                        categoryData.value = null
                    }
                }

                override fun onFailure(call: Call<MyServiceCategoryResponse>, t: Throwable) {
                    categoryData.value = null
                    Timber.tag(TAG).e("onFailure: %s", t.message)
                }
            })
        }
        return categoryData
    }

    fun getSubCategory(
        categoryId: String,
        activity: AppCompatActivity
    ): MutableLiveData<SubCategoryResponse> {
        val categoryData: MutableLiveData<SubCategoryResponse> =
            MutableLiveData<SubCategoryResponse>()
        if (NetworkStatus.isConnected) {
            val call: Call<SubCategoryResponse> =
                apiInterface.getSubCategory(GetSet.getUserId().toString(), categoryId);
            call.enqueue(object : Callback<SubCategoryResponse> {
                override fun onResponse(
                    call: Call<SubCategoryResponse>,
                    response: Response<SubCategoryResponse>
                ) {
                    if (response.isSuccessful) {
                        categoryData.value = response.body()
                    } else categoryData.value = null
                }

                override fun onFailure(call: Call<SubCategoryResponse>, t: Throwable) {
                    categoryData.value = null
                    Timber.tag(TAG).e("onFailure: %s", t.message)
                }
            })
        }
        return categoryData
    }

    fun getServices(
        categoryId: String,
        subCategoryId: String,
        activity: AppCompatActivity
    ): MutableLiveData<ServiceResponse> {
        val serviceData: MutableLiveData<ServiceResponse> =
            MutableLiveData<ServiceResponse>()
        if (NetworkStatus.isConnected) {
            val call: Call<ServiceResponse> =
                apiInterface.getServices(GetSet.getUserId().toString(), categoryId, subCategoryId);
            call.enqueue(object : Callback<ServiceResponse> {
                override fun onResponse(
                    call: Call<ServiceResponse>,
                    response: Response<ServiceResponse>
                ) {
                    if (response.isSuccessful) {
                        serviceData.value = response.body()
                    } else {
                        serviceData.value = null
                    }
                }

                override fun onFailure(call: Call<ServiceResponse>, t: Throwable) {
                    serviceData.value = null
                    Timber.tag(TAG).e("onFailure: %s", t.message)
                }
            })
        }
        return serviceData
    }

    fun getTaskerAllServices(
        categoryId: String,
        subCategoryId: String
    ): MutableLiveData<ServiceResponse> {
        val serviceData: MutableLiveData<ServiceResponse> =
            MutableLiveData<ServiceResponse>()
        if (NetworkStatus.isConnected) {
            val requestMap = HashMap<String, String>()
            requestMap[Constants.TAG_USER_ID] = GetSet.getUserId()
            requestMap[Constants.TAG_PARENT_CATEGORY_ID] = categoryId
            if (subCategoryId.isNotEmpty()) {
                requestMap[Constants.TAG_SUBCATEGORY_ID] = subCategoryId
            }
            val call: Call<ServiceResponse> =
                apiInterface.getTaskerAllServices(requestMap);
            call.enqueue(object : Callback<ServiceResponse> {
                override fun onResponse(
                    call: Call<ServiceResponse>,
                    response: Response<ServiceResponse>
                ) {
                    if (response.isSuccessful) {
                        serviceData.value = response.body()
                    } else {
                        serviceData.value = null
                    }
                }

                override fun onFailure(call: Call<ServiceResponse>, t: Throwable) {
                    serviceData.value = null
                    Timber.tag(TAG).e("onFailure: %s", t.message)
                }
            })
        }
        return serviceData
    }

    fun getSearchCategories(
        searchKey: String,
        page: Int
    ): MutableLiveData<SearchResponse> {
        val serviceData: MutableLiveData<SearchResponse> =
            MutableLiveData<SearchResponse>()
        if (NetworkStatus.isConnected) {
            if (searchCall != null)
                searchCall?.cancel()
            searchCall = apiInterface.getSearchCategories(GetSet.getUserId(), searchKey, page)
            searchCall?.enqueue(object : Callback<SearchResponse> {
                override fun onResponse(
                    call: Call<SearchResponse>,
                    response: Response<SearchResponse>
                ) {
                    if (response.isSuccessful) {
                        serviceData.value = response.body()
                    } else {
                        serviceData.value = null
                    }
                }

                override fun onFailure(call: Call<SearchResponse>, t: Throwable) {
                    serviceData.value = null
                    Timber.tag(TAG).e("onFailure: %s", t.message)
                }
            })
        }
        return serviceData
    }

    fun getHireList(
        requestMap: HashMap<String, String>
    ): MutableLiveData<HireResponse> {
        val serviceData: MutableLiveData<HireResponse> =
            MutableLiveData<HireResponse>()
        if (NetworkStatus.isConnected) {
            val call = apiInterface.getHireList(requestMap)
            call.enqueue(object : Callback<HireResponse> {
                override fun onResponse(
                    call: Call<HireResponse>,
                    response: Response<HireResponse>
                ) {
                    if (response.isSuccessful) {
                        serviceData.value = response.body()
                    } else {
                        serviceData.value = null
                    }
                }

                override fun onFailure(call: Call<HireResponse>, t: Throwable) {
                    serviceData.value = null
                    Timber.tag(TAG).e("onFailure: %s", t.message)
                }
            })
        }
        return serviceData
    }

    fun getMyBookings(
        requestMap: HashMap<String, String>, userType: String
    ): MutableLiveData<MyBookingsResponse> {
        val serviceData: MutableLiveData<MyBookingsResponse> =
            MutableLiveData<MyBookingsResponse>()
        if (NetworkStatus.isConnected) {
            var call: Call<MyBookingsResponse>
            if (userType.equals(Constants.TAG_USER)) {
                call = apiInterface.getMyBookings(requestMap)
            } else {
                call = apiInterface.getTaskerBookings(requestMap)
            }
            call.enqueue(object : Callback<MyBookingsResponse> {
                override fun onResponse(
                    call: Call<MyBookingsResponse>,
                    response: Response<MyBookingsResponse>
                ) {
                    if (response.isSuccessful) {
                        serviceData.value = response.body()
                    } else {
                        serviceData.value = null
                    }
                }

                override fun onFailure(call: Call<MyBookingsResponse>, t: Throwable) {
                    serviceData.value = null
                    Timber.tag(TAG).e("onFailure: %s", t.message)
                }
            })
        }
        return serviceData
    }

    fun getBookingDetails(
        bookingId: String, userType: String
    ): MutableLiveData<BookingDetailsResponse> {
        val serviceData: MutableLiveData<BookingDetailsResponse> =
            MutableLiveData<BookingDetailsResponse>()
        if (NetworkStatus.isConnected) {
            var call: Call<BookingDetailsResponse>
            if (userType.equals(Constants.TAG_USER)) {
                call = apiInterface.getBookingDetails(bookingId)
            } else {
                call = apiInterface.getTaskerBookingDetails(bookingId, GetSet.getUserId())
            }
            call.enqueue(object : Callback<BookingDetailsResponse> {
                override fun onResponse(
                    call: Call<BookingDetailsResponse>,
                    response: Response<BookingDetailsResponse>
                ) {
                    if (response.isSuccessful) {
                        serviceData.value = response.body()
                    } else {
                        serviceData.value = null
                    }
                }

                override fun onFailure(call: Call<BookingDetailsResponse>, t: Throwable) {
                    serviceData.value = null
                    t.printStackTrace()
                }
            })
        }
        return serviceData
    }

    fun getReviews(
        reviewType: String, reviewId: String, page: Int, limit: Int
    ): MutableLiveData<ReviewsResponse> {
        val serviceData: MutableLiveData<ReviewsResponse> =
            MutableLiveData<ReviewsResponse>()
        if (NetworkStatus.isConnected) {
            val call =
                if (reviewType == Constants.TAG_CATEGORY) apiInterface.getCategoryReviews(
                    reviewId,
                    page,
                    limit
                )
                else apiInterface.getTaskerReviews(reviewId, page, limit)
            call.enqueue(object : Callback<ReviewsResponse> {
                override fun onResponse(
                    call: Call<ReviewsResponse>,
                    response: Response<ReviewsResponse>
                ) {
                    if (response.isSuccessful) {
                        serviceData.value = response.body()
                    } else {
                        serviceData.value = null
                    }
                }

                override fun onFailure(call: Call<ReviewsResponse>, t: Throwable) {
                    serviceData.value = null
                    Timber.tag(TAG).e("onFailure: %s", t.message)
                }
            })
        }
        return serviceData
    }

    fun getCategoryReviews(
        reviewId: String, page: Int, limit: Int
    ): MutableLiveData<ReviewsResponse> {
        val serviceData: MutableLiveData<ReviewsResponse> =
            MutableLiveData<ReviewsResponse>()
        if (NetworkStatus.isConnected) {
            val call = apiInterface.getCategoryReviews(reviewId, page, limit)
            call.enqueue(object : Callback<ReviewsResponse> {
                override fun onResponse(
                    call: Call<ReviewsResponse>,
                    response: Response<ReviewsResponse>
                ) {
                    if (response.isSuccessful) {
                        serviceData.value = response.body()
                    } else {
                        serviceData.value = null
                    }
                }

                override fun onFailure(call: Call<ReviewsResponse>, t: Throwable) {
                    serviceData.value = null
                }
            })
        }
        return serviceData
    }

    fun getChats(
        userType: String,
        userId: String
    ): MutableLiveData<ChatsResponse> {
        val serviceData: MutableLiveData<ChatsResponse> =
            MutableLiveData<ChatsResponse>()
        if (NetworkStatus.isConnected) {
            var call: Call<ChatsResponse>
            if (userType.equals(Constants.TAG_USER)) {
                call = apiInterface.getChats(userId)
            } else {
                call = apiInterface.getTaskerChats(userId)
            }
            call.enqueue(object : Callback<ChatsResponse> {
                override fun onResponse(
                    call: Call<ChatsResponse>,
                    response: Response<ChatsResponse>
                ) {
                    if (response.isSuccessful) {
                        serviceData.value = response.body()
                    } else {
                        serviceData.value = null
                    }
                }

                override fun onFailure(call: Call<ChatsResponse>, t: Throwable) {
                    serviceData.value = null
                    Timber.tag(TAG).e("getChats: %s", t.message)
                }
            })
        }
        return serviceData
    }

    fun getMessages(
        userType: String,
        chatId: String?,
        limit: Int,
        offset: Int
    ): MutableLiveData<MessageResponse> {
        val serviceData: MutableLiveData<MessageResponse> =
            MutableLiveData<MessageResponse>()
        if (NetworkStatus.isConnected) {
            var call: Call<MessageResponse>
            if (userType.equals(Constants.TAG_USER)) {
                call = apiInterface.getMessages(chatId, limit.toString(), offset.toString())
            } else {
                call = apiInterface.getTaskerMessages(chatId, limit.toString(), offset.toString())
            }
            call.enqueue(object : Callback<MessageResponse> {
                override fun onResponse(
                    call: Call<MessageResponse>,
                    response: Response<MessageResponse>
                ) {
                    if (response.isSuccessful) {
                        serviceData.value = response.body()
                    } else {
                        serviceData.value = null
                    }
                }

                override fun onFailure(call: Call<MessageResponse>, t: Throwable) {
                    serviceData.value = null
                    Timber.tag(TAG).e("onFailure: %s", t.message)
                }
            })
        }
        return serviceData
    }

    fun getAdminMessages(
        userType: String,
        userId: String,
        limit: Int,
        offset: Int
    ): MutableLiveData<AdminMessageResponse> {
        val serviceData: MutableLiveData<AdminMessageResponse> =
            MutableLiveData<AdminMessageResponse>()
        if (NetworkStatus.isConnected) {
            var call: Call<AdminMessageResponse>
            if (userType.equals(Constants.TAG_USER)) {
                call = apiInterface.getUserAdminChats(limit.toString(), offset.toString())
            } else {
                call = apiInterface.getTaskerAdminChats(limit.toString(), offset.toString())
            }
            call.enqueue(object : Callback<AdminMessageResponse> {
                override fun onResponse(
                    call: Call<AdminMessageResponse>,
                    response: Response<AdminMessageResponse>
                ) {
                    if (response.isSuccessful) {
                        serviceData.value = response.body()
                    } else {
                        serviceData.value = null
                    }
                }

                override fun onFailure(call: Call<AdminMessageResponse>, t: Throwable) {
                    serviceData.value = null
                    Timber.tag(TAG).e("getAdminMessages: %s", t.message)
                }
            })
        }
        return serviceData
    }

    fun getMyNeeds(
        userId: String, userType: String, offset: Int, limit: Int
    ): MutableLiveData<MyNeedsResponse> {
        val serviceData: MutableLiveData<MyNeedsResponse> =
            MutableLiveData<MyNeedsResponse>()
        if (NetworkStatus.isConnected) {
            var call: Call<MyNeedsResponse>
            if (userType.equals(Constants.TAG_USER)) {
                call = apiInterface.getMyNeeds(userId, limit.toString(), offset.toString())
            } else {
                call = apiInterface.getTaskerNeeds(userId, limit.toString(), offset.toString())
            }
            call.enqueue(object : Callback<MyNeedsResponse> {
                override fun onResponse(
                    call: Call<MyNeedsResponse>,
                    response: Response<MyNeedsResponse>
                ) {
                    if (response.isSuccessful) {
                        serviceData.value = response.body()
                    } else {
                        serviceData.value = null
                    }
                }

                override fun onFailure(call: Call<MyNeedsResponse>, t: Throwable) {
                    serviceData.value = null
                    Timber.tag(TAG).e("onFailure: %s", t.message)
                }
            })
        }
        return serviceData
    }

    fun browseNeeds(
        requestMap: HashMap<String, String>
    ): MutableLiveData<BrowseNeedsResponse> {
        val serviceData: MutableLiveData<BrowseNeedsResponse> =
            MutableLiveData<BrowseNeedsResponse>()
        if (NetworkStatus.isConnected) {
            var call: Call<BrowseNeedsResponse> = apiInterface.browseNeeds(requestMap)
            call.enqueue(object : Callback<BrowseNeedsResponse> {
                override fun onResponse(
                    call: Call<BrowseNeedsResponse>,
                    response: Response<BrowseNeedsResponse>
                ) {
                    if (response.isSuccessful) {
                        serviceData.value = response.body()
                    } else {
                        serviceData.value = null
                    }
                }

                override fun onFailure(call: Call<BrowseNeedsResponse>, t: Throwable) {
                    serviceData.value = null
                    Timber.tag(TAG).e("onFailure: %s", t.message)
                }
            })
        }
        return serviceData
    }

    fun getNotifications(
        userId: String, userType: String, offset: Int, limit: Int
    ): MutableLiveData<NotificationResponse> {
        val serviceData: MutableLiveData<NotificationResponse> =
            MutableLiveData<NotificationResponse>()
        if (NetworkStatus.isConnected) {
            val call: Call<NotificationResponse> = if (userType == Constants.TAG_USER) {
                apiInterface.getUserNotifications(userId, offset.toString(), limit.toString())
            } else {
                apiInterface.getTaskerNotifications(userId, offset.toString(), limit.toString())
            }
            call.enqueue(object : Callback<NotificationResponse> {
                override fun onResponse(
                    call: Call<NotificationResponse>,
                    response: Response<NotificationResponse>
                ) {
                    if (response.isSuccessful) {
                        serviceData.value = response.body()
                    } else {
                        serviceData.value = null
                    }
                }

                override fun onFailure(call: Call<NotificationResponse>, t: Throwable) {
                    serviceData.value = null
                    Timber.tag(TAG).e("onFailure: %s", t.message)
                }
            })
        }
        return serviceData
    }

}