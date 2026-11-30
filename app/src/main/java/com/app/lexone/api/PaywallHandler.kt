package com.app.lexone.api

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.os.Handler
import android.os.Looper
import com.app.lexone.R
import com.app.lexone.app.App
import com.app.lexone.ui.home.profile.tasker.AccountPlanActivity
import com.app.lexone.utils.AppUtils

object PaywallHandler {
    @Volatile
    private var isDialogShowing = false

    @Volatile
    private var lastDeniedFeature: String? = null

    var onPaywallTriggeredListener: ((statusCode: Int?, message: String?, feature: String?, isDeniedHeader: Boolean) -> Unit)? = null

    fun getDeniedFeature(): String? = lastDeniedFeature

    fun setLastDeniedFeature(feature: String?) {
        lastDeniedFeature = feature
    }

    fun handlePaywall(
        statusCode: Int?,
        message: String?,
        feature: String?,
        isDeniedHeader: Boolean
    ) {
        setLastDeniedFeature(feature)
        onPaywallTriggeredListener?.invoke(statusCode, message, feature, isDeniedHeader)

        val currentActivity = App.getCurrentActivity() ?: return
        if (currentActivity.isFinishing || currentActivity.isDestroyed) return

        if (Looper.myLooper() == Looper.getMainLooper()) {
            showPaywallUI(currentActivity, statusCode, message, isDeniedHeader)
        } else {
            Handler(Looper.getMainLooper()).post {
                showPaywallUI(currentActivity, statusCode, message, isDeniedHeader)
            }
        }
    }

    private fun showPaywallUI(
        activity: Activity,
        statusCode: Int?,
        message: String?,
        isDeniedHeader: Boolean
    ) {
        if (isDialogShowing) return

        if (statusCode == 403) {
            showAccountFrozenDialog(activity, message)
        } else {
            showUpgradePlanDialog(activity, message)
        }
    }

    private fun showUpgradePlanDialog(activity: Activity, serverMessage: String?) {
        isDialogShowing = true
        val title = activity.getString(R.string.paywall_upgrade_plan_title)
        val rawMsg = if (!serverMessage.isNullOrBlank()) serverMessage else activity.getString(R.string.paywall_upgrade_plan_message)
        val msg = AppUtils.lawyerWording(rawMsg)

        val builder = AlertDialog.Builder(activity)
            .setTitle(title)
            .setMessage(msg)
            .setCancelable(false)
            .setPositiveButton(R.string.paywall_view_plans) { dialog, _ ->
                isDialogShowing = false
                dialog.dismiss()
                try {
                    val intent = Intent(activity, AccountPlanActivity::class.java)
                    activity.startActivity(intent)
                } catch (e: Exception) {
                    // Fallback if Plan activity cannot be launched
                }
            }
            .setNegativeButton(android.R.string.cancel) { dialog, _ ->
                isDialogShowing = false
                dialog.dismiss()
            }

        builder.show()
    }

    private fun showAccountFrozenDialog(activity: Activity, serverMessage: String?) {
        isDialogShowing = true
        val title = activity.getString(R.string.paywall_account_frozen_title)
        val rawMsg = if (!serverMessage.isNullOrBlank()) serverMessage else activity.getString(R.string.paywall_account_frozen_message)
        val msg = AppUtils.lawyerWording(rawMsg)

        val builder = AlertDialog.Builder(activity)
            .setTitle(title)
            .setMessage(msg)
            .setCancelable(false)
            .setPositiveButton(android.R.string.ok) { dialog, _ ->
                isDialogShowing = false
                dialog.dismiss()
            }

        builder.show()
    }

    fun resetState() {
        isDialogShowing = false
        lastDeniedFeature = null
        onPaywallTriggeredListener = null
    }
}
