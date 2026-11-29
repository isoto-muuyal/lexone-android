package com.app.lexone.ui.home.tasker

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.app.lexone.R
import com.app.lexone.api.ApiClient
import com.app.lexone.api.WebApiInterface
import com.app.lexone.app.BaseActivity
import com.app.lexone.databinding.ActivityCalendarBinding
import com.app.lexone.databinding.ActivityToolbarBinding
import com.app.lexone.databinding.BottomSheetAppointmentDetailBinding
import com.app.lexone.databinding.ItemAppointmentBinding
import com.app.lexone.databinding.ItemAvailabilitySlotBinding
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.app.lexone.helper.LocaleManager
import com.app.lexone.model.*
import com.app.lexone.utils.AppUtils
import com.app.lexone.utils.GetSet
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.text.SimpleDateFormat
import java.util.*

class CalendarActivity : BaseActivity() {

    private lateinit var binding: ActivityCalendarBinding
    private var selectedDate: String = ""
    private var selectedDayOfWeek: Int = 1
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val displayFormat = SimpleDateFormat("MMMM dd, yyyy", Locale.US)

    private var weeklyAvailability: LawyerAvailability? = null
    private val appointments = mutableListOf<Appointment>()
    private val serverSlots = mutableListOf<TimeSlot>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCalendarBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val now = Calendar.getInstance()
        selectedDate = dateFormat.format(now.time)
        selectedDayOfWeek = now.get(Calendar.DAY_OF_WEEK) - 1
        binding.txtDate.text = displayFormat.format(now.time)

