package com.app.tudoayuda.ui.search

import android.os.Handler
import android.util.DisplayMetrics
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.app.tudoayuda.R
import com.app.tudoayuda.databinding.ItemLoadmoreProgressBinding
import com.app.tudoayuda.databinding.ItemSearchCategoryBinding
import com.app.tudoayuda.helper.callback.OnItemClicked
import com.app.tudoayuda.model.SearchResponse
import com.app.tudoayuda.utils.AppUtils
import com.app.tudoayuda.utils.Constants

class SearchAdapter internal constructor(
    private val activity: AppCompatActivity,
    private val itemList: MutableList<SearchResponse.Category?>,
    private val itemListener: OnItemClicked,
    private val from: String,
    private var selectedService: String
) :
    RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    companion object {
        val TAG: String = SearchAdapter::class.java.simpleName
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
        if (viewType == Constants.VIEW_TYPE_LOADING) {
            val view = LayoutInflater.from(parent.context).inflate(
                R.layout.item_loadmore_progress, parent, false
            )
            return LoadingViewHolder(view)
        } else {
            val view = LayoutInflater.from(parent.context).inflate(
                R.layout.item_search_category, parent, false
            )
            return CategoryViewHolder(view)
        }
    }

    override fun onBindViewHolder(viewHolder: RecyclerView.ViewHolder, position: Int) {
        val item: SearchResponse.Category? = itemList[position]
        if (viewHolder is CategoryViewHolder) {
            val holder = viewHolder
            if (item != null) {
                when (item.type) {
                    Constants.TAG_CATEGORY -> {
                        Glide.with(activity.applicationContext)
                            .load(item.categoryImage)
                            .placeholder(AppUtils.getPlaceHolderImage())
                            .error(AppUtils.getErrorImage())
                            .into(holder.binding.itemImage)
                        holder.binding.txtTitle.text = item.categoryName
                        holder.binding.txtSubTitle.text = activity.getString(R.string.category)
                    }
                    Constants.TAG_SUBCATEGORY -> {
                        Glide.with(activity.applicationContext)
                            .load(item.subCategoryImage)
                            .placeholder(AppUtils.getPlaceHolderImage())
                            .error(AppUtils.getErrorImage())
                            .into(holder.binding.itemImage)
                        holder.binding.txtTitle.text = item.subCategoryName
                        holder.binding.txtSubTitle.text = item.categoryName
                    }
                    else -> {
                        Glide.with(activity.applicationContext)
                            .load(item.serviceImage)
                            .placeholder(AppUtils.getPlaceHolderImage())
                            .error(AppUtils.getErrorImage())
                            .into(holder.binding.itemImage)
                        holder.binding.txtTitle.text = item.serviceName
                        holder.binding.txtSubTitle.text =
                            item.categoryName + " - " + item.subCategoryName
                    }
                }

                holder.binding.itemLay.setOnClickListener(View.OnClickListener {
                    itemListener.onItemClicked(item, "", position)
                })
            }
        } else {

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
        return if (itemList != null) itemList.size else 0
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

    inner class CategoryViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val binding = ItemSearchCategoryBinding.bind(itemView)
    }

    inner class LoadingViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val binding = ItemLoadmoreProgressBinding.bind(itemView)
    }

}