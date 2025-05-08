package com.app.tudoayuda.ui.home.user

import android.util.DisplayMetrics
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.app.tudoayuda.R
import com.app.tudoayuda.databinding.ItemHomeRecentTaskBinding
import com.app.tudoayuda.helper.callback.OnHomeItemClicked
import com.app.tudoayuda.model.HomeItemResponse
import com.app.tudoayuda.ui.home.HomeActivity
import com.app.tudoayuda.utils.AppUtils
import com.app.tudoayuda.utils.Constants

class HomeRecentTaskAdapter internal constructor(
    val activity: HomeActivity,
    val itemList: List<HomeItemResponse.RecentTasks>,
    val onClicked: OnHomeItemClicked
) :
    RecyclerView.Adapter<HomeRecentTaskAdapter.ViewHolderRecentTask>() {
    companion object {
        val TAG: String = HomeRecentTaskAdapter::class.java.simpleName
    }

    private var displayWidth: Int = 0
    private var displayHeight: Int = 0

    init {
        val displayMetrics = DisplayMetrics()
        activity.windowManager.defaultDisplay.getMetrics(displayMetrics)
        displayWidth = displayMetrics.widthPixels
        displayHeight = displayMetrics.heightPixels
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolderRecentTask {
        val view = LayoutInflater.from(parent.context).inflate(
            R.layout.item_home_recent_task, parent, false
        )
        return ViewHolderRecentTask(view)
    }

    override fun onBindViewHolder(holder: ViewHolderRecentTask, position: Int) {
        val item: HomeItemResponse.RecentTasks = itemList[position]
        holder.params.width = (displayWidth * (0.70)).toInt()
        Glide.with(activity.applicationContext)
            .load(item.itemImage)
            .placeholder(AppUtils.getPlaceHolderImage())
            .error(AppUtils.getErrorImage())
            .into(holder.binding.userImage)
        holder.binding.txtTitle.text = item.subcategoryName
        holder.binding.txtPrice.text = com.app.tudoayuda.api.AdminData.currencySymbol + item.price
        holder.binding.txtDescription.text = item.description

        holder.binding.itemLay.setOnClickListener(View.OnClickListener {
            onClicked.onHomeItemClicked(item, Constants.TAG_RECENT_TASK)
        })
    }

    override fun getItemCount(): Int {
        return itemList.size
    }

    inner class ViewHolderRecentTask(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val binding = ItemHomeRecentTaskBinding.bind(itemView)
        val params = binding.itemLay.layoutParams as RecyclerView.LayoutParams
    }

}