package com.app.lexone.ui.taskerservices

import android.text.Editable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.app.lexone.R
import com.app.lexone.databinding.ItemCategoryBinding
import com.app.lexone.helper.callback.OnItemClicked
import com.app.lexone.model.CategoryResponse
import com.app.lexone.utils.AppUtils

class MyCategoryAdapter internal constructor(
    private val activity: AppCompatActivity,
    private val itemList: List<CategoryResponse.Category>,
    private val itemListener: OnItemClicked,
    private var selectedCategory: String
) :
    RecyclerView.Adapter<MyCategoryAdapter.CategoryViewHolder>() {
    companion object {
        val TAG: String = MyCategoryAdapter::class.java.simpleName
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CategoryViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(
            R.layout.item_category, parent, false
        )
        return CategoryViewHolder(view)
    }

    override fun onBindViewHolder(holder: CategoryViewHolder, position: Int) {
        val item: CategoryResponse.Category = itemList[position]
        holder.binding.blockedLay.visibility =
            if (item.categoryStatus != null && item.categoryStatus == "0") View.VISIBLE else View.GONE
        Glide.with(activity.applicationContext)
            .load(item.categoryImage)
            .placeholder(AppUtils.getPlaceHolderImage())
            .error(AppUtils.getErrorImage())
            .into(holder.binding.itemImage)
        holder.binding.txtTitle.text =
            Editable.Factory.getInstance().newEditable(item.categoryName)

        holder.binding.itemLay.setOnClickListener(View.OnClickListener {
            if (item.categoryStatus != null && item.categoryStatus == "0") {
                AppUtils.makeToast(activity.getString(R.string.category_not_available))
            } else {
                itemListener.onItemClicked(item, "", position)
            }
        })
    }

    override fun getItemCount(): Int {
        return itemList.size
    }

    inner class CategoryViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val binding = ItemCategoryBinding.bind(itemView)
        val params = binding.itemLay.layoutParams as RecyclerView.LayoutParams
    }

}