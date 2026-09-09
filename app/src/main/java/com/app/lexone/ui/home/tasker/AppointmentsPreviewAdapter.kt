package com.app.lexone.ui.home.tasker

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.app.lexone.databinding.ItemAppointmentBinding
import com.app.lexone.model.Appointment

class AppointmentsPreviewAdapter(
    private val list: List<Appointment>,
    private val onClick: (Appointment) -> Unit
) : RecyclerView.Adapter<AppointmentsPreviewAdapter.ViewHolder>() {

    inner class ViewHolder(val binding: ItemAppointmentBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemAppointmentBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        // Adjust width for horizontal scrolling preview
        binding.root.layoutParams.width = (parent.context.resources.displayMetrics.widthPixels * 0.8).toInt()
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = list[position]
        holder.binding.txtTitle.text = item.title
        holder.binding.txtClient.text = "Client: ${item.clientName}"
        holder.binding.txtStatus.text = item.paymentStatus.uppercase()
        
        try {
            val time = item.startAt.substring(11, 16)
            holder.binding.txtTime.text = time
        } catch (e: Exception) {
            holder.binding.txtTime.text = "--:--"
        }

        holder.binding.root.setOnClickListener { onClick(item) }
    }

    override fun getItemCount(): Int = list.size
}
