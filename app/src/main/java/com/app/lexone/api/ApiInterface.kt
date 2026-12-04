package com.app.lexone.api

import com.app.lexone.model.*
import com.app.lexone.utils.Constants
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Call
import retrofit2.http.*


interface ApiInterface {

    @GET("appdefaults")
    fun getAppDefaults(): Call<AppDefaultResponse>

    @GET("helps/loginterms")
    fun getTerms(): Call<TermsResponse>

    @GET("reviews/category/{reviewId}/{page}/{limit}")
    fun getCategoryReviews(
        @Path("reviewId") reviewId: String,
        @Path("page") page: Int,
        @Path("limit") limit: Int
    ): Call<ReviewsResponse>

    @FormUrlEncoded
    @POST("searchcategories")
    fun getSearchCategories(
        @Field(Constants.TAG_USER_ID) userId: String,
        @Field(Constants.TAG_SEARCH_KEY) searchKey: String,
        @Field(Constants.TAG_PAGE) page: Int
    ): Call<SearchResponse>

    @FormUrlEncoded
    @POST("contactus")
    fun sendContactUs(@FieldMap requestMap: HashMap<String, String>): Call<HashMap<String, String>>

    @GET
    fun downloadFromUrl(@Url itemUrl: String): Call<ResponseBody>

    @GET
    fun getLocationFromAPI(@Url itemUrl: String): Call<ResponseBody>

    @FormUrlEncoded
    @POST(Constants.TAG_USER + "/signup")
    fun userSignUp(@FieldMap requestMap: HashMap<String, String>): Call<ProfileResponse>

    @FormUrlEncoded
    @POST(Constants.TAG_USER + "/signin")
    fun userSignIn(@FieldMap requestMap: HashMap<String, String>): Call<ProfileResponse>

    @FormUrlEncoded
    @POST(Constants.TAG_USER + "/socialsignin")
    fun socialSignIn(@FieldMap requestMap: HashMap<String, String>): Call<ProfileResponse>

    //addons mobile login
    @FormUrlEncoded
    @POST(Constants.TAG_USER + "/mobilelogin")
    fun usermobileLogin(@FieldMap requestMap: HashMap<String, String>): Call<ProfileResponse>

    @FormUrlEncoded
    @POST(Constants.TAG_TASKER + "/mobilelogin")
    fun taskermobileLogin(@FieldMap requestMap: HashMap<String, String>): Call<ProfileResponse>


    @FormUrlEncoded
    @POST(Constants.TAG_USER + "/forgotpassword")
    fun userForgotPassword(@Field(Constants.TAG_EMAIL) email: String): Call<HashMap<String, String>>

    @FormUrlEncoded
    @POST(Constants.TAG_USER + "/profile")
    fun userProfile(@FieldMap requestMap: HashMap<String, String>): Call<ProfileResponse>

    @FormUrlEncoded
    @POST(Constants.TAG_USER + "/resetpassword")
    fun userResetPassword(@FieldMap requestMap: HashMap<String, String>): Call<HashMap<String, String>>

    @FormUrlEncoded
    @POST(Constants.TAG_USER + "/deactivateaccount")
    fun userDeactivate(@Field(Constants.TAG_USER_ID) userId: String?): Call<HashMap<String, String>>
    @FormUrlEncoded
    @POST(Constants.TAG_USER + "/deleteaccount")
    fun deleteAccount(@Field(Constants.TAG_USER_ID) userId: String?): Call<HashMap<String, String>>
    @FormUrlEncoded
    @POST(Constants.TAG_TASKER + "/deleteaccount")
    fun deleteAccounttasker(@Field(Constants.TAG_USER_ID) userId: String?): Call<HashMap<String, String>>
    @FormUrlEncoded
    @POST(Constants.TAG_USER + "/userstatus")
    fun userStatus(@Field(Constants.TAG_USER_ID) userId: String?): Call<HashMap<String, String>>
    @FormUrlEncoded
    @POST(Constants.TAG_USER + "/signout")
    fun userLogout(@Field(Constants.TAG_USER_ID) userId: String?): Call<HashMap<String, String>>

