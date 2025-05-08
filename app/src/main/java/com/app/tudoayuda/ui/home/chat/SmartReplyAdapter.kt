/*
package com.app.freelancerme.ui.home.chat

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.google.mlkit.nl.smartreply.SmartReplySuggestion
import com.app.freelancerme.R
import com.app.freelancerme.databinding.ItemSmartReplyBinding
import java.util.*

class SmartReplyAdapter(private val mListener: ClickListener) :
    RecyclerView.Adapter<SmartReplyAdapter.ViewHolder>() {

    companion object {
        val TAG: String = SmartReplyAdapter::class.java.simpleName
    }

    interface ClickListener {
        fun onChipClick(chipText: String)
    }

    private val mSuggestions: MutableList<SmartReplySuggestion> = ArrayList()

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val v =
            LayoutInflater.from(parent.context).inflate(R.layout.item_smart_reply, parent, false)
        return ViewHolder(v)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val suggestion = mSuggestions[position]
        holder.bind(suggestion)
    }

    override fun getItemCount(): Int {
        return  */
/*0*//*
mSuggestions.size
    }

    fun setSuggestions(suggestions: List<SmartReplySuggestion>) {
        mSuggestions.clear()
        mSuggestions.addAll(suggestions)
        notifyDataSetChanged()
    }

    inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        fun bind(suggestion: SmartReplySuggestion) {
            val binding = ItemSmartReplyBinding.bind(itemView)
            binding.txtSmartReply.text = suggestion.text
            itemView.setOnClickListener { mListener.onChipClick(suggestion.text) }

        }
    }
}*/
