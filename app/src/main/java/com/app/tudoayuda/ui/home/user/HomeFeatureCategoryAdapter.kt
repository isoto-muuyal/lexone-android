package com.app.tudoayuda.ui.home.user

import android.content.Intent
import android.graphics.Rect
import android.util.DisplayMetrics
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.app.tudoayuda.R
import com.app.tudoayuda.databinding.HomeFeatureVerticalHolderBinding
import com.app.tudoayuda.model.HomeItemResponse
import com.app.tudoayuda.ui.home.HomeActivity
import com.app.tudoayuda.ui.home.category.SubCategoryActivity
import com.app.tudoayuda.utils.Constants

class HomeFeatureCategoryAdapter internal constructor(
    private val activity: HomeActivity,
    private val itemList: List<HomeItemResponse.FeatureCategory>
) :
    RecyclerView.Adapter<HomeFeatureCategoryAdapter.ViewHolderFeatureCategory>() {
    companion object {
        val TAG: String = HomeFeatureCategoryAdapter::class.java.simpleName
        private val ITEM_VIEW_TYPE_HEADER = 0
        private val ITEM_VIEW_TYPE_ITEM = 1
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
            R.layout.home_feature_vertical_holder, parent, false
        )
        return ViewHolderFeatureCategory(view)
    }

    override fun onBindViewHolder(holder: ViewHolderFeatureCategory, position: Int) {
        val item: HomeItemResponse.FeatureCategory = itemList[position]
        if (item.featureItems.isNullOrEmpty()) {
            holder.binding.txtHeader.visibility = View.GONE
            holder.binding.txtViewAll.visibility = View.GONE
            holder.binding.txtHeader.text = ""
        } else {
            holder.binding.txtHeader.text = item.itemName
            holder.binding.txtHeader.visibility = View.VISIBLE
            holder.binding.txtViewAll.visibility =
                if (item.featureItems.isNotEmpty()) View.VISIBLE else View.GONE
            val horizontalSpacing =
                activity.resources.getDimension(R.dimen.activity_horizontal_margin).toInt()
            val topSpacing =
                activity.resources.getDimension(R.dimen.size_12).toInt()
            holder.binding.rvFeatureCategory.addItemDecoration(
                object : RecyclerView.ItemDecoration() {
                    override fun getItemOffsets(
                        outRect: Rect,
                        view: View,
                        parent: RecyclerView,
                        state: RecyclerView.State
                    ) {
                        val position = parent.getChildViewHolder(view).adapterPosition
                        val itemCount = state.itemCount
                        outRect.left = horizontalSpacing
                        if (position == itemCount - 1) {
                            outRect.right = horizontalSpacing
                        } else {
                            outRect.right = 0
                        }
                        outRect.top = topSpacing
                        outRect.bottom = 0
                    }
                }
            )
            val adapter =
                ItemFeatureCategoryAdapter(
                    activity,
                    position,
                    item.featureItems,
                    item.itemId,
                    item.itemName,
                    item.itemType,
                    item.locationType
                )
            holder.binding.rvFeatureCategory.adapter = adapter
            adapter.notifyDataSetChanged()
            holder.binding.txtViewAll.setOnClickListener(View.OnClickListener {
                val intent = Intent(activity, SubCategoryActivity::class.java)
                intent.putExtra(Constants.TAG_CATEGORY_ID, item.itemId)
                intent.putExtra(Constants.TAG_CATEGORY_NAME, item.itemName)
                intent.putExtra(Constants.TAG_CATEGORY_IMAGE, "")
                intent.putExtra(Constants.TAG_CATEGORY_TYPE, item.itemType)
                intent.putExtra(Constants.TAG_LOCATION_TYPE, item.locationType)
                intent.putExtra(Constants.TAG_FROM, Constants.TAG_CATEGORY)
                intent.putExtra(Constants.TAG_TYPE, Constants.TAG_VIEW)
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                activity.startActivity(intent)
            })
        }
    }

    override fun getItemCount(): Int {
        return itemList.size
    }

    inner class ViewHolderFeatureCategory(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val binding = HomeFeatureVerticalHolderBinding.bind(itemView)
    }

}