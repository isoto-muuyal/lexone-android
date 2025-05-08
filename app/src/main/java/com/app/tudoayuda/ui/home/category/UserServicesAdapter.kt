package com.app.tudoayuda.ui.home.category

import android.os.Handler
import android.text.Editable
import android.util.DisplayMetrics
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.app.tudoayuda.R
import com.app.tudoayuda.databinding.ItemMarketplaceServicesBinding
import com.app.tudoayuda.databinding.ItemProfessionalServicesBinding
import com.app.tudoayuda.helper.callback.OnItemClicked
import com.app.tudoayuda.model.ServiceResponse
import com.app.tudoayuda.utils.AppUtils
import com.app.tudoayuda.utils.Constants


class UserServicesAdapter internal constructor(
    private val activity: AppCompatActivity,
    private val itemList: List<ServiceResponse.Service>,
    private val itemListener: OnItemClicked,
    private val categoryType: String,
    private var selectedService: String
) :
    RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    companion object {
        val TAG: String = UserServicesAdapter::class.java.simpleName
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
        if (viewType == Constants.VIEW_TYPE_PROFESSIONAL) {
            val view = LayoutInflater.from(parent.context).inflate(
                R.layout.item_professional_services, parent, false
            )
            return ProfessionalViewHolder(view)
        } else {
            val view = LayoutInflater.from(parent.context).inflate(
                R.layout.item_marketplace_services, parent, false
            )
            return MarketPlaceViewHolder(view)
        }
    }

    override fun onBindViewHolder(viewHolder: RecyclerView.ViewHolder, position: Int) {
        if (viewHolder is ProfessionalViewHolder) {
            val holder = viewHolder
            val item: ServiceResponse.Service = itemList[position]
            holder.binding.txtTitle.text = item.serviceName
            if (item.servicePrice != null) {
                holder.binding.txtPrice.text = AppUtils.getPricingType(
                    activity,
                    com.app.tudoayuda.api.AdminData.currencySymbol.toString(),
                    item.servicePrice,
                    item.servicePricing
                )
            } else {
                holder.binding.txtPrice.text = ""
            }

            Glide.with(activity.applicationContext)
                .load(item.serviceImage)
                .placeholder(AppUtils.getPlaceHolderImage())
                .error(AppUtils.getErrorImage())
                .into(holder.binding.itemImage)

            holder.binding.itemLay.setOnClickListener(View.OnClickListener {
                itemListener.onItemClicked(item, "", position)
            })

            holder.binding.btnAdd.setColorFilter(
                ContextCompat.getColor(
                    activity,
                    R.color.colorActive
                )
            )
            holder.binding.btnMinus.setColorFilter(
                ContextCompat.getColor(
                    activity,
                    R.color.colorActive
                )
            )

            val add = activity.getString(R.string.add)
            holder.binding.txtQuantity.maxEms = add.length
            if (item.serviceQuantity.isNullOrEmpty() || item.serviceQuantity == "0") {
                item.serviceQuantity = "0"
                holder.binding.txtQuantity.text = activity.getString(R.string.add)
                holder.binding.btnMinus.setColorFilter(
                    ContextCompat.getColor(
                        activity,
                        R.color.colorInActive
                    )
                )
            } else {
                holder.binding.txtQuantity.text = item.serviceQuantity
                if (item.serviceQuantity.toInt() == com.app.tudoayuda.api.AdminData.userServiceLimit) {
                    holder.binding.btnAdd.setColorFilter(
                        ContextCompat.getColor(
                            activity,
                            R.color.colorInActive
                        )
                    )
                }
            }

            holder.binding.btnAdd.setOnClickListener(View.OnClickListener {
                holder.binding.btnMinus.setColorFilter(
                    ContextCompat.getColor(
                        activity,
                        R.color.colorActive
                    )
                )
                if (item.serviceQuantity.isNullOrEmpty() || item.serviceQuantity == "0") {
                    holder.binding.btnAdd.setColorFilter(
                        ContextCompat.getColor(
                            activity,
                            R.color.colorPrimary
                        )
                    )
                    item.serviceQuantity = 1.toString()
                    holder.binding.txtQuantity.text = item.serviceQuantity
                    itemListener.onItemClicked(item, Constants.TAG_ADD, position)
                } else {
                    if (item.serviceQuantity.toInt() == com.app.tudoayuda.api.AdminData.userServiceLimit) {
                        AppUtils.makeToast(activity.getString(R.string.maximum_limit_exceeds))
                    } else {
                        item.serviceQuantity = (item.serviceQuantity.toInt() + 1).toString()
                        holder.binding.txtQuantity.text = item.serviceQuantity
                        itemListener.onItemClicked(item, Constants.TAG_ADD, position)
                        if (item.serviceQuantity.toInt() == com.app.tudoayuda.api.AdminData.userServiceLimit) {
                            holder.binding.btnAdd.setColorFilter(
                                ContextCompat.getColor(
                                    activity,
                                    R.color.colorInActive
                                )
                            )
                        } else {
                            holder.binding.btnAdd.setColorFilter(
                                ContextCompat.getColor(
                                    activity,
                                    R.color.colorPrimary
                                )
                            )
                        }
                    }
                }
            })

            holder.binding.btnMinus.setOnClickListener(View.OnClickListener {
                holder.binding.btnAdd.setColorFilter(
                    ContextCompat.getColor(
                        activity,
                        R.color.colorActive
                    )
                )
                if (item.serviceQuantity.isNullOrEmpty() || item.serviceQuantity == "0") {
                    holder.binding.btnAdd.setColorFilter(
                        ContextCompat.getColor(
                            activity,
                            R.color.colorActive
                        )
                    )
                } else {
                    if (item.serviceQuantity.toInt() == 1) {
                        holder.binding.btnMinus.setColorFilter(
                            ContextCompat.getColor(
                                activity,
                                R.color.colorInActive
                            )
                        )
                        holder.binding.txtQuantity.text = activity.getString(R.string.add)
                        item.serviceQuantity = 0.toString()
                    } else {
                        holder.binding.btnMinus.setColorFilter(
                            ContextCompat.getColor(
                                activity,
                                R.color.colorPrimary
                            )
                        )
                        item.serviceQuantity = (item.serviceQuantity.toInt() - 1).toString()
                        holder.binding.txtQuantity.text = item.serviceQuantity
                    }
                    itemListener.onItemClicked(item, Constants.TAG_MINUS, position)
                }
            })
        } else {
            val holder = viewHolder as MarketPlaceViewHolder
            val item: ServiceResponse.Service = itemList[position]
            holder.binding.txtTitle.text =
                Editable.Factory.getInstance().newEditable(item.serviceName)
            if (selectedService.toString() == item.serviceId) {
                holder.binding.txtTitle.setTextColor(
                    ContextCompat.getColor(
                        activity,
                        R.color.colorPrimary
                    )
                )
            } else {
                holder.binding.txtTitle.setTextColor(
                    ContextCompat.getColor(
                        activity,
                        R.color.colorPrimaryText
                    )
                )
            }
            if (item.servicePrice.isNotEmpty()) {
                holder.binding.txtPrice.text =
                    Editable.Factory.getInstance().newEditable(
                        com.app.tudoayuda.api.AdminData.currencySymbol + " " + item.servicePrice +
                                "/" + item.servicePricing
                    )
            } else {
                holder.binding.txtPrice.text = ""
            }

            Glide.with(activity.applicationContext)
                .load(item.serviceImage)
                .placeholder(AppUtils.getPlaceHolderImage())
                .error(AppUtils.getErrorImage())
                .into(holder.binding.itemImage)

            holder.binding.itemLay.setOnClickListener(View.OnClickListener {
                selectedService = item.serviceId
                Handler().postDelayed(Runnable { notifyDataSetChanged() }, 200)
                itemListener.onItemClicked(item, Constants.TAG_MARKETPLACE, position)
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
        val binding = ItemProfessionalServicesBinding.bind(itemView)
    }

    inner class MarketPlaceViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val binding = ItemMarketplaceServicesBinding.bind(itemView)
    }

}