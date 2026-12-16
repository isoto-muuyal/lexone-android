package com.app.lexone.model

import com.google.gson.annotations.SerializedName

data class BaseResponse(
    @SerializedName("status_code") val statusCode: Int,
    @SerializedName("message") val message: String? = null,
    @SerializedName("authorized") val authorized: Boolean? = null,
    @SerializedName("feature") val feature: String? = null
)

data class DespachoRosterResponse(
    @SerializedName("status_code") val statusCode: Int,
    @SerializedName("assistant") val assistant: Assistant,
    @SerializedName("lawyers") val lawyers: List<LawyerRoster>,
    // office members without a cédula (no seat, hidden from lawyer search); sign in with PIN like lawyers
    @SerializedName("staff") val staff: List<LawyerRoster>? = null
) {
    data class Assistant(
        @SerializedName("user_id") val userId: String,
        @SerializedName("name") val name: String
    )

    data class LawyerRoster(
        @SerializedName("user_id") val userId: String,
        @SerializedName("name") val name: String,
        @SerializedName("email") val email: String,
        @SerializedName("areas_of_expertise") val areasOfExpertise: List<String>?,
        @SerializedName("status") val status: Int,
        @SerializedName("member_type") val memberType: String? = null,
        @SerializedName("cedula_verified") val cedulaVerified: Boolean? = null,
        @SerializedName("cedula_number") val cedulaNumber: String? = null,
        @SerializedName("cedula_profession") val cedulaProfession: String? = null
    )
}

data class AddLawyerResponse(
    @SerializedName("status_code") val statusCode: Int,
    @SerializedName("user_id") val userId: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("email") val email: String? = null,
    @SerializedName("message") val message: String? = null,
    @SerializedName("lawyer_seat_price") val lawyerSeatPrice: String? = null,
    @SerializedName("error_code") val errorCode: String? = null,
    @SerializedName("member_type") val memberType: String? = null,
    @SerializedName("cedula_verified") val cedulaVerified: Boolean? = null,
    @SerializedName("cedula_number") val cedulaNumber: String? = null
)

// POST cedula/verify (see LexOneWeb-API/CedulaVerification.md)
data class CedulaVerifyResponse(
    @SerializedName("status_code") val statusCode: Int,
    @SerializedName("error_code") val errorCode: String? = null,
    @SerializedName("message") val message: String? = null,
    @SerializedName("verification_token") val verificationToken: String? = null,
    @SerializedName("cedula") val cedula: CedulaInfo? = null
)

data class CedulaInfo(
    @SerializedName("numero") val numero: String? = null,
    @SerializedName("nombre_completo") val nombreCompleto: String? = null,
    @SerializedName("profesion") val profesion: String? = null,
    @SerializedName("institucion") val institucion: String? = null,
    @SerializedName("anio_registro") val anioRegistro: Int? = null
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
    @SerializedName("assigned_tasker_ids") val assignedTaskerIds: List<String>? = null,
    @SerializedName("settlement_notes") val settlementNotes: String? = null,
    @SerializedName("closed_at") val closedAt: String? = null,
    // Client's app account; set when the case was created from their appointment.
    @SerializedName("client_user_id") val clientUserId: String? = null
)

data class CaseDocument(
    @SerializedName("doc_id") val docId: String,
    @SerializedName("type") val type: String,
    @SerializedName("version") val version: Int,
    @SerializedName("file_name") val fileName: String,
    @SerializedName("file_url") val fileUrl: String,
    @SerializedName("date") val date: String,
    // Visible to the client in "Mis documentos".
    @SerializedName("shared_with_client") val sharedWithClient: Boolean = false
)

data class CaseDetailResponse(
    @SerializedName("status_code") val statusCode: Int,
    @SerializedName("case") val case: Case
)

data class CaseActivitiesResponse(
    @SerializedName("status_code") val statusCode: Int,
    @SerializedName("activities") val activities: List<CaseActivity>
)

data class CaseActivityResponse(
    @SerializedName("status_code") val statusCode: Int,
    @SerializedName("activity") val activity: CaseActivity
)

