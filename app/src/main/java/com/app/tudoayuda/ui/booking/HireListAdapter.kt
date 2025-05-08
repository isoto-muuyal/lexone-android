package com.app.tudoayuda.ui.booking

import android.os.Handler
import android.text.Editable
import android.util.DisplayMetrics
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.app.tudoayuda.R
import com.app.tudoayuda.databinding.ItemHireListBinding
import com.app.tudoayuda.databinding.ItemLoadmoreProgressBinding
import com.app.tudoayuda.helper.callback.OnItemClicked
import com.app.tudoayuda.model.HireResponse
import com.app.tudoayuda.utils.AppUtils
import com.app.tudoayuda.utils.Constants

class HireListAdapter internal constructor(
    private val activity: AppCompatActivity,
    private val itemList: MutableList<HireResponse.Items?>,
    private val itemListener: OnItemClicked,
    private val pricingType: String
) :
    RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    companion object {
        val TAG: String = HireListAdapter::class.java.simpleName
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
        return if (viewType == Constants.VIEW_TYPE_LOADING) {
            val view = LayoutInflater.from(parent.context).inflate(
                R.layout.item_loadmore_progress, parent, false
            )
            LoadingViewHolder(view)
        } else {
            val view = LayoutInflater.from(parent.context).inflate(
                R.layout.item_hire_list, parent, false
            )
            MyViewHolder(view)
        }
    }

    override fun onBindViewHolder(viewHolder: RecyclerView.ViewHolder, position: Int) {
        val item: HireResponse.Items? = itemList[position]
        if (item != null) {
            val holder = viewHolder as MyViewHolder
            holder.binding.txtName.text = item.name
            holder.binding.txtPrice.text = AppUtils.getPricingType(
                activity,
                com.app.tudoayuda.api.AdminData.currencySymbol.toString(),
                item.price.toString(),
                pricingType
            )
            holder.binding.txtReviewsCount.text =
                Editable.Factory.getInstance().newEditable(item.rating.toString())
            holder.binding.txtTotalReviews.text =
                "(" + item.noOfRating.toString() + " " + activity.getString(R.string.reviews) + ")"
            holder.binding.txtJobsCount.text =
                Editable.Factory.getInstance()
                    .newEditable(item.completedTasks.toString() + " " + activity.getString(R.string.jobs))

            Glide.with(activity.applicationContext)
                .load(item.userImage)
                .placeholder(AppUtils.getProfilePlaceHolder())
                .error(AppUtils.getProfilePlaceHolder())
                .into(holder.binding.taskerImage)

            holder.binding.itemLay.setOnClickListener(View.OnClickListener {
                itemListener.onItemClicked(item, Constants.TAG_PROFILE, position)
            })

            holder.binding.btnHire.setOnClickListener(View.OnClickListener {
                itemListener.onItemClicked(item, Constants.TAG_HIRE, position)
            })
        }
    }

    override fun getItemViewType(position: Int): Int {
        return if (itemList[position] == null) {
            Constants.VIEW_TYPE_LOADING
        } else {
            Constants.VIEW_TYPE_ITEM
        }
    }

    override fun getItemCount(): Int {
        return itemList.size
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

    inner class MyViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val binding = ItemHireListBinding.bind(itemView)
    }

    inner class LoadingViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val binding = ItemLoadmoreProgressBinding.bind(itemView)
    }

}