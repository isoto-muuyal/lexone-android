package com.app.tudoayuda.ui.mybookings

import android.graphics.Color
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
import com.app.tudoayuda.databinding.ItemMyBookingsBinding
import com.app.tudoayuda.helper.callback.OnItemClicked
import com.app.tudoayuda.model.BookingStatus
import com.app.tudoayuda.model.MyBookingsResponse
import com.app.tudoayuda.utils.AppUtils
import com.app.tudoayuda.utils.Constants
import com.app.tudoayuda.utils.DateUtils


class MyBookingsAdapter internal constructor(
    val activity: AppCompatActivity,
    val itemList: List<MyBookingsResponse.BookingList>,
    val type: String,
    val itemListener: OnItemClicked
) :
    RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    companion object {
        val TAG: String = MyBookingsAdapter::class.java.simpleName
    }

    private var showLoading = false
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
            val itemView: View =
                LayoutInflater.from(parent.context)
                    .inflate(R.layout.item_my_bookings, parent, false)
            return ItemViewHolder(itemView)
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
            val item: MyBookingsResponse.BookingList = itemList[position]
            Glide.with(activity.applicationContext)
                .load(item.itemImage)
                .placeholder(AppUtils.getPlaceHolderImage())
                .error(AppUtils.getErrorImage())
                .into(holder.binding.itemImage)
            holder.binding.txtTitle.text = item.itemName
            holder.binding.txtDate.text =
                DateUtils.getDateInUIFormat(item.date)
            holder.binding.txtBookingId.text = activity.getString(R.string._id) + item.referenceId.toUpperCase()
            holder.binding.txtPrice.text = com.app.tudoayuda.api.AdminData.currencySymbol + item.price
            if (item.status == BookingStatus.TAG_ACCEPTED || item.status == BookingStatus.TAG_COMPLETED) {
                holder.binding.txtBookingStatus.setTextColor(
                    ContextCompat.getColor(
                        activity,
                        R.color.colorGreenText
                    )
                )
            } else if (item.status == BookingStatus.TAG_CANCELLED || item.status == BookingStatus.TAG_REFUNDED
            ) {
                holder.binding.txtBookingStatus.setTextColor(Color.RED)
            } else {
                holder.binding.txtBookingStatus.setTextColor(
                    ContextCompat.getColor(
                        activity,
                        R.color.colorPending
                    )
                )
            }
            holder.binding.txtBookingStatus.text =
                AppUtils.getBookingStatusList(activity, item.status)
            /*if (type == Constants.TAG_ONGOING) {
                holder.binding.txtBookingStatus.visibility = View.VISIBLE
                holder.binding.txtBookingStatus.text = AppUtils.getBookingStatus(item.status)
            } else {
                holder.binding.txtBookingStatus.visibility = View.GONE
                holder.binding.txtBookingStatus.text = ""
            }*/
            holder.binding.txtLocation.text = item.location
            holder.binding.itemLay.setOnClickListener(View.OnClickListener {
                itemListener.onItemClicked(item, "", position)
            })
        }
    }

    override fun getItemCount(): Int {
        var itemCount: Int = itemList.size
        if (showLoading)
            itemCount++;
        return itemCount;
    }

    override fun getItemViewType(position: Int): Int {
        if (showLoading && isPositionFooter(position))
            return Constants.VIEW_TYPE_LOADING
        return Constants.VIEW_TYPE_ITEM
    }

    fun isPositionFooter(position: Int): Boolean {
        return position == itemCount - 1 && showLoading
    }

    fun showLoading(value: Boolean) {
        showLoading = value
    }

    inner class ItemViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val binding = ItemMyBookingsBinding.bind(itemView)
    }

    inner class LoadingViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val binding = ItemLoadmoreProgressBinding.bind(itemView)
    }

}