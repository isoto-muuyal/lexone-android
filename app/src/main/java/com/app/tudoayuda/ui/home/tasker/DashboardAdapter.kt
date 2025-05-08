package com.app.tudoayuda.ui.home.tasker

import android.graphics.Color
import android.util.DisplayMetrics
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.app.tudoayuda.R
import com.app.tudoayuda.databinding.ItemDashboardBinding
import com.app.tudoayuda.ui.home.HomeActivity
import com.app.tudoayuda.utils.Constants

class DashboardAdapter internal constructor(
    val activity: HomeActivity,
    val itemList: MutableList<HashMap<String, String>>
) :
    RecyclerView.Adapter<DashboardAdapter.ViewHolderItems>() {
    companion object {
        val TAG: String = DashboardAdapter::class.java.simpleName
    }

    private var displayWidth: Int = 0
    private var displayHeight: Int = 0

    init {
        val displayMetrics = DisplayMetrics()
        activity.windowManager.defaultDisplay.getMetrics(displayMetrics)
        displayWidth = displayMetrics.widthPixels
        displayHeight = displayMetrics.heightPixels
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): DashboardAdapter.ViewHolderItems {
        val view = LayoutInflater.from(parent.context).inflate(
            R.layout.item_dashboard, parent, false
        )
        return ViewHolderItems(view)
    }

    override fun onBindViewHolder(holder: DashboardAdapter.ViewHolderItems, position: Int) {
        try {
            holder.params.width = (displayWidth * (0.40)).toInt()
//            holder.binding.itemLay.layoutParams = holder.params
//            holder.binding.itemLay.minimumWidth = (displayWidth * (0.40)).toInt()
//            holder.binding.itemLay.minimumHeight = holder.params.height
            val item: HashMap<String, String> = itemList[position]
            holder.binding.txtName.text = item[Constants.TAG_ITEM_NAME]
            holder.binding.txtTotalCount.text = item[Constants.TAG_DATA]
            when (position) {
                0 -> {
                    holder.binding.iconIndicator.setImageDrawable(
                        ContextCompat.getDrawable(
                            activity,
                            R.drawable.tasker_indicator
                        )
                    )
                    holder.binding.iconIndicator.colorFilter = null
                }
                1 -> {
                    holder.binding.iconIndicator.setImageDrawable(
                        ContextCompat.getDrawable(
                            activity,
                            R.drawable.tasker_indicator
                        )
                    )
                    holder.binding.iconIndicator.setColorFilter(Color.parseColor("#FF851A"))
                }
                2 -> {
                    holder.binding.iconIndicator.setImageDrawable(
                        ContextCompat.getDrawable(
                            activity,
                            R.drawable.tasker_indicator
                        )
                    )
                    holder.binding.iconIndicator.setColorFilter(Color.parseColor("#22C106"))
                }
                3 -> {
                    holder.binding.iconIndicator.setImageDrawable(
                        ContextCompat.getDrawable(
                            activity,
                            R.drawable.tasker_indicator
                        )
                    )
                    holder.binding.iconIndicator.setColorFilter(Color.parseColor("#3700B3"))
                }
            }

        } catch (e: NullPointerException) {
            e.printStackTrace()
        }
    }

    override fun getItemCount(): Int {
        return itemList.size
    }

    inner class ViewHolderItems(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val binding = ItemDashboardBinding.bind(itemView)
        val params = binding.itemLay.layoutParams as RecyclerView.LayoutParams
    }
}