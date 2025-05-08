package com.app.tudoayuda.ui.home.category

import android.text.Editable
import android.util.DisplayMetrics
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.app.tudoayuda.R
import com.app.tudoayuda.databinding.ItemSubCategoryBinding
import com.app.tudoayuda.helper.callback.OnItemClicked
import com.app.tudoayuda.model.SubCategoryResponse
import com.app.tudoayuda.utils.AppUtils

class SubCategoryAdapter internal constructor(
    private val activity: AppCompatActivity,
    private val itemList: List<SubCategoryResponse.SubCategory>,
    private val itemListener: OnItemClicked
) :
    RecyclerView.Adapter<SubCategoryAdapter.CategoryViewHolder>() {
    companion object {
        val TAG: String = SubCategoryAdapter::class.java.simpleName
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
            R.layout.item_sub_category, parent, false
        )
        return CategoryViewHolder(view)
    }

    override fun onBindViewHolder(holder: CategoryViewHolder, position: Int) {
        val item: SubCategoryResponse.SubCategory = itemList[position]
        Glide.with(activity.applicationContext)
            .load(item.subCategoryImage)
            .placeholder(AppUtils.getPlaceHolderImage())
            .error(AppUtils.getErrorImage())
            .into(holder.binding.itemImage)
        holder.binding.txtTitle.text =
            Editable.Factory.getInstance().newEditable(item.subCategoryName)

        holder.binding.itemLay.setOnClickListener(View.OnClickListener {
            itemListener.onItemClicked(item, "", position)
        })
    }

    override fun getItemCount(): Int {
        return itemList.size
    }

    inner class CategoryViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val binding = ItemSubCategoryBinding.bind(itemView)
        val params = binding.itemLay.layoutParams as RecyclerView.LayoutParams
    }

}