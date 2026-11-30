package com.app.lexone.ui.home.profile.tasker

import android.os.Bundle
import android.view.View
import com.app.lexone.R
import com.app.lexone.api.ApiClient
import com.app.lexone.api.WebApiInterface
import com.app.lexone.app.BaseActivity
import com.app.lexone.databinding.ActivityAccountPlanBinding
import com.app.lexone.databinding.ActivityToolbarBinding
import com.app.lexone.helper.LocaleManager
import com.app.lexone.model.PlanResponse
import com.app.lexone.model.SubscriptionInfo
import com.app.lexone.model.SubscriptionMeResponse
import com.app.lexone.utils.AppUtils
import com.app.lexone.utils.GetSet
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class AccountPlanActivity : BaseActivity() {

    private lateinit var binding: ActivityAccountPlanBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAccountPlanBinding.inflate(layoutInflater)
        setContentView(binding.root)

        initView()
        loadSubscriptionOrPlan()
    }

    private fun initView() {
        val toolbarBinding = ActivityToolbarBinding.bind(binding.toolBar.root)
        toolbarBinding.txtTitle.text = getString(R.string.account_plan)
        if (LocaleManager.isRTL()) toolbarBinding.btnBack.rotation = 180f
        toolbarBinding.btnBack.setOnClickListener { onBackPressed() }

        // Keep Basic choice only per Google Play Payments Policy
        binding.btnChooseBasic.setOnClickListener { updatePlan("basic") }
        binding.btnChoosePro.isEnabled = false
    }

    private fun loadSubscriptionOrPlan() {
        ApiClient.createWebService(WebApiInterface::class.java)
            .getMySubscription()
            .enqueue(object : Callback<SubscriptionMeResponse> {
                override fun onResponse(call: Call<SubscriptionMeResponse>, response: Response<SubscriptionMeResponse>) {
                    val sub = response.body()?.subscription
                    if (response.isSuccessful && sub != null) {
                        renderSubscription(sub)
                    } else {
                        loadFallbackPlan()
                    }
                }

                override fun onFailure(call: Call<SubscriptionMeResponse>, t: Throwable) {
                    loadFallbackPlan()
                }
            })
    }

    private fun renderSubscription(sub: SubscriptionInfo) {
        val planName = sub.plan ?: "basic"
        val statusText = sub.status ?: "active"

        binding.trialCard.visibility = View.VISIBLE
        var untilText = "Plan: ${planName.uppercase()} ($statusText)"
        if (sub.cancelAtPeriodEnd == true && !sub.currentPeriodEnd.isNullOrBlank()) {
            val formattedDate = try { sub.currentPeriodEnd.substring(0, 10) } catch (e: Exception) { sub.currentPeriodEnd }
            untilText += " - until $formattedDate"
        }
        binding.txtTrialRemaining.text = untilText

        if (planName.equals("pro", ignoreCase = true)) {
            binding.btnChooseBasic.text = "Switch to Basic"
            binding.btnChooseBasic.isEnabled = true
            binding.btnChoosePro.text = "Current Plan"
            binding.btnChoosePro.isEnabled = false
        } else {
            binding.btnChooseBasic.text = "Current Plan"
            binding.btnChooseBasic.isEnabled = false
            binding.btnChoosePro.text = "Pro"
            binding.btnChoosePro.isEnabled = false
        }
    }

    private fun loadFallbackPlan() {
        ApiClient.createWebService(WebApiInterface::class.java)
            .getPlan(GetSet.getUserId())
            .enqueue(object : Callback<PlanResponse> {
                override fun onResponse(call: Call<PlanResponse>, response: Response<PlanResponse>) {
                    if (response.isSuccessful && response.body() != null) {
                        renderPlan(response.body()!!)
                    }
                }

                override fun onFailure(call: Call<PlanResponse>, t: Throwable) {
                    AppUtils.makeToast(getString(R.string.something_went_wrong))
                }
            })
    }

    private fun renderPlan(res: PlanResponse) {
        if (res.plan == "trial") {
            binding.trialCard.visibility = View.VISIBLE
            binding.txtTrialRemaining.text = "${res.trialDaysRemaining} days remaining"
        } else {
            binding.trialCard.visibility = View.GONE
        }

        binding.storageProgress.max = res.storageLimitMb
        binding.storageProgress.progress = res.storageUsedMb
        binding.txtStorageUsage.text = "${res.storageUsedMb}MB of ${res.storageLimitMb}MB used"

        if (res.plan == "basic") {
            binding.btnChooseBasic.text = "Current Plan"
            binding.btnChooseBasic.isEnabled = false
            binding.btnChoosePro.text = "Pro"
            binding.btnChoosePro.isEnabled = false
        } else if (res.plan == "pro") {
            binding.btnChooseBasic.text = "Switch to Basic"
            binding.btnChooseBasic.isEnabled = true
            binding.btnChoosePro.text = "Current Plan"
            binding.btnChoosePro.isEnabled = false
        }
    }

    private fun updatePlan(plan: String) {
        ApiClient.createWebService(WebApiInterface::class.java)
            .updatePlan(GetSet.getUserId(), plan)
            .enqueue(object : Callback<PlanResponse> {
                override fun onResponse(call: Call<PlanResponse>, response: Response<PlanResponse>) {
                    if (response.isSuccessful) {
                        AppUtils.makeToast("Plan updated successfully")
                        loadSubscriptionOrPlan()
                    }
                }

                override fun onFailure(call: Call<PlanResponse>, t: Throwable) {
                    AppUtils.makeToast("Failed to update plan")
                }
            })
    }

    override fun onNetworkStateChanged(isConnected: Boolean) {}
}
