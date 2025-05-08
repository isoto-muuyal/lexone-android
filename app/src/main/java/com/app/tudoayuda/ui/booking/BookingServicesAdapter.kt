package com.app.tudoayuda.ui.booking

import android.text.Editable
import android.util.DisplayMetrics
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.app.tudoayuda.R
import com.app.tudoayuda.databinding.ItemBookingServicesBinding
import com.app.tudoayuda.helper.callback.OnItemClicked
import com.app.tudoayuda.model.ServiceResponse
import com.app.tudoayuda.utils.AppUtils
import com.app.tudoayuda.utils.Constants

class BookingServicesAdapter internal constructor(
    private val activity: AppCompatActivity,
    private val itemList: List<ServiceResponse.Service>,
    private val itemListener: OnItemClicked,
    private val from: String
) :
    RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    companion object {
        val TAG: String = BookingServicesAdapter::class.java.simpleName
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
        val view = LayoutInflater.from(parent.context).inflate(
            R.layout.item_booking_services, parent, false
        )
        return MyViewHolder(view)
    }

    override fun onBindViewHolder(myViewHolder: RecyclerView.ViewHolder, position: Int) {
        val holder = myViewHolder as MyViewHolder
        val item: ServiceResponse.Service = itemList[position]
        if (item.isNotAvailable != null && item.isNotAvailable!!) {
            holder.binding.txtNotAvailable.visibility = View.VISIBLE
            holder.binding.removeLay.visibility = View.VISIBLE
            holder.binding.removeLay.setOnClickListener(View.OnClickListener {
                itemListener.onItemClicked(item, Constants.TAG_REMOVE, position)
            })
        } else {
            holder.binding.txtNotAvailable.visibility = View.GONE
            holder.binding.removeLay.visibility = View.GONE
        }
        holder.binding.txtTitle.text = Editable.Factory.getInstance().newEditable(item.serviceName)
        if (from == Constants.TAG_NEED) {
            holder.binding.priceLay.visibility = View.GONE
        } else {
            holder.binding.priceLay.visibility = View.VISIBLE
        }
        val builder: StringBuilder = StringBuilder()
        builder.append(com.app.tudoayuda.api.AdminData.currencySymbol.toString()).append(" ")
            .append(AppUtils.getNumberFormat()?.format(item.servicePrice.toDouble()).toString())
            .append("/").append(
                if (item.servicePricing == Constants.TAG_UNIT) {
                    activity.getString(R.string.unit)
                } else {
                    activity.getString(R.string.hr)
                }
            )
        holder.binding.txtItemPrice.text = builder.toString()

        holder.binding.txtQuantity.text =
            AppUtils.getNumberFormat()?.format(item.serviceQuantity.toDouble()).toString()

        item.serviceTotalPrice =
            AppUtils.getNumberFormat()
                ?.format(item.servicePrice.toDouble() * item.serviceQuantity.toDouble())
                .toString()
        holder.binding.txtTotalPrice.text =
            Editable.Factory.getInstance()
                .newEditable(
                    com.app.tudoayuda.api.AdminData.currencySymbol + " " + AppUtils.getNumberFormat()
                        ?.format(item.servicePrice.toDouble() * item.serviceQuantity.toDouble())
                )

        Glide.with(activity.applicationContext)
            .load(item.serviceImage)
            .placeholder(AppUtils.getPlaceHolderImage())
            .error(AppUtils.getErrorImage())
            .into(holder.binding.itemImage)

        holder.binding.itemLay.setOnClickListener(View.OnClickListener {
            if (item.serviceStatus != null && item.serviceStatus == "0") {
                AppUtils.makeToast(activity.getString(R.string.service_not_available))
            } else {
                itemListener.onItemClicked(item, "", position)
            }
        })
    }

    override fun getItemCount(): Int {
        return itemList.size
    }

    inner class MyViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val binding = ItemBookingServicesBinding.bind(itemView)
    }

}