package com.app.lexone.model

import com.google.gson.annotations.SerializedName

data class BaseResponse(
    @SerializedName("status_code") val statusCode: Int,
    @SerializedName("message") val message: String? = null
)

data class DespachoRosterResponse(
    @SerializedName("status_code") val statusCode: Int,
    @SerializedName("assistant") val assistant: Assistant,
    @SerializedName("lawyers") val lawyers: List<LawyerRoster>
) {
    data class Assistant(
        @SerializedName("user_id") val userId: String,
        @SerializedName("name") val name: String
    )

    data class LawyerRoster(
        @SerializedName("user_id") val userId: String,
        @SerializedName("name") val name: String,
        @SerializedName("email") val email: String,
        @SerializedName("areas_of_expertise") val areasOfExpertise: List<String>,
        @SerializedName("status") val status: Int
    )
}

data class AddLawyerResponse(
    @SerializedName("status_code") val statusCode: Int,
    @SerializedName("user_id") val userId: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("email") val email: String? = null,
    @SerializedName("message") val message: String? = null,
    @SerializedName("lawyer_seat_price") val lawyerSeatPrice: String? = null
)

data class ClientsResponse(
    @SerializedName("status_code") val statusCode: Int,
    @SerializedName("clients") val clients: List<Client>
)

data class Client(
    @SerializedName("client_id") val clientId: String,
    @SerializedName("name") val name: String,
    @SerializedName("email") val email: String,
    @SerializedName("phone") val phone: String,
    @SerializedName("address") val address: String,
    @SerializedName("case_ids") val caseIds: List<String>,
    @SerializedName("notes") val notes: String? = null
)

data class ClientDetailResponse(
    @SerializedName("status_code") val statusCode: Int,
    @SerializedName("client") val client: Client
)

data class CasesResponse(
    @SerializedName("status_code") val statusCode: Int,
    @SerializedName("cases") val cases: List<Case>
)

data class Case(
    @SerializedName("case_id") val caseId: String,
    @SerializedName("reference_id") val referenceId: String,
    @SerializedName("client_id") val clientId: String?,
    @SerializedName("client_name") val clientName: String?,
    @SerializedName("description") val description: String?,
    @SerializedName("status") val status: String,
    @SerializedName("created_date") val createdDate: String,
    @SerializedName("documents") val documents: List<CaseDocument>,
    @SerializedName("tasker_id") val taskerId: String,
    @SerializedName("assigned_tasker_ids") val assignedTaskerIds: List<String>? = null
)

data class CaseDocument(
    @SerializedName("doc_id") val docId: String,
    @SerializedName("type") val type: String,
    @SerializedName("version") val version: Int,
    @SerializedName("file_name") val fileName: String,
    @SerializedName("file_url") val fileUrl: String,
    @SerializedName("date") val date: String
)

data class CaseDetailResponse(
    @SerializedName("status_code") val statusCode: Int,
    @SerializedName("case") val case: Case
)

data class ColleaguesResponse(
    @SerializedName("status_code") val statusCode: Int,
    @SerializedName("colleagues") val colleagues: List<Colleague>
) {
    data class Colleague(
        @SerializedName("user_id") val userId: String,
        @SerializedName("name") val name: String,
        @SerializedName("email") val email: String
    )
}

data class UploadDocumentResponse(
    @SerializedName("status_code") val statusCode: Int,
    @SerializedName("document") val document: CaseDocument
)

data class AppointmentsResponse(
    @SerializedName("status_code") val statusCode: Int,
    @SerializedName("appointments") val appointments: List<Appointment>
)

data class Appointment(
    @SerializedName("appointment_id") val appointmentId: String,
    @SerializedName("title") val title: String,
    @SerializedName("client_id") val clientId: String?,
    @SerializedName("client_name") val clientName: String,
    @SerializedName("case_id") val caseId: String?,
    @SerializedName("reference_id") val referenceId: String?,
    @SerializedName("start_at") val startAt: String,
    @SerializedName("end_at") val endAt: String,
    @SerializedName("timezone") val timezone: String,
    @SerializedName("type") val type: String,
    @SerializedName("link") val link: String?,
    @SerializedName("location") val location: String?,
    @SerializedName("notes") val notes: String,
    @SerializedName("status") val status: String,
    @SerializedName("payment_method") val paymentMethod: String,
    @SerializedName("payment_status") val paymentStatus: String,
    @SerializedName("price_amount") val priceAmount: Int,
    @SerializedName("currency") val currency: String,
    @SerializedName("paid_at") val paidAt: String?
)
