package com.app.lexone.model

import com.google.gson.annotations.SerializedName

// Lawyer CRM ("Administración de clientes"). API: lexone-api src/routes/crm.js.

data class CrmClient(
    @SerializedName("crm_id") val crmId: String,
    @SerializedName("kind") val kind: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("email") val email: String? = null,
    @SerializedName("phone") val phone: String? = null,
    @SerializedName("address") val address: String? = null,
    @SerializedName("status") val status: String? = null,
    @SerializedName("cases_count") val casesCount: Int = 0,
    @SerializedName("open_cases_count") val openCasesCount: Int = 0,
    @SerializedName("last_activity_at") val lastActivityAt: String? = null,
    @SerializedName("next_appointment_at") val nextAppointmentAt: String? = null,
    @SerializedName("notes") val notes: String? = null,
    @SerializedName("cases") val cases: List<CrmCase>? = null,
    @SerializedName("appointments") val appointments: List<CrmAppointment>? = null
)

data class CrmCase(
    @SerializedName("case_id") val caseId: String,
    @SerializedName("reference_id") val referenceId: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("status") val status: String? = null,
    @SerializedName("created_date") val createdDate: String? = null
)

data class CrmAppointment(
    @SerializedName("appointment_id") val appointmentId: String,
    @SerializedName("title") val title: String? = null,
    @SerializedName("start_at") val startAt: String? = null,
    @SerializedName("status") val status: String? = null
)

data class CrmLead(
    @SerializedName("lead_id") val leadId: String,
    @SerializedName("user_id") val userId: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("email") val email: String? = null,
    @SerializedName("phone") val phone: String? = null,
    @SerializedName("sources") val sources: List<String>? = null,
    @SerializedName("subject") val subject: String? = null,
    @SerializedName("last_contact_at") val lastContactAt: String? = null,
    @SerializedName("consultation_id") val consultationId: String? = null,
    @SerializedName("next_appointment_at") val nextAppointmentAt: String? = null
)

data class CrmEvent(
    @SerializedName("event_id") val eventId: String,
    @SerializedName("kind") val kind: String? = null,
    @SerializedName("title") val title: String? = null,
    @SerializedName("client_name") val clientName: String? = null,
    @SerializedName("start_at") val startAt: String? = null,
    @SerializedName("all_day") val allDay: Boolean = false,
    @SerializedName("status") val status: String? = null,
    @SerializedName("case_id") val caseId: String? = null,
    @SerializedName("case_reference") val caseReference: String? = null
)

data class CrmClientsResponse(
    @SerializedName("status_code") val statusCode: Int,
    @SerializedName("message") val message: String? = null,
    @SerializedName("clients") val clients: List<CrmClient>? = null
)

data class CrmClientResponse(
    @SerializedName("status_code") val statusCode: Int,
    @SerializedName("message") val message: String? = null,
    @SerializedName("client") val client: CrmClient? = null
)

data class CrmLeadsResponse(
    @SerializedName("status_code") val statusCode: Int,
    @SerializedName("message") val message: String? = null,
    @SerializedName("leads") val leads: List<CrmLead>? = null
)

data class CrmEventsResponse(
    @SerializedName("status_code") val statusCode: Int,
    @SerializedName("message") val message: String? = null,
    @SerializedName("events") val events: List<CrmEvent>? = null
)

data class CrmFeedResponse(
    @SerializedName("status_code") val statusCode: Int,
    @SerializedName("message") val message: String? = null,
    @SerializedName("enabled") val enabled: Boolean = false,
    @SerializedName("feed_url") val feedUrl: String? = null,
    @SerializedName("google_calendar_url") val googleCalendarUrl: String? = null
)
