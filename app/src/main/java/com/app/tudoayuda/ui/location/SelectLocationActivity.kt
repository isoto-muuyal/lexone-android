package com.app.tudoayuda.ui.location

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.os.Bundle
import android.os.Handler
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import androidx.recyclerview.widget.DividerItemDecoration
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.app.tudoayuda.R
import com.app.tudoayuda.app.BaseActivity
import com.app.tudoayuda.databinding.ActivitySelectLocationBinding
import com.app.tudoayuda.helper.LocaleManager
import com.app.tudoayuda.helper.callback.OnClicked
import com.app.tudoayuda.utils.AppUtils
import com.app.tudoayuda.utils.Constants

class SelectLocationActivity : BaseActivity(), OnClicked {

    companion object {
        private val TAG = SelectLocationActivity::class.simpleName
    }

    private lateinit var binding: ActivitySelectLocationBinding
    lateinit var mContext: Context
    lateinit var locationAdapter: LocationAdapter
    var cityList: MutableList<String> = ArrayList()
    private var selectedCity: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val inflate: ActivitySelectLocationBinding =
            ActivitySelectLocationBinding.inflate(layoutInflater)
        binding = inflate;
        setContentView(inflate.root)
        mContext = this
        initView()
    }

    private fun initView() {
        if (LocaleManager.isRTL()) {
            binding.toolBar.btnBack.rotation = 180F
        } else {
            binding.toolBar.btnBack.rotation = 0F
        }
        binding.toolBar.txtTitle.text = getString(R.string.search_location)
        binding.toolBar.btnBack.setOnClickListener(View.OnClickListener {
            onBackPressed()
        })
        binding.nullLay.txtNull.text = getString(R.string.location_not_found)
        cityList.addAll(com.app.tudoayuda.api.AdminData.cityList)

        setAdapter()
        binding.edtSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(charSequence: CharSequence?, p1: Int, p2: Int, p3: Int) {

            }

            override fun onTextChanged(charSequence: CharSequence?, p1: Int, p2: Int, p3: Int) {
                if (charSequence.isNullOrEmpty()) {
                    binding.btnClear.visibility = View.GONE
                } else {
                    binding.btnClear.visibility = View.VISIBLE
                }
            }

            override fun afterTextChanged(charSequence: Editable?) {
                locationAdapter.filter.filter(charSequence)
                setNullLay()
            }
        })

        binding.btnClear.setOnClickListener(View.OnClickListener {
            binding.edtSearch.text = Editable.Factory.getInstance().newEditable("")
        })
    }

    private fun setAdapter() {
        /*if (intent.hasExtra(Constants.TAG_LOCATION)) {
            selectedLocation = intent.getStringExtra(Constants.TAG_LOCATION)
        }*/
        try {
            if (intent.hasExtra(Constants.TAG_LOCATION)) {
                selectedCity = intent.getStringExtra(Constants.TAG_LOCATION)!!
            }
        } catch (e: NullPointerException) {
            e.printStackTrace()
        }
        val horizontalSpacing = resources.getDimension(R.dimen.activity_horizontal_margin).toInt()
        val verticalSpacing = resources.getDimension(R.dimen.size_6).toInt()
        binding.rvLocation.addItemDecoration(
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
                    outRect.top = verticalSpacing
                    outRect.bottom = verticalSpacing
                }
            }
        )
        // initialize an instance of linear layout manager
        val layoutManager = LinearLayoutManager(
            this,
            RecyclerView.VERTICAL,
            false
        ).apply {
            // specify the layout manager for recycler view
            binding.rvLocation.layoutManager = this
        }
        val divider = DividerItemDecoration(this, layoutManager.orientation)
//        divider.setDrawable(ContextCompat.getDrawable(this, R.drawable.divider)!!)
        binding.rvLocation.addItemDecoration(divider)
        locationAdapter = LocationAdapter(this, cityList, this, selectedCity)
        binding.rvLocation.adapter = locationAdapter
        locationAdapter.notifyDataSetChanged()
        setNullLay()
    }

    private fun setNullLay() {
        Handler().postDelayed(Runnable {
            if (locationAdapter.itemCount == 0) {
                binding.nullLay.parentLay.visibility = View.VISIBLE
            } else {
                binding.nullLay.parentLay.visibility = View.GONE
            }
        }, 100)
    }

    override fun onItemClicked(obj: Any?) {
        val location: String = obj as String
        val intent: Intent = Intent()
        intent.putExtra(Constants.TAG_LOCATION, location)
        setResult(Activity.RESULT_OK, intent)
        finish()
    }

    override fun onNetworkStateChanged(isConnected: Boolean) {
        AppUtils.showNoInternetSnack(
            this@SelectLocationActivity,
            binding.parentLay,
            isConnected
        )
    }
}