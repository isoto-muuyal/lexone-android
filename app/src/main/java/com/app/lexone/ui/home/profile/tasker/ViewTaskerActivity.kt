package com.app.lexone.ui.home.profile.tasker

import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.view.View
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.gson.Gson
import com.app.lexone.R
import com.app.lexone.api.ApiConstants
import com.app.lexone.api.ApiInterface
import com.app.lexone.app.BaseActivity
import com.app.lexone.databinding.ActivityViewTaskerBinding
import com.app.lexone.databinding.BottomAlertDialogBinding
import com.app.lexone.helper.LocaleManager
import com.app.lexone.helper.SocketIO
import com.app.lexone.helper.callback.OnItemClicked
import com.app.lexone.helper.connectivity.NetworkStatus
import com.app.lexone.model.BookingResponse
import com.app.lexone.model.MessageType
import com.app.lexone.model.ReviewsResponse
import com.app.lexone.model.TaskerProfileResponse
import com.app.lexone.ui.DialogLoadingProgress
import com.app.lexone.ui.booking.BookingDetailsActivity
import com.app.lexone.ui.booking.ProfessionalBookingActivity
import com.app.lexone.ui.home.chat.ChatActivity
import com.app.lexone.ui.image.MultiImageActivity
import com.app.lexone.ui.review.ReviewAdapter
import com.app.lexone.ui.review.ReviewsActivity
import com.app.lexone.utils.AppUtils
import com.app.lexone.utils.Constants
import com.app.lexone.utils.GetSet
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import timber.log.Timber
import java.io.Serializable

class ViewTaskerActivity : BaseActivity(), OnItemClicked {
    companion object {
        val TAG = ViewTaskerActivity::class.java.simpleName
    }

    lateinit var binding: ActivityViewTaskerBinding
    lateinit var apiInterface: ApiInterface
    lateinit var mContext: Context
    private val portfolioList: MutableList<TaskerProfileResponse.Portfolio> = ArrayList()
    private val reviewList: MutableList<ReviewsResponse.Reviews?> = ArrayList()
    private var portfolioAdapter: PortfolioAdapter? = null
    private var reviewAdapter: ReviewAdapter? = null
    private lateinit var requestMap: HashMap<String, String>
    private var from: String? = null
    lateinit var taskerId: String
    private var taskerProfileResponse: TaskerProfileResponse? = null
    private var categoryType: String? = null
    private var taskerPrice: Double = 0.0
    private var servicePricing: String? = null
    private var totalPrice: String? = null
    lateinit var dialogLoading: DialogLoadingProgress

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityViewTaskerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        initValues()
        initView()
        getTaskerProfile()
    }

    private fun initValues() {
        dialogLoading = DialogLoadingProgress()
        from = intent.getStringExtra(Constants.TAG_FROM)
        taskerId = intent.getStringExtra(Constants.TAG_TASKER_ID)!!
        mContext = this
        apiInterface = com.app.lexone.api.ApiClient.createService(ApiInterface::class.java)
        if (from != null && from == Constants.TAG_HIRE) {
            requestMap = intent.getSerializableExtra(Constants.TAG_DATA) as HashMap<String, String>
            categoryType = intent.getStringExtra(Constants.TAG_CATEGORY_TYPE)
            taskerPrice = intent.getDoubleExtra(Constants.TAG_TASKER_PRICE, 0.0)
            servicePricing = intent.getStringExtra(Constants.TAG_PRICING_TYPE)
        } else if (from != null && from == Constants.TAG_BOOKING) {
            totalPrice = intent.getStringExtra(Constants.TAG_TOTAL)
        }
    }

    private fun initView() {
        binding.scrollView.visibility = View.GONE
        binding.bottomLay.visibility = View.GONE

        binding.toolBar.txtTitle.text = getString(R.string.profile)
        if (LocaleManager.isRTL()) {
            binding.toolBar.btnBack.rotation = 180f
        } else {
            binding.toolBar.btnBack.rotation = 0f
        }
        binding.toolBar.btnBack.setOnClickListener(View.OnClickListener {
            onBackPressed()
        })

        binding.btnSchedule.setOnClickListener {
            val intent = Intent(this, ProfessionalBookingActivity::class.java)
            intent.putExtra(Constants.TAG_TASKER_ID, taskerId)
            startActivity(intent)
        }

        if (from != null && from == Constants.TAG_HIRE) {
            binding.btnChat.visibility = View.GONE
            binding.btnHire.visibility = View.VISIBLE
        } else if (from != null && from == Constants.TAG_BOOKING) {
            binding.btnChat.visibility = View.GONE
            binding.btnHire.visibility = View.GONE
        } else {
            binding.btnChat.visibility = View.VISIBLE
            binding.btnHire.visibility = View.GONE
        }
        setPortfolio()
        setReviews()
    }

    private fun getTaskerProfile() {
        if (NetworkStatus.isConnected) {
            showLoading()
            val call: Call<TaskerProfileResponse> = apiInterface.getOtherTaskerProfile(taskerId)
            call.enqueue(object : Callback<TaskerProfileResponse> {
                override fun onResponse(
                    call: Call<TaskerProfileResponse>,
                    response: Response<TaskerProfileResponse>
                ) {
                    if (response.isSuccessful) {
                        val profileResponse: TaskerProfileResponse? = response.body()
                        if (profileResponse?.statusCode == ApiConstants.OK) {
                            setProfile(profileResponse)
                        } else if (profileResponse?.statusCode == ApiConstants.UNAUTHORIZED) {
                            AppUtils.makeToast(profileResponse.message)
                            GetSet.logout(this@ViewTaskerActivity)
                        } else if (profileResponse?.statusCode == ApiConstants.INVALID_REQUEST) {
                            AppUtils.makeToast(profileResponse.message)
                        } else {
                            AppUtils.makeToast(getString(R.string.something_went_wrong))
                        }
                    }
                    hideLoading()
                }

                override fun onFailure(call: Call<TaskerProfileResponse>, t: Throwable) {
                    call.cancel()
                    t.printStackTrace()
                    hideLoading()
                }
            })
        } else {
            onNetworkStateChanged(false)
        }
    }

    private fun setProfile(response: TaskerProfileResponse) {
        taskerProfileResponse = response
        binding.scrollView.visibility = View.VISIBLE
        binding.bottomLay.visibility = View.VISIBLE
        binding.ratingLay.visibility = View.VISIBLE
        Glide.with(mContext.applicationContext)
            .load(response.userImage)
            .placeholder(AppUtils.getProfilePlaceHolder())
            .error(AppUtils.getProfilePlaceHolder())
            .into(binding.taskerImage)
        binding.txtName.text = response.name
        val pricing = if (servicePricing.equals(
                Constants.TAG_UNIT,
                ignoreCase = true
            )
        ) getString(R.string.unit)
        else getString(R.string.hr)
        if (from != null && from == Constants.TAG_HIRE) {
            binding.txtPrice.text =
                com.app.lexone.api.AdminData.currencySymbol + " " + taskerPrice.toString() + "/" + pricing
        } else if (from != null && from == Constants.TAG_BOOKING) {
            binding.txtPrice.visibility = View.GONE
            binding.txtJobsCount.text =
                response.completedJobs.toString() + " " + getString(R.string.jobs)
            binding.txtMobile.visibility = View.VISIBLE
            val phone = AppUtils.getFormattedPhoneNumber(response.mobile)
            binding.txtMobile.text = phone
            binding.txtMobile.setOnClickListener(View.OnClickListener {
                val phone = response.mobile
                val callIntent = Intent(Intent.ACTION_DIAL)
                callIntent.data =
                    Uri.parse("tel:$phone")
                startActivity(callIntent)

            })

        }
        binding.txtReviews.text = response.rating.toString()
        binding.txtReviewsCount.text =
            Editable.Factory.getInstance()
                .newEditable("(" + response.reviews.toString() + " " + getString(R.string.reviews) + ")")

        binding.txtAbout.text = response.about
        portfolioList.addAll(response.portfolio)
        portfolioAdapter?.notifyDataSetChanged()
        if (response.portfolio.isEmpty()) {
            binding.txtImages.visibility = View.GONE
        } else {
            binding.txtImages.visibility = View.VISIBLE
        }
        if (response.recentReviews.isNotEmpty()) {
            binding.reviewLay.visibility = View.VISIBLE
            if (response.recentReviews.size > 2) {
                binding.txtViewAll.visibility = View.VISIBLE
            } else {
                binding.txtViewAll.visibility = View.GONE
            }
        } else {
            binding.reviewLay.visibility = View.GONE
        }
        reviewList.addAll(response.recentReviews)
        reviewAdapter?.notifyDataSetChanged()
    }

    private fun setPortfolio() {
        portfolioAdapter = PortfolioAdapter(this, portfolioList, Constants.TAG_IMAGE, this)
        val horizontalSpacing = resources.getDimension(R.dimen.activity_horizontal_margin).toInt()
        val verticalSpacing = resources.getDimension(R.dimen.size_14).toInt()
        binding.rvImages.addItemDecoration(
            object : RecyclerView.ItemDecoration() {
                override fun getItemOffsets(
                    outRect: Rect,
                    view: View,
                    parent: RecyclerView,
                    state: RecyclerView.State
                ) {
                    val position = parent.getChildViewHolder(view).adapterPosition
                    if (LocaleManager.isRTL()) {
                        if (position == 0) {
                            outRect.right = horizontalSpacing
                            outRect.left = 0
                        } else {
                            outRect.right = verticalSpacing
                            outRect.left = 0
                        }
                    } else {
                        if (position == 0) {
                            outRect.left = horizontalSpacing
                            outRect.right = 0
                        } else {
                            outRect.left = verticalSpacing
                            outRect.right = 0
                        }
                    }
                    outRect.top = verticalSpacing
                    outRect.bottom = verticalSpacing
                }
            }
        )
        binding.rvImages.adapter = portfolioAdapter
        portfolioAdapter?.notifyDataSetChanged()
    }

    private fun setReviews() {
        val horizontalSpacing = resources.getDimension(R.dimen.activity_horizontal_margin).toInt()
        val verticalSpacing = resources.getDimension(R.dimen.size_10).toInt()
        binding.rvReviews.addItemDecoration(
            object : RecyclerView.ItemDecoration() {
                override fun getItemOffsets(
                    outRect: Rect,
                    view: View,
                    parent: RecyclerView,
                    state: RecyclerView.State
                ) {
                    outRect.left = horizontalSpacing
                    outRect.right = horizontalSpacing
                    outRect.top = verticalSpacing
                    outRect.bottom = verticalSpacing
                }
            }
        )
        reviewAdapter = ReviewAdapter(this, reviewList, Constants.TAG_TASKER, this)
        binding.rvReviews.adapter = reviewAdapter
        reviewAdapter?.notifyDataSetChanged()
    }

    override fun onNetworkStateChanged(isConnected: Boolean) {
        AppUtils.showNoInternetSnack(this, binding.parentLay, isConnected)
    }

    override fun onItemClicked(obj: Any?, itemType: String, position: Int) {
        if (itemType == Constants.TAG_IMAGE) {
            val intent: Intent = Intent(mContext, MultiImageActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            intent.putExtra(Constants.TAG_DATA, portfolioList as Serializable)
            intent.putExtra(Constants.TAG_POSITION, position)
            startActivity(intent)
        }
    }

    fun onChatClicked(view: View) {
        if (!::taskerId.isInitialized || taskerId.isBlank()) return

        val intent = Intent(this, ChatActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        intent.putExtra(Constants.TAG_RECEIVER_ID, taskerId)
        intent.putExtra(Constants.TAG_RECEIVER_NAME, binding.txtName.text.toString())
        intent.putExtra(Constants.TAG_RECEIVER_IMAGE, taskerProfileResponse?.userImage ?: "")
        intent.putExtra(Constants.TAG_FROM, Constants.TAG_PROFILE)
        startActivity(intent)
    }
    fun onHireClicked(view: View) {
        val intent = Intent(this, com.app.lexone.ui.booking.ProfessionalBookingActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
        intent.putExtra(Constants.TAG_TASKER_ID, taskerId)
        intent.putExtra(Constants.TAG_CATEGORY_ID, intent.getStringExtra(Constants.TAG_CATEGORY_ID))
        intent.putExtra(Constants.TAG_SUBCATEGORY_ID, intent.getStringExtra(Constants.TAG_SUBCATEGORY_ID))
        // Pass other necessary data
        startActivity(intent)
    }

    fun onImageClicked(view: View) {}

    fun onReviewAllClicked(view: View) {
        val intent = Intent(this, ReviewsActivity::class.java)
        intent.putExtra(Constants.TAG_FROM, Constants.TAG_TASKER)
        intent.putExtra(Constants.TAG_ID, taskerId)
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
        startActivity(intent)
    }

    private fun showBottomAlertDialog(title: String, message: String) {
        val dialogBinding = BottomAlertDialogBinding.inflate(layoutInflater)
        val alertDialog = BottomSheetDialog(this, R.style.BottomSheetDialog)
        alertDialog.setContentView(dialogBinding.root)
        dialogBinding.txtTitle.text = title
        dialogBinding.txtMessage.text = message
        if (LocaleManager.isRTL()) {
            dialogBinding.btnYes.background =
                ContextCompat.getDrawable(this, R.drawable.bottom_btn_left)
            dialogBinding.btnYes.backgroundTintList =
                ContextCompat.getColorStateList(
                    this,
                    R.color.colorPrimary
                )
            dialogBinding.btnCancel.background =
                ContextCompat.getDrawable(this, R.drawable.bottom_btn_right)
            dialogBinding.btnCancel.backgroundTintList =
                ContextCompat.getColorStateList(
                    this,
                    R.color.colorPrimaryDark
                )
        } else {
            dialogBinding.btnYes.background =
                ContextCompat.getDrawable(this, R.drawable.bottom_btn_right)
            dialogBinding.btnYes.backgroundTintList =
                ContextCompat.getColorStateList(
                    this,
                    R.color.colorPrimary
                )
            dialogBinding.btnCancel.background =
                ContextCompat.getDrawable(this, R.drawable.bottom_btn_left)
            dialogBinding.btnCancel.backgroundTintList =
                ContextCompat.getColorStateList(
                    this,
                    R.color.colorPrimaryDark
                )
        }
        dialogBinding.btnCancel.setOnClickListener(View.OnClickListener {
            alertDialog.dismiss()
        })

        dialogBinding.btnYes.setOnClickListener(View.OnClickListener {
            bookService()
        })

        alertDialog.setOnShowListener { dialogInterface ->
            val dialog = dialogInterface as BottomSheetDialog
            val bottomSheet = dialog.findViewById<View>(R.id.design_bottom_sheet)
            if (bottomSheet != null) {
                BottomSheetBehavior.from(bottomSheet).state =
                    BottomSheetBehavior.STATE_EXPANDED
                BottomSheetBehavior.from(bottomSheet).skipCollapsed = true
                BottomSheetBehavior.from(bottomSheet).isHideable = true
            }
        }

        alertDialog.setOnDismissListener { dialogInterface ->
            val dialog = dialogInterface as BottomSheetDialog
            val bottomSheet = dialog.findViewById<View>(R.id.design_bottom_sheet)
            if (bottomSheet != null) {
                BottomSheetBehavior.from(bottomSheet).state =
                    BottomSheetBehavior.STATE_COLLAPSED
                BottomSheetBehavior.from(bottomSheet).skipCollapsed = true
                BottomSheetBehavior.from(bottomSheet).isHideable = true
            }
        }

        if (!alertDialog.isShowing) alertDialog.show()
    }

    private fun bookService() {
        if (NetworkStatus.isConnected) {
            showLoading()
            Timber.tag(TAG).d("bookService: %s", Gson().toJson(requestMap))
            val call = apiInterface.bookService(requestMap)
            call.enqueue(object : Callback<BookingResponse> {
                override fun onResponse(
                    call: Call<BookingResponse>,
                    response: Response<BookingResponse>
                ) {
                    hideLoading()
                    if (response.isSuccessful) {
                        if (response.body()?.statusCode == ApiConstants.OK) {
                            val bookingId = response.body()?.bookingId
                            val chatId = response.body()?.chatId
                            val jsonObject = AppUtils.getBookingObject(
                                this@ViewTaskerActivity,
                                chatId.toString(),
                                bookingId.toString(),
                                taskerId,
                                MessageType.TAG_REQUEST,
                                getString(R.string.request_for_service),
                                AppUtils.getNumberFormat()
                                    ?.format(requestMap[Constants.TAG_PRICE]?.toDouble())
                                    .toString(),
                                true.toString()
                            )
                            SocketIO.getInstance(this@ViewTaskerActivity)?.sendSocket(jsonObject)
                            val intent = Intent(mContext, BookingDetailsActivity::class.java)
                            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                            intent.putExtra(Constants.TAG_FROM, from)
                            intent.putExtra(Constants.TAG_CATEGORY_TYPE, categoryType)
                            intent.putExtra(Constants.TAG_BOOKING_ID, bookingId)
                            intent.putExtra(Constants.TAG_CHAT_ID, chatId.toString())
                            startActivity(intent)
                        } else if (response.body()?.statusCode == ApiConstants.UNAUTHORIZED) {
                            AppUtils.makeToast(response.body()?.message.toString())
                            GetSet.logout(this@ViewTaskerActivity)
                        } else {
                            AppUtils.makeToast(response.body()?.message.toString())
                        }
                    }
                }

                override fun onFailure(call: Call<BookingResponse>, t: Throwable) {
                    t.printStackTrace()
                    call.cancel()
                    hideLoading()
                }
            })
        } else {
            onNetworkStateChanged(false)
        }
    }

    private fun showLoading() {
        if (!dialogLoading.isAdded)
            dialogLoading.show(supportFragmentManager, TAG)
    }

    private fun hideLoading() {
        if (dialogLoading.isAdded)
            dialogLoading.dismissAllowingStateLoss()
    }
}