package com.app.tudoayuda.ui.home.profile.tasker

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.app.tudoayuda.R
import com.app.tudoayuda.databinding.ItemPortfolioBinding
import com.app.tudoayuda.helper.callback.OnItemClicked
import com.app.tudoayuda.model.TaskerProfileResponse
import com.app.tudoayuda.utils.AppUtils
import com.app.tudoayuda.utils.Constants

class UploadPortfolioAdapter internal constructor(
    private val activity: AppCompatActivity,
    private val itemList: MutableList<TaskerProfileResponse.Portfolio>,
    private val itemListener: OnItemClicked
) :
    RecyclerView.Adapter<UploadPortfolioAdapter.CategoryViewHolder>() {
    companion object {
        val TAG: String = UploadPortfolioAdapter::class.java.simpleName
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CategoryViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(
            R.layout.item_portfolio, parent, false
        )
        return CategoryViewHolder(view)
    }

    override fun onBindViewHolder(holder: CategoryViewHolder, position: Int) {
        val item: TaskerProfileResponse.Portfolio = itemList[position]
        if (item.itemUrl.isNullOrEmpty()) {
            holder.binding.btnRemove.visibility = View.INVISIBLE
        } else {
            holder.binding.btnRemove.visibility = View.VISIBLE
            Glide.with(activity.applicationContext)
                .load(item.itemUrl)
                .error(AppUtils.getErrorImage())
                .placeholder(AppUtils.getPlaceHolderImage())
                .into(holder.binding.itemImage)
        }

        holder.binding.itemImage.setOnClickListener(View.OnClickListener {
            itemListener.onItemClicked(itemList[position], Constants.TAG_VIEW, position)
        })

        holder.binding.btnRemove.setOnClickListener(View.OnClickListener {
            itemListener.onItemClicked(itemList[position], Constants.TAG_REMOVE, position)
        })
    }

    override fun getItemCount(): Int {
        return itemList.size
    }

    inner class CategoryViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val binding = ItemPortfolioBinding.bind(itemView)
    }

}