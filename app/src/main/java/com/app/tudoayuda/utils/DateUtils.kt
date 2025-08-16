package com.app.tudoayuda.utils

import android.annotation.SuppressLint
import android.content.Context
import com.app.tudoayuda.helper.LocaleManager
import java.text.DateFormat
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.*


object DateUtils {

    val TAG = DateUtils::class.java.simpleName
    const val UTC_DATE_PATTERN = "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'"
    const val UI_DATE_PATTERN = "dd.MMM.yyyy - HH:mm"
    const val UI_TIME_PATTERN = "hh:mm a"

    fun getInUTCFormat(timeInMillis: Long): String {
        val utcFormat: DateFormat = SimpleDateFormat(UTC_DATE_PATTERN, Locale.ENGLISH)
        val utcZone = TimeZone.getTimeZone("UTC")
        utcFormat.timeZone = utcZone
        val myDate = Date(timeInMillis)
        val newDate = utcFormat.format(myDate)
        return newDate
    }

    fun getDateInUIFormat(timeInMillis: Long): String? {
        val utcFormat: DateFormat = SimpleDateFormat(UI_DATE_PATTERN, Locale.ENGLISH)
        val utcZone = TimeZone.getTimeZone("UTC")
        utcFormat.timeZone = utcZone
        val myDate = Date(timeInMillis)
        val newDate = utcFormat.format(myDate)
        return newDate
    }

    fun getDateInUIFormat(utcDate: String): String {
        var uiDate: Date = Date()
        val utcFormat: DateFormat = SimpleDateFormat(UTC_DATE_PATTERN, Locale.ENGLISH)
        val uiFormat: DateFormat = SimpleDateFormat(UI_DATE_PATTERN, Locale.ENGLISH)
        val utcZone = TimeZone.getTimeZone("UTC")
        utcFormat.timeZone = utcZone
        try {
            uiDate = utcFormat.parse(utcDate)
            return uiFormat.format(uiDate)
        } catch (e: ParseException) {
            e.printStackTrace()
        } catch (e: NullPointerException) {
            e.printStackTrace()
        }
        return ""
    }

    fun getChatTime(utcDate: String, mContext: Context): String {
        val smsTime = Calendar.getInstance()
        smsTime.timeZone = TimeZone.getDefault()
        smsTime.timeInMillis = getTimeFromUTC(utcDate)
        val timeFormat = SimpleDateFormat("h:mm", Locale.ENGLISH)
        val hourFormat = SimpleDateFormat("aa", LocaleManager.getLocale(mContext.resources))
        return timeFormat.format(Date(smsTime.timeInMillis)).toString() + " " + hourFormat.format(
            Date(smsTime.timeInMillis)
        )
    }

    fun getChatDateTime(utcDate: String, context: Context): String {
        val smsTime = Calendar.getInstance()
        smsTime.timeZone = TimeZone.getDefault()
        smsTime.timeInMillis = getTimeFromUTC(utcDate)
        val dateFormat = SimpleDateFormat(UI_DATE_PATTERN, Locale.ENGLISH)
        val timeFormat = SimpleDateFormat("h:mm", Locale.ENGLISH)
        val hourFormat = SimpleDateFormat("aa", LocaleManager.getLocale(context.resources))

        return dateFormat.format(Date(smsTime.timeInMillis)) + " " + timeFormat.format(Date(smsTime.timeInMillis))
            .toString() + " " + hourFormat.format(
            Date(smsTime.timeInMillis)
        )
    }

    fun getTimeAgo(context: Context, utcTime: String?): String? {
        var inputDate = Date()
        if (utcTime != null && !utcTime.isEmpty()) {
            @SuppressLint("SimpleDateFormat") val simpleDateFormat =
                SimpleDateFormat(UTC_DATE_PATTERN)
            simpleDateFormat.timeZone = TimeZone.getTimeZone("UTC")
            try {
                inputDate = simpleDateFormat.parse(utcTime)
            } catch (e: ParseException) {
                e.printStackTrace()
            }
        }
        val smsTime = Calendar.getInstance()
        val calendar = Calendar.getInstance()
        smsTime.timeZone = TimeZone.getDefault()
        smsTime.time = inputDate
        return if (calendar[Calendar.DATE] === smsTime[Calendar.DATE]) {
            val dateFormat = SimpleDateFormat("hh:mm", Locale.ENGLISH)
            val timeFormat = SimpleDateFormat("a", LocaleManager.getLocale(context.resources))
            dateFormat.format(smsTime.timeInMillis)
                .toString() + " " + timeFormat.format(smsTime.timeInMillis)
        } /*else if (calendar[Calendar.DATE] - smsTime[Calendar.DATE] === 1) {
            context.getString(R.string.yesterday)
        }*/ else {
            val dateFormat = SimpleDateFormat(UI_DATE_PATTERN, Locale.ENGLISH)
            dateFormat.format(smsTime.timeInMillis)
        }
    }

    fun getBookingDate(utcDate: String): String {
        var uiDate: Date = Date()
        val uiFormat: DateFormat = SimpleDateFormat(UI_DATE_PATTERN, Locale.ENGLISH)
        val utcFormat: DateFormat = SimpleDateFormat(UTC_DATE_PATTERN, Locale.ENGLISH)
        val utcZone = TimeZone.getTimeZone("UTC")
        utcFormat.timeZone = utcZone
        try {
            uiDate = utcFormat.parse(utcDate)
            return uiFormat.format(uiDate)
        } catch (e: ParseException) {
            e.printStackTrace()
        } catch (e: NullPointerException) {
            e.printStackTrace()
        }
        return ""
    }

    fun getLastSeenTime(mContext: Context, utcDate: String): String {
        var uiDate: Date = Date()
        val dateFormat: DateFormat = SimpleDateFormat("$UI_DATE_PATTERN hh:mm", Locale.ENGLISH)
        val amPmFormat: DateFormat =
            SimpleDateFormat("a", LocaleManager.getLocale(mContext.resources))
        val utcFormat: DateFormat = SimpleDateFormat(UTC_DATE_PATTERN, Locale.ENGLISH)
        val utcZone = TimeZone.getTimeZone("UTC")
        utcFormat.timeZone = utcZone
        try {
            uiDate = utcFormat.parse(utcDate)
            return dateFormat.format(uiDate) + " " + amPmFormat.format(uiDate)
        } catch (e: ParseException) {
            e.printStackTrace()
        } catch (e: NullPointerException) {
            e.printStackTrace()
        }
        return ""
    }

    fun getTimeFromUTC(utcDate: String): Long {
        val utcFormat: DateFormat = SimpleDateFormat(UTC_DATE_PATTERN, Locale.ENGLISH)
        val utcZone = TimeZone.getTimeZone("UTC")
        utcFormat.timeZone = utcZone
        var myDate = Date()
        try {
            myDate = utcFormat.parse(utcDate)
        } catch (e: ParseException) {
            e.printStackTrace()
        }
        return myDate.time
    }
}