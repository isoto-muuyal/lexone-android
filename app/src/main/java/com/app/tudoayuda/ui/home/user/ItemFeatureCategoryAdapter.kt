package com.app.tudoayuda.ui.home.user

import android.content.Intent
import android.text.Editable
import android.util.DisplayMetrics
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.app.tudoayuda.R
import com.app.tudoayuda.databinding.ItemHomeFeatureCategoryBinding
import com.app.tudoayuda.model.HomeItemResponse
import com.app.tudoayuda.model.SubCategoryResponse
import com.app.tudoayuda.ui.home.HomeActivity
import com.app.tudoayuda.ui.home.category.UserServicesActivity
import com.app.tudoayuda.utils.AppUtils
import com.app.tudoayuda.utils.Constants

class ItemFeatureCategoryAdapter internal constructor(
    private val activity: HomeActivity,
    private val holderPosition: Int,
    private val itemList: List<HomeItemResponse.FeatureItems>,
    private val categoryId: String,
    private val categoryName: String,
    private val categoryType: String,
    private val locationType: String
) :
    RecyclerView.Adapter<ItemFeatureCategoryAdapter.ViewHolderFeatureCategory>() {
    companion object {
        val TAG: String = ItemFeatureCategoryAdapter::class.java.simpleName
    }

    private var displayWidth: Int = 0
    private var displayHeight: Int = 0


    init {
        val displayMetrics = DisplayMetrics()
        activity.windowManager.defaultDisplay.getMetrics(displayMetrics)
        displayWidth = displayMetrics.widthPixels
        displayHeight = displayMetrics.heightPixels
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolderFeatureCategory {
        val view = LayoutInflater.from(parent.context).inflate(
            R.layout.item_home_feature_category, parent, false
        )
        return ViewHolderFeatureCategory(view)
    }

    override fun onBindViewHolder(holder: ViewHolderFeatureCategory, position: Int) {
        val item: HomeItemResponse.FeatureItems = itemList[position]
        holder.params.width = (displayWidth * (0.40)).toInt()
        holder.params.height = (holder.params.width * 0.75).toInt()
        holder.binding.itemImage.layoutParams = holder.params
        Glide.with(activity.applicationContext)
            .load(item.itemImage)
            .placeholder(AppUtils.getPlaceHolderImage())
            .error(AppUtils.getErrorImage())
            .into(holder.binding.itemImage)
        holder.binding.txtTitle.text =
            Editable.Factory.getInstance().newEditable(item.itemName)
        holder.binding.itemLay.setOnClickListener(View.OnClickListener {
            val item: SubCategoryResponse.SubCategory = SubCategoryResponse.SubCategory(
                item.itemId, item.itemName, item.itemImage, item.itemDescription
            )
            val intent: Intent = Intent(activity, UserServicesActivity::class.java)
            intent.putExtra(Constants.TAG_CATEGORY_ID, categoryId)
            intent.putExtra(Constants.TAG_CATEGORY_NAME, categoryName)
            intent.putExtra(Constants.TAG_CATEGORY_IMAGE, "")
            intent.putExtra(Constants.TAG_CATEGORY_TYPE, categoryType)
            intent.putExtra(Constants.TAG_LOCATION_TYPE, locationType)
            intent.putExtra(Constants.TAG_SUBCATEGORY_ID, item.subCategoryId)
            intent.putExtra(Constants.TAG_SUBCATEGORY_NAME, item.subCategoryName)
            intent.putExtra(Constants.TAG_SUBCATEGORY_IMAGE, item.subCategoryImage)
            intent.putExtra(Constants.TAG_FROM, Constants.TAG_SUBCATEGORY)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            activity.startActivity(intent)

        })
    }

    override fun getItemCount(): Int {
        return itemList.size
    }

    inner class ViewHolderFeatureCategory(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val binding = ItemHomeFeatureCategoryBinding.bind(itemView)
        val params = ConstraintLayout.LayoutParams(
            ConstraintLayout.LayoutParams.MATCH_PARENT,
            ConstraintLayout.LayoutParams.WRAP_CONTENT
        )
    }

}