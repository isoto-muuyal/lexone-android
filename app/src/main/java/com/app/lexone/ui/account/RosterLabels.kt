package com.app.lexone.ui.account

import android.content.Context
import com.app.lexone.R
import com.app.lexone.model.DespachoRosterResponse

/** Law-office roster rows: "Name\n✓ Cédula 1234567" for verified lawyers, "Name\nStaff" for staff. */
object RosterLabels {

    fun isStaff(member: DespachoRosterResponse.LawyerRoster): Boolean = member.memberType == "staff"

    fun label(context: Context, member: DespachoRosterResponse.LawyerRoster): String {
        val tag = when {
            isStaff(member) -> context.getString(R.string.member_staff_tag)
            member.cedulaVerified == true && !member.cedulaNumber.isNullOrEmpty() ->
                context.getString(R.string.member_cedula_tag, member.cedulaNumber)
            else -> null
        }
        return if (tag == null) member.name else "${member.name}\n$tag"
    }

    /** Lawyers first, then staff (older APIs return no `staff` array). */
    fun members(roster: DespachoRosterResponse): List<DespachoRosterResponse.LawyerRoster> =
        roster.lawyers + roster.staff.orEmpty()
}