        initView()
        loadData()
    }

    private fun initView() {
        val toolbarBinding = ActivityToolbarBinding.bind(binding.toolBar.root)
        toolbarBinding.txtTitle.text = getString(R.string.my_calendar)
        if (LocaleManager.isRTL()) toolbarBinding.btnBack.rotation = 180f
        toolbarBinding.btnBack.setOnClickListener { onBackPressed() }

        binding.btnEditAvailability.setOnClickListener {
            val intent = Intent(this, EditAvailabilityActivity::class.java)
            startActivity(intent)
        }

        binding.calendarView.setOnDateChangeListener { _, year, month, dayOfMonth ->
            val cal = Calendar.getInstance()
            cal.set(year, month, dayOfMonth)
            selectedDate = dateFormat.format(cal.time)
            selectedDayOfWeek = cal.get(Calendar.DAY_OF_WEEK) - 1
            binding.txtDate.text = displayFormat.format(cal.time)
            loadData()
        }
    }

    private fun loadData() {
        loadAvailability()
        loadAppointments()
        loadServerSlots()
    }

    private fun loadAvailability() {
        ApiClient.createWebService(WebApiInterface::class.java)
            .getAvailability(GetSet.getUserId())
            .enqueue(object : Callback<AvailabilityResponse> {
                override fun onResponse(call: Call<AvailabilityResponse>, response: Response<AvailabilityResponse>) {
                    if (response.isSuccessful && response.body() != null) {
                        weeklyAvailability = response.body()!!.availability
                        updateSlots()
                    }
                }
                override fun onFailure(call: Call<AvailabilityResponse>, t: Throwable) {}
            })
    }

    private fun loadAppointments() {
        ApiClient.createWebService(WebApiInterface::class.java)
            .getAppointments(GetSet.getUserId())
            .enqueue(object : Callback<AppointmentsResponse> {
                override fun onResponse(call: Call<AppointmentsResponse>, response: Response<AppointmentsResponse>) {
                    if (response.isSuccessful && response.body() != null) {
                        appointments.clear()
                        appointments.addAll(response.body()!!.appointments)

                        // Hide cancelled appointments from the active agenda list
                        val filtered = appointments.filter {
                            it.startAt.startsWith(selectedDate) &&
                                    it.status != "cancelada" &&
                                    it.status != "cancelled"
                        }
                        renderAppointments(filtered)
                        updateSlots()
                    }
                }

                override fun onFailure(call: Call<AppointmentsResponse>, t: Throwable) {}
            })
    }

    private fun loadServerSlots() {
        ApiClient.createWebService(WebApiInterface::class.java)
            .getDashboardSlots(GetSet.getUserId(), selectedDate)
            .enqueue(object : Callback<AvailableSlotsResponse> {
                override fun onResponse(call: Call<AvailableSlotsResponse>, response: Response<AvailableSlotsResponse>) {
                    if (response.isSuccessful && response.body() != null) {
                        serverSlots.clear()
                        serverSlots.addAll(response.body()!!.slots)
                        updateSlots()
                    }
                }
                override fun onFailure(call: Call<AvailableSlotsResponse>, t: Throwable) {}
            })
    }

    private fun updateSlots() {
        val slots = mutableListOf<TimeSlotUIModel>()

        if (serverSlots.isNotEmpty()) {
            serverSlots.forEach { slot ->
                val isBusy = slot.status == "busy"
                val isEnabled = slot.status == "available"
                slots.add(TimeSlotUIModel(slot.localStartTime, isEnabled, isBusy))
            }
        } else {
            for (h in 8..20) {
                for (m in listOf(0, 30)) {
                    val timeStr = String.format(Locale.US, "%02d:%02d", h, m)

                    val isEnabled = weeklyAvailability?.weeklyWindows?.any {
                        it.dayOfWeek == selectedDayOfWeek && it.startTime <= timeStr && it.endTime > timeStr && it.enabled
                    } ?: false

                    val isBusy = appointments.any {
                        it.startAt.startsWith(selectedDate) && it.startAt.contains(timeStr) && it.status != "cancelled" && it.status != "cancelada"
                    }

                    slots.add(TimeSlotUIModel(timeStr, isEnabled, isBusy))
                }
            }
        }

        binding.rvSlots.adapter = SlotsAdapter(slots)
    }

    private fun renderAppointments(list: List<Appointment>) {
        if (list.isEmpty()) {
            binding.rvAppointments.visibility = View.GONE
        } else {
            binding.rvAppointments.visibility = View.VISIBLE
            binding.rvAppointments.adapter = AppointmentAdapter(list)
        }
    }

    data class TimeSlotUIModel(
        val time: String,
        val isEnabled: Boolean,
        val isBusy: Boolean
    )

    override fun onNetworkStateChanged(isConnected: Boolean) {}

    inner class SlotsAdapter(private val list: List<TimeSlotUIModel>) :
        RecyclerView.Adapter<SlotsAdapter.ViewHolder>() {

        inner class ViewHolder(val itemBinding: ItemAvailabilitySlotBinding) :
            RecyclerView.ViewHolder(itemBinding.root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            return ViewHolder(ItemAvailabilitySlotBinding.inflate(LayoutInflater.from(parent.context), parent, false))
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val item = list[position]
            holder.itemBinding.txtTime.text = item.time
            when {
                item.isBusy -> holder.itemBinding.txtTime.setTextColor(ContextCompat.getColor(this@CalendarActivity, R.color.chatColorRed))
                item.isEnabled -> holder.itemBinding.txtTime.setTextColor(ContextCompat.getColor(this@CalendarActivity, R.color.colorBlack))
                else -> holder.itemBinding.txtTime.setTextColor(ContextCompat.getColor(this@CalendarActivity, R.color.colorSecondaryText))
            }
        }
        override fun getItemCount(): Int = list.size
    }

    inner class AppointmentAdapter(private val list: List<Appointment>) :
        RecyclerView.Adapter<AppointmentAdapter.ViewHolder>() {

        inner class ViewHolder(val itemBinding: ItemAppointmentBinding) :
            RecyclerView.ViewHolder(itemBinding.root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            return ViewHolder(
                ItemAppointmentBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            )
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val item = list[position]
            holder.itemBinding.txtTitle.text = item.title
            holder.itemBinding.txtClient.text = "Client: ${item.clientName}"
            holder.itemBinding.txtStatus.text = getStatusLabel(item.status)

            try {
                val time = item.startAt.substring(11, 16)
                holder.itemBinding.txtTime.text = time
            } catch (e: Exception) {
                holder.itemBinding.txtTime.text = "--:--"
            }

            holder.itemBinding.root.setOnClickListener {
                showAppointmentDetail(item)
            }
        }

        override fun getItemCount(): Int = list.size
    }

    private fun getStatusLabel(status: String): String {
        return when (status.lowercase()) {
            "completada", "completed" -> getString(R.string.mark_completed)
            "no_asistio", "no_show" -> getString(R.string.mark_no_show)
            "cancelada", "cancelled" -> getString(R.string.cancel_appointment)
            else -> status.uppercase()
        }
    }

    private fun showAppointmentDetail(appt: Appointment) {
        val sheetBinding = BottomSheetAppointmentDetailBinding.inflate(layoutInflater)
        val dialog = BottomSheetDialog(this, R.style.BottomSheetDialog)
        dialog.setContentView(sheetBinding.root)

        sheetBinding.txtTitle.text = appt.title
        sheetBinding.txtDateTime.text = try {
            "${appt.startAt.substring(0, 10)} ${appt.startAt.substring(11, 16)}"
        } catch (e: Exception) {
            appt.startAt
        }
        sheetBinding.txtClient.text = appt.clientName
        sheetBinding.txtType.text = appt.type.replace("-", " ").replaceFirstChar { it.uppercase() }
        sheetBinding.txtNotes.text = if (appt.notes.isBlank()) "No notes" else appt.notes
        sheetBinding.txtStatus.text = getStatusLabel(appt.status)

        // Set status badge color
        when (appt.status.lowercase()) {
            "completada", "completed" -> sheetBinding.txtStatus.setBackgroundColor(ContextCompat.getColor(this, R.color.colorGreenText))
            "no_asistio", "no_show", "cancelada", "cancelled" -> sheetBinding.txtStatus.setBackgroundColor(ContextCompat.getColor(this, R.color.chatColorRed))
            else -> sheetBinding.txtStatus.setBackgroundColor(ContextCompat.getColor(this, R.color.colorAccent))
        }

        // Action: Call Client
        sheetBinding.btnCallClient.setOnClickListener {
            dialog.dismiss()
            val phone = if (appt.notes.contains("+")) {
                appt.notes.filter { it.isDigit() || it == '+' }
            } else ""
            if (phone.isNotBlank()) {
                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
                startActivity(intent)
            } else {
                AppUtils.makeToast("Client contact info unavailable")
            }
        }

        // Action: Mark Completed
        sheetBinding.btnMarkCompleted.setOnClickListener {
            dialog.dismiss()
            updateStatus(appt.appointmentId, "completada")
        }

        // Action: Mark No-Show
        sheetBinding.btnMarkNoShow.setOnClickListener {
            dialog.dismiss()
            updateStatus(appt.appointmentId, "no_asistio")
        }

        // Action: Cancel Appointment with Confirmation
        sheetBinding.btnCancel.setOnClickListener {
            dialog.dismiss()
            AlertDialog.Builder(this)
                .setTitle(R.string.cancel_appointment)
                .setMessage(R.string.confirm_cancel_appointment)
                .setPositiveButton(android.R.string.ok) { confirmDialog, _ ->
                    confirmDialog.dismiss()
                    updateStatus(appt.appointmentId, "cancelada")
                }
                .setNegativeButton(android.R.string.cancel) { confirmDialog, _ ->
                    confirmDialog.dismiss()
                }
                .show()
        }

        dialog.show()
    }

    private fun updateStatus(appointmentId: String, newStatus: String) {
        ApiClient.createWebService(WebApiInterface::class.java)
            .updateAppointmentStatus(appointmentId, newStatus)
            .enqueue(object : Callback<BaseResponse> {
                override fun onResponse(call: Call<BaseResponse>, response: Response<BaseResponse>) {
                    if (response.isSuccessful) {
                        AppUtils.makeToast(getString(R.string.saved_successfully))
                        loadAppointments()
                    } else {
                        AppUtils.makeToast(getString(R.string.something_went_wrong))
                    }
                }

                override fun onFailure(call: Call<BaseResponse>, t: Throwable) {
                    AppUtils.makeToast(getString(R.string.something_went_wrong))
                }
            })
    }
}
