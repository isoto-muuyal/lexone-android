package com.app.tudoayuda.ui.taskerservices

import android.text.Editable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.app.tudoayuda.R
import com.app.tudoayuda.databinding.ItemSelectCategoryBinding
import com.app.tudoayuda.helper.callback.OnClicked
import com.app.tudoayuda.model.CategoryResponse
import com.app.tudoayuda.utils.AppUtils

class SelectCategoryAdapter internal constructor(
    private val activity: AppCompatActivity,
    private val itemList: List<CategoryResponse.Category>,
    private val onClicked: OnClicked,
    private var selectedCategory: String
) :
    RecyclerView.Adapter<SelectCategoryAdapter.CategoryViewHolder>() {
    companion object {
        val TAG: String = SelectCategoryAdapter::class.java.simpleName
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CategoryViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(
            R.layout.item_select_category, parent, false
        )
        return CategoryViewHolder(view)
    }

    override fun onBindViewHolder(holder: CategoryViewHolder, position: Int) {
        val item: CategoryResponse.Category = itemList[position]
        holder.binding.imageSelector.visibility = if (selectedCategory == item.categoryId)
            View.VISIBLE else View.GONE
        Glide.with(activity.applicationContext)
            .load(item.categoryImage)
            .placeholder(AppUtils.getPlaceHolderImage())
            .error(AppUtils.getErrorImage())
            .into(holder.binding.itemImage)
        holder.binding.txtTitle.text = Editable.Factory.getInstance().newEditable(item.categoryName)
        holder.binding.blockedLay.visibility =
            if (item.categoryStatus != null && item.categoryStatus == "0") View.VISIBLE else View.GONE

        holder.binding.itemLay.setOnClickListener(View.OnClickListener {
            if (item.categoryStatus != null && item.categoryStatus == "0") {
                AppUtils.makeToast(activity.getString(R.string.category_not_available))
            } else {
                selectedCategory = item.categoryId
                notifyDataSetChanged()
                onClicked.onItemClicked(item)
            }
        })
    }

    override fun getItemCount(): Int {
        return itemList.size
    }

    inner class CategoryViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val binding = ItemSelectCategoryBinding.bind(itemView)
        val params = binding.itemLay.layoutParams as RecyclerView.LayoutParams
    }

}