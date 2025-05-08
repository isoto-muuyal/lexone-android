package com.app.tudoayuda.ui.home.tasker

import android.util.DisplayMetrics
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.app.tudoayuda.R
import com.app.tudoayuda.databinding.ItemHomeRecentTaskBinding
import com.app.tudoayuda.helper.callback.OnItemClicked
import com.app.tudoayuda.model.DashboardResponse
import com.app.tudoayuda.ui.home.HomeActivity
import com.app.tudoayuda.utils.AppUtils
import com.app.tudoayuda.utils.Constants

class UpcomingAdapter internal constructor(
    val activity: HomeActivity,
    homeItemList: MutableList<DashboardResponse.UpcomingTask?>,
    val itemListener: OnItemClicked
) :
    RecyclerView.Adapter<UpcomingAdapter.ViewHolderItems>() {
    companion object {
        val TAG: String = UpcomingAdapter::class.java.simpleName
    }

    private var itemList: MutableList<DashboardResponse.UpcomingTask?> = ArrayList()
    private var displayWidth: Int = 0
    private var displayHeight: Int = 0

    init {
        this.itemList = homeItemList
        val displayMetrics = DisplayMetrics()
        activity.windowManager.defaultDisplay.getMetrics(displayMetrics)
        displayWidth = displayMetrics.widthPixels
        displayHeight = displayMetrics.heightPixels
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): UpcomingAdapter.ViewHolderItems {
        val view = LayoutInflater.from(parent.context).inflate(
            R.layout.item_home_recent_task, parent, false
        )
        return ViewHolderItems(view)
    }

    override fun onBindViewHolder(holder: UpcomingAdapter.ViewHolderItems, position: Int) {
        try {
            holder.params.width = (displayWidth * (0.70)).toInt()
//            holder.params.height = (holder.params.width * 0.7).toInt()
            holder.binding.itemLay.layoutParams = holder.params
            holder.binding.txtTitle.gravity = Gravity.CENTER
            val item: DashboardResponse.UpcomingTask? = itemList[position]
            holder.binding.txtTitle.text = item?.subCategoryName
            holder.binding.txtPrice.text = com.app.tudoayuda.api.AdminData.currencySymbol + item?.price
            holder.binding.txtDescription.text = item?.description
            Glide.with(activity.applicationContext)
                .load(item?.itemImage)
                .placeholder(AppUtils.getPlaceHolderImage())
                .error(AppUtils.getErrorImage())
                .into(holder.binding.userImage)

            holder.binding.itemLay.setOnClickListener(View.OnClickListener {
                itemListener.onItemClicked(item, Constants.TAG_VIEW, position)
            })
        } catch (e: NullPointerException) {
            e.printStackTrace()
        }
    }

    override fun getItemCount(): Int {
        return itemList.size
    }

    override fun getItemViewType(position: Int): Int {
        return if (itemList[position] == null) {
            Constants.VIEW_TYPE_LOADING
        } else {
            Constants.VIEW_TYPE_ITEM
        }
    }

    inner class ViewHolderItems(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val binding = ItemHomeRecentTaskBinding.bind(itemView)
        val params = binding.itemLay.layoutParams as RecyclerView.LayoutParams
    }
}