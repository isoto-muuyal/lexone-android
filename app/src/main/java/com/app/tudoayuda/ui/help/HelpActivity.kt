package com.app.tudoayuda.ui.help

import android.graphics.Rect
import android.os.Bundle
import android.view.View
import androidx.recyclerview.widget.RecyclerView
import com.app.tudoayuda.R
import com.app.tudoayuda.api.ApiConstants
import com.app.tudoayuda.api.ApiInterface
import com.app.tudoayuda.app.BaseActivity
import com.app.tudoayuda.databinding.ActivityHelpBinding
import com.app.tudoayuda.helper.connectivity.NetworkStatus
import com.app.tudoayuda.helper.LocaleManager
import com.app.tudoayuda.model.HelpResponse
import com.app.tudoayuda.utils.AppUtils
import com.app.tudoayuda.utils.Constants
import com.app.tudoayuda.utils.PrefUtils
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response


class HelpActivity : BaseActivity() {
    companion object {
        private val TAG = HelpActivity::class.simpleName
    }

    private lateinit var binding: ActivityHelpBinding
    lateinit var apiInterface: ApiInterface
    private var itemList: MutableList<HelpResponse.Items> = ArrayList()
    lateinit var adapter: HelpAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val inflate: ActivityHelpBinding = ActivityHelpBinding.inflate(layoutInflater)
        binding = inflate;
        setContentView(inflate.root)
        apiInterface = com.app.tudoayuda.api.ApiClient.createService(ApiInterface::class.java)

        initView()
        setAdapter()
        getHelps()
    }

    private fun initView() {
        if (LocaleManager.isRTL()) {
            binding.toolBar.btnBack.rotation = 180F
        } else {
            binding.toolBar.btnBack.rotation = 0F
        }
        binding.toolBar.txtTitle.visibility = View.VISIBLE
        binding.toolBar.txtTitle.text = getString(R.string.help)
        binding.toolBar.btnBack.setOnClickListener(View.OnClickListener {
            onBackPressed()
        })
    }

    private fun setAdapter() {
        val horizontalSpacing = resources.getDimension(R.dimen.activity_horizontal_margin).toInt()
        val verticalSpacing = resources.getDimension(R.dimen.size_0).toInt()
        val topSpace = resources.getDimension(R.dimen.size_10).toInt()
        binding.rvHelp.addItemDecoration(
            object : RecyclerView.ItemDecoration() {
                override fun getItemOffsets(
                    outRect: Rect,
                    view: View,
                    parent: RecyclerView,
                    state: RecyclerView.State
                ) {
                    val position = parent.getChildViewHolder(view).adapterPosition
                    val itemCount = state.itemCount
                    outRect.left = horizontalSpacing
                    outRect.right = horizontalSpacing
                    outRect.top = topSpace
                    outRect.bottom = verticalSpacing
                }
            }
        )
        adapter = HelpAdapter(this, itemList)
        binding.rvHelp.setHasFixedSize(true)
        binding.rvHelp.adapter = adapter
        adapter.notifyDataSetChanged()
    }

    private fun getContactUs(): HelpResponse.Items {
        return HelpResponse.Items(getString(R.string.contact_us), "")
    }

    private fun getHelps() {
        if (NetworkStatus.isConnected) {
            val call: Call<HelpResponse> =
                if (PrefUtils.getString(Constants.TAG_USER_TYPE, "")
                        .equals(Constants.TAG_USER)
                ) {
                    apiInterface.getUserHelps()
                } else {
                    apiInterface.getTaskerHelps()
                }
            call.enqueue(object : Callback<HelpResponse> {
                override fun onResponse(
                    call: Call<HelpResponse>,
                    response: Response<HelpResponse>
                ) {
                    if (response.isSuccessful && response.body()?.statusCode == ApiConstants.OK) {
                        val helpList = response.body()?.items
                        itemList.clear()
                        itemList.add(0, getContactUs())
                        helpList?.let { itemList.addAll(it) }
                        adapter.notifyDataSetChanged()
                    }
                }

                override fun onFailure(call: Call<HelpResponse>, t: Throwable) {
                    t.printStackTrace()
                }

            })
        } else {
            AppUtils.showNoInternetSnack(
                this@HelpActivity,
                binding.parentLay,
                false
            )
        }
    }

    override fun onNetworkStateChanged(isConnected: Boolean) {
        AppUtils.showNoInternetSnack(
            this@HelpActivity,
            binding.parentLay,
            isConnected
        )
    }
}