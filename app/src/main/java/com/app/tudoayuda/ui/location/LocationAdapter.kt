package com.app.tudoayuda.ui.location

import android.content.Context
import android.text.TextUtils
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Filter
import android.widget.Filterable
import androidx.recyclerview.widget.RecyclerView
import com.app.tudoayuda.R
import com.app.tudoayuda.databinding.ItemLocationBinding
import com.app.tudoayuda.helper.callback.OnClicked
import java.util.*
import kotlin.collections.ArrayList

class LocationAdapter internal constructor(
    mContext: Context,
    var cityList: List<String>,
    onClicked: OnClicked,
    var selectedCity: String
) :
    RecyclerView.Adapter<RecyclerView.ViewHolder>(), Filterable {
    companion object {
        val TAG: String = LocationAdapter::class.java.simpleName
    }

    private val mContext: Context = mContext
    private var cityFilterList: List<String> = ArrayList()
    private val onClicked = onClicked
    private val mSelectedCityList: MutableList<String> = ArrayList()

    init {
        cityFilterList = cityList
        if (!TextUtils.isEmpty(selectedCity)) {
            mSelectedCityList.add(selectedCity)
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        var view = LayoutInflater.from(parent.context).inflate(
            R.layout.item_location, parent, false
        )
        return MyViewHolder(view)
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (holder is MyViewHolder) {
            val location: String = cityFilterList[position]
            if (!location.isNullOrEmpty()) {
                holder.binding.txtLocation.text = location
                holder.binding.btnSelect.visibility = if (mSelectedCityList.contains(location))
                    View.VISIBLE else View.INVISIBLE

                holder.binding.locationLay.setOnClickListener(View.OnClickListener {
                    if (!mSelectedCityList.contains(location)) {
                        /*For single selection clear the previous selected location*/
                        mSelectedCityList.clear()
                        notifyDataSetChanged()
                        mSelectedCityList.add(location)
                        notifyItemChanged(position)
                        onClicked.onItemClicked(location)
                    } else {
                        onClicked.onItemClicked(location)
                    }
                })
            }
        }
    }

    override fun getItemCount(): Int {
        return cityFilterList.size
    }

    inner class MyViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val binding = ItemLocationBinding.bind(itemView)
    }

    override fun getFilter(): Filter {
        return object : Filter() {
            override fun performFiltering(constraint: CharSequence): FilterResults {
                val filterResults = FilterResults()
                try {
                    if (constraint.isEmpty()) {
                        cityFilterList = cityList
                    } else {
                        val resultList = ArrayList<String>()
                        for (row in cityList) {
                            if (row != null && row.toLowerCase(Locale.ROOT)
                                    .contains(constraint.toString().toLowerCase(Locale.ROOT))
                            ) {
                                resultList.add(row)
                            }
                        }
                        cityFilterList = resultList
                    }
                    filterResults.values = cityFilterList
                } catch (e: Exception) {
                    e.printStackTrace()
                }
                return filterResults
            }

            @Suppress("UNCHECKED_CAST")
            override fun publishResults(constraint: CharSequence?, results: FilterResults?) {
                cityFilterList = results?.values as ArrayList<String>
                notifyDataSetChanged()
            }
        }
    }
}