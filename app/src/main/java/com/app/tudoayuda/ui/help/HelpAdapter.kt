package com.app.tudoayuda.ui.help

import android.content.Context
import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.app.tudoayuda.R
import com.app.tudoayuda.databinding.ItemHelpBinding
import com.app.tudoayuda.helper.LocaleManager
import com.app.tudoayuda.model.HelpResponse
import com.app.tudoayuda.ui.webview.WebViewActivity
import com.app.tudoayuda.utils.Constants

class HelpAdapter internal constructor(
    mContext: Context,
    var itemList: List<HelpResponse.Items>
) :
    RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    companion object {
        val TAG: String = HelpAdapter::class.java.simpleName
    }

    private val mContext: Context = mContext

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        var view = LayoutInflater.from(parent.context).inflate(
            R.layout.item_help, parent, false
        )
        return MyViewHolder(view)
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (holder is MyViewHolder) {
            val item: HelpResponse.Items = itemList[position]

            if(item.name.equals("Privacy Policy"))
                holder.binding.txtTitle.text = mContext.getString(R.string.privacypolicy)
            else if(item.name.equals("Terms And Conditions"))
                holder.binding.txtTitle.text = mContext.getString(R.string.termscondition)
            else holder.binding.txtTitle.text = item.name

            if (LocaleManager.isRTL()) {
                holder.binding.btnSelect.rotation = 180F
            } else {
                holder.binding.btnSelect.rotation = 0F
            }

            holder.binding.itemLay.setOnClickListener(View.OnClickListener {
                if (position == 0) {
                    val intent: Intent = Intent(mContext, ContactUsActivity::class.java)
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                    mContext.startActivity(intent)
                } else {
                    val intent: Intent = Intent(mContext, WebViewActivity::class.java)
                    intent.putExtra(Constants.TAG_FROM, Constants.TAG_HELP)
                    intent.putExtra(Constants.TAG_TITLE, item.name)
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                    intent.putExtra(Constants.TAG_DESCRIPTION, item.description)
                    mContext.startActivity(intent)
                }
            })
        }
    }

    override fun getItemCount(): Int {
        return itemList.size
    }

    inner class MyViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val binding = ItemHelpBinding.bind(itemView)
    }
}