data class CaseActivity(
    @SerializedName("activity_id") val activityId: String,
    @SerializedName("description") val description: String,
    @SerializedName("date") val date: String,
    @SerializedName("status") val status: String,
    @SerializedName("created_at") val createdAt: String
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

data class PlanResponse(
    @SerializedName("status_code") val statusCode: Int,
    @SerializedName("plan") val plan: String,
    @SerializedName("trial_ends_at") val trialEndsAt: String?,
    @SerializedName("trial_days_remaining") val trialDaysRemaining: Int?,
    @SerializedName("storage_used_mb") val storageUsedMb: Int,
    @SerializedName("storage_limit_mb") val storageLimitMb: Int
)

data class SearchLawyersResponse(
    @SerializedName("status_code") val statusCode: Int,
    @SerializedName("lawyers") val lawyers: List<Lawyer>
)

data class Lawyer(
    @SerializedName("user_id") val userId: String,
    @SerializedName("name") val name: String,
    @SerializedName("about") val about: String,
    @SerializedName("rating") val rating: Double?,
    @SerializedName("location") val location: String,
    @SerializedName("user_image") val userImage: String?,
    @SerializedName("plan") val plan: String
)

data class AvailableSlotsResponse(
    @SerializedName("status_code") val statusCode: Int,
    @SerializedName("timezone") val timezone: String,
    @SerializedName("slots") val slots: List<TimeSlot>
)

data class TimeSlot(
    @SerializedName("start_at") val startAt: String, // ISO date
    @SerializedName("end_at") val endAt: String,
    @SerializedName("local_date") val localDate: String,
    @SerializedName("local_start_time") val localStartTime: String,
    @SerializedName("local_end_time") val localEndTime: String,
    @SerializedName("status") val status: String? = null // available, busy, unavailable
)

data class AvailabilityResponse(
    @SerializedName("status_code") val statusCode: Int,
    @SerializedName("availability") val availability: LawyerAvailability
)

data class LawyerAvailability(
    @SerializedName("tasker_id") val taskerId: String? = null,
    @SerializedName("timezone") val timezone: String? = null,
    @SerializedName("slot_duration_minutes") val slotDuration: Int = 60,
    @SerializedName("buffer_minutes") val bufferMinutes: Int? = 15,
    @SerializedName("min_notice_minutes") val minNoticeMinutes: Int? = 60,
    @SerializedName("booking_window_days") val bookingWindowDays: Int? = 30,
    @SerializedName("is_default") val isDefault: Boolean? = false,
    @SerializedName("weekly_windows") val weeklyWindows: List<AvailabilityWindow> = emptyList()
)

data class AvailabilityWindow(
    @SerializedName("day_of_week") val dayOfWeek: Int, // 0 Sunday, 6 Saturday
    @SerializedName("start_time") val startTime: String, // "HH:MM"
    @SerializedName("end_time") val endTime: String,
    @SerializedName("enabled") val enabled: Boolean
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

data class AgentRequest(
    @SerializedName("message") val message: String,
    @SerializedName("history") val history: List<AgentChatMessage> = emptyList(),
    @SerializedName("location") val location: String = ""
)

data class AgentChatMessage(
    @SerializedName("role") val role: String,
    @SerializedName("text") val text: String
)

data class AgentResponse(
    @SerializedName("status_code") val statusCode: Int? = null,
    @SerializedName("type") val type: String? = null,
    @SerializedName("reply") val reply: String? = null,
    @SerializedName("message") val message: String? = null,
    @SerializedName("lawyers") val lawyers: List<AgentLawyer>? = null,
    @SerializedName("authorized") val authorized: Boolean? = null,
    @SerializedName("feature") val feature: String? = null
)

data class AgentLawyer(
    @SerializedName("user_id") val userId: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("about") val about: String? = null,
    @SerializedName("rating") val rating: String? = null,
    @SerializedName("location") val location: String? = null,
    @SerializedName("user_image") val userImage: String? = null,
    @SerializedName("plan") val plan: String? = null
)

data class SubscriptionMeResponse(
    @SerializedName("status_code") val statusCode: Int? = null,
    @SerializedName("subscription") val subscription: SubscriptionInfo? = null,
    @SerializedName("authorized") val authorized: Boolean? = null,
    @SerializedName("feature") val feature: String? = null,
    @SerializedName("message") val message: String? = null
)

data class SubscriptionInfo(
    @SerializedName("plan") val plan: String? = null,
    @SerializedName("status") val status: String? = null,
    @SerializedName("current_period_end") val currentPeriodEnd: String? = null,
    @SerializedName("cancel_at_period_end") val cancelAtPeriodEnd: Boolean? = null
)

// ---- App config, banners, client documents (see LexOneWeb-API/Endpoints.md) ----

data class AppConfigResponse(
    @SerializedName("status_code") val statusCode: Int,
    @SerializedName("certification_url") val certificationUrl: String? = null,
    @SerializedName("constancia_url") val constanciaUrl: String? = null
)

data class HomeBanner(
    @SerializedName("banner_id") val bannerId: String? = null,
    @SerializedName("image") val image: String? = null,
    @SerializedName("url") val url: String? = null
)

data class HomeBannersResponse(
    @SerializedName("status_code") val statusCode: Int,
    @SerializedName("banners") val banners: List<HomeBanner>? = null
)

data class ClientOwnDocument(
    @SerializedName("document_id") val documentId: String,
    @SerializedName("file_name") val fileName: String? = null,
    @SerializedName("content_type") val contentType: String? = null,
    @SerializedName("size_bytes") val sizeBytes: Long? = null,
    @SerializedName("created_at") val createdAt: String? = null
)

data class ClientSharedDocument(
    @SerializedName("case_id") val caseId: String,
    @SerializedName("doc_id") val docId: String,
    @SerializedName("reference_id") val referenceId: String? = null,
    @SerializedName("lawyer_name") val lawyerName: String? = null,
    @SerializedName("file_name") val fileName: String? = null,
    @SerializedName("date") val date: String? = null
)

data class ClientDocumentsResponse(
    @SerializedName("status_code") val statusCode: Int,
    @SerializedName("message") val message: String? = null,
    @SerializedName("my_documents") val myDocuments: List<ClientOwnDocument>? = null,
    @SerializedName("shared_documents") val sharedDocuments: List<ClientSharedDocument>? = null
)

data class SignedUrlResponse(
    @SerializedName("status_code") val statusCode: Int,
    @SerializedName("message") val message: String? = null,
    @SerializedName("url") val url: String? = null
)
