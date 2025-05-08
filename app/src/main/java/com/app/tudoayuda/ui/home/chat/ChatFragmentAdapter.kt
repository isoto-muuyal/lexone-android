package com.app.tudoayuda.ui.home.chat

import android.graphics.Color
import android.text.TextUtils
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.app.tudoayuda.R
import com.app.tudoayuda.databinding.ItemAdminChatFragmentBinding
import com.app.tudoayuda.databinding.ItemChatFragmentBinding
import com.app.tudoayuda.databinding.ItemLoadmoreProgressBinding
import com.app.tudoayuda.helper.callback.OnItemClicked
import com.app.tudoayuda.model.BookingStatus
import com.app.tudoayuda.model.ChatsResponse
import com.app.tudoayuda.model.MessageType
import com.app.tudoayuda.utils.AppUtils
import com.app.tudoayuda.utils.Constants
import com.app.tudoayuda.utils.DateUtils

class ChatFragmentAdapter internal constructor(
    private val activity: AppCompatActivity,
    private val itemList: MutableList<ChatsResponse.Chats>,
    private val itemListener: OnItemClicked,
) :
    RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    companion object {
        val TAG: String = ChatFragmentAdapter::class.java.simpleName
    }

    private var onlineUsers = ArrayList<String>()

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return if (viewType == Constants.VIEW_TYPE_ITEM) {
            val view = LayoutInflater.from(parent.context).inflate(
                R.layout.item_chat_fragment, parent, false
            )
            ChatViewHolder(view)
        } else {
            val view = LayoutInflater.from(parent.context).inflate(
                R.layout.item_admin_chat_fragment, parent, false
            )
            AdminChatViewHolder(view)
        }
    }

    override fun onBindViewHolder(viewHolder: RecyclerView.ViewHolder, position: Int) {
        if (viewHolder is ChatViewHolder) {
            val holder = viewHolder
            val item: ChatsResponse.Chats = itemList[position]
            if (item.chatType == Constants.TAG_USER) {
//                holder.binding.txtBookingStatus.visibility = View.VISIBLE
                holder.binding.txtBookingId.visibility = View.VISIBLE
                holder.binding.txtBookingDate.visibility = View.VISIBLE

                Glide.with(activity.applicationContext)
                    .load(item.userImage)
                    .placeholder(AppUtils.getProfilePlaceHolder())
                    .error(AppUtils.getProfilePlaceHolder())
                    .into(holder.binding.userImage)
                if (item.bookingStatus == BookingStatus.TAG_ACCEPTED || item.bookingStatus == BookingStatus.TAG_COMPLETED
                ) {
                    holder.binding.txtBookingStatus.setTextColor(
                        ContextCompat.getColor(
                            activity,
                            R.color.colorGreenText
                        )
                    )
                } else if (item.bookingStatus == BookingStatus.TAG_CANCELLED || item.bookingStatus == BookingStatus.TAG_REFUNDED
                ) {
                    holder.binding.txtBookingStatus.setTextColor(Color.RED)
                } else {
                    holder.binding.txtBookingStatus.setTextColor(
                        ContextCompat.getColor(
                            activity,
                            R.color.colorPending
                        )
                    )
                }
                holder.binding.txtBookingStatus.text =
                    AppUtils.getBookingStatusList(activity, item.bookingStatus)
                holder.binding.txtUserName.text = item.name
                if (item.message.message.isNullOrEmpty()) {
                    holder.binding.txtMessage.text = ""
                    holder.binding.txtMessage.visibility = View.GONE
                } else {
                    holder.binding.txtMessage.visibility = View.VISIBLE
                    if (item.message.type != null) {
                        when (item.message.type) {
                            MessageType.TAG_ACCEPT -> {
                                holder.binding.txtMessage.text =
                                    activity.getString(R.string.request_was_accepted)
                            }
                            MessageType.TAG_REQUEST -> {
                                holder.binding.txtMessage.text =
                                    activity.getString(R.string.request_for_service)
                            }
                            MessageType.TAG_CANCEL -> {
                                holder.binding.txtMessage.text =
                                    activity.getString(R.string.service_request_has_been_declined)
                            }
                            MessageType.TAG_TEXT -> {
                                holder.binding.txtMessage.text = item.message.message
                            }
                            MessageType.TAG_IMAGE -> {
                                holder.binding.txtMessage.text =
                                    activity.getString(R.string.image)
                            }
                            MessageType.TAG_LOCATION -> {
                                holder.binding.txtMessage.text =
                                    activity.getString(R.string.location)
                            }
                            MessageType.TAG_GIF -> {
                                holder.binding.txtMessage.text =
                                    activity.getString(R.string.gif)
                            }
                            MessageType.TAG_AUDIO -> {
                                holder.binding.txtMessage.text =
                                    activity.getString(R.string.audio)
                            }
                            else -> {
                                holder.binding.txtMessage.text = item.message.message
                            }
                        }
                    }
                }
                holder.binding.txtBookingDate.text = DateUtils.getBookingDate(item.bookingDate)
                holder.binding.txtBookingId.text =
                    activity.getString(R.string._id) + item.referenceId.toUpperCase()
                holder.binding.txtTime.text =
                    if (item.date != null) DateUtils.getTimeAgo(activity, item.date) else ""
                if (TextUtils.isEmpty(item.unreadCount) || item.unreadCount.toInt() == 0) {
                    holder.binding.txtUnReadCount.visibility = View.GONE
                    holder.binding.txtUnReadCount.text = 0.toString()
                } else {
                    holder.binding.txtUnReadCount.visibility = View.VISIBLE
                    holder.binding.txtUnReadCount.text = item.unreadCount
                }
                /*if (onlineUsers.contains(item.userId)) {
                    holder.binding.iconOnline.visibility = View.VISIBLE
                } else {
                    holder.binding.iconOnline.visibility = View.INVISIBLE
                }*/
                holder.binding.iconOnline.visibility = View.INVISIBLE
            }
            holder.binding.itemLay.setOnClickListener(View.OnClickListener {
                holder.binding.txtUnReadCount.visibility = View.GONE
                holder.binding.txtUnReadCount.text = 0.toString()
                itemListener.onItemClicked(item, item.chatType, position)
            })
        } else if (viewHolder is AdminChatViewHolder) {
            val holder = viewHolder
            val item: ChatsResponse.Chats = itemList[position]
            Glide.with(activity.applicationContext)
                .load(ContextCompat.getDrawable(activity, R.mipmap.ic_launcher))
                .placeholder(ContextCompat.getDrawable(activity, R.mipmap.ic_launcher))
                .into(holder.binding.userImage)
            holder.binding.txtUserName.text = activity.getString(R.string.admin_team)
            holder.binding.txtMessage.visibility = View.VISIBLE
            holder.binding.txtMessage.text = activity.getString(R.string.contact_us_for_any_quries)
            if (item.message.message.isNullOrEmpty()) {
//                holder.binding.txtMessage.visibility = View.GONE
//                holder.binding.txtTime.visibility = View.GONE
//                holder.binding.txtMessage.text = ""
                holder.binding.txtTime.text = ""
            } else {
//                holder.binding.txtMessage.visibility = View.VISIBLE
                holder.binding.txtTime.visibility = View.VISIBLE
//                holder.binding.txtMessage.text = item.message.message
                holder.binding.txtTime.text =
                    if (!item.date.isNullOrEmpty()) DateUtils.getTimeAgo(
                        activity,
                        item.date
                    ) else ""
            }

            holder.binding.itemLay.setOnClickListener(View.OnClickListener {
                itemListener.onItemClicked(item, item.chatType, position)
            })
        }
    }

    override fun getItemCount(): Int {
        return itemList.size;
    }

    override fun getItemViewType(position: Int): Int {
        if (itemList[position].chatType == Constants.TAG_USER) {
            return Constants.VIEW_TYPE_ITEM
        } else {
            return Constants.VIEW_TYPE_ADMIN_CHAT
        }
    }


    fun setOnLineUsers(onlineUsers: List<String>) {
        this.onlineUsers = onlineUsers as ArrayList<String>
        notifyDataSetChanged()
    }


    inner class ChatViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val binding = ItemChatFragmentBinding.bind(itemView)
    }

    inner class AdminChatViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val binding = ItemAdminChatFragmentBinding.bind(itemView)
    }

    inner class LoadingViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val binding = ItemLoadmoreProgressBinding.bind(itemView)
    }

}