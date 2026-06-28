package com.app.lexone.api

import com.app.lexone.model.*
import com.app.lexone.utils.Constants
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Call
import retrofit2.http.*

interface WebApiInterface {

    @FormUrlEncoded
    @POST(Constants.PATH_DESPACHO_SIGNUP)
    fun despachoSignUp(@FieldMap requestMap: HashMap<String, String>): Call<ProfileResponse>

    @FormUrlEncoded
    @POST(Constants.PATH_DESPACHO_SIGNIN)
    fun despachoSignIn(@FieldMap requestMap: HashMap<String, String>): Call<ProfileResponse>

    @GET(Constants.PATH_DESPACHO_ROSTER)
    fun getDespachoRoster(): Call<DespachoRosterResponse>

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

    @GET(Constants.PATH_APPOINTMENTS + "/{tasker_id}")
    fun getAppointments(@Path("tasker_id") taskerId: String): Call<AppointmentsResponse>
}