    @FormUrlEncoded
    @POST(Constants.TAG_USER + "/home")
    fun getHomeItems(@FieldMap requestMap: HashMap<String, String>): Call<HomeItemResponse>

    @Multipart
    @POST(Constants.TAG_USER + "/profileupload")
    fun uploadUserProfile(
        @Part filePart: MultipartBody.Part,
        @Part(Constants.TAG_USER_ID) userId: RequestBody
    ): Call<HashMap<String, String>>

    @GET("helps/" + Constants.TAG_USER)
    fun getUserHelps(): Call<HelpResponse>

    @FormUrlEncoded
    @POST(Constants.TAG_USER + "/addneed")
    fun postNeed(@FieldMap requestMap: HashMap<String, String>): Call<PostNeedResponse>

    @FormUrlEncoded
    @POST(Constants.TAG_USER + "/deleteneed")
    fun deleteNeed(
        @Field("user_id") userId: String,
        @Field("need_id") needId: String
    ): Call<HashMap<String, String>>

    @FormUrlEncoded
    @POST(Constants.TAG_USER + "/needs")
    fun getMyNeeds(
        @Field("user_id") userId: String,
        @Field("limit") limit: String,
        @Field("offset") offset: String
    ): Call<MyNeedsResponse>

    @FormUrlEncoded
    @POST("categories")
    fun getCategory(@Field(Constants.TAG_USER_ID) userId: String): Call<CategoryResponse>

    @FormUrlEncoded
    @POST("subcategories")
    fun getSubCategory(
        @Field(Constants.TAG_USER_ID) userId: String,
        @Field(Constants.TAG_PARENT_CATEGORY_ID) categoryId: String
    ): Call<SubCategoryResponse>

    @FormUrlEncoded
    @POST("services")
    fun getServices(
        @Field(Constants.TAG_USER_ID) userId: String,
        @Field(Constants.TAG_PARENT_CATEGORY_ID) categoryId: String,
        @Field(Constants.TAG_SUBCATEGORY_ID) subCategoryId: String
    ): Call<ServiceResponse>

    @FormUrlEncoded
    @POST(Constants.TAG_USER + "/hiretaskers")
    fun getHireList(@FieldMap requestMap: HashMap<String, String>): Call<HireResponse>

    @FormUrlEncoded
    @POST(Constants.TAG_USER + "/bookservice")
    fun bookService(@FieldMap requestMap: HashMap<String, String>): Call<BookingResponse>

    @FormUrlEncoded
    @POST(Constants.TAG_USER + "/paybooking")
    fun payBooking(@FieldMap requestMap: HashMap<String, String>): Call<HashMap<String, String>>

    @FormUrlEncoded
    @POST(Constants.TAG_USER + "/createpaymentintent")
    fun createPaymentIntent(@FieldMap requestMap: HashMap<String, String>): Call<HashMap<String, String>>


    @FormUrlEncoded
    @POST(Constants.TAG_USER + "/bookings")
    fun getMyBookings(@FieldMap requestMap: HashMap<String, String>): Call<MyBookingsResponse>

    @GET(Constants.TAG_USER + "/bookingdetails/{booking_id}")
    fun getBookingDetails(@Path("booking_id") bookingId: String): Call<BookingDetailsResponse>

    @GET(Constants.TAG_USER + "/taskerprofile/{taskerId}")
    fun getOtherTaskerProfile(@Path("taskerId") taskerId: String): Call<TaskerProfileResponse>

    @FormUrlEncoded
    @POST(Constants.TAG_USER + "/payreward")
    fun payReward(@FieldMap requestMap: HashMap<String, String>): Call<HashMap<String, String>>

