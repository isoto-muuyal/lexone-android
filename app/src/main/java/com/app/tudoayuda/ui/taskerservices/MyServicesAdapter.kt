package com.app.tudoayuda.ui.taskerservices

import android.text.Editable
import android.util.DisplayMetrics
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.app.tudoayuda.R
import com.app.tudoayuda.databinding.ItemMyServicesBinding
import com.app.tudoayuda.helper.callback.OnItemClicked
import com.app.tudoayuda.model.ServiceResponse
import com.app.tudoayuda.utils.AppUtils

class MyServicesAdapter internal constructor(
    private val activity: AppCompatActivity,
    private val itemList: List<ServiceResponse.Service>,
    private val itemListener: OnItemClicked,
    private val from: String,
    private var selectedService: String
) :
    RecyclerView.Adapter<MyServicesAdapter.CategoryViewHolder>() {
    companion object {
        val TAG: String = MyServicesAdapter::class.java.simpleName
    }

    private var displayWidth: Int = 0
    private var displayHeight: Int = 0


    init {
        val displayMetrics = DisplayMetrics()
        activity.windowManager.defaultDisplay.getMetrics(displayMetrics)
        displayWidth = displayMetrics.widthPixels
        displayHeight = displayMetrics.heightPixels
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CategoryViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(
            R.layout.item_my_services, parent, false
        )
        return CategoryViewHolder(view)
    }

    override fun onBindViewHolder(holder: CategoryViewHolder, position: Int) {
        val item: ServiceResponse.Service = itemList[position]
        holder.binding.txtTitle.text = Editable.Factory.getInstance().newEditable(item.serviceName)
        holder.binding.txtSubCategory.text =
            Editable.Factory.getInstance().newEditable(item.subCategoryName)
        if (item.servicePrice != null) {
            holder.binding.txtPrice.text = AppUtils.getPricingType(
                activity, com.app.tudoayuda.api.AdminData.currencySymbol.toString(),
                item.servicePrice, item.servicePricing
            )

        } else {
            holder.binding.txtPrice.text = ""
        }
        holder.binding.blockedLay.visibility =
            if (item.serviceStatus != null && item.serviceStatus == "0") View.VISIBLE else View.GONE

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

    inner class CategoryViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val binding = ItemMyServicesBinding.bind(itemView)
    }

}