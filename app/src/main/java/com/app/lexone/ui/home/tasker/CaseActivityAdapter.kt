package com.app.lexone.ui.home.tasker

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.app.lexone.R
import com.app.lexone.databinding.ItemCaseActivityBinding
import com.app.lexone.model.CaseActivity

class CaseActivityAdapter(
    private val list: List<CaseActivity>,
    private val onStatusClick: (CaseActivity) -> Unit
) : RecyclerView.Adapter<CaseActivityAdapter.ViewHolder>() {

    inner class ViewHolder(val binding: ItemCaseActivityBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        return ViewHolder(
            ItemCaseActivityBinding.inflate(
                LayoutInflater.from(parent.context), parent, false
            )
        )
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = list[position]
        holder.binding.txtDescription.text = item.description
        holder.binding.txtDate.text = "Due: ${item.date}"
        holder.binding.txtStatus.text = item.status.replace("_", " ").uppercase()

        // Color coding based on status
        val color = when (item.status) {
            "completada" -> R.color.colorGreenText
            "cancelada" -> R.color.chatColorRed
            "pausada" -> R.color.colorSecondaryText
            else -> R.color.colorPrimary
        }
        holder.binding.txtStatus.setTextColor(ContextCompat.getColor(holder.itemView.context, color))

        holder.binding.txtStatus.setOnClickListener { onStatusClick(item) }
    }

    override fun getItemCount(): Int = list.size
}