    @FormUrlEncoded
    @POST(Constants.TAG_USER + "/postreview")
    fun postReview(@FieldMap requestMap: HashMap<String, String>): Call<HashMap<String, String>>

    @GET(Constants.TAG_USER + "/chats/{user_id}/" + Constants.TAG_ANDROID)
    fun getChats(
        @Path("user_id") userId: String
    ): Call<ChatsResponse>

    @GET(Constants.TAG_USER + "/messages/{user_id}/{limit}/{offset}")
    fun getMessages(
        @Path("user_id") userId: String?,
        @Path("limit") limit: String,
        @Path("offset") offset: String
    ): Call<MessageResponse>

    @Multipart
    @POST(Constants.TAG_USER + "/chatupload")
    fun uploadChat(
        @Part filePart: MultipartBody.Part,
        @Part(Constants.TAG_USER_ID) userId: RequestBody,
    ): Call<HashMap<String, String>>

    @FormUrlEncoded
    @POST(Constants.TAG_USER + "/chatinfo")
    fun getChatInfo(@FieldMap requestMap: HashMap<String, String>): Call<ChatInfoResponse>

    @GET(Constants.TAG_USER + "/notifications/{user_id}/{offset}/{limit}")
    fun getUserNotifications(
        @Path("user_id") userId: String,
        @Path("offset") offset: String,
        @Path("limit") limit: String
    ): Call<NotificationResponse>

    @FormUrlEncoded
    @POST(Constants.TAG_USER + "/bookingstatus")
    fun changeUserBookStatus(@FieldMap requestMap: HashMap<String, String>): Call<HashMap<String, String>>

    @FormUrlEncoded
    @POST(Constants.TAG_USER + "/createchat")
    fun createUserChat(
        @Field("user_id") userId: String,
        @Field("booking_id") bookingId: String,
    ): Call<HashMap<String, String>>

    @GET("adminnotifications/" + Constants.TAG_USER + "/" + Constants.TAG_ANDROID + "/{limit}/{offset}")
    fun getUserAdminChats(
        @Path("limit") limit: String,
        @Path("offset") offset: String
    ): Call<AdminMessageResponse>

    @Multipart
    @POST(Constants.TAG_USER + "/audioupload")
    fun uploadUserAudio(
        @Part filePart: MultipartBody.Part,
        @Part(Constants.TAG_USER_ID) userId: RequestBody,
    ): Call<HashMap<String, String>>

    /** Tasker Apis **/
    // Cédula profesional verification, required before tasker/signup (returns cedula_token).
    @Multipart
    @POST("cedula/verify")
    fun verifyCedula(
        @Part file: MultipartBody.Part,
        @PartMap params: HashMap<String, RequestBody>
    ): Call<CedulaVerifyResponse>

    @FormUrlEncoded
    @POST(Constants.TAG_TASKER + "/signup")
    fun taskerSignUp(@FieldMap requestMap: HashMap<String, String>): Call<ProfileResponse>

    @FormUrlEncoded
    @POST(Constants.TAG_TASKER + "/signin")
    fun taskerSignIn(@FieldMap requestMap: HashMap<String, String>): Call<ProfileResponse>

    @FormUrlEncoded
    @POST(Constants.TAG_TASKER + "/forgotpassword")
    fun taskerForgotPassword(@Field(Constants.TAG_EMAIL) email: String): Call<HashMap<String, String>>

    @FormUrlEncoded
    @POST(Constants.TAG_TASKER + "/profile")
    fun getTaskerProfile(@FieldMap requestMap: HashMap<String, String>): Call<ProfileResponse>

    @Multipart
    @POST(Constants.TAG_TASKER + "/profileupload")
    fun uploadTaskerProfile(
        @Part filePart: MultipartBody.Part,
        @Part(Constants.TAG_USER_ID) userId: RequestBody
    ): Call<HashMap<String, String>>

    @FormUrlEncoded
    @POST(Constants.TAG_TASKER + "/resetpassword")
    fun taskerResetPassword(@FieldMap requestMap: HashMap<String, String>): Call<HashMap<String, String>>

    @FormUrlEncoded
    @POST(Constants.TAG_TASKER + "/deactivateaccount")
    fun taskerDeactivate(@Field(Constants.TAG_USER_ID) userId: String?): Call<HashMap<String, String>>

    @FormUrlEncoded
    @POST(Constants.TAG_TASKER + "/signout")
    fun taskerLogout(@Field(Constants.TAG_USER_ID) userId: String?): Call<HashMap<String, String>>


    @GET(Constants.TAG_TASKER + "/dashboard/{user_id}")
    fun getDashboard(@Path("user_id") taskerId: String): Call<DashboardResponse>

    @FormUrlEncoded
    @POST(Constants.TAG_TASKER + "/media")
    fun getMyFiles(@FieldMap requestMap: HashMap<String, String>): Call<FilesResponse>

    @FormUrlEncoded
    @POST(Constants.TAG_TASKER + "/media")
    fun getPortfolio(@FieldMap requestMap: HashMap<String, String>): Call<TaskerProfileResponse>

    @Multipart
    @POST(Constants.TAG_TASKER + "/mediaupload")
    fun uploadFile(
        @Part filePart: MultipartBody.Part,
        @Part(Constants.TAG_USER_ID) userId: RequestBody,
        @Part(Constants.TAG_TYPE) type: RequestBody,
        @Part(Constants.TAG_NAME) name: RequestBody,
    ): Call<HashMap<String, String>>

    @FormUrlEncoded
    @POST(Constants.TAG_TASKER + "/deletemedia")
    fun removeFile(
        @Field(Constants.TAG_USER_ID) userId: String,
        @Field(Constants.TAG_MEDIA_ID) fileId: String
    ): Call<HashMap<String, String>>

    @FormUrlEncoded
    @POST(Constants.TAG_TASKER + "/servicecategories")
    fun getMyServiceCategory(@Field(Constants.TAG_USER_ID) userId: String): Call<MyServiceCategoryResponse>

    @FormUrlEncoded
    @POST(Constants.TAG_TASKER + "/services")
    fun getTaskerAllServices(
        @FieldMap requestMap: HashMap<String, String>
    ): Call<ServiceResponse>

    @FormUrlEncoded
    @POST(Constants.TAG_TASKER + "/addservice")
    fun addServices(@FieldMap requestMap: HashMap<String, String>): Call<HashMap<String, String>>

    @FormUrlEncoded
    @POST(Constants.TAG_TASKER + "/deleteservice")
    fun deleteService(@FieldMap requestMap: HashMap<String, String>): Call<HashMap<String, String>>

    @GET("reviews/" + Constants.TAG_TASKER + "/{reviewId}/{page}/{limit}")
    fun getTaskerReviews(
        @Path("reviewId") reviewId: String,
        @Path("page") page: Int,
        @Path("limit") limit: Int
    ): Call<ReviewsResponse>

    @GET("helps/" + Constants.TAG_TASKER)
    fun getTaskerHelps(): Call<HelpResponse>

    @FormUrlEncoded
    @POST(Constants.TAG_TASKER + "/bookings")
    fun getTaskerBookings(@FieldMap requestMap: HashMap<String, String>): Call<MyBookingsResponse>

    @FormUrlEncoded
    @POST(Constants.TAG_TASKER + "/bookingdetails")
    fun getTaskerBookingDetails(
        @Field("booking_id") bookingId: String,
        @Field("user_id") userId: String
    ): Call<BookingDetailsResponse>

    @FormUrlEncoded
    @POST(Constants.TAG_TASKER + "/bookingstatus")
    fun changeTaskerBookStatus(@FieldMap requestMap: HashMap<String, String>): Call<HashMap<String, String>>

    @GET(Constants.TAG_TASKER + "/chats/{user_id}/" + Constants.TAG_ANDROID)
    fun getTaskerChats(
        @Path("user_id") userId: String
    ): Call<ChatsResponse>

    @GET(Constants.TAG_TASKER + "/messages/{user_id}/{limit}/{offset}")
    fun getTaskerMessages(
        @Path("user_id") userId: String?,
        @Path("limit") limit: String,
        @Path("offset") offset: String
    ): Call<MessageResponse>

    @POST(Constants.TAG_TASKER + "/needs")
    fun getTaskerNeeds(
        @Field("user_id") userId: String,
        @Field("limit") limit: String,
        @Field("offset") offset: String
    ): Call<MyNeedsResponse>

    @Multipart
    @POST(Constants.TAG_TASKER + "/chatupload")
    fun uploadTaskerChat(
        @Part filePart: MultipartBody.Part,
        @Part(Constants.TAG_USER_ID) userId: RequestBody,
    ): Call<HashMap<String, String>>

    @FormUrlEncoded
    @POST(Constants.TAG_TASKER + "/browseneeds")
    fun browseNeeds(@FieldMap requestMap: HashMap<String, String>): Call<BrowseNeedsResponse>

    @FormUrlEncoded
    @POST(Constants.TAG_TASKER + "/chatinfo")
    fun getTaskerChatInfo(@FieldMap requestMap: HashMap<String, String>): Call<ChatInfoResponse>

    @FormUrlEncoded
    @POST(Constants.TAG_TASKER + "/createchat")
    fun createTaskerChat(
        @Field("user_id") userId: String,
        @Field("booking_id") bookingId: String,
    ): Call<HashMap<String, String>>


    @GET(Constants.TAG_TASKER + "/notifications/{user_id}/{offset}/{limit}")
    fun getTaskerNotifications(
        @Path("user_id") userId: String,
        @Path("offset") offset: String,
        @Path("limit") limit: String
    ): Call<NotificationResponse>

    @GET(Constants.TAG_TASKER + "/stripeurl/{tasker_id}"/*/{token}""*/)
    fun getStripeUrl(
        @Path("tasker_id") userId: String/*@Path("token") token: String*/
    ): Call<HashMap<String, String>>

    @GET(Constants.TAG_TASKER + "/stripestatus/{tasker_id}")
    fun getStripeStatus(
        @Path("tasker_id") userId: String
    ): Call<HashMap<String, String>>

    @GET(Constants.TAG_TASKER + "/stripeurl/{tasker_id}/{taskerToken}")
    fun accountConnection(
        @Path("tasker_id") userId: String,
        @Path("taskerToken") offset: String
    ): Call<HashMap<String,String>>

    @GET(Constants.TAG_TASKER + "/mapconnectaccount/{taskerId}/{taskerToken}")
    fun mapConnectAccount(
        @Path("taskerId") userId: String,
        @Path("taskerToken") offset: String
    ): Call<HashMap<String,String>>


    @GET("adminnotifications/" + Constants.TAG_TASKER + "/" + Constants.TAG_ANDROID + "/{limit}/{offset}")
    fun getTaskerAdminChats(
        @Path("limit") limit: String,
        @Path("offset") offset: String
    ): Call<AdminMessageResponse>

    @Multipart
    @POST(Constants.TAG_TASKER + "/audioupload")
    fun uploadTaskerAudio(
        @Part filePart: MultipartBody.Part,
        @Part(Constants.TAG_USER_ID) userId: RequestBody,
    ): Call<HashMap<String, String>>
    @FormUrlEncoded
    @POST(Constants.TAG_USER + "/deletestatus")
    fun deleteStatus(
        @Field("user_id") userId: String,
        @Field("tasker_id") taskerId: String,
    ): Call<HashMap<String, String>>

    @GET(Constants.TAG_TASKER + "/mapconnectaccount/{taskerId}")
    fun mapConnectAccount1(
        @Path("taskerId") userId: String
    ): Call<HashMap<String,String>>
}