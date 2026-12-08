package com.app.lexone.ui.home.profile

import android.app.NotificationManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.bumptech.glide.Glide
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.app.lexone.R
import com.app.lexone.api.AdminData
import com.app.lexone.api.ApiClient
import com.app.lexone.api.ApiConstants
import com.app.lexone.api.ApiInterface
import com.app.lexone.databinding.BottomDialogLogoutBinding
import com.app.lexone.databinding.FragmentProfileBinding
import com.app.lexone.helper.LocaleManager
import com.app.lexone.helper.connectivity.NetworkStatus
import com.app.lexone.model.ProfileResponse
import com.app.lexone.ui.help.HelpActivity
import com.app.lexone.ui.home.HomeActivity
import com.app.lexone.ui.home.profile.tasker.AccountPlanActivity
import com.app.lexone.ui.home.profile.tasker.PortfolioActivity
import com.app.lexone.ui.home.profile.tasker.VerificationActivity
import com.app.lexone.ui.home.tasker.CalendarActivity
import com.app.lexone.ui.home.tasker.crm.CrmActivity
import com.app.lexone.ui.home.tasker.CasesActivity
import com.app.lexone.ui.home.tasker.ClientsActivity
import com.app.lexone.ui.image.FullScreenImageActivity
import com.app.lexone.ui.mybookings.MyBookingsActivity
import com.app.lexone.ui.needs.MyNeedsActivity
import com.app.lexone.ui.review.ReviewsActivity
import com.app.lexone.ui.taskerservices.MyCategoryActivity
import com.app.lexone.utils.*
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class ProfileFragment : Fragment() {

    companion object {
        val TAG = ProfileFragment::class.java.simpleName
    }

    private lateinit var activity: HomeActivity
    private lateinit var binding: FragmentProfileBinding
    lateinit var apiInterface: ApiInterface

    override fun onAttach(context: Context) {
        super.onAttach(context)
        if (context is HomeActivity) {
            activity = context
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(R.layout.fragment_profile, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        Log.d(TAG, "onViewCreated() started -> UserID: '${GetSet.getUserId()}', Name: '${GetSet.getName()}', Email: '${GetSet.getEmail()}', UserType: '${PrefUtils.getString(Constants.TAG_USER_TYPE, "")}'")
        
        binding = FragmentProfileBinding.bind(view)
        apiInterface = ApiClient.createService(ApiInterface::class.java)
        activity = requireActivity() as HomeActivity
        
        initView()
        setProfile()
        getUserProfile()
        
        AppUtils.initAd(binding.adLay.adView)
    }

    private fun initView() {
        val userType = PrefUtils.getString(Constants.TAG_USER_TYPE, "")
        Log.d(TAG, "initView() userType: '$userType'")

        if (userType.equals(Constants.TAG_USER)) {
            binding.needsLay.visibility = View.VISIBLE
            binding.serviceLay.visibility = View.GONE
            binding.portfolioLay.visibility = View.GONE
            binding.certificateLay.visibility = View.GONE
            binding.txtBookings.text = getString(R.string.my_bookings)
            binding.txtBookingsHint.text = getString(R.string.amend_your_bookings)
        } else {
            binding.serviceLay.visibility = View.VISIBLE
            binding.portfolioLay.visibility = View.VISIBLE
            binding.certificateLay.visibility = View.VISIBLE
            binding.clientsLay.visibility = View.VISIBLE
            binding.casesLay.visibility = View.VISIBLE
            binding.calendarLay.visibility = View.VISIBLE
            binding.crmLay.visibility = View.VISIBLE
            binding.planLay.visibility = View.VISIBLE
            binding.needsLay.visibility = View.GONE
            binding.txtBookings.text = getString(R.string.my_tasks)
            binding.txtBookingsHint.text = getString(R.string.amend_your_tasks)
        }
        binding.bookingLay.visibility = View.VISIBLE
        initClickListeners()
    }

    private fun initClickListeners() {
        binding.logoutLay.setOnClickListener {
            AppUtils.preventMultiClick(binding.logoutLay)
            showLogoutDialog(
                Constants.TAG_LOGOUT,
                getString(R.string.logout),
                getString(R.string.are_you_sure_logout)
            )
        }

        binding.profileImage.setOnClickListener {
            val intent = Intent(activity.mContext, FullScreenImageActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            intent.putExtra(Constants.TAG_FILE_PATH, GetSet.getUserImage())
            intent.putExtra(Constants.TAG_FROM, Constants.TAG_PROFILE)
            startActivity(intent)
        }

        binding.editLay.setOnClickListener {
            val intent = Intent(activity.mContext, EditProfileActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            startActivity(intent)
        }

        binding.helpLay.setOnClickListener {
            AppUtils.preventMultiClick(binding.helpLay)
            val intent = Intent(activity.mContext, HelpActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            startActivity(intent)
        }

        binding.settingsLay.setOnClickListener {
            AppUtils.preventMultiClick(binding.settingsLay)
            val intent = Intent(activity.mContext, SettingsActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            startActivity(intent)
        }

        binding.clientsLay.setOnClickListener {
            AppUtils.preventMultiClick(binding.clientsLay)
            val intent = Intent(activity.mContext, ClientsActivity::class.java)
            startActivity(intent)
        }

        binding.casesLay.setOnClickListener {
            AppUtils.preventMultiClick(binding.casesLay)
            val intent = Intent(activity.mContext, CasesActivity::class.java)
            startActivity(intent)
        }

        binding.calendarLay.setOnClickListener {
            AppUtils.preventMultiClick(binding.calendarLay)
            val intent = Intent(activity.mContext, CalendarActivity::class.java)
            startActivity(intent)
        }

        binding.crmLay.setOnClickListener {
            AppUtils.preventMultiClick(binding.crmLay)
            startActivity(Intent(activity.mContext, CrmActivity::class.java))
        }

        binding.planLay.setOnClickListener {
            AppUtils.preventMultiClick(binding.planLay)
            val intent = Intent(activity.mContext, AccountPlanActivity::class.java)
            startActivity(intent)
        }

        binding.bookingLay.setOnClickListener {
            AppUtils.preventMultiClick(binding.bookingLay)
            val intent = Intent(activity.mContext, MyBookingsActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            startActivity(intent)
        }

        binding.serviceLay.setOnClickListener {
            AppUtils.preventMultiClick(binding.serviceLay)
            val intent = Intent(activity, MyCategoryActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            intent.putExtra(Constants.TAG_FROM, Constants.TAG_PROFILE)
            intent.putExtra(Constants.TAG_TYPE, Constants.TAG_VIEW)
            startActivity(intent)
        }

        binding.needsLay.setOnClickListener {
            AppUtils.preventMultiClick(binding.needsLay)
            val intent = Intent(activity.mContext, MyNeedsActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            startActivity(intent)
        }

        binding.portfolioLay.setOnClickListener {
            AppUtils.preventMultiClick(binding.portfolioLay)
            val intent = Intent(activity.mContext, PortfolioActivity::class.java)
            intent.putExtra(Constants.TAG_FROM, Constants.TAG_PROFILE)
            intent.putExtra(Constants.TAG_TYPE, Constants.TAG_VIEW)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            startActivity(intent)
        }

        binding.certificateLay.setOnClickListener {
            AppUtils.preventMultiClick(binding.certificateLay)
            val intent = Intent(activity.mContext, VerificationActivity::class.java)
            intent.putExtra(Constants.TAG_FROM, Constants.TAG_PROFILE)
            intent.putExtra(Constants.TAG_TYPE, Constants.TAG_VIEW)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            startActivity(intent)
        }

        binding.ratingLay.setOnClickListener {
            AppUtils.preventMultiClick(binding.ratingLay)
            val intent = Intent(activity, ReviewsActivity::class.java)
            intent.putExtra(Constants.TAG_FROM, Constants.TAG_TASKER)
            intent.putExtra(Constants.TAG_ID, GetSet.getUserId())
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            startActivity(intent)
        }

        binding.inviteLay.setOnClickListener {
            AppUtils.preventMultiClick(binding.inviteLay)
            val sendIntent: Intent = Intent().apply {
                action = Intent.ACTION_SEND
                putExtra(
                    Intent.EXTRA_TEXT,
                    getString(R.string.share_app_description) + " " + AdminData.inviteLink
                )
                type = "text/plain"
            }
            val shareIntent = Intent.createChooser(sendIntent, null)
            startActivity(shareIntent)
        }

        binding.rateUsLay.setOnClickListener {
            AppUtils.preventMultiClick(binding.rateUsLay)
            val URI = Uri.parse("https://play.google.com/store/apps/details?id=${context?.packageName}")
            val myAppLinkToMarket = Intent(Intent.ACTION_VIEW, URI)
            try {
                startActivity(myAppLinkToMarket)
            } catch (e: ActivityNotFoundException) {
                Log.e(TAG, "RateUs activity error: ${e.localizedMessage}")
            }
        }
    }

    private fun setProfile() {
        val name = GetSet.getName()
        val email = GetSet.getEmail()
        val image = GetSet.getUserImage()
        val rating = GetSet.getRating()
        val userType = PrefUtils.getString(Constants.TAG_USER_TYPE, "")

        Log.d(TAG, "setProfile() binding views -> Name: '$name', Email: '$email', UserType: '$userType', Image: '$image'")

        try {
            Glide.with(activity.applicationContext)
                .load(image)
                .error(AppUtils.getProfilePlaceHolder())
                .placeholder(AppUtils.getProfilePlaceHolder())
                .into(binding.profileImage)
        } catch (e: Exception) {
            Log.e(TAG, "setProfile() Glide error: ${e.localizedMessage}")
        }

        binding.txtName.text = Editable.Factory.getInstance().newEditable(if (name.isNotBlank()) name else "User")
        binding.txtEmail.text = if (email.isNotBlank()) email else ""
        binding.txtRating.text = Editable.Factory.getInstance().newEditable(rating.toString())

        if (userType.equals(Constants.TAG_USER)) {
            binding.ratingLay.visibility = View.GONE
        } else {
            binding.ratingLay.visibility = View.VISIBLE
            binding.ratingBar.rating = rating ?: 0F
        }
    }

    private fun getUserProfile() {
        val userId = GetSet.getUserId()
        val userType = PrefUtils.getString(Constants.TAG_USER_TYPE, "")
        Log.d(TAG, "getUserProfile() initiating -> UserID: '$userId', UserType: '$userType'")

        if (userId.isBlank()) {
            Log.e(TAG, "getUserProfile() aborted -> User ID is blank")
            return
        }

        val requestMap: HashMap<String, String> = HashMap()
        requestMap[Constants.TAG_USER_ID] = userId

        val call: Call<ProfileResponse> = if (userType.equals(Constants.TAG_USER)) {
            apiInterface.userProfile(requestMap)
        } else {
            apiInterface.getTaskerProfile(requestMap)
        }

        call.enqueue(object : Callback<ProfileResponse> {
            override fun onResponse(
                call: Call<ProfileResponse>,
                response: Response<ProfileResponse>
            ) {
                Log.d(TAG, "getUserProfile() onResponse -> Code: ${response.code()}, Successful: ${response.isSuccessful}")
                if (response.isSuccessful) {
                    val profileResponse: ProfileResponse? = response.body()
                    Log.d(TAG, "getUserProfile() body -> statusCode: ${profileResponse?.statusCode}, name: '${profileResponse?.name}', email: '${profileResponse?.email}'")

                    if (profileResponse?.statusCode == ApiConstants.OK) {
                        PrefUtils.save(Constants.TAG_USER_ID, profileResponse.userId)
                        PrefUtils.save(Constants.TAG_NAME, profileResponse.name)
                        PrefUtils.save(Constants.TAG_EMAIL, profileResponse.email)
                        PrefUtils.save(Constants.TAG_MOBILE, profileResponse.mobile ?: "")
                        PrefUtils.save(Constants.TAG_USER_IMAGE, profileResponse.userImage ?: "")
                        PrefUtils.save(Constants.TAG_IS_LOGGED_IN, true)
                        PrefUtils.save(Constants.TAG_RATING, profileResponse.rating)

                        GetSet.setUserId(PrefUtils.getString(Constants.TAG_USER_ID, "").toString())
                        GetSet.setName(PrefUtils.getString(Constants.TAG_NAME, "").toString())
                        GetSet.setEmail(PrefUtils.getString(Constants.TAG_EMAIL, "").toString())
                        GetSet.setMobile(PrefUtils.getString(Constants.TAG_MOBILE, "").toString())
                        GetSet.setUserImage(PrefUtils.getString(Constants.TAG_USER_IMAGE, "").toString())
                        GetSet.setRating(PrefUtils.getFloat(Constants.TAG_RATING, 0F))
                        GetSet.setLoggedIn(true)

                        if (userType.equals(Constants.TAG_TASKER)) {
                            PrefUtils.save(Constants.TAG_LOCATION, profileResponse.location ?: "")
                            PrefUtils.save(Constants.TAG_ABOUT, profileResponse.about ?: "")
                            PrefUtils.save(Constants.TAG_PROFILE_VERIFIED, profileResponse.profileVerified)
                            GetSet.setProfileVerified(profileResponse.profileVerified)
                            PrefUtils.save(Constants.TAG_PLAN, profileResponse.plan ?: "")
                            GetSet.setPlan(profileResponse.plan ?: "")
                        }

                        setProfile()
                    } else if (profileResponse?.statusCode == ApiConstants.UNAUTHORIZED) {
                        Log.e(TAG, "getUserProfile() UNAUTHORIZED -> logging out")
                        AppUtils.makeToast(profileResponse.message)
                        GetSet.logout(activity)
                    } else {
                        Log.e(TAG, "getUserProfile() error -> ${profileResponse?.message}")
                    }
                } else {
                    Log.e(TAG, "getUserProfile() HTTP failed -> Code: ${response.code()}")
                }
            }

            override fun onFailure(call: Call<ProfileResponse>, t: Throwable) {
                Log.e(TAG, "getUserProfile() onFailure -> ${t.localizedMessage}", t)
            }
        })
    }

    private fun showLogoutDialog(dialogType: String, title: String, message: String) {
        val logoutBinding: BottomDialogLogoutBinding =
            BottomDialogLogoutBinding.inflate(layoutInflater)
        val bottomLogoutDialog = BottomSheetDialog(activity, R.style.BottomSheetDialog)
        bottomLogoutDialog.setContentView(logoutBinding.root)
        bottomLogoutDialog.setCancelable(false)
        logoutBinding.txtTitle.text = title
        logoutBinding.txtMessage.text = message

        if (LocaleManager.isRTL()) {
            logoutBinding.btnYes.background =
                ContextCompat.getDrawable(activity, R.drawable.bottom_btn_left)
            logoutBinding.btnYes.backgroundTintList =
                ContextCompat.getColorStateList(
                    activity,
                    R.color.colorPrimary
                )
            logoutBinding.btnCancel.background =
                ContextCompat.getDrawable(activity, R.drawable.bottom_btn_right)
            logoutBinding.btnCancel.backgroundTintList =
                ContextCompat.getColorStateList(
                    activity,
                    R.color.colorPrimaryDark
                )
        } else {
            logoutBinding.btnYes.background =
                ContextCompat.getDrawable(activity, R.drawable.bottom_btn_right)
            logoutBinding.btnYes.backgroundTintList =
                ContextCompat.getColorStateList(
                    activity,
                    R.color.colorPrimary
                )
            logoutBinding.btnCancel.background =
                ContextCompat.getDrawable(activity, R.drawable.bottom_btn_left)
            logoutBinding.btnCancel.backgroundTintList =
                ContextCompat.getColorStateList(
                    activity,
                    R.color.colorPrimaryDark
                )
        }

        logoutBinding.btnYes.setOnClickListener {
            if (dialogType == Constants.TAG_LOGOUT) {
                logoutBinding.btnYes.isEnabled = false

                val notificationManager: NotificationManager =
                    context?.getSystemService(AppCompatActivity.NOTIFICATION_SERVICE) as NotificationManager
                notificationManager.cancelAll()

                callSignout(logoutBinding.btnYes, bottomLogoutDialog)
            } else if (dialogType == Constants.TAG_DEACTIVATE) {
                callDeactivate()
            }
        }

        logoutBinding.btnCancel.setOnClickListener {
            bottomLogoutDialog.dismiss()
        }

        bottomLogoutDialog.setOnShowListener { dialogInterface ->
            val dialog = dialogInterface as BottomSheetDialog
            val bottomSheet = dialog.findViewById<View>(R.id.design_bottom_sheet)
            if (bottomSheet != null) {
                BottomSheetBehavior.from(bottomSheet).state =
                    BottomSheetBehavior.STATE_EXPANDED
                BottomSheetBehavior.from(bottomSheet).skipCollapsed = true
                BottomSheetBehavior.from(bottomSheet).isHideable = true
            }
        }

        bottomLogoutDialog.setOnDismissListener { dialogInterface ->
            val dialog = dialogInterface as BottomSheetDialog
            val bottomSheet = dialog.findViewById<View>(R.id.design_bottom_sheet)
            if (bottomSheet != null) {
                BottomSheetBehavior.from(bottomSheet).state =
                    BottomSheetBehavior.STATE_COLLAPSED
                BottomSheetBehavior.from(bottomSheet).skipCollapsed = true
                BottomSheetBehavior.from(bottomSheet).isHideable = true
            }
        }

        if (!bottomLogoutDialog.isShowing)
            bottomLogoutDialog.show()
    }

    private fun callSignout(btnYes: Button, bottomLogoutDialog: BottomSheetDialog) {
        if (NetworkStatus.isConnected) {
            val call: Call<HashMap<String, String>> =
                if (PrefUtils.getString(Constants.TAG_USER_TYPE, "").equals(Constants.TAG_USER))
                    apiInterface.userLogout(GetSet.getUserId()) else {
                    apiInterface.taskerLogout(GetSet.getUserId())
                }
            call.enqueue(object : Callback<HashMap<String, String>> {
                override fun onResponse(
                    call: Call<HashMap<String, String>>,
                    response: Response<HashMap<String, String>>
                ) {
                    if (response.isSuccessful) {
                        if (response.body()
                                ?.get(ApiConstants.TAG_STATUS_CODE)?.toInt() == ApiConstants.OK ||
                            response.body()
                                ?.get(ApiConstants.TAG_STATUS_CODE)
                                ?.toInt() == ApiConstants.UNAUTHORIZED
                        ) {
                            if (!activity.isFinishing && bottomLogoutDialog.isShowing)
                                bottomLogoutDialog.dismiss()
                            GetSet.logout(activity)
                        } else {
                            btnYes.isEnabled = true
                            AppUtils.makeToast(getString(R.string.something_went_wrong))
                        }
                    }
                }

                override fun onFailure(call: Call<HashMap<String, String>>, t: Throwable) {
                    btnYes.isEnabled = true
                    t.printStackTrace()
                    call.cancel()
                }

            })
        } else {
            activity.onNetworkStateChanged(false)
        }
    }

    private fun callDeactivate() {
        if (NetworkStatus.isConnected) {
            val call: Call<HashMap<String, String>> =
                if (PrefUtils.getString(Constants.TAG_USER_TYPE, "").equals(Constants.TAG_USER))
                    apiInterface.userDeactivate(GetSet.getUserId()) else {
                    apiInterface.taskerDeactivate(GetSet.getUserId())
                }
            call.enqueue(object : Callback<HashMap<String, String>> {
                override fun onResponse(call: Call<HashMap<String, String>>, response: Response<HashMap<String, String>>) {
                    if (response.isSuccessful) {
                        if (response.body()
                                ?.get(ApiConstants.TAG_STATUS_CODE)?.toInt() == ApiConstants.OK ||
                            response.body()
                                ?.get(ApiConstants.TAG_STATUS_CODE)
                                ?.toInt() == ApiConstants.UNAUTHORIZED
                        ) {
                            GetSet.logout(activity)
                        } else {
                            AppUtils.makeToast(getString(R.string.something_went_wrong))
                        }
                    }
                }

                override fun onFailure(call: Call<HashMap<String, String>>, t: Throwable) {
                    Log.e(TAG, "callDeactivate failure: ${t.localizedMessage}")
                }

            })
        } else {
            activity.onNetworkStateChanged(false)
        }
    }

    override fun onResume() {
        super.onResume()
        Log.d(TAG, "onResume() refreshing profile UI and fetching latest user profile...")
        setProfile()
        getUserProfile()
    }

    override fun onDestroyView() {
        super.onDestroyView()
    }
}
