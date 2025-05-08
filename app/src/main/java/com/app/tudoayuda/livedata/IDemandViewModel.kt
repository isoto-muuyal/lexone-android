package com.app.tudoayuda.livedata

import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.app.tudoayuda.model.*

class IDemandViewModel : ViewModel() {
    private var homeLiveData: MutableLiveData<HomeItemResponse>? = null
    private var dashboardLiveData: MutableLiveData<DashboardResponse>? = null

    fun getDashboardRepository(): LiveData<DashboardResponse>? {
        dashboardLiveData = IDemandRepository().getDashboardItems()
        return dashboardLiveData
    }

    fun getHomeRepository(): LiveData<HomeItemResponse>? {
        homeLiveData = IDemandRepository().getHomeItems()
        return homeLiveData
    }

    fun getCategoryRepo(): MutableLiveData<CategoryResponse> {
        return IDemandRepository().getCategory()
    }

    fun getMyServiceCategoryRepo(): MutableLiveData<MyServiceCategoryResponse> {
        return IDemandRepository().getMyServiceCategory()
    }

    fun getSubCategoryRepo(
        categoryId: String,
        activity: AppCompatActivity
    ): LiveData<SubCategoryResponse> {
        return IDemandRepository().getSubCategory(categoryId, activity)
    }

    fun getServicesRepo(
        categoryId: String,
        subCategoryId: String,
        activity: AppCompatActivity
    ): LiveData<ServiceResponse> {
        return IDemandRepository().getServices(categoryId, subCategoryId, activity)
    }

    fun getTaskerAllServices(categoryId: String, subCategoryId: String): LiveData<ServiceResponse> {
        return IDemandRepository().getTaskerAllServices(categoryId, subCategoryId)
    }

    fun getSearchRepo(searchKey: String, page: Int): MutableLiveData<SearchResponse> {
        return IDemandRepository().getSearchCategories(searchKey, page)
    }

    fun getHireListRepo(requestMap: HashMap<String, String>): MutableLiveData<HireResponse> {
        return IDemandRepository().getHireList(requestMap)
    }

    fun getMyBookings(
        requestMap: HashMap<String, String>,
        userType: String
    ): MutableLiveData<MyBookingsResponse> {
        return IDemandRepository().getMyBookings(requestMap, userType)
    }

    fun getBookingDetailsRepo(
        bookingId: String,
        userType: String
    ): MutableLiveData<BookingDetailsResponse> {
        return IDemandRepository().getBookingDetails(bookingId, userType)
    }

    fun getReviews(
        reviewType: String,
        reviewId: String,
        page: Int,
        limit: Int
    ): MutableLiveData<ReviewsResponse> {
        return IDemandRepository().getReviews(reviewType, reviewId, page, limit)
    }

    fun getChatsRepo(
        userType: String,
        userId: String,
    ): MutableLiveData<ChatsResponse> {
        return IDemandRepository().getChats(userType, userId)
    }

    fun getMessagesRepo(
        userType: String,
        chatId: String?,
        offset: Int,
        limit: Int
    ): MutableLiveData<MessageResponse> {
        return IDemandRepository().getMessages(userType, chatId, offset, limit)
    }

    fun getAdminMessagesRepo(
        userType: String,
        userId: String,
        offset: Int,
        limit: Int
    ): MutableLiveData<AdminMessageResponse> {
        return IDemandRepository().getAdminMessages(userType, userId, offset, limit)
    }

    fun getMyNeedsRepo(
        userId: String,
        userTye: String,
        offset: Int,
        limit: Int
    ): MutableLiveData<MyNeedsResponse> {
        return IDemandRepository().getMyNeeds(userId, userTye, offset, limit)
    }

    fun browseNeedsRepo(
        requestMap: HashMap<String, String>
    ): MutableLiveData<BrowseNeedsResponse> {
        return IDemandRepository().browseNeeds(requestMap)
    }

    fun getNotificationsRepo(
        userId: String,
        userType: String,
        offset: Int,
        limit: Int
    ): MutableLiveData<NotificationResponse> {
        return IDemandRepository().getNotifications(userId, userType, offset, limit)
    }
}