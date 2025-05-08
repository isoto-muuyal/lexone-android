package com.app.tudoayuda.ui.image

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.app.tudoayuda.R
import com.app.tudoayuda.databinding.ItemMultiImageBinding
import com.app.tudoayuda.helper.callback.OnItemClicked
import com.app.tudoayuda.model.TaskerProfileResponse
import com.app.tudoayuda.utils.AppUtils

class MultiImageAdapter internal constructor(
    private val activity: AppCompatActivity,
    private val itemList: List<TaskerProfileResponse.Portfolio>,
    private val itemListener: OnItemClicked,
    private var currentPosition: Int
) :
    RecyclerView.Adapter<MultiImageAdapter.MyViewHolder>() {
    companion object {
        val TAG: String = MultiImageAdapter::class.java.simpleName
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MyViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(
            R.layout.item_multi_image, parent, false
        )
        return MyViewHolder(view)
    }

    override fun onBindViewHolder(holder: MyViewHolder, position: Int) {
        val item: TaskerProfileResponse.Portfolio = itemList[position]
        holder.binding.imageSelector.visibility = if (currentPosition == position)
            View.VISIBLE else View.GONE
        Glide.with(activity.applicationContext)
            .load(item.itemUrl)
            .placeholder(AppUtils.getPlaceHolderImage())
            .error(AppUtils.getErrorImage())
            .into(holder.binding.itemImage)

        holder.binding.itemLay.setOnClickListener(View.OnClickListener {
            currentPosition = position
            notifyDataSetChanged()
            itemListener.onItemClicked("", "", position)
        })

    }

    override fun getItemCount(): Int {
        return itemList.size
    }

    fun setCurrentPosition(currentPosition: Int) {
        this.currentPosition = currentPosition
        notifyDataSetChanged()
    }

    inner class MyViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val binding = ItemMultiImageBinding.bind(itemView)
    }

}