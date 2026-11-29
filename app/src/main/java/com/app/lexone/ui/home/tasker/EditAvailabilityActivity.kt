package com.app.lexone.ui.home.tasker

import android.app.TimePickerDialog
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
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

    private var currentTimezone: String = TimeZone.getDefault().id
    private var bufferMinutes: Int = 15
    private var minNoticeMinutes: Int = 60
    private var bookingWindowDays: Int = 30
    private var isDefault: Boolean = false

    private val slotDurations = listOf(30, 45, 60, 90)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEditAvailabilityBinding.inflate(layoutInflater)
        setContentView(binding.root)

        initView()
        loadAvailability()
    }

    private fun initView() {
        val toolbarBinding = ActivityToolbarBinding.bind(binding.toolBar.root)
        toolbarBinding.txtTitle.text = getString(R.string.availability)
        if (LocaleManager.isRTL()) toolbarBinding.btnBack.rotation = 180f
        toolbarBinding.btnBack.setOnClickListener { onBackPressed() }

        // Setup slot duration spinner
        val durationLabels = slotDurations.map { "$it min" }
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, durationLabels)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spinnerSlotDuration.adapter = adapter
        binding.spinnerSlotDuration.setSelection(2) // Default 60 min

        binding.txtTimezone.text = currentTimezone
        binding.btnUseDeviceTimezone.setOnClickListener {
            currentTimezone = TimeZone.getDefault().id
            binding.txtTimezone.text = currentTimezone
        }

        binding.btnSave.setOnClickListener { saveAvailability() }
    }

    private fun loadAvailability() {
        ApiClient.createWebService(WebApiInterface::class.java)
            .getAvailability(GetSet.getUserId())
            .enqueue(object : Callback<AvailabilityResponse> {
                override fun onResponse(call: Call<AvailabilityResponse>, response: Response<AvailabilityResponse>) {
                    if (response.isSuccessful && response.body()?.availability != null) {
                        val avail = response.body()!!.availability!!
                        currentTimezone = avail.timezone ?: TimeZone.getDefault().id
                        bufferMinutes = avail.bufferMinutes ?: 15
                        minNoticeMinutes = avail.minNoticeMinutes ?: 60
                        bookingWindowDays = avail.bookingWindowDays ?: 30
                        isDefault = avail.isDefault ?: false

                        binding.txtTimezone.text = currentTimezone
                        binding.cardDefaultNotice.visibility = if (isDefault) View.VISIBLE else View.GONE

                        val durIndex = slotDurations.indexOf(avail.slotDuration).let { if (it >= 0) it else 2 }
                        binding.spinnerSlotDuration.setSelection(durIndex)

                        setupDays(avail.weeklyWindows)
                    } else {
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

        // Always show all 7 days (0 = Sunday to 6 = Saturday)
        for (day in 0..6) {
            val window = windows.find { it.dayOfWeek == day }
            val config = DayConfig(
                enabled = window?.enabled ?: (day in 1..5 && windows.isEmpty()), // default 1..5 if empty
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
        val hour = parts.getOrNull(0)?.toIntOrNull() ?: 9
        val minute = parts.getOrNull(1)?.toIntOrNull() ?: 0

        TimePickerDialog(this, { _, h, m ->
            val formatted = String.format(Locale.US, "%02d:%02d", h, m)
            onTimeSelected(formatted)
        }, hour, minute, true).show()
    }

    private fun saveAvailability() {
        // Validate end time is after start time for all enabled days
        for ((day, config) in dayConfigs) {
            if (config.enabled && !isEndTimeAfterStartTime(config.startTime, config.endTime)) {
                AppUtils.makeToast(getString(R.string.invalid_time_range) + " (" + getDayName(day) + ")")
                return
            }
        }

        // Always send all 7 days with enabled = false for days off
        val windows = (0..6).map { day ->
            val config = dayConfigs[day] ?: DayConfig(enabled = false, startTime = "09:00", endTime = "18:00")
            AvailabilityWindow(
                dayOfWeek = day,
                startTime = config.startTime,
                endTime = config.endTime,
                enabled = config.enabled
            )
        }

        val selectedSlotDuration = slotDurations.getOrElse(binding.spinnerSlotDuration.selectedItemPosition) { 60 }

        val update = LawyerAvailability(
            taskerId = GetSet.getUserId(),
            timezone = currentTimezone,
            slotDuration = selectedSlotDuration,
            bufferMinutes = bufferMinutes,
            minNoticeMinutes = minNoticeMinutes,
            bookingWindowDays = bookingWindowDays,
            isDefault = false,
            weeklyWindows = windows
        )

        ApiClient.createWebService(WebApiInterface::class.java)
            .updateAvailability(GetSet.getUserId(), update)
            .enqueue(object : Callback<AvailabilityResponse> {
                override fun onResponse(call: Call<AvailabilityResponse>, response: Response<AvailabilityResponse>) {
                    if (response.isSuccessful) {
                        AppUtils.makeToast(getString(R.string.saved_successfully))
                        finish()
                    } else {
                        AppUtils.makeToast(getString(R.string.something_went_wrong))
                    }
                }

                override fun onFailure(call: Call<AvailabilityResponse>, t: Throwable) {
                    AppUtils.makeToast(getString(R.string.something_went_wrong))
                }
            })
    }

    private fun getDayName(day: Int): String = when (day) {
        0 -> getString(R.string.sunday)
        1 -> getString(R.string.monday)
        2 -> getString(R.string.tuesday)
        3 -> getString(R.string.wednesday)
        4 -> getString(R.string.thursday)
        5 -> getString(R.string.friday)
        6 -> getString(R.string.saturday)
        else -> ""
    }

    override fun onNetworkStateChanged(isConnected: Boolean) {}

    companion object {
        fun isEndTimeAfterStartTime(startTime: String, endTime: String): Boolean {
            val startParts = startTime.split(":")
            val endParts = endTime.split(":")
            if (startParts.size < 2 || endParts.size < 2) return false
            val startMin = (startParts[0].toIntOrNull() ?: 0) * 60 + (startParts[1].toIntOrNull() ?: 0)
            val endMin = (endParts[0].toIntOrNull() ?: 0) * 60 + (endParts[1].toIntOrNull() ?: 0)
            return endMin > startMin
        }
    }

    data class DayConfig(var enabled: Boolean, var startTime: String, var endTime: String)
}
