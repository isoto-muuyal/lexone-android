package com.app.tudoayuda.ui.home.profile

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
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.bumptech.glide.Glide
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.app.tudoayuda.R
import com.app.tudoayuda.api.ApiConstants
import com.app.tudoayuda.api.ApiInterface
import com.app.tudoayuda.databinding.BottomDialogLogoutBinding
import com.app.tudoayuda.databinding.FragmentProfileBinding
import com.app.tudoayuda.helper.LocaleManager
import com.app.tudoayuda.helper.connectivity.NetworkStatus
import com.app.tudoayuda.model.ProfileResponse
import com.app.tudoayuda.ui.help.HelpActivity
import com.app.tudoayuda.ui.home.HomeActivity
import com.app.tudoayuda.ui.home.profile.tasker.PortfolioActivity
import com.app.tudoayuda.ui.home.profile.tasker.VerificationActivity
import com.app.tudoayuda.ui.image.FullScreenImageActivity
import com.app.tudoayuda.ui.mybookings.MyBookingsActivity
import com.app.tudoayuda.ui.needs.MyNeedsActivity
import com.app.tudoayuda.ui.review.ReviewsActivity
import com.app.tudoayuda.ui.taskerservices.MyCategoryActivity
import com.app.tudoayuda.utils.*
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
        // Inflate the layout for this fragment
        return inflater.inflate(R.layout.fragment_profile, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        Log.d(
            TAG,
            "Authorization: " + PrefUtils.getString(ApiConstants.TAG_AUTHORIZATION, "").toString()
        )
        binding = FragmentProfileBinding.bind(view)
        apiInterface = com.app.tudoayuda.api.ApiClient.createService(ApiInterface::class.java)
        activity = requireActivity() as HomeActivity
        initView()
        AppUtils.initAd(binding.adLay.adView)
    }

    private fun initView() {
        if (PrefUtils.getString(Constants.TAG_USER_TYPE, "").equals(Constants.TAG_USER)) {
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
            binding.needsLay.visibility = View.GONE
            binding.txtBookings.text = getString(R.string.my_tasks)
            binding.txtBookingsHint.text = getString(R.string.amend_your_tasks)
        }
        binding.bookingLay.visibility = View.VISIBLE
        initClickListeners()
    }

    private fun initClickListeners() {
        binding.logoutLay.setOnClickListener(View.OnClickListener {
            AppUtils.preventMultiClick(binding.logoutLay)
            showLogoutDialog(
                Constants.TAG_LOGOUT,
                getString(R.string.logout),
                getString(R.string.are_you_sure_logout)
            )
        })
        binding.deleteaccount.setOnClickListener(View.OnClickListener {
            AppUtils.preventMultiClick(binding.deleteaccount)
            showLogoutDialog(
                Constants.TAG_DELETE_ACCOUNT,
                getString(R.string.delete_account),
                getString(R.string.accountdelete)
            )
        })
        binding.profileImage.setOnClickListener(View.OnClickListener {
            val intent = Intent(activity.mContext, FullScreenImageActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            intent.putExtra(
                Constants.TAG_FILE_PATH,
                GetSet.getUserImage()
            )
            intent.putExtra(Constants.TAG_FROM, Constants.TAG_PROFILE)
            startActivity(intent)
        })

        binding.editLay.setOnClickListener(View.OnClickListener {
            val intent = Intent(activity.mContext, EditProfileActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            startActivity(intent)
        })

        binding.helpLay.setOnClickListener(View.OnClickListener {
            AppUtils.preventMultiClick(binding.helpLay)
            val intent: Intent = Intent(activity.mContext, HelpActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            startActivity(intent)
        })

        binding.settingsLay.setOnClickListener(View.OnClickListener {
            AppUtils.preventMultiClick(binding.settingsLay)
            val intent: Intent = Intent(activity.mContext, SettingsActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            startActivity(intent)
        })

        binding.bookingLay.setOnClickListener(View.OnClickListener {
            AppUtils.preventMultiClick(binding.bookingLay)
            val intent: Intent = Intent(activity.mContext, MyBookingsActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            startActivity(intent)
        })

        binding.serviceLay.setOnClickListener(View.OnClickListener {
            AppUtils.preventMultiClick(binding.serviceLay)
            val intent: Intent =
                Intent(activity, MyCategoryActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            intent.putExtra(Constants.TAG_FROM, Constants.TAG_PROFILE)
            intent.putExtra(Constants.TAG_TYPE, Constants.TAG_VIEW)
            startActivity(intent)
        })

        binding.needsLay.setOnClickListener(View.OnClickListener {
            AppUtils.preventMultiClick(binding.needsLay)
            val intent: Intent = Intent(activity.mContext, MyNeedsActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            startActivity(intent)
        })

        binding.portfolioLay.setOnClickListener(View.OnClickListener {
            AppUtils.preventMultiClick(binding.portfolioLay)
            val intent: Intent =
                Intent(activity.mContext, PortfolioActivity::class.java)
            intent.putExtra(Constants.TAG_FROM, Constants.TAG_PROFILE)
            intent.putExtra(Constants.TAG_TYPE, Constants.TAG_VIEW)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            startActivity(intent)
        })

        binding.certificateLay.setOnClickListener(View.OnClickListener {
            AppUtils.preventMultiClick(binding.certificateLay)
            val intent: Intent =
                Intent(activity.mContext, VerificationActivity::class.java)
            intent.putExtra(Constants.TAG_FROM, Constants.TAG_PROFILE)
            intent.putExtra(Constants.TAG_TYPE, Constants.TAG_VIEW)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            startActivity(intent)
        })

        binding.ratingLay.setOnClickListener(View.OnClickListener {
            AppUtils.preventMultiClick(binding.ratingLay)
            val intent = Intent(activity, ReviewsActivity::class.java)
            intent.putExtra(Constants.TAG_FROM, Constants.TAG_TASKER)
            intent.putExtra(Constants.TAG_ID, GetSet.getUserId())
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            startActivity(intent)
        })
        binding.inviteLay.setOnClickListener(View.OnClickListener {
            AppUtils.preventMultiClick(binding.inviteLay)
            val sendIntent: Intent = Intent().apply {
                action = Intent.ACTION_SEND
                putExtra(
                    Intent.EXTRA_TEXT,
                    getString(R.string.share_app_description) + " " + com.app.tudoayuda.api.AdminData.inviteLink
                )
                type = "text/plain"
            }
            val shareIntent = Intent.createChooser(sendIntent, null)
            startActivity(shareIntent)
        })
        binding.rateUsLay.setOnClickListener(View.OnClickListener {
            AppUtils.preventMultiClick(binding.rateUsLay)
            /*val manager = ReviewManagerFactory.create(activity)
//            val manager = FakeReviewManager(mContext)
            val request = manager.requestReviewFlow()
            request.addOnCompleteListener { request ->
                if (request.isSuccessful) {
                    // We got the ReviewInfo object
                    val reviewInfo = request.result

                    reviewInfo.let {
                        val flow = manager.launchReviewFlow(activity, it)
                        flow.addOnCompleteListener { task ->
                            // The flow has finished. The API does not indicate whether the user
                            // reviewed or not, or even whether the review dialog was shown. Thus, no
                            // matter the result, we continue our app flow.
                            Timber.tag(TAG).e(
                                "addOnCompleteListener: %s, %s",
                                task.isComplete,
                                task.isSuccessful
                            )
                        }.addOnFailureListener(OnFailureListener { task ->
                            Timber.tag(TAG).e("OnFailureListener: %s", task.message)
                        })
                    }
                } else {
                    // There was some problem, continue regardless of the result.
                    Timber.tag(TAG).e("addOnCompleteListener: ")
                }
            }*/
            val URI =Uri.parse("https://play.google.com/store/apps/details?id=${context?.packageName}")
            val myAppLinkToMarket = Intent(Intent.ACTION_VIEW, URI)
            try {
                startActivity(myAppLinkToMarket)
            } catch (e: ActivityNotFoundException) {

            }
        })
    }

    private fun setProfile() {
        Glide.with(activity.applicationContext)
            .load(GetSet.getUserImage())
            .error(AppUtils.getProfilePlaceHolder())
            .placeholder(AppUtils.getProfilePlaceHolder())
            .into(binding.profileImage)

        binding.txtName.text = Editable.Factory.getInstance().newEditable(GetSet.getName())
        binding.txtRating.text =
            Editable.Factory.getInstance().newEditable(GetSet.getRating().toString())
        binding.txtEmail.text = GetSet.getEmail()
        if (PrefUtils.getString(Constants.TAG_USER_TYPE, "")
                .equals(Constants.TAG_USER)
        ) {
            binding.ratingLay.visibility = View.GONE
        } else {
            binding.ratingLay.visibility = View.VISIBLE
            binding.ratingBar.rating = if (GetSet.getRating() != null) GetSet.getRating() else 0F
        }
    }


    private fun getUserProfile() {
        val requestMap: HashMap<String, String> = HashMap()
        requestMap[Constants.TAG_USER_ID] = GetSet.getUserId()

        /*requestMap[Constants.TAG_LANGUAGE_TYPE] =
            LocaleManager.getLanguageCode(activity).toString()*/
        val call: Call<ProfileResponse> =
            if (PrefUtils.getString(Constants.TAG_USER_TYPE, "")
                    .equals(Constants.TAG_USER)
            ) {
                apiInterface.userProfile(requestMap)
            } else {
                apiInterface.getTaskerProfile(requestMap)
            }
        call.enqueue(object : Callback<ProfileResponse> {
            override fun onResponse(
                call: Call<ProfileResponse>,
                response: Response<ProfileResponse>
            ) {
                if (response.isSuccessful) {
                    val profileResponse: ProfileResponse? = response.body()
                    if (profileResponse?.statusCode == ApiConstants.OK) {
                        PrefUtils.save(Constants.TAG_USER_ID, profileResponse.userId)
                        PrefUtils.save(Constants.TAG_NAME, profileResponse.name)
                        PrefUtils.save(Constants.TAG_EMAIL, profileResponse.email)
                        PrefUtils.save(
                            Constants.TAG_MOBILE,
                            if (profileResponse.mobile != null) profileResponse.mobile.toString() else ""
                        )
                        PrefUtils.save(
                            Constants.TAG_USER_IMAGE,
                            if (profileResponse.userImage != null) profileResponse.userImage.toString() else ""
                        )
                        PrefUtils.save(Constants.TAG_IS_LOGGED_IN, true)
                        PrefUtils.save(Constants.TAG_RATING, profileResponse.rating)
                        if (profileResponse.passwordlessLogin != null) {
                            PrefUtils.save(
                                Constants.TAG_PASSWORDLESS_LOGIN,
                                profileResponse.passwordlessLogin
                            )
                            GetSet.setPasswordlessLogin(
                                PrefUtils.getBoolean(
                                    Constants.TAG_PASSWORDLESS_LOGIN,
                                    false
                                )
                            )
                        } else {
                            PrefUtils.save(Constants.TAG_PASSWORDLESS_LOGIN, false)
                            GetSet.setPasswordlessLogin(false)
                        }
                        PrefUtils.save(
                            Constants.TAG_CHAT_NOTIFICATION,
                            profileResponse.chatNotification
                        )
                        PrefUtils.save(
                            Constants.TAG_BOOKING_NOTIFICATION,
                            profileResponse.bookingNotification
                        )
                        PrefUtils.save(Constants.TAG_BOOKING_EMAIL, profileResponse.bookingEmail)
                        PrefUtils.save(Constants.TAG_PAYMENT_EMAIL, profileResponse.paymentEmail)

                        GetSet.setUserId(PrefUtils.getString(Constants.TAG_USER_ID, "").toString())
                        GetSet.setName(PrefUtils.getString(Constants.TAG_NAME, "").toString())
                        GetSet.setEmail(PrefUtils.getString(Constants.TAG_EMAIL, "").toString())
                        GetSet.setMobile(PrefUtils.getString(Constants.TAG_MOBILE, "").toString())
                        GetSet.setUserImage(
                            PrefUtils.getString(Constants.TAG_USER_IMAGE, "").toString()
                        )
                        GetSet.setRating(PrefUtils.getFloat(Constants.TAG_RATING, 0F))
                        GetSet.setLoggedIn(PrefUtils.getBoolean(Constants.TAG_IS_LOGGED_IN, false))
                        if (PrefUtils.getString(Constants.TAG_USER_TYPE, "")
                                .equals(Constants.TAG_TASKER)
                        ) {
                            PrefUtils.save(
                                Constants.TAG_LOCATION,
                                if (profileResponse.location != null) profileResponse.location else ""
                            )
                            if (com.app.tudoayuda.api.AdminData.LIVE_TRACKING) {
                                profileResponse.lat?.toDouble()?.let { GetSet.setLat(it) }
                                profileResponse.lng?.toDouble()?.let { GetSet.setLng(it) }
                            }
                            PrefUtils.save(
                                Constants.TAG_ABOUT,
                                if (profileResponse.about != null) profileResponse.about else ""
                            )
                            PrefUtils.save(
                                Constants.TAG_STRIPE_PUBLIC_KEY,
                                profileResponse.stripePublicKey
                            )
                            PrefUtils.save(
                                Constants.TAG_STRIPE_PRIVATE_KEY,
                                profileResponse.stripePrivateKey
                            )
                            GetSet.setLocation(
                                PrefUtils.getString(Constants.TAG_LOCATION, "").toString()
                            )
                            GetSet.setAbout(
                                PrefUtils.getString(Constants.TAG_ABOUT, "").toString()
                            )
                            GetSet.setStripePublicKey(
                                PrefUtils.getString(Constants.TAG_STRIPE_PUBLIC_KEY, "").toString()
                            )
                            GetSet.setStripePrivateKey(
                                PrefUtils.getString(Constants.TAG_STRIPE_PRIVATE_KEY, "").toString()
                            )
                            PrefUtils.save(
                                Constants.TAG_PROFILE_VERIFIED,
                                profileResponse.profileVerified
                            )
                            GetSet.setProfileVerified(
                                PrefUtils.getBoolean(Constants.TAG_PROFILE_VERIFIED, false)
                            )
                            PrefUtils.save(
                                Constants.TAG_PAYMENT_VERIFIED,
                                profileResponse.paymentVerified
                            )
                            GetSet.setPaymentVerified(
                                PrefUtils.getBoolean(Constants.TAG_PAYMENT_VERIFIED, false)
                            )
                            PrefUtils.save(
                                Constants.TAG_WORK_MODE,
                                profileResponse.workMode
                            )
                            GetSet.setWorkMode(
                                PrefUtils.getBoolean(Constants.TAG_WORK_MODE, false)
                            )
                            PrefUtils.save(
                                Constants.TAG_STRIPE_URL,
                                profileResponse.stripeUrl.toString()
                            )
                            GetSet.setStripeUrl(profileResponse.stripeUrl.toString())
                        }
                        setProfile()
                    } else if (profileResponse?.statusCode == ApiConstants.UNAUTHORIZED) {
                        AppUtils.makeToast(profileResponse.message)
                        GetSet.logout(activity)
                    } else if (profileResponse?.statusCode == ApiConstants.INVALID_REQUEST) {
                        AppUtils.makeToast(profileResponse.message)
                    } else {
                        AppUtils.makeToast(getString(R.string.something_went_wrong))
                    }
                }
            }

            override fun onFailure(call: Call<ProfileResponse>, t: Throwable) {
                call.cancel()
                t.printStackTrace()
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
        logoutBinding.btnYes.setOnClickListener(View.OnClickListener {
            if (dialogType == Constants.TAG_LOGOUT) {
                logoutBinding.btnYes.isEnabled = false

                val notificationManager: NotificationManager =
                    context?.getSystemService(AppCompatActivity.NOTIFICATION_SERVICE) as NotificationManager
                notificationManager.cancelAll()

                callSignout(logoutBinding.btnYes, bottomLogoutDialog)
            } else if (dialogType == Constants.TAG_DEACTIVATE) {
                callDeactivate()
            } else if (dialogType == Constants.TAG_DELETE_ACCOUNT) {
                deleteAccount()
            }
        })

        logoutBinding.btnCancel.setOnClickListener(View.OnClickListener {
            bottomLogoutDialog.dismiss()
        })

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

        if (bottomLogoutDialog != null && !bottomLogoutDialog.isShowing)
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
                            if (!activity.isFinishing && bottomLogoutDialog != null && bottomLogoutDialog.isShowing)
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
                            GetSet.logout(activity)
                        } else {
                            AppUtils.makeToast(getString(R.string.something_went_wrong))
                        }
                    }
                }

                override fun onFailure(call: Call<HashMap<String, String>>, t: Throwable) {
                    TODO("Not yet implemented")
                }

            })
        } else {
            activity.onNetworkStateChanged(false)
        }
    }

    private fun deleteAccount() {
        if (NetworkStatus.isConnected) {
            val call: Call<HashMap<String, String>> =
                if (PrefUtils.getString(Constants.TAG_USER_TYPE, "").equals(Constants.TAG_USER))
                    apiInterface.deleteAccount(GetSet.getUserId()) else {
                    apiInterface.deleteAccounttasker(GetSet.getUserId())
                }
            call.enqueue(object : Callback<HashMap<String, String>> {
                override fun onResponse(
                    call: Call<HashMap<String, String>>,
                    response: Response<HashMap<String, String>>
                ) {
                    if (response.isSuccessful) {
                        if (response.body()
                                ?.get(ApiConstants.TAG_STATUS_CODE)?.toInt() == ApiConstants.OK
                        ) {
                            Toast.makeText(activity, getString(R.string.deleted), Toast.LENGTH_LONG)
                                .show()
                            GetSet.logout(activity)
                        } else if (response.body()
                                ?.get(ApiConstants.TAG_STATUS_CODE)
                                ?.toInt() == ApiConstants.DELETE_STATUS
                        ) {
                            AppUtils.makeToast(getString(R.string.statuscode))
                        } else {
                            context?.getString(R.string.something_went_wrong)
                                ?.let { AppUtils.makeToast(it) }
                        }
                    }
                }

                override fun onFailure(call: Call<HashMap<String, String>>, t: Throwable) {
                    TODO("Not yet implemented")
                }

            })
        } else {
            activity.onNetworkStateChanged(false)
        }
    }

    override fun onResume() {
        super.onResume()
        setProfile()
        getUserProfile()
    }

    override fun onDestroyView() {
        /* // Consider not storing the binding instance in a field
         // if not needed.
         binding = null*/
        super.onDestroyView()
    }
}