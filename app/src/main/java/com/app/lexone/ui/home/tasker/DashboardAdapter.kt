package com.app.lexone.ui.home.tasker

import android.content.Intent
import android.graphics.Color
import android.util.DisplayMetrics
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.app.lexone.R
import com.app.lexone.databinding.ItemDashboardBinding
import com.app.lexone.ui.home.HomeActivity
import com.app.lexone.ui.mybookings.MyBookingsActivity
import com.app.lexone.utils.Constants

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
                4 -> {
                    holder.binding.iconIndicator.setImageDrawable(
                        ContextCompat.getDrawable(
                            activity,
                            R.drawable.tasker_indicator
                        )
                    )
                    holder.binding.iconIndicator.setColorFilter(Color.parseColor("#E91E63"))
                }
            }

            holder.binding.itemLay.setOnClickListener {
                val intent = Intent(activity, MyBookingsActivity::class.java)
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                intent.putExtra(Constants.TAG_FROM, Constants.TAG_HOME)
                when (position) {
                    0, 1, 4 -> { // Total Tasks, Accepted Tasks, Pending Earnings
                        intent.putExtra(Constants.TAG_POSITION, 0)
                    }
                    2, 3 -> { // Total Earnings, Completed Tasks
                        intent.putExtra(Constants.TAG_POSITION, 1)
                    }
                }
                activity.startActivity(intent)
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