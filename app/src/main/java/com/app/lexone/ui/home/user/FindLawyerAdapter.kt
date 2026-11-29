package com.app.lexone.ui.home.user

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.app.lexone.R
import com.app.lexone.databinding.ItemChatTextReceiveBinding
import com.app.lexone.databinding.ItemChatTextSentBinding
import com.app.lexone.databinding.ItemLawyerCardBinding
import com.app.lexone.model.AgentLawyer
import com.bumptech.glide.Glide

class FindLawyerAdapter(
    private val onLawyerClick: (AgentLawyer) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private val messages = mutableListOf<ChatMessage>()

    fun addMessage(message: ChatMessage) {
        messages.add(message)
        notifyItemInserted(messages.size - 1)
    }

    fun removeTypingMessage() {
        val index = messages.indexOfFirst { it.isTyping }
        if (index != -1) {
            messages.removeAt(index)
            notifyItemRemoved(index)
        }
    }

    override fun getItemViewType(position: Int): Int {
        val msg = messages[position]
        return when {
            msg.isUser -> VIEW_TYPE_SENT
            msg.lawyers != null -> VIEW_TYPE_LAWYERS
            else -> VIEW_TYPE_RECEIVED
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            VIEW_TYPE_SENT -> SentViewHolder(inflater.inflate(R.layout.item_chat_text_sent, parent, false))
            VIEW_TYPE_LAWYERS -> LawyersViewHolder(inflater.inflate(R.layout.item_horizontal_list, parent, false))
            else -> ReceivedViewHolder(inflater.inflate(R.layout.item_chat_text_receive, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val message = messages[position]
        when (holder) {
            is SentViewHolder -> holder.bind(message)
            is ReceivedViewHolder -> holder.bind(message)
            is LawyersViewHolder -> holder.bind(message.lawyers!!)
        }
    }

    override fun getItemCount(): Int = messages.size

    inner class SentViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val binding = ItemChatTextSentBinding.bind(view)
        fun bind(message: ChatMessage) {
            binding.txtMessage.text = message.text
            binding.txtTime.visibility = View.GONE
        }
    }

    inner class ReceivedViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val binding = ItemChatTextReceiveBinding.bind(view)
        fun bind(message: ChatMessage) {
            binding.txtMessage.text = message.text
            binding.txtTime.visibility = View.GONE
            binding.txtTranslate.visibility = View.GONE
        }
    }

    inner class LawyersViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val rv = view as RecyclerView
        fun bind(lawyers: List<AgentLawyer>) {
            rv.layoutManager = LinearLayoutManager(rv.context, LinearLayoutManager.HORIZONTAL, false)
            rv.adapter = object : RecyclerView.Adapter<LawyerCardViewHolder>() {
                override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): LawyerCardViewHolder {
                    return LawyerCardViewHolder(ItemLawyerCardBinding.inflate(LayoutInflater.from(parent.context), parent, false))
                }
                override fun onBindViewHolder(holder: LawyerCardViewHolder, position: Int) {
                    holder.bind(lawyers[position])
                }
                override fun getItemCount(): Int = lawyers.size
            }
        }
    }

    inner class LawyerCardViewHolder(val binding: ItemLawyerCardBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(lawyer: AgentLawyer) {
            binding.txtName.text = lawyer.name ?: ""
            binding.txtSpecialty.text = lawyer.about ?: ""
            if (!lawyer.location.isNullOrBlank()) {
                binding.txtLocation.text = lawyer.location
                binding.txtLocation.visibility = View.VISIBLE
            } else {
                binding.txtLocation.visibility = View.GONE
            }
            binding.ratingBar.rating = lawyer.rating?.toFloatOrNull() ?: 0f
            Glide.with(binding.ivLawyer)
                .load(lawyer.userImage)
                .placeholder(R.drawable.default_user_image)
                .into(binding.ivLawyer)
            binding.btnViewProfile.setOnClickListener { onLawyerClick(lawyer) }
            binding.root.setOnClickListener { onLawyerClick(lawyer) }
        }
    }

    companion object {
        private const val VIEW_TYPE_SENT = 1
        private const val VIEW_TYPE_RECEIVED = 2
        private const val VIEW_TYPE_LAWYERS = 3
    }
}

data class ChatMessage(
    val text: String,
    val isUser: Boolean,
    val lawyers: List<AgentLawyer>? = null,
    val isTyping: Boolean = false
)
