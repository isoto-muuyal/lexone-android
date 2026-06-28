package com.app.lexone.ui.home.tasker

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.app.lexone.R
import com.app.lexone.api.ApiClient
import com.app.lexone.api.WebApiInterface
import com.app.lexone.app.BaseActivity
import com.app.lexone.databinding.ActivityCalendarBinding
import com.app.lexone.databinding.ActivityToolbarBinding
import com.app.lexone.databinding.ItemAppointmentBinding
import com.app.lexone.helper.LocaleManager
import com.app.lexone.model.Appointment
import com.app.lexone.model.AppointmentsResponse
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
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val displayFormat = SimpleDateFormat("MMMM dd, yyyy", Locale.US)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCalendarBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val now = Calendar.getInstance()
        selectedDate = dateFormat.format(now.time)
        binding.txtDate.text = displayFormat.format(now.time)

        initView()
        loadAppointments()
    }

    private fun initView() {
        val toolbarBinding = ActivityToolbarBinding.bind(binding.toolBar.root)
        toolbarBinding.txtTitle.text = "Calendar"
        if (LocaleManager.isRTL()) toolbarBinding.btnBack.rotation = 180f
        toolbarBinding.btnBack.setOnClickListener { onBackPressed() }

        binding.calendarView.setOnDateChangeListener { _, year, month, dayOfMonth ->
            val cal = Calendar.getInstance()
            cal.set(year, month, dayOfMonth)
            selectedDate = dateFormat.format(cal.time)
            binding.txtDate.text = displayFormat.format(cal.time)
            loadAppointments()
        }
    }

    private fun loadAppointments() {
        ApiClient.createWebService(WebApiInterface::class.java)
            .getAppointments(GetSet.getUserId()) // For now fetching all, then filtering locally or updating API
            .enqueue(object : Callback<AppointmentsResponse> {
                override fun onResponse(call: Call<AppointmentsResponse>, response: Response<AppointmentsResponse>) {
                    if (response.isSuccessful && response.body() != null) {
                        val all = response.body()!!.appointments
                        // Filter by selected date (simple string prefix match for startAt)
                        val filtered = all.filter { it.startAt.startsWith(selectedDate) }
                        renderAppointments(filtered)
                    }
                }

                override fun onFailure(call: Call<AppointmentsResponse>, t: Throwable) {
                    AppUtils.makeToast(getString(R.string.something_went_wrong))
                }
            })
    }

    private fun renderAppointments(list: List<Appointment>) {
        if (list.isEmpty()) {
            binding.nullLay.parentLay.visibility = View.VISIBLE
            binding.rvAppointments.visibility = View.GONE
        } else {
            binding.nullLay.parentLay.visibility = View.GONE
            binding.rvAppointments.visibility = View.VISIBLE
            binding.rvAppointments.adapter = AppointmentAdapter(list)
        }
    }

    override fun onNetworkStateChanged(isConnected: Boolean) {}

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
            holder.itemBinding.txtStatus.text = item.paymentStatus.uppercase()
            
            // Extract time from ISO string
            try {
                val time = item.startAt.substring(11, 16)
                holder.itemBinding.txtTime.text = time
            } catch (e: Exception) {
                holder.itemBinding.txtTime.text = "--:--"
            }
        }

        override fun getItemCount(): Int = list.size
    }
}