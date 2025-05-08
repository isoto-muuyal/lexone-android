package com.app.tudoayuda.ui.home.category

import android.text.Editable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.app.tudoayuda.R
import com.app.tudoayuda.databinding.ItemCategoryBinding
import com.app.tudoayuda.helper.callback.OnClicked
import com.app.tudoayuda.model.CategoryResponse
import com.app.tudoayuda.utils.AppUtils

class CategoryAdapter internal constructor(
    private val activity: AppCompatActivity,
    private val itemList: List<CategoryResponse.Category>,
    private val onClicked: OnClicked,
    private var selectedCategory: String
) :
    RecyclerView.Adapter<CategoryAdapter.CategoryViewHolder>() {
    companion object {
        val TAG: String = CategoryAdapter::class.java.simpleName
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CategoryViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(
            R.layout.item_category, parent, false
        )
        return CategoryViewHolder(view)
    }

    override fun onBindViewHolder(holder: CategoryViewHolder, position: Int) {
        val item: CategoryResponse.Category = itemList[position]

        Glide.with(activity.applicationContext)
            .load(item.categoryImage)
            .placeholder(AppUtils.getPlaceHolderImage())
            .error(AppUtils.getErrorImage())
            .into(holder.binding.itemImage)
        holder.binding.txtTitle.text = Editable.Factory.getInstance().newEditable(item.categoryName)

        holder.binding.itemLay.setOnClickListener(View.OnClickListener {
            selectedCategory = item.categoryId
            notifyItemChanged(position)
            onClicked.onItemClicked(item)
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