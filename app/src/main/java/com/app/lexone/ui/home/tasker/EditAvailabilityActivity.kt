package com.app.lexone.ui.home.tasker

import android.app.TimePickerDialog
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AlertDialog
import com.app.lexone.R
import com.app.lexone.api.ApiClient
import com.app.lexone.api.WebApiInterface
import com.app.lexone.app.BaseActivity
import com.app.lexone.databinding.ActivityEditAvailabilityBinding
import com.app.lexone.databinding.ActivityToolbarBinding
import com.app.lexone.databinding.ItemAvailabilityDayBinding
import com.app.lexone.helper.LocaleManager
import com.app.lexone.model.*
import com.app.lexone.utils.AppUtils
import com.app.lexone.utils.GetSet
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.util.*

class EditAvailabilityActivity : BaseActivity() {

    private lateinit var binding: ActivityEditAvailabilityBinding
    private val dayConfigs = mutableMapOf<Int, DayConfig>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEditAvailabilityBinding.inflate(layoutInflater)
        setContentView(binding.root)

        initView()
        loadAvailability()
    }

    private fun initView() {
        val toolbarBinding = ActivityToolbarBinding.bind(binding.toolBar.root)
        toolbarBinding.txtTitle.text = "Availability"
        if (LocaleManager.isRTL()) toolbarBinding.btnBack.rotation = 180f
        toolbarBinding.btnBack.setOnClickListener { onBackPressed() }

        binding.btnSave.setOnClickListener { saveAvailability() }
    }

    private fun loadAvailability() {
        ApiClient.createWebService(WebApiInterface::class.java)
            .getAvailability(GetSet.getUserId())
            .enqueue(object : Callback<AvailabilityResponse> {
                override fun onResponse(call: Call<AvailabilityResponse>, response: Response<AvailabilityResponse>) {
                    if (response.isSuccessful && response.body() != null) {
                        val windows = response.body()!!.availability.weeklyWindows
                        setupDays(windows)
                    } else {
                        // Default setup for Mon-Fri if no data
                        setupDays(emptyList())
                    }
                }

                override fun onFailure(call: Call<AvailabilityResponse>, t: Throwable) {
                    setupDays(emptyList())
                }
            })
    }

    private fun setupDays(windows: List<AvailabilityWindow>) {
        binding.daysContainer.removeAllViews()
        dayConfigs.clear()

        // BACKLOG ITEM 10: Mon-Fri only (Day 1 to 5)
        for (day in 1..5) {
            val window = windows.find { it.dayOfWeek == day }
            val config = DayConfig(
                enabled = window?.enabled ?: false,
                startTime = window?.startTime ?: "09:00",
                endTime = window?.endTime ?: "18:00"
            )
            dayConfigs[day] = config
            addDayView(day, config)
        }
    }

    private fun addDayView(day: Int, config: DayConfig) {
        val dayBinding = ItemAvailabilityDayBinding.inflate(layoutInflater, binding.daysContainer, true)
        dayBinding.txtDayName.text = getDayName(day)
        dayBinding.switchEnabled.isChecked = config.enabled
        dayBinding.txtStartTime.text = config.startTime
        dayBinding.txtEndTime.text = config.endTime
        
        dayBinding.timeContainer.visibility = if (config.enabled) View.VISIBLE else View.GONE

        dayBinding.switchEnabled.setOnCheckedChangeListener { _, isChecked ->
            config.enabled = isChecked
            dayBinding.timeContainer.visibility = if (isChecked) View.VISIBLE else View.GONE
        }

        dayBinding.txtStartTime.setOnClickListener {
            showTimePicker(config.startTime) { time ->
                config.startTime = time
                dayBinding.txtStartTime.text = time
            }
        }

        dayBinding.txtEndTime.setOnClickListener {
            showTimePicker(config.endTime) { time ->
                config.endTime = time
                dayBinding.txtEndTime.text = time
            }
        }
    }

    private fun showTimePicker(currentTime: String, onTimeSelected: (String) -> Unit) {
        val parts = currentTime.split(":")
        val hour = parts[0].toInt()
        val minute = parts[1].toInt()

        TimePickerDialog(this, { _, h, m ->
            val formatted = String.format(Locale.US, "%02d:%02d", h, m)
            onTimeSelected(formatted)
        }, hour, minute, true).show()
    }

    private fun saveAvailability() {
        val windows = dayConfigs.map { (day, config) ->
            AvailabilityWindow(
                dayOfWeek = day,
                startTime = config.startTime,
                endTime = config.endTime,
                enabled = config.enabled
            )
        }

        val update = LawyerAvailability(
            taskerId = GetSet.getUserId(),
            timezone = TimeZone.getDefault().id,
            slotDuration = 60,
            weeklyWindows = windows
        )

        ApiClient.createWebService(WebApiInterface::class.java)
            .updateAvailability(GetSet.getUserId(), update)
            .enqueue(object : Callback<AvailabilityResponse> {
                override fun onResponse(call: Call<AvailabilityResponse>, response: Response<AvailabilityResponse>) {
                    if (response.isSuccessful) {
                        AppUtils.makeToast("Availability saved")
                        finish()
                    }
                }
                override fun onFailure(call: Call<AvailabilityResponse>, t: Throwable) {
                    AppUtils.makeToast("Failed to save")
                }
            })
    }

    private fun getDayName(day: Int): String = when(day) {
        0 -> "Sunday"
        1 -> "Monday"
        2 -> "Tuesday"
        3 -> "Wednesday"
        4 -> "Thursday"
        5 -> "Friday"
        6 -> "Saturday"
        else -> ""
    }

    override fun onNetworkStateChanged(isConnected: Boolean) {}

    data class DayConfig(var enabled: Boolean, var startTime: String, var endTime: String)

    data class TimeSlot(val time: String, val isEnabled: Boolean, val isBusy: Boolean)
}