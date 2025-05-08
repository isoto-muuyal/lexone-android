package com.app.tudoayuda.ui.notification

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
import com.app.tudoayuda.databinding.ItemNotificationsBinding
import com.app.tudoayuda.helper.callback.OnItemClicked
import com.app.tudoayuda.model.NotificationResponse
import com.app.tudoayuda.utils.AppUtils
import com.app.tudoayuda.utils.Constants
import com.app.tudoayuda.utils.DateUtils

class NotificationAdapter internal constructor(
    val activity: AppCompatActivity,
    val itemList: MutableList<NotificationResponse.Items?>,
    val type: String,
    val itemListener: OnItemClicked
) :
    RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    companion object {
        val TAG: String = NotificationAdapter::class.java.simpleName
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
            val view = LayoutInflater.from(parent.context).inflate(
                R.layout.item_notifications, parent, false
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
            val item: NotificationResponse.Items? = itemList[position]
            if (item != null) {

                if(item.logType.equals("approval")){
                    holder.binding.txtName.text = activity.getString(R.string.admin_team)
                    Glide.with(activity.applicationContext)
                        .load(ContextCompat.getDrawable(activity, R.mipmap.ic_launcher))
                        .placeholder(AppUtils.getProfilePlaceHolder())
                        .into(holder.binding.itemImage)
                    //holder.binding.txtDate.text = DateUtils.getDateInUIFormat(item.date)
                    holder.binding.txtDescription.text = item.description

                    holder.binding.txtBookingDate.visibility == View.GONE
                    holder.binding.txtDate.visibility == View.GONE
                    holder.binding.txtBookingDate.visibility = View.GONE
                    holder.binding.itemLay.setOnClickListener(View.OnClickListener {
                        //itemListener.onItemClicked(item, "", position)
                    })

                }else{
                    holder.binding.txtBookingDate.visibility == View.VISIBLE
                    holder.binding.txtDate.visibility == View.VISIBLE
                    holder.binding.txtBookingDate.visibility = View.VISIBLE

                    Glide.with(activity.applicationContext)
                        .load(item.userImage)
                        .placeholder(AppUtils.getProfilePlaceHolder())
                        .error(AppUtils.getProfilePlaceHolder())
                        .into(holder.binding.itemImage)
                    holder.binding.txtName.text = item.name
                    holder.binding.txtBookingDate.text =
                        item.serviceNames.joinToString(", ", "", " ", 5)
                    holder.binding.txtBookingId.text =
                        activity.getString(R.string._id) + item.referenceId.toUpperCase()
                    holder.binding.txtDate.text = DateUtils.getDateInUIFormat(item.date)
                    holder.binding.txtDescription.text = item.description

                    holder.binding.itemLay.setOnClickListener(View.OnClickListener {
                        itemListener.onItemClicked(item, "", position)
                    })
                }

            }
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
        val binding = ItemNotificationsBinding.bind(itemView)
    }

    inner class LoadingViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val binding = ItemLoadmoreProgressBinding.bind(itemView)
    }

}