package com.app.tudoayuda.ui.home.profile

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.app.tudoayuda.R
import com.app.tudoayuda.databinding.ItemLanguageBinding
import com.app.tudoayuda.helper.LocaleManager
import com.app.tudoayuda.helper.callback.OnClicked
import com.app.tudoayuda.model.LanguageModel
import com.app.tudoayuda.utils.Constants
import com.app.tudoayuda.utils.PrefUtils

class LanguageAdapter internal constructor(
    val mContext: Context,
    var languageList: MutableList<LanguageModel>,
    val itemListener: OnClicked,
    val from: String?
) :
    RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    companion object {
        val TAG: String = LanguageAdapter::class.java.simpleName
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        var view = LayoutInflater.from(parent.context).inflate(
            R.layout.item_language, parent, false
        )
        return MyViewHolder(view)
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (holder is MyViewHolder) {
            val item = languageList[position]
            holder.binding.txtTitle.text = item.languageName.toString()
            if (from.equals(Constants.TAG_CHAT)) {
                holder.binding.btnSelect.visibility =
                    if (item.languageCode == PrefUtils.getString(
                            Constants.TAG_TRANSLATE_LANGUAGE_CODE,
                            Constants.DEFAULT_LANGUAGE_CODE
                        )
                    ) View.VISIBLE else View.INVISIBLE
            } else {
                holder.binding.btnSelect.visibility =
                    if (item.languageCode == LocaleManager.getLanguageCode(
                            mContext
                        )
                    ) View.VISIBLE else View.INVISIBLE
            }

            holder.binding.itemLay.setOnClickListener(View.OnClickListener {
                notifyDataSetChanged()
                itemListener.onItemClicked(item)
            })
        }
    }

    override fun getItemCount(): Int {
        return languageList.size
    }

    inner class MyViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val binding = ItemLanguageBinding.bind(itemView)
    }
}