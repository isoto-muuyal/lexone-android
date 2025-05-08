package com.app.tudoayuda.ui.taskerservices

import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.os.Bundle
import android.view.View
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.app.tudoayuda.R
import com.app.tudoayuda.api.ApiConstants
import com.app.tudoayuda.api.ApiInterface
import com.app.tudoayuda.app.BaseActivity
import com.app.tudoayuda.databinding.ActivitySelectCategoryBinding
import com.app.tudoayuda.databinding.BottomAlertDialogBinding
import com.app.tudoayuda.helper.LocaleManager
import com.app.tudoayuda.helper.callback.OnClicked
import com.app.tudoayuda.helper.connectivity.NetworkStatus
import com.app.tudoayuda.livedata.IDemandViewModel
import com.app.tudoayuda.model.CategoryResponse
import com.app.tudoayuda.ui.home.HomeActivity
import com.app.tudoayuda.ui.home.category.SubCategoryActivity
import com.app.tudoayuda.ui.search.SearchActivity
import com.app.tudoayuda.utils.AppUtils
import com.app.tudoayuda.utils.Constants
import com.app.tudoayuda.utils.GetSet

class SelectCategoryActivity : BaseActivity(), OnClicked {
    companion object {
        val TAG = SelectCategoryActivity::class.java.simpleName
    }

    private lateinit var binding: ActivitySelectCategoryBinding
    private lateinit var apiInterface: ApiInterface
    private lateinit var mContext: Context
    private var from: String? = null
    private var type: String? = null
    private lateinit var homeViewModel: IDemandViewModel
    private val categoryList: MutableList<CategoryResponse.Category> = ArrayList()
    private var adapter: SelectCategoryAdapter? = null
    private lateinit var deactivateDialog: BottomSheetDialog

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySelectCategoryBinding.inflate(layoutInflater)
        setContentView(binding.root)
        mContext = this
        apiInterface = com.app.tudoayuda.api.ApiClient.createService(ApiInterface::class.java)
        if (intent.hasExtra(Constants.TAG_FROM)) {
            from = intent.getStringExtra(Constants.TAG_FROM)
        }
        if (intent.hasExtra(Constants.TAG_TYPE)) {
            type = intent.getStringExtra(Constants.TAG_TYPE)
        }
        homeViewModel = ViewModelProvider(this).get(IDemandViewModel::class.java)

        initView()
    }

    override fun onNetworkStateChanged(isConnected: Boolean) {
        AppUtils.showNoInternetSnack(this, binding.parentLay, isConnected)
    }

    private fun initView() {
        binding.toolBar.txtTitle.text = getString(R.string.select_your_services)
        if (LocaleManager.isRTL()) {
            binding.toolBar.btnBack.rotation = 180F
        } else {
            binding.toolBar.btnBack.rotation = 0F
        }
        binding.toolBar.btnBack.setOnClickListener(View.OnClickListener {
            onBackPressed()
        })
        initAlertDialog()
        binding.searchLay.setOnClickListener(View.OnClickListener {
            val intent: Intent = Intent(this, SearchActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            intent.putExtra(Constants.TAG_FROM, from)
            intent.putExtra(Constants.TAG_TYPE, type)
            if (from.equals(Constants.TAG_SIGNUP) || from.equals(Constants.TAG_PROFILE)) {
                startActivity(intent)
            } else if (from.equals(Constants.TAG_NEED)) {
                startActivityForResult(intent, Constants.POST_NEED_REQ_CODE)
            }
        })
        binding.edtSearch.setOnClickListener(View.OnClickListener {
            binding.searchLay.performClick()
        })
        binding.swipeRefreshLay.setOnRefreshListener {
            getCategoryItems()
        }

        setAdapter()
        setSwipeRefresh(true)
        getCategoryItems()
    }

    private fun setAdapter() {
        val spacing = resources.getDimension(R.dimen.activity_horizontal_margin).toInt()
        val gridSpacing = resources.getDimension(R.dimen.size_10).toInt()
        binding.rvCategory.addItemDecoration(
            object : RecyclerView.ItemDecoration() {
                override fun getItemOffsets(
                    outRect: Rect,
                    view: View,
                    parent: RecyclerView,
                    state: RecyclerView.State
                ) {
                    val position = parent.getChildViewHolder(view).adapterPosition
                    val itemCount = state.itemCount
                    val layoutManager = parent.layoutManager as GridLayoutManager
                    if (layoutManager != null) {
                        val cols = layoutManager.spanCount
                        val rows = itemCount / cols
                        if (LocaleManager.isRTL()) {
                            outRect.left = if (position % cols == cols - 1) spacing else gridSpacing
                            outRect.right =
                                if (position % cols == cols - 1) gridSpacing else spacing
                            outRect.top = spacing
                            outRect.bottom = if (position / cols == rows - 1) spacing else 0
                        } else {
                            outRect.left = if (position % cols == cols - 1) gridSpacing else spacing
                            outRect.right =
                                if (position % cols == cols - 1) spacing else gridSpacing
                            outRect.top = spacing
                            outRect.bottom = if (position / cols == rows - 1) spacing else 0
                        }
                    }
                }
            }
        )
        if (adapter == null) {
            adapter = SelectCategoryAdapter(this, categoryList, this, "")
            binding.rvCategory.adapter = adapter
            adapter?.notifyDataSetChanged()
        } else {
            adapter?.notifyDataSetChanged()
        }
    }

    private fun getCategoryItems() {
        if (NetworkStatus.isConnected) {
            homeViewModel.getCategoryRepo()
                .observe(this, { response ->
                    if (response != null) {
                        if (response.statusCode == ApiConstants.OK) {
                            //Remove the Loading View
                            if (binding.swipeRefreshLay.isRefreshing) {
                                categoryList.clear()
                            }
                            categoryList.addAll(response.categoryList)
                            adapter?.notifyDataSetChanged()
                        } else if (response.statusCode == ApiConstants.UNAUTHORIZED) {
                            AppUtils.makeToast(response.message)
                            GetSet.logout(this)
                        } else if (response.statusCode == ApiConstants.INVALID_REQUEST) {
                            AppUtils.makeToast(response.message)
                        } else {
                            AppUtils.makeToast(getString(R.string.something_went_wrong))
                        }
                        setSwipeRefresh(false)
                        setNullLay()
                    } else {
                        setNullLay()
                    }
                })
        } else {
            onNetworkStateChanged(false)
            setSwipeRefresh(false)
            setNullLay()
        }
    }

    private fun setSwipeRefresh(isRefresh: Boolean) {
        binding.swipeRefreshLay.isRefreshing = isRefresh
    }

    private fun setNullLay() {
        binding.nullLay.parentLay.visibility =
            if (categoryList.isEmpty()) View.VISIBLE else View.GONE
    }

    override fun onItemClicked(obj: Any?) {
        val item: CategoryResponse.Category = obj as CategoryResponse.Category
        val intent: Intent = Intent(this, SubCategoryActivity::class.java)
        intent.putExtra(Constants.TAG_CATEGORY_ID, item.categoryId)
        intent.putExtra(Constants.TAG_CATEGORY_NAME, item.categoryName)
        intent.putExtra(Constants.TAG_CATEGORY_IMAGE, item.categoryImage)
        intent.putExtra(Constants.TAG_CATEGORY_TYPE, item.categoryType)
        intent.putExtra(Constants.TAG_LOCATION_TYPE, item.locationType)
        intent.putExtra(Constants.TAG_FROM, from)
        intent.putExtra(Constants.TAG_TYPE, type)
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
        if (from.equals(Constants.TAG_SIGNUP) || from.equals(Constants.TAG_PROFILE)) {
            startActivity(intent)
        } else if (from.equals(Constants.TAG_NEED)) {
            startActivityForResult(intent, Constants.POST_NEED_REQ_CODE)
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == Constants.POST_NEED_REQ_CODE && resultCode == RESULT_OK) {
            if (data != null) {
                val bundle = data.extras
                val intent = Intent()
                if (bundle != null) {
                    intent.putExtras(bundle)
                }
                setResult(RESULT_OK, intent)
                finish()
            }
        }
    }

    override fun onBackPressed() {
        if (from.toString() == Constants.TAG_SIGNUP) {
            AppUtils.showSignupAlertDialog(this)
        } else {
            super.onBackPressed()
        }
    }

    private fun initAlertDialog() {
        val dialogBinding = BottomAlertDialogBinding.inflate(layoutInflater)
        deactivateDialog = BottomSheetDialog(this, R.style.BottomSheetDialog)
        deactivateDialog.setContentView(dialogBinding.root)
        dialogBinding.txtTitle.text = getString(R.string.alert)
        dialogBinding.txtMessage.text = getString(R.string.tasker_signup_description)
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
            deactivateDialog.dismiss()
        })

        dialogBinding.btnYes.setOnClickListener(View.OnClickListener {
            val intent: Intent =
                Intent(this@SelectCategoryActivity, HomeActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
            finish()
        })

        deactivateDialog.setOnShowListener { dialogInterface ->
            val dialog = dialogInterface as BottomSheetDialog
            val bottomSheet = dialog.findViewById<View>(R.id.design_bottom_sheet)
            if (bottomSheet != null) {
                BottomSheetBehavior.from(bottomSheet).state =
                    BottomSheetBehavior.STATE_EXPANDED
                BottomSheetBehavior.from(bottomSheet).skipCollapsed = true
                BottomSheetBehavior.from(bottomSheet).isHideable = true
            }
        }

        deactivateDialog.setOnDismissListener { dialogInterface ->
            val dialog = dialogInterface as BottomSheetDialog
            val bottomSheet = dialog.findViewById<View>(R.id.design_bottom_sheet)
            if (bottomSheet != null) {
                BottomSheetBehavior.from(bottomSheet).state =
                    BottomSheetBehavior.STATE_COLLAPSED
                BottomSheetBehavior.from(bottomSheet).skipCollapsed = true
                BottomSheetBehavior.from(bottomSheet).isHideable = true
            }
        }
    }
}