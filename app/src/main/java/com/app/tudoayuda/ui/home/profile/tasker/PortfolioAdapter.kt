package com.app.tudoayuda.ui.home.profile.tasker

import android.util.DisplayMetrics
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.app.tudoayuda.R
import com.app.tudoayuda.databinding.ItemImagesBinding
import com.app.tudoayuda.helper.callback.OnItemClicked
import com.app.tudoayuda.model.TaskerProfileResponse
import com.app.tudoayuda.utils.AppUtils
import com.app.tudoayuda.utils.Constants

class PortfolioAdapter internal constructor(
    val activity: AppCompatActivity,
    val itemList: List<TaskerProfileResponse.Portfolio>,
    val type: String,
    val itemListener: OnItemClicked
) :
    RecyclerView.Adapter<PortfolioAdapter.ItemViewHolder>() {
    companion object {
        val TAG: String = PortfolioAdapter::class.java.simpleName
    }

    private var displayWidth: Int = 0
    private var displayHeight: Int = 0

    init {
        val displayMetrics = DisplayMetrics()
        activity.windowManager.defaultDisplay.getMetrics(displayMetrics)
        displayWidth = displayMetrics.widthPixels
        displayHeight = displayMetrics.heightPixels
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ItemViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(
            R.layout.item_images, parent, false
        )
        return ItemViewHolder(view)
    }

    override fun onBindViewHolder(holder: ItemViewHolder, position: Int) {
        val item: TaskerProfileResponse.Portfolio = itemList[position]
        Glide.with(activity.applicationContext)
            .load(item.itemUrl)
            .placeholder(AppUtils.getPlaceHolderImage())
            .error(AppUtils.getErrorImage())
            .into(holder.binding.itemImage)
    }

    override fun getItemCount(): Int {
        return itemList.size
    }

    inner class ItemViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val binding = ItemImagesBinding.bind(itemView)
        var params: RecyclerView.LayoutParams =
            binding.itemLay.layoutParams as RecyclerView.LayoutParams

        init {
            params.width = (displayWidth * (0.40)).toInt()
            binding.itemLay.setOnClickListener(View.OnClickListener {
                itemListener.onItemClicked(
                    /*itemList[adapterPosition]*/"",
                    Constants.TAG_IMAGE,
                    adapterPosition
                )
            })
        }
    }
}