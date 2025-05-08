package com.app.tudoayuda.ui.taskerservices

import android.util.DisplayMetrics
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.app.tudoayuda.R
import com.app.tudoayuda.databinding.ItemTaskerMarketplaceBinding
import com.app.tudoayuda.databinding.ItemTaskerProfessionalBinding
import com.app.tudoayuda.helper.callback.OnItemClicked
import com.app.tudoayuda.model.ServiceResponse
import com.app.tudoayuda.utils.AppUtils
import com.app.tudoayuda.utils.Constants

class TaskerServicesAdapter internal constructor(
    private val activity: AppCompatActivity,
    private val itemList: List<ServiceResponse.Service>,
    private val itemListener: OnItemClicked,
    private val categoryType: String,
    private var selectedService: String
) :
    RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    companion object {
        val TAG: String = TaskerServicesAdapter::class.java.simpleName
    }

    private var displayWidth: Int = 0
    private var displayHeight: Int = 0


    init {
        val displayMetrics = DisplayMetrics()
        activity.windowManager.defaultDisplay.getMetrics(displayMetrics)
        displayWidth = displayMetrics.widthPixels
        displayHeight = displayMetrics.heightPixels
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): RecyclerView.ViewHolder {
        if (viewType == Constants.VIEW_TYPE_PROFESSIONAL) {
            val view = LayoutInflater.from(parent.context).inflate(
                R.layout.item_tasker_professional, parent, false
            )
            return ProfessionalViewHolder(view)
        } else {
            val view = LayoutInflater.from(parent.context).inflate(
                R.layout.item_tasker_marketplace, parent, false
            )
            return MarketplaceViewHolder(view)
        }
    }

    override fun onBindViewHolder(viewHolder: RecyclerView.ViewHolder, position: Int) {
        val item: ServiceResponse.Service = itemList[position]
        if (viewHolder is ProfessionalViewHolder) {
            val holder = viewHolder
            holder.binding.txtTitle.text = item.serviceName
            holder.binding.txtPrice.text = AppUtils.getPricingType(
                activity,
                com.app.tudoayuda.api.AdminData.currencySymbol.toString(), item.servicePrice, item.servicePricing
            )
            holder.binding.blockedLay.visibility =
                if (item.serviceStatus != null && item.serviceStatus == "0") View.VISIBLE else View.GONE
            Glide.with(activity.applicationContext)
                .load(item.serviceImage)
                .placeholder(AppUtils.getPlaceHolderImage())
                .error(AppUtils.getErrorImage())
                .into(holder.binding.itemImage)
            holder.binding.btnSelect.isChecked = !item.isNew

            holder.binding.btnSelect.setOnClickListener(View.OnClickListener {
                holder.binding.itemLay.performClick()
            })

            holder.binding.itemLay.setOnClickListener(View.OnClickListener {
                if (item.serviceStatus != null && item.serviceStatus == "0") {
                    AppUtils.makeToast(activity.getString(R.string.service_not_available))
                } else {
                    itemListener.onItemClicked(item, "", position)
                }
            })
        } else if (viewHolder is MarketplaceViewHolder) {
            val holder = viewHolder
            holder.binding.blockedLay.visibility =
                if (item.serviceStatus != null && item.serviceStatus == "0") View.VISIBLE else View.GONE
            holder.binding.txtTitle.text = item.serviceName
            if (item.isNew) {
                holder.binding.txtTitle.setTextColor(
                    ContextCompat.getColor(
                        activity,
                        R.color.colorPrimaryText
                    )
                )
            } else {
                holder.binding.txtTitle.setTextColor(
                    ContextCompat.getColor(
                        activity,
                        R.color.colorPrimary
                    )
                )
            }
            if (item.servicePrice.isNotEmpty()) {
                holder.binding.txtPrice.text =
                    com.app.tudoayuda.api.AdminData.currencySymbol + " " + item.servicePrice + "/" + item.servicePricing
            } else {
                holder.binding.txtPrice.text = ""
            }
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
    }

    override fun getItemCount(): Int {
        return itemList.size
    }

    override fun getItemViewType(position: Int): Int {
        if (categoryType.isNotEmpty()) {
            return if (categoryType == Constants.TAG_PROFESSIONAL) {
                Constants.VIEW_TYPE_PROFESSIONAL
            } else {
                Constants.VIEW_TYPE_MARKETPLACE
            }
        }
        return Constants.VIEW_TYPE_MARKETPLACE
    }

    inner class ProfessionalViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val binding = ItemTaskerProfessionalBinding.bind(itemView)
    }

    inner class MarketplaceViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val binding = ItemTaskerMarketplaceBinding.bind(itemView)
    }

}