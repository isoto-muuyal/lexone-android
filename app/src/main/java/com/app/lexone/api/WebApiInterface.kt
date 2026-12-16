package com.app.lexone.api

import com.app.lexone.model.*
import com.app.lexone.utils.Constants
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Call
import retrofit2.http.*

interface WebApiInterface {

    // Cédula profesional verification before adding a lawyer to a law office (no auth needed).
    @Multipart
    @POST("cedula/verify")
    fun verifyCedula(
        @Part file: MultipartBody.Part,
        @PartMap params: HashMap<String, RequestBody>
    ): Call<CedulaVerifyResponse>

    @FormUrlEncoded
    @POST(Constants.PATH_DESPACHO_SIGNUP)
    fun despachoSignUp(@FieldMap requestMap: HashMap<String, String>): Call<ProfileResponse>

    @FormUrlEncoded
    @POST(Constants.PATH_DESPACHO_SIGNIN)
    fun despachoSignIn(@FieldMap requestMap: HashMap<String, String>): Call<ProfileResponse>

    @FormUrlEncoded
    @PUT("despacho/profile")
    fun updateDespachoProfile(@FieldMap params: HashMap<String, String>): Call<ProfileResponse>

    @GET(Constants.PATH_DESPACHO_ROSTER)
    fun getDespachoRoster(): Call<DespachoRosterResponse>

    @FormUrlEncoded
    @POST("despacho/assistantsignin")
    fun despachoAssistantSignIn(@FieldMap requestMap: HashMap<String, String>): Call<ProfileResponse>

    @FormUrlEncoded
    @POST(Constants.PATH_DESPACHO_LAWYER_SIGNIN)
    fun despachoLawyerSignIn(@FieldMap requestMap: HashMap<String, String>): Call<ProfileResponse>

    @Multipart
    @POST(Constants.PATH_DESPACHO_ADD_LAWYER)
    fun addLawyer(
        @PartMap params: HashMap<String, RequestBody>,
        @Part files: List<MultipartBody.Part>
    ): Call<AddLawyerResponse>

    @GET(Constants.PATH_CLIENTS + "/{tasker_id}")
    fun getClients(@Path("tasker_id") taskerId: String): Call<ClientsResponse>

    @GET(Constants.PATH_CLIENTS + "/{tasker_id}/{client_id}")
    fun getClientDetail(
        @Path("tasker_id") taskerId: String,
        @Path("client_id") clientId: String
    ): Call<ClientDetailResponse>

    @FormUrlEncoded
    @PUT(Constants.PATH_CLIENTS + "/{client_id}/notes")
    fun saveClientNotes(
        @Path("client_id") clientId: String,
        @Field("tasker_id") taskerId: String,
        @Field("notes") notes: String
    ): Call<BaseResponse>

    @GET(Constants.PATH_CASES + "/{tasker_id}")
    fun getCases(@Path("tasker_id") taskerId: String): Call<CasesResponse>

    @GET(Constants.PATH_CASES + "/{tasker_id}/{case_id}")
    fun getCaseDetail(
        @Path("tasker_id") taskerId: String,
        @Path("case_id") caseId: String
    ): Call<CaseDetailResponse>

    @FormUrlEncoded
    @PUT(Constants.PATH_CASES + "/{case_id}")
    fun updateCase(
        @Path("case_id") caseId: String,
        @FieldMap params: HashMap<String, String>
    ): Call<CaseDetailResponse>

    @FormUrlEncoded
    @POST(Constants.PATH_CASES)
    fun createCase(@FieldMap params: HashMap<String, String>): Call<CaseDetailResponse>

    @GET(Constants.PATH_CASES + "/{tasker_id}/colleagues")
    fun getColleagues(@Path("tasker_id") taskerId: String): Call<ColleaguesResponse>

    @FormUrlEncoded
    @POST(Constants.PATH_CASES + "/{case_id}/assign")
    fun assignCase(
        @Path("case_id") caseId: String,
        @Field("tasker_id") taskerId: String,
        @Field("assigned_tasker_ids") assignedTaskerIds: List<String>
    ): Call<CaseDetailResponse>

    @Multipart
    @POST(Constants.PATH_CASES + "/{case_id}/documents")
    fun uploadDocument(
        @Path("case_id") caseId: String,
        @Part("tasker_id") taskerId: RequestBody,
        @Part("doc_type") docType: RequestBody,
        @Part file: MultipartBody.Part
    ): Call<UploadDocumentResponse>

    @GET("tasker/activities/{tasker_id}")
    fun getGlobalActivities(
        @Path("tasker_id") taskerId: String
    ): Call<CaseActivitiesResponse>

    @GET(Constants.PATH_CASES + "/{case_id}/activities")
    fun getCaseActivities(
        @Path("case_id") caseId: String,
        @Query("tasker_id") taskerId: String
    ): Call<CaseActivitiesResponse>

    @FormUrlEncoded
    @POST(Constants.PATH_CASES + "/{case_id}/activities")
    fun createCaseActivity(
        @Path("case_id") caseId: String,
        @FieldMap params: HashMap<String, String>
    ): Call<CaseActivityResponse>

    @FormUrlEncoded
    @PUT(Constants.PATH_CASES + "/{case_id}/activities/{activity_id}")
    fun updateCaseActivity(
        @Path("case_id") caseId: String,
        @Path("activity_id") activityId: String,
        @FieldMap params: HashMap<String, String>
    ): Call<CaseActivityResponse>

    @DELETE(Constants.PATH_CASES + "/{case_id}/activities/{activity_id}")
    fun deleteCaseActivity(
        @Path("case_id") caseId: String,
        @Path("activity_id") activityId: String,
        @Query("tasker_id") taskerId: String
    ): Call<BaseResponse>

    @GET(Constants.PATH_APPOINTMENTS + "/{tasker_id}")
    fun getAppointments(@Path("tasker_id") taskerId: String): Call<AppointmentsResponse>

    @FormUrlEncoded
    @PUT("tasker/appointments/{appointment_id}")
    fun updateAppointmentStatus(
        @Path("appointment_id") appointmentId: String,
        @Field("status") status: String
    ): Call<BaseResponse>

    @GET("tasker/{tasker_id}/availability")
    fun getAvailability(@Path("tasker_id") taskerId: String): Call<AvailabilityResponse>

    @PUT("tasker/{tasker_id}/availability")
    fun updateAvailability(
        @Path("tasker_id") taskerId: String,
        @Body availability: LawyerAvailability
    ): Call<AvailabilityResponse>

    @POST("lawyers/agent")
    fun sendAgentMessage(@Body request: AgentRequest): Call<AgentResponse>

    @GET("lawyers/search")
    fun searchLawyers(@Query("q") query: String? = null): Call<SearchLawyersResponse>

    // Lawyer: share/unshare a case document with the client linked to the case.
    @PUT(Constants.PATH_CASES + "/{case_id}/documents/{doc_id}/share")
    fun shareCaseDocument(
        @Path("case_id") caseId: String,
        @Path("doc_id") docId: String,
        @Body body: HashMap<String, Any>
    ): Call<BaseResponse>

    // Lawyer: signed download URL for a case document (format=json instead of a redirect).
    @GET(Constants.PATH_CASES + "/{case_id}/documents/{doc_id}/download")
    fun getCaseDocumentUrl(
        @Path("case_id") caseId: String,
        @Path("doc_id") docId: String,
        @Query("tasker_id") taskerId: String,
        @Query("format") format: String = "json"
    ): Call<SignedUrlResponse>

    // Admin-managed: "Solicitar certificación" link on the login screen (public, no auth).
    @GET("app-config")
    fun getAppConfig(): Call<AppConfigResponse>

    // Admin-managed home banners (public, no auth).
    @GET("banners")
    fun getBanners(): Call<HomeBannersResponse>

    // Client "Mis documentos": own files + documents shared by lawyers in the client's cases.
    @GET("user/documents")
    fun getClientDocuments(): Call<ClientDocumentsResponse>

    @Multipart
    @POST("user/documents")
    fun uploadClientDocument(@Part file: MultipartBody.Part): Call<BaseResponse>

    @GET("user/documents/{document_id}/download")
    fun getClientDocumentUrl(@Path("document_id") documentId: String): Call<SignedUrlResponse>

    @DELETE("user/documents/{document_id}")
    fun deleteClientDocument(@Path("document_id") documentId: String): Call<BaseResponse>

    @GET("user/cases/{case_id}/documents/{doc_id}/download")
    fun getSharedDocumentUrl(
        @Path("case_id") caseId: String,
        @Path("doc_id") docId: String
    ): Call<SignedUrlResponse>

    @GET("lawyers/{tasker_id}/available-slots")
    fun getAvailableSlots(
        @Path("tasker_id") taskerId: String,
        @Query("from") from: String,
        @Query("to") to: String,
        @Query("type") type: String = "online",
        @Query("include_booked") includeBooked: Int = 1
    ): Call<AvailableSlotsResponse>

    @GET("subscription/me")
    fun getMySubscription(): Call<SubscriptionMeResponse>

    @GET("tasker/plan/{tasker_id}")
    fun getPlan(@Path("tasker_id") taskerId: String): Call<PlanResponse>

    @GET("tasker/{tasker_id}/slots")
    fun getDashboardSlots(
        @Path("tasker_id") taskerId: String,
        @Query("date") date: String
    ): Call<AvailableSlotsResponse>

    @FormUrlEncoded
    @POST("tasker/plan/{tasker_id}")
    fun updatePlan(
        @Path("tasker_id") taskerId: String,
        @Field("plan") plan: String
    ): Call<PlanResponse>

    // Lawyer CRM ("Administración de clientes"). The lawyer comes from the token.
    @GET("crm/clients")
    fun getCrmClients(@Query("status") status: String? = null): Call<CrmClientsResponse>

    @GET("crm/clients/{crm_id}")
    fun getCrmClient(@Path("crm_id") crmId: String): Call<CrmClientResponse>

    @GET("crm/leads")
    fun getCrmLeads(): Call<CrmLeadsResponse>

    @GET("crm/calendar")
    fun getCrmCalendar(@Query("from") from: String, @Query("to") to: String): Call<CrmEventsResponse>

    @POST("crm/calendar/feed")
    fun createCrmCalendarFeed(): Call<CrmFeedResponse>

    @DELETE("crm/calendar/feed")
    fun deleteCrmCalendarFeed(): Call<CrmFeedResponse>
}
