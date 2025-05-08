package com.app.tudoayuda.ui.needs

import android.graphics.Color
import android.os.Handler
import android.util.DisplayMetrics
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.app.tudoayuda.R
import com.app.tudoayuda.databinding.ItemLoadmoreProgressBinding
import com.app.tudoayuda.databinding.ItemMyNeedsBinding
import com.app.tudoayuda.helper.callback.OnItemClicked
import com.app.tudoayuda.model.PostNeedResponse
import com.app.tudoayuda.utils.AppUtils
import com.app.tudoayuda.utils.Constants
import com.app.tudoayuda.utils.DateUtils

class MyNeedsAdapter internal constructor(
    val activity: AppCompatActivity,
    val itemList: MutableList<PostNeedResponse?>,
    val type: String,
    val itemListener: OnItemClicked
) :
    RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    companion object {
        val TAG: String = MyNeedsAdapter::class.java.simpleName
    }

    private var displayWidth: Int = 0
    private var displayHeight: Int = 0

    init {
        val displayMetrics = DisplayMetrics()
        activity.windowManager.defaultDisplay.getMetrics(displayMetrics)
        displayWidth = displayMetrics.widthPixels
        displayHeight = displayMetrics.heightPixels
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        if (viewType == Constants.VIEW_TYPE_ITEM) {
            val view = LayoutInflater.from(parent.context).inflate(
                R.layout.item_my_needs, parent, false
            )
            return ItemViewHolder(view)
        } else {
            val view: View =
                LayoutInflater.from(parent.context)
                    .inflate(R.layout.item_loadmore_progress, parent, false)
            return LoadingViewHolder(view)
        }
    }

    override fun onBindViewHolder(viewHolder: RecyclerView.ViewHolder, position: Int) {
        if (viewHolder is ItemViewHolder) {
            val holder = viewHolder
            val item: PostNeedResponse? = itemList[position]
            if (item != null) {
                Glide.with(activity.applicationContext)
                    .load(item.categoryImage)
                    .placeholder(AppUtils.getPlaceHolderImage())
                    .error(AppUtils.getErrorImage())
                    .into(holder.binding.itemImage)
                holder.binding.txtTitle.text = item.name
                try {
                    when {
                        item.dueStatus -> {
                            holder.binding.txtNeedStatus.text = activity.getString(R.string.expired)
                            holder.binding.txtNeedStatus.setTextColor(
                                Color.RED
                            )
                        }
                        item.activeStatus -> {
                            holder.binding.txtNeedStatus.text = activity.getString(R.string.active)
                            holder.binding.txtNeedStatus.setTextColor(
                                ContextCompat.getColor(
                                    activity,
                                    R.color.colorGreenText
                                )
                            )
                        }
                        else -> {
                            holder.binding.txtNeedStatus.setTextColor(
                                ContextCompat.getColor(
                                    activity,
                                    R.color.colorPending
                                )
                            )
                            holder.binding.txtNeedStatus.text = activity.getString(R.string.pending)
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }

                holder.binding.txtPrice.text = com.app.tudoayuda.api.AdminData.currencySymbol + item.bookingPrice
                holder.binding.txtDate.text = DateUtils.getDateInUIFormat(item.date)
                holder.binding.txtLocation.text = item.location
            }
            holder.binding.itemLay.setOnClickListener(View.OnClickListener {
                itemListener.onItemClicked(item, Constants.TAG_EDIT, position)
            })
        }
    }

    override fun getItemCount(): Int {
        return itemList.size
    }

    override fun getItemViewType(position: Int): Int {
        return if (itemList[position] == null) {
            return Constants.VIEW_TYPE_LOADING
        } else {
            return Constants.VIEW_TYPE_ITEM
        }
    }
    fun addLoadingView() {
        //Add loading item
        Handler().post {
            itemList.add(null)
            notifyItemInserted(itemList.size - 1)
        }
    }

    fun removeLoadingView() {
        //Remove loading item
        if (itemList.size != 0 && itemList[itemList.size - 1] == null) {
            itemList.removeAt(itemList.size - 1)
            notifyItemRemoved(itemList.size)
        }
    }

    inner class ItemViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val binding = ItemMyNeedsBinding.bind(itemView)
    }

    inner class LoadingViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val binding = ItemLoadmoreProgressBinding.bind(itemView)
    }

}