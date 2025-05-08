package com.app.tudoayuda.ui.home.user

import android.text.Editable
import android.util.DisplayMetrics
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.app.tudoayuda.R
import com.app.tudoayuda.databinding.ItemHomeServicesBinding
import com.app.tudoayuda.helper.callback.OnHomeItemClicked
import com.app.tudoayuda.model.HomeItemResponse
import com.app.tudoayuda.ui.home.HomeActivity
import com.app.tudoayuda.utils.AppUtils
import com.app.tudoayuda.utils.Constants

class HomeCategoryAdapter internal constructor(
    activity: HomeActivity,
    itemList: List<HomeItemResponse.CategoryItems>,
    onClicked: OnHomeItemClicked
) :
    RecyclerView.Adapter<HomeCategoryAdapter.ViewHolderServices>() {
    companion object {
        val TAG: String = HomeCategoryAdapter::class.java.simpleName
    }

    private val homeActivity: HomeActivity = activity
    private var itemList: List<HomeItemResponse.CategoryItems> = ArrayList()
    private val onClicked = onClicked
    private var displayWidth: Int = 0
    private var displayHeight: Int = 0

    init {
        this.itemList = itemList
        val displayMetrics = DisplayMetrics()
        homeActivity.windowManager.defaultDisplay.getMetrics(displayMetrics)
        displayWidth = displayMetrics.widthPixels
        displayHeight = displayMetrics.heightPixels
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolderServices {
        val view = LayoutInflater.from(parent.context).inflate(
            R.layout.item_home_services, parent, false
        )
        return ViewHolderServices(view)
    }

    override fun onBindViewHolder(holder: ViewHolderServices, position: Int) {
        val item: HomeItemResponse.CategoryItems = itemList[position]
        holder.params.width = (displayWidth * (0.30)).toInt()
        holder.params.height = (holder.params.width * 0.6).toInt()
        holder.binding.itemImage.layoutParams = holder.params
        Glide.with(homeActivity.applicationContext)
            .load(item.itemImage)
            .placeholder(AppUtils.getPlaceHolderImage())
            .error(AppUtils.getErrorImage())
            .into(holder.binding.itemImage)
        holder.binding.txtTitle.text = Editable.Factory.getInstance().newEditable(item.itemName)
        holder.binding.itemLay.setOnClickListener(View.OnClickListener {
            onClicked.onHomeItemClicked(item, Constants.TAG_CATEGORY)
        })
    }

    override fun getItemCount(): Int {
        return itemList.size
    }

    inner class ViewHolderServices(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val binding = ItemHomeServicesBinding.bind(itemView)
        val params = ConstraintLayout.LayoutParams(
            ConstraintLayout.LayoutParams.WRAP_CONTENT,
            ConstraintLayout.LayoutParams.WRAP_CONTENT
        )
    }

}