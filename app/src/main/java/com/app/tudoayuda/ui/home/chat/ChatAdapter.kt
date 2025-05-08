package com.app.tudoayuda.ui.home.chat

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.SeekBar
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.app.tudoayuda.R
import com.app.tudoayuda.databinding.*
import com.app.tudoayuda.helper.callback.OnItemClicked
import com.app.tudoayuda.model.BookingStatus
import com.app.tudoayuda.model.ChatInfoResponse
import com.app.tudoayuda.model.MessageResponse
import com.app.tudoayuda.model.MessageType
import com.app.tudoayuda.ui.image.FullScreenImageActivity
import com.app.tudoayuda.ui.location.LocationHelper
import com.app.tudoayuda.ui.location.MapsActivity
import com.app.tudoayuda.utils.*
import com.karumi.dexter.Dexter
import com.karumi.dexter.MultiplePermissionsReport
import com.karumi.dexter.PermissionToken
import com.karumi.dexter.listener.PermissionRequest
import com.karumi.dexter.listener.multi.MultiplePermissionsListener
import kotlinx.coroutines.*
import org.json.JSONObject
import timber.log.Timber
import java.io.File
import java.io.IOException


class ChatAdapter internal constructor(
    private val activity: AppCompatActivity,
    private val itemList: MutableList<MessageResponse.Messages?>,
    private val itemListener: OnItemClicked,
    private val rvMessages: RecyclerView,
    private val type:String
) :
    RecyclerView.Adapter<RecyclerView.ViewHolder>(), MediaPlayerUtils.Listener {
    companion object {
        val TAG: String = ChatAdapter::class.java.simpleName
    }

    private var displayWidth: Int = 0
    private var displayHeight: Int = 0
    private lateinit var bookingDetails: JSONObject
    private var chatInfo: ChatInfoResponse? = null
    private var currentMessageId: String? = null
    val permissions =
        if(Build.VERSION.SDK_INT>= Build.VERSION_CODES.TIRAMISU){
            arrayListOf<String>(
                android.Manifest.permission.READ_MEDIA_AUDIO
            )
        }  else if(Build.VERSION.SDK_INT>= Build.VERSION_CODES.Q){
            arrayListOf<String>(
                PermissionUtils.STORAGE_PERMISSION
            )
        }
        else {
            arrayListOf<String>(
                PermissionUtils.STORAGE_PERMISSION,
            )
        }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        when (viewType) {
            Constants.VIEW_TYPE_TEXT_SENT -> {
                val view = LayoutInflater.from(parent.context).inflate(
                    R.layout.item_chat_text_sent, parent, false
                )
                return TextSentViewHolder(view)
            }
            Constants.VIEW_TYPE_TEXT_RECEIVE -> {
                val view = LayoutInflater.from(parent.context).inflate(
                    R.layout.item_chat_text_receive, parent, false
                )
                return TextReceiveViewHolder(view)
            }
            Constants.VIEW_TYPE_REQUEST_SENT -> {
                val view = LayoutInflater.from(parent.context).inflate(
                    R.layout.item_chat_request_sent, parent, false
                )
                return RequestSentViewHolder(view)
            }
            Constants.VIEW_TYPE_REQUEST_RECEIVE -> {
                val view = LayoutInflater.from(parent.context).inflate(
                    R.layout.item_chat_request_receive, parent, false
                )
                return RequestReceiveViewHolder(view)
            }
            Constants.VIEW_TYPE_QUOTE_SENT -> {
                val view = LayoutInflater.from(parent.context).inflate(
                    R.layout.item_chat_quote_sent, parent, false
                )
                return QuoteSentViewHolder(view)
            }
            Constants.VIEW_TYPE_QUOTE_RECEIVE -> {
                val view = LayoutInflater.from(parent.context).inflate(
                    R.layout.item_chat_quote_receive, parent, false
                )
                return QuoteReceiveViewHolder(view)
            }
            Constants.VIEW_TYPE_REQUEST_ACCEPT -> {
                val view = LayoutInflater.from(parent.context).inflate(
                    R.layout.item_chat_request_accepted, parent, false
                )
                return RequestAcceptedViewHolder(view)
            }
            Constants.VIEW_TYPE_REQUEST_DECLINE -> {
                val view = LayoutInflater.from(parent.context).inflate(
                    R.layout.item_chat_request_declined, parent, false
                )
                return RequestDeclinedViewHolder(view)
            }
            Constants.VIEW_TYPE_IMAGE_SENT -> {
                val view = LayoutInflater.from(parent.context).inflate(
                    R.layout.item_chat_image_sent, parent, false
                )
                return ImageSentViewHolder(view)
            }
            Constants.VIEW_TYPE_IMAGE_RECEIVE -> {
                val view = LayoutInflater.from(parent.context).inflate(
                    R.layout.item_chat_image_receive, parent, false
                )
                return ImageReceiveViewHolder(view)
            }
            Constants.VIEW_TYPE_LOCATION_SENT -> {
                val view = LayoutInflater.from(parent.context).inflate(
                    R.layout.item_chat_location_sent, parent, false
                )
                return LocationSentViewHolder(view)
            }
            Constants.VIEW_TYPE_LOCATION_RECEIVE -> {
                val view = LayoutInflater.from(parent.context).inflate(
                    R.layout.item_chat_location_receive, parent, false
                )
                return LocationReceiveViewHolder(view)
            }
            Constants.VIEW_TYPE_LOADING -> {
                val view: View =
                    LayoutInflater.from(parent.context)
                        .inflate(R.layout.item_horizontal_loadmore, parent, false)
                return LoadingViewHolder(view)
            }
            Constants.VIEW_TYPE_GIF_SENT -> {
                val view = LayoutInflater.from(parent.context).inflate(
                    R.layout.item_chat_gif_sent, parent, false
                )
                return GifSentViewHolder(view)
            }
            Constants.VIEW_TYPE_GIF_RECEIVE -> {
                val view: View =
                    LayoutInflater.from(parent.context)
                        .inflate(R.layout.item_chat_gif_receive, parent, false)
                return GifReceiveViewHolder(view)
            }
            Constants.VIEW_TYPE_AUDIO_SENT -> {
                val view = LayoutInflater.from(parent.context).inflate(
                    R.layout.item_chat_voice_sent, parent, false
                )
                return VoiceSentViewHolder(view)
            }
            Constants.VIEW_TYPE_AUDIO_RECEIVE -> {
                val view: View =
                    LayoutInflater.from(parent.context)
                        .inflate(R.layout.item_chat_voice_receive, parent, false)
                return VoiceReceiveViewHolder(view)
            }
            else -> {
                val view: View =
                    LayoutInflater.from(parent.context)
                        .inflate(R.layout.item_chat_date, parent, false)
                return DateViewHolder(view)
            }
        }
    }

    override fun onBindViewHolder(viewHolder: RecyclerView.ViewHolder, position: Int) {
        when (viewHolder) {
            is RequestSentViewHolder -> {
                val holder = viewHolder
                val item: MessageResponse.Messages? = itemList[position]
                if (item != null) {
                    holder.bind(item)
                }
            }
            is RequestReceiveViewHolder -> {
                val holder = viewHolder
                val item: MessageResponse.Messages? = itemList[position]
                if (item != null) {
                    holder.bind(item)
                }
            }
            is QuoteSentViewHolder -> {
                val holder = viewHolder
                val item: MessageResponse.Messages? = itemList[position]
                if (item != null) {
                    holder.bind(item)
                }
            }
            is QuoteReceiveViewHolder -> {
                val holder = viewHolder
                val item: MessageResponse.Messages? = itemList[position]
                if (item != null) {
                    holder.bind(item)
                }
            }
            is RequestAcceptedViewHolder -> {
                val holder = viewHolder
                val item: MessageResponse.Messages? = itemList[position]
                if (item != null) {
                    holder.bind(item)
                }
            }
            is RequestDeclinedViewHolder -> {
                val holder = viewHolder
                val item: MessageResponse.Messages? = itemList[position]
                if (item != null) {
                    holder.bind(item)
                }
            }
            is TextSentViewHolder -> {
                val holder = viewHolder
                val item: MessageResponse.Messages? = itemList[position]
                if (item != null) {
                    holder.bind(item)
                }
            }
            is TextReceiveViewHolder -> {
                val holder = viewHolder
                val item: MessageResponse.Messages? = itemList[position]
                if (item != null) {
                    holder.bind(item)
                }
            }
            is ImageSentViewHolder -> {
                val holder = viewHolder
                val item: MessageResponse.Messages? = itemList[position]
                if (item != null) {
                    holder.bind(item)
                }
            }
            is ImageReceiveViewHolder -> {
                val holder = viewHolder
                val item: MessageResponse.Messages? = itemList[position]
                if (item != null) {
                    holder.bind(item)
                }
            }
            is LocationSentViewHolder -> {
                val holder = viewHolder
                val item: MessageResponse.Messages? = itemList[position]
                if (item != null) {
                    holder.bind(item)
                }
            }
            is LocationReceiveViewHolder -> {
                val holder = viewHolder
                val item: MessageResponse.Messages? = itemList[position]
                if (item != null) {
                    holder.bind(item)
                }
            }
            is DateViewHolder -> {
                val holder = viewHolder
                val item: MessageResponse.Messages? = itemList[position]
                if (item != null) {
                    holder.bind(item)
                }
            }
            is GifSentViewHolder -> {
                val holder = viewHolder
                val item: MessageResponse.Messages? = itemList[position]
                if (item != null) {
                    holder.bind(item)
                }
            }
            is GifReceiveViewHolder -> {
                val holder = viewHolder
                val item: MessageResponse.Messages? = itemList[position]
                if (item != null) {
                    holder.bind(item)
                }
            }
            is VoiceSentViewHolder -> {
                val holder = viewHolder
                val item: MessageResponse.Messages? = itemList[position]
                if (item != null) {
                    holder.bind(item)
                }
            }
            is VoiceReceiveViewHolder -> {
                val holder = viewHolder
                val item: MessageResponse.Messages? = itemList[position]
                if (item != null) {
                    holder.bind(item)
                }
            }
        }
    }

    override fun getItemCount(): Int {
        return itemList.size
    }

    override fun getItemViewType(position: Int): Int {
        return if (itemList[position] == null) {
            Constants.VIEW_TYPE_LOADING

        } else if (itemList[position]?.chatId.isNullOrEmpty() && itemList[position]?.messageType == MessageType.TAG_TEXT) {
//            Admin messages
            return Constants.VIEW_TYPE_TEXT_RECEIVE

        } else if (itemList[position]?.receiverId == GetSet.getUserId()) {
            return when (itemList[position]?.messageType) {

                MessageType.TAG_REQUEST -> Constants.VIEW_TYPE_REQUEST_RECEIVE
                MessageType.TAG_QUOTE -> Constants.VIEW_TYPE_QUOTE_RECEIVE
                MessageType.TAG_ACCEPT -> Constants.VIEW_TYPE_REQUEST_ACCEPT
                MessageType.TAG_CANCEL -> Constants.VIEW_TYPE_REQUEST_DECLINE
                MessageType.TAG_TEXT -> Constants.VIEW_TYPE_TEXT_RECEIVE
                MessageType.TAG_IMAGE -> Constants.VIEW_TYPE_IMAGE_RECEIVE
                Constants.TAG_LOCATION -> Constants.VIEW_TYPE_LOCATION_RECEIVE
                MessageType.TAG_GIF -> Constants.VIEW_TYPE_GIF_RECEIVE
                MessageType.TAG_AUDIO -> Constants.VIEW_TYPE_AUDIO_RECEIVE
                else -> Constants.VIEW_TYPE_DATE
            }

        } else {
            return when (itemList[position]?.messageType) {
                MessageType.TAG_REQUEST -> Constants.VIEW_TYPE_REQUEST_SENT
                MessageType.TAG_QUOTE -> Constants.VIEW_TYPE_QUOTE_SENT
                MessageType.TAG_ACCEPT -> Constants.VIEW_TYPE_REQUEST_ACCEPT
                MessageType.TAG_CANCEL -> Constants.VIEW_TYPE_REQUEST_DECLINE
                MessageType.TAG_TEXT -> Constants.VIEW_TYPE_TEXT_SENT
                MessageType.TAG_IMAGE -> Constants.VIEW_TYPE_IMAGE_SENT
                MessageType.TAG_LOCATION -> Constants.VIEW_TYPE_LOCATION_SENT
                MessageType.TAG_GIF -> Constants.VIEW_TYPE_GIF_SENT
                MessageType.TAG_AUDIO -> Constants.VIEW_TYPE_AUDIO_SENT
                else -> Constants.VIEW_TYPE_DATE
            }

        }
    }

    fun addLoadingView() {
        //Add loading item
        Handler().post {
            itemList.add(null)
            notifyItemInserted(itemList.size - 1)
        }
    }

    fun removeLoadingView() {
        //Remove loading item
        if (itemList.size != 0 && itemList[itemList.size - 1] == null) {
            itemList.removeAt(itemList.size - 1)
            notifyItemRemoved(itemList.size)
        }
    }

    fun setBookingDetails(bookingDetails: JSONObject) {
        this.bookingDetails = bookingDetails
    }

    fun getBookingDetails(): JSONObject {
        return bookingDetails
    }

    fun setBookingStatus(bookingStatus: String) {
        bookingDetails.put(Constants.TAG_STATUS, bookingStatus)
    }

    fun setChatInfo(chatInfo: ChatInfoResponse?) {
        this.chatInfo = chatInfo
    }

    inner class RequestSentViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val binding = ItemChatRequestSentBinding.bind(itemView)
        val params = binding.itemLay.layoutParams as RecyclerView.LayoutParams

        fun bind(item: MessageResponse.Messages) {
            Glide.with(activity.applicationContext)
                .load(getBookingDetails().optString(Constants.TAG_SERVICE_IMAGE, ""))
                .placeholder(AppUtils.getPlaceHolderImage())
                .error(AppUtils.getErrorImage())
                .into(binding.itemImage)
            binding.txtName.text = getBookingDetails().optString(Constants.TAG_SERVICE_NAME, "")
            binding.txtPrice.text =
                com.app.tudoayuda.api.AdminData.currencySymbol + item.message.quotePrice
            binding.txtDescription.text = item.message.message
            binding.txtTime.text = DateUtils.getChatTime(item.date, activity)

            binding.itemImage.setOnClickListener(View.OnClickListener {
                itemListener.onItemClicked(
                    item, Constants.TAG_VIEW, adapterPosition
                )
            })
        }
    }

    inner class RequestReceiveViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val binding = ItemChatRequestReceiveBinding.bind(itemView)
        val params = binding.itemLay.layoutParams as RecyclerView.LayoutParams

        fun bind(item: MessageResponse.Messages) {
            Glide.with(activity.applicationContext)
                .load(getBookingDetails().optString(Constants.TAG_SERVICE_IMAGE, ""))
                .error(AppUtils.getErrorImage())
                .placeholder(AppUtils.getPlaceHolderImage())
                .into(binding.itemImage)
            binding.txtName.text = getBookingDetails().optString(Constants.TAG_SERVICE_NAME, "")
            binding.txtPrice.text = com.app.tudoayuda.api.AdminData.currencySymbol + item.message.quotePrice
//            binding.txtDescription.text = item.message.message
            binding.txtDescription.text = activity.getString(R.string.request_for_service)
            binding.txtTime.text = DateUtils.getChatTime(item.date, activity)
            if (item.message.isActive && getBookingDetails().optString(Constants.TAG_STATUS) == BookingStatus.TAG_REQUESTED &&
                (chatInfo?.dueStatus.toString() != Constants.TAG_EXPIRED && chatInfo?.dueStatus.toString() != Constants.TAG_PENDING)
            ) {
                binding.acceptLay.visibility = View.VISIBLE
            } else {
                binding.acceptLay.visibility = View.GONE
            }

            binding.btnAccept.setOnClickListener(View.OnClickListener {
                binding.acceptLay.visibility = View.GONE
                itemListener.onItemClicked(
                    item, Constants.TAG_TASKER_ACCEPT, adapterPosition
                )
            })
            binding.btnQuotePrice.setOnClickListener(View.OnClickListener {
                itemListener.onItemClicked(
                    item, Constants.TAG_QUOTE_PRICE, adapterPosition
                )
            })
            binding.itemImage.setOnClickListener(View.OnClickListener {
                itemListener.onItemClicked(
                    item, Constants.TAG_VIEW, adapterPosition
                )
            })
        }
    }

    inner class QuoteSentViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val binding = ItemChatQuoteSentBinding.bind(itemView)
        val params = binding.itemLay.layoutParams as RecyclerView.LayoutParams

        fun bind(item: MessageResponse.Messages) {
            Glide.with(activity.applicationContext)
                .load(getBookingDetails().optString(Constants.TAG_SERVICE_IMAGE, ""))
                .error(AppUtils.getErrorImage())
                .placeholder(AppUtils.getPlaceHolderImage())
                .into(binding.itemImage)
            binding.txtName.text = getBookingDetails().optString(Constants.TAG_SERVICE_NAME, "")
            binding.txtPrice.text = com.app.tudoayuda.api.AdminData.currencySymbol + item.message.quotePrice
            binding.txtDescription.text = item.message.description
            binding.txtTime.text = DateUtils.getChatTime(item.date, activity)

            binding.itemImage.setOnClickListener(View.OnClickListener {
                itemListener.onItemClicked(
                    item, Constants.TAG_VIEW, adapterPosition
                )
            })
        }
    }

    inner class QuoteReceiveViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val binding = ItemChatQuoteReceiveBinding.bind(itemView)
        val params = binding.itemLay.layoutParams as RecyclerView.LayoutParams

        fun bind(item: MessageResponse.Messages) {
            Glide.with(activity.applicationContext)
                .load(getBookingDetails().optString(Constants.TAG_SERVICE_IMAGE, ""))
                .error(AppUtils.getErrorImage())
                .placeholder(AppUtils.getPlaceHolderImage())
                .into(binding.itemImage)
            binding.txtTitle.text = activity.getString(R.string.request_quoted)
            binding.txtName.text = getBookingDetails().optString(Constants.TAG_SERVICE_NAME, "")
            binding.txtPrice.text =
                com.app.tudoayuda.api.AdminData.currencySymbol + item.message.quotePrice
            binding.txtDescription.text = item.message.description
            binding.txtTime.text = DateUtils.getChatTime(item.date, activity)
            binding.acceptLay.visibility = View.VISIBLE
            if (item.message.isActive && (chatInfo?.dueStatus.toString() != Constants.TAG_EXPIRED && chatInfo?.dueStatus.toString() != Constants.TAG_PENDING)) {
                if (getBookingDetails().optString(Constants.TAG_STATUS) == BookingStatus.TAG_REQUESTED) {
                    binding.acceptLay.visibility = View.VISIBLE
                } else {
                    binding.acceptLay.visibility = View.GONE
                }
            } else {
                binding.acceptLay.visibility = View.GONE
            }
            binding.btnAccept.setOnClickListener(View.OnClickListener {
                var isAlready:Boolean ?=null
                for (i in 0 until itemList.size) {
                    if(itemList[i]!!.messageType.equals("accept") && itemList[i]!!.message.type.equals("accept")){
                     isAlready = true
                    }
                }
                if(isAlready == true){
                 Toast.makeText(itemView.context,itemView.context.getString(R.string.requestaccept), Toast.LENGTH_LONG).show()
                }else{
                itemListener.onItemClicked(
                    item, MessageType.TAG_ACCEPT, adapterPosition
                )
                }
            })
            binding.btnDecline.setOnClickListener(View.OnClickListener {
                binding.acceptLay.visibility = View.GONE
                itemListener.onItemClicked(
                    item, MessageType.TAG_CANCEL, adapterPosition
                )
            })
            binding.itemImage.setOnClickListener(View.OnClickListener {
                itemListener.onItemClicked(
                    item, Constants.TAG_VIEW, adapterPosition
                )
            })
        }
    }

    inner class RequestAcceptedViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val binding = ItemChatRequestAcceptedBinding.bind(itemView)
//        val params = binding.itemLay.layoutParams as RecyclerView.LayoutParams

        fun bind(item: MessageResponse.Messages) {
            Glide.with(activity.applicationContext)
                .load(getBookingDetails().optString(Constants.TAG_SERVICE_IMAGE, ""))
                .error(AppUtils.getErrorImage())
                .placeholder(AppUtils.getPlaceHolderImage())
                .into(binding.itemImage)
            binding.txtPrice.text = com.app.tudoayuda.api.AdminData.currencySymbol + item.message.quotePrice
            binding.txtTime.text = DateUtils.getChatTime(item.date, activity)

            binding.btnPay.isEnabled = true
            if (getBookingDetails().optString(Constants.TAG_STATUS) == BookingStatus.TAG_PAID ||
                getBookingDetails().optString(Constants.TAG_STATUS) == BookingStatus.TAG_COMPLETED ||
                getBookingDetails().optString(Constants.TAG_STATUS) == BookingStatus.TAG_STARTED
            ) {
                binding.btnPay.visibility = View.VISIBLE
                binding.btnPay.text = activity.getString(R.string.paid)
                binding.btnPay.isEnabled = false
            } else {
                if (PrefUtils.getString(Constants.TAG_USER_TYPE, "") == Constants.TAG_USER) {
                    binding.btnPay.visibility = View.VISIBLE
                    binding.btnPay.text = activity.getString(R.string.pay)
                    binding.btnPay.isEnabled = true
                } else {
                    binding.btnPay.visibility = View.GONE
                }
            }

            binding.btnPay.setOnClickListener(View.OnClickListener {
                itemListener.onItemClicked(item, Constants.TAG_PAYMENT, adapterPosition)
            })
            binding.itemImage.setOnClickListener(View.OnClickListener {
                itemListener.onItemClicked(
                    item, Constants.TAG_VIEW, adapterPosition
                )
            })
        }
    }

    inner class RequestDeclinedViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val binding = ItemChatRequestDeclinedBinding.bind(itemView)
//        val params = binding.itemLay.layoutParams as RecyclerView.LayoutParams

        fun bind(item: MessageResponse.Messages) {
            Glide.with(activity.applicationContext)
                .load(getBookingDetails().optString(Constants.TAG_SERVICE_IMAGE, ""))
                .error(AppUtils.getErrorImage())
                .placeholder(AppUtils.getPlaceHolderImage())
                .into(binding.itemImage)
            binding.txtPrice.text = com.app.tudoayuda.api.AdminData.currencySymbol + item.message.quotePrice
            binding.txtTime.text = DateUtils.getChatTime(item.date, activity)
            binding.itemImage.setOnClickListener(View.OnClickListener {
                itemListener.onItemClicked(
                    item, Constants.TAG_VIEW, adapterPosition
                )
            })
        }
    }

    inner class TextSentViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val binding = ItemChatTextSentBinding.bind(itemView)
        val params = binding.itemLay.layoutParams as RecyclerView.LayoutParams

        fun bind(item: MessageResponse.Messages) {
            binding.txtMessage.text = item.message.message
            binding.txtTime.text = DateUtils.getChatTime(item.date, activity)
        }
    }

    inner class TextReceiveViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val binding = ItemChatTextReceiveBinding.bind(itemView)
        val params = binding.itemLay.layoutParams as RecyclerView.LayoutParams

        fun bind(item: MessageResponse.Messages) {
            binding.txtMessage.text = item.message.message
            if (itemList[adapterPosition]?.chatId.isNullOrEmpty()) {
                binding.txtTime.text = DateUtils.getChatDateTime(item.date, activity)
            } else {
                binding.txtTime.text = DateUtils.getChatTime(item.date, activity)
            }
            if (Constants.TRANSLATION_ENABLED) {
                binding.txtTranslate.visibility = View.VISIBLE
            } else {
                binding.txtTranslate.visibility = View.GONE
            }

            if(type.equals("admin")){
                binding.txtTranslate.visibility = View.GONE
            }

            binding.txtTranslate.setOnClickListener(View.OnClickListener {
                itemListener.onItemClicked(item, Constants.TAG_TRANSLATE, adapterPosition)
            })
        }
    }

    inner class ImageSentViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val binding = ItemChatImageSentBinding.bind(itemView)
        val params = binding.itemLay.layoutParams as RecyclerView.LayoutParams

        fun bind(item: MessageResponse.Messages) {
            Glide.with(activity.applicationContext)
                .load(item.message.attachment)
                .error(AppUtils.getErrorImage())
                .placeholder(AppUtils.getPlaceHolderImage())
                .into(binding.itemImage)

            binding.itemImage.setOnClickListener(View.OnClickListener {
                val intent =
                    Intent(activity.applicationContext, FullScreenImageActivity::class.java)
                intent.putExtra(Constants.TAG_FILE_PATH, item.message.attachment)
                intent.putExtra(Constants.TAG_FROM, Constants.TAG_CHAT)
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                activity.startActivity(intent)
            })
            binding.txtTime.text = DateUtils.getChatTime(item.date, activity)
        }
    }

    inner class ImageReceiveViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val binding = ItemChatImageReceiveBinding.bind(itemView)
        val params = binding.itemLay.layoutParams as RecyclerView.LayoutParams

        fun bind(item: MessageResponse.Messages) {
            Glide.with(activity.applicationContext)
                .load(item.message.attachment)
                .error(AppUtils.getErrorImage())
                .placeholder(AppUtils.getPlaceHolderImage())
                .into(binding.itemImage)

            binding.itemImage.setOnClickListener(View.OnClickListener {
                val intent =
                    Intent(activity.applicationContext, FullScreenImageActivity::class.java)
                intent.putExtra(Constants.TAG_FILE_PATH, item.message.attachment)
                intent.putExtra(Constants.TAG_FROM, Constants.TAG_CHAT)
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                activity.startActivity(intent)
            })

            binding.txtTime.text = DateUtils.getChatTime(item.date, activity)
        }
    }

    inner class LocationSentViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val binding = ItemChatLocationSentBinding.bind(itemView)
        val params = binding.itemLay.layoutParams as RecyclerView.LayoutParams

        fun bind(item: MessageResponse.Messages) {
            if (com.app.tudoayuda.api.AdminData.LIVE_TRACKING) {
                val mapImgUrl: String =
                    LocationHelper.getStaticMapUrl(item.message.lat, item.message.lon)
                binding.googleMapLay.visibility = View.VISIBLE
                binding.normalMapLay.visibility = View.GONE
                Glide.with(activity.applicationContext)
                    .load(mapImgUrl)
                    .error(AppUtils.getErrorImage())
                    .placeholder(AppUtils.getPlaceHolderImage())
                    .into(binding.itemImage)
            } else {
                binding.googleMapLay.visibility = View.GONE
                binding.normalMapLay.visibility = View.VISIBLE
                binding.txtLocation.text = activity.getString(R.string.location)
            }

            binding.googleMapLay.setOnClickListener(View.OnClickListener {
                val i = Intent(activity, MapsActivity::class.java)
                i.putExtra(Constants.TAG_FROM, Constants.TAG_VIEW)
                i.putExtra(Constants.TAG_LAT, item.message.lat.toDouble())
                i.putExtra(Constants.TAG_LON, item.message.lon.toDouble())
                activity.startActivity(i)
            })
            binding.normalMapLay.setOnClickListener(View.OnClickListener {
                val i = Intent(activity, MapsActivity::class.java)
                i.putExtra(Constants.TAG_FROM, Constants.TAG_VIEW)
                i.putExtra(Constants.TAG_LAT, item.message.lat.toDouble())
                i.putExtra(Constants.TAG_LON, item.message.lon.toDouble())
                activity.startActivity(i)
            })
            binding.txtTime.text = DateUtils.getChatTime(item.date, activity)
        }
    }

    inner class LocationReceiveViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val binding = ItemChatLocationReceiveBinding.bind(itemView)
        val params = binding.itemLay.layoutParams as RecyclerView.LayoutParams

        fun bind(item: MessageResponse.Messages) {
            if (com.app.tudoayuda.api.AdminData.LIVE_TRACKING) {
                val mapImgUrl: String =
                    LocationHelper.getStaticMapUrl(item.message.lat, item.message.lon)
                binding.googleMapLay.visibility = View.VISIBLE
                binding.normalMapLay.visibility = View.GONE
                Glide.with(activity.applicationContext)
                    .load(mapImgUrl)
                    .error(AppUtils.getErrorImage())
                    .placeholder(AppUtils.getPlaceHolderImage())
                    .into(binding.itemImage)
            } else {
                binding.googleMapLay.visibility = View.GONE
                binding.normalMapLay.visibility = View.VISIBLE
                binding.txtLocation.text = activity.getString(R.string.location)
            }

            binding.googleMapLay.setOnClickListener(View.OnClickListener {
                val i = Intent(activity, MapsActivity::class.java)
                i.putExtra(Constants.TAG_FROM, Constants.TAG_VIEW)
                i.putExtra(Constants.TAG_LAT, item.message.lat.toDouble())
                i.putExtra(Constants.TAG_LON, item.message.lon.toDouble())
                activity.startActivity(i)
            })
            binding.normalMapLay.setOnClickListener(View.OnClickListener {
                val i = Intent(activity, MapsActivity::class.java)
                i.putExtra(Constants.TAG_FROM, Constants.TAG_VIEW)
                i.putExtra(Constants.TAG_LAT, item.message.lat.toDouble())
                i.putExtra(Constants.TAG_LON, item.message.lon.toDouble())
                activity.startActivity(i)
            })
            binding.txtTime.text = DateUtils.getChatTime(item.date, activity)
        }
    }

    inner class DateViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val binding = ItemChatDateBinding.bind(itemView)

        fun bind(item: MessageResponse.Messages) {
            binding.txtChatDate.text = DateUtils.getDateInUIFormat(item.date)
        }
    }

    inner class LoadingViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val binding = ItemHorizontalLoadmoreBinding.bind(itemView)

        init {
            binding.progressbar.isIndeterminate = true
            binding.progressbar.visibility = View.VISIBLE
        }
    }

    inner class GifSentViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val binding = ItemChatGifSentBinding.bind(itemView)

        fun bind(item: MessageResponse.Messages) {
            Glide.with(activity.applicationContext)
                .load(item.message.attachment)
                .error(AppUtils.getGifErrorImage())
                .placeholder(AppUtils.getPlaceHolderImage())
                .into(binding.itemImage)

            binding.itemImage.setOnClickListener(View.OnClickListener {
                /*val intent =
                    Intent(activity.applicationContext, FullScreenImageActivity::class.java)
                intent.putExtra(Constants.TAG_FILE_PATH, item.message.attachment)
                intent.putExtra(Constants.TAG_FROM, Constants.TAG_CHAT)
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                activity.startActivity(intent)*/
            })
            binding.txtTime.text = DateUtils.getChatTime(item.date, activity)
        }
    }

    inner class GifReceiveViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val binding = ItemChatGifReceiveBinding.bind(itemView)

        fun bind(item: MessageResponse.Messages) {
            Glide.with(activity.applicationContext)
                .load(item.message.attachment)
                .error(AppUtils.getGifErrorImage())
                .placeholder(AppUtils.getPlaceHolderImage())
                .into(binding.itemImage)

            binding.itemImage.setOnClickListener(View.OnClickListener {

            })
            binding.txtTime.text = DateUtils.getChatTime(item.date, activity)
        }
    }

    inner class VoiceSentViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val binding = ItemChatVoiceSentBinding.bind(itemView)

        fun bind(item: MessageResponse.Messages) {
            val fileName = FileUriUtils.getFileName(item.message.attachment)
            val audioFile = StorageUtils.getFile(
                StorageUtils.TAG_AUDIO_SENT,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    StorageUtils.TAG_EXTERNAL
                } else StorageUtils.TAG_PUBLIC,
                fileName
            )
            val fileUri: Uri = FileProvider.getUriForFile(
                activity, activity.getString(R.string.file_provider),
                audioFile
            )

            if (audioFile.exists()) {
                binding.seekBar.max = StorageUtils.getMediaDuration(activity, fileUri)
                binding.txtDuration.text = StorageUtils.milliSecondsToTimer(
                    StorageUtils.getMediaDuration(
                        activity,
                        fileUri
                    ).toLong()
                )
                if (MediaPlayerUtils.isPlaying) {
                    binding.btnPlay.setImageDrawable(
                        ContextCompat.getDrawable(
                            activity,
                            R.drawable.ic_pause_white
                        )
                    )
                } else {
                    binding.btnPlay.setImageDrawable(
                        ContextCompat.getDrawable(
                            activity,
                            R.drawable.ic_play_white
                        )
                    )
                }
            } else {
                binding.seekBar.max = 0
                binding.txtDuration.text = StorageUtils.milliSecondsToTimer(0.toLong())
            }

            binding.seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(
                    seekBar: SeekBar?,
                    progress: Int,
                    fromUser: Boolean
                ) {
                    if (fromUser && currentMessageId == item.messageId) {
                        MediaPlayerUtils.applySeekBarValue(progress)
                    }
                }

                override fun onStartTrackingTouch(seekBar: SeekBar?) {

                }

                override fun onStopTrackingTouch(seekBar: SeekBar?) {
                    if (MediaPlayerUtils.isPlaying && currentMessageId == item.messageId) {
                        binding.btnPlay.setImageDrawable(
                            ContextCompat.getDrawable(
                                activity,
                                R.drawable.ic_pause_white
                            )
                        )
                    }
                }
            })
            binding.btnPlay.setOnClickListener(View.OnClickListener {
                Dexter.withContext(activity)
                    .withPermissions(
                        permissions
                    )
                    .withListener(object : MultiplePermissionsListener {
                        override fun onPermissionsChecked(report: MultiplePermissionsReport?) {
                            if (report != null) {
                                if (report.areAllPermissionsGranted()) {
                                    if (audioFile.exists()) {
                                        if (currentMessageId == null) {
                                            currentMessageId = item.messageId
                                            binding.btnPlay.setImageDrawable(
                                                ContextCompat.getDrawable(
                                                    activity,
                                                    R.drawable.ic_pause_white
                                                )
                                            )
                                            startPlayer(activity, fileUri, binding.seekBar.progress)
                                        } else if (currentMessageId.equals(item.messageId)) {
                                            if (MediaPlayerUtils.isPlaying) {
                                                binding.btnPlay.setImageDrawable(
                                                    ContextCompat.getDrawable(
                                                        activity,
                                                        R.drawable.ic_play_white
                                                    )
                                                )
                                                MediaPlayerUtils.pauseMediaPlayer()
                                            } else {
                                                binding.btnPlay.setImageDrawable(
                                                    ContextCompat.getDrawable(
                                                        activity,
                                                        R.drawable.ic_pause_white
                                                    )
                                                )
                                                startPlayer(
                                                    activity,
                                                    fileUri,
                                                    binding.seekBar.progress
                                                )
                                            }
                                        } else {
                                            stopAudioViewHolder()
                                            currentMessageId = item.messageId
                                            binding.seekBar.max =
                                                StorageUtils.getMediaDuration(activity, fileUri)
                                            binding.btnPlay.setImageDrawable(
                                                ContextCompat.getDrawable(
                                                    activity,
                                                    R.drawable.ic_pause_white
                                                )
                                            )
                                            startPlayer(activity, fileUri, binding.seekBar.progress)
                                        }
                                    } else {
                                        val destDir = StorageUtils.getDestDirectory(
                                            StorageUtils.TAG_AUDIO_SENT,
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                                StorageUtils.TAG_EXTERNAL
                                            } else StorageUtils.TAG_PUBLIC, true
                                        )
                                        if (!destDir.exists()) destDir.mkdirs()
                                        val filePath = File(destDir, fileName)
                                        val audioUri: Uri = FileProvider.getUriForFile(
                                            activity, activity.getString(R.string.file_provider),
                                            filePath
                                        )
                                        binding.btnPlay.visibility = View.GONE
                                        binding.downloadProgress.visibility = View.VISIBLE
                                        binding.seekBar.max = 0
                                        binding.seekBar.isEnabled = false
                                        val result: Deferred<Boolean> = GlobalScope.async {
                                            StorageUtils.downloadUrl(
                                                item.message.attachment,
                                                filePath.absolutePath
                                            )
                                        }
                                        GlobalScope.launch(Dispatchers.Main) {
                                            val fileDownloaded = result.await()
                                            Timber.tag(TAG)
                                                .d("VoiceSentViewHolder: %b", fileDownloaded)
                                            if (fileDownloaded) {
                                                binding.btnPlay.visibility = View.VISIBLE
                                                binding.downloadProgress.visibility = View.GONE
                                                binding.seekBar.max =
                                                    StorageUtils.getMediaDuration(
                                                        activity,
                                                        audioUri
                                                    )
                                                binding.seekBar.isEnabled = true
                                            } else {
                                                binding.seekBar.max = 0
                                                binding.seekBar.isEnabled = false
                                            }
                                        }
                                    }
                                } else if (report.isAnyPermissionPermanentlyDenied) {
                                    AppUtils.showPermissionAlert(
                                        activity,
                                        activity.getString(R.string.permission_rationale_title),
                                        activity.getString(R.string.storage_permission_description)
                                    )
                                }
                            }
                        }

                        override fun onPermissionRationaleShouldBeShown(
                            permissions: MutableList<PermissionRequest>?,
                            token: PermissionToken?
                        ) {
                            token?.continuePermissionRequest()
                        }
                    })
                    .onSameThread()
                    .check()
            })
            binding.txtTime.text = DateUtils.getChatTime(item.date, activity)
        }
    }

    inner class VoiceReceiveViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val binding = ItemChatVoiceReceiveBinding.bind(itemView)

        fun bind(item: MessageResponse.Messages) {
            val fileName = FileUriUtils.getFileName(item.message.attachment)
            val audioFile = StorageUtils.getFile(
                StorageUtils.TAG_AUDIO,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    StorageUtils.TAG_EXTERNAL
                } else StorageUtils.TAG_PUBLIC,
                fileName
            )
            val fileUri: Uri = FileProvider.getUriForFile(
                activity, activity.getString(R.string.file_provider),
                audioFile
            )

            if (audioFile.exists()) {
                binding.seekBar.max = StorageUtils.getMediaDuration(activity, fileUri)
                binding.txtDuration.text = StorageUtils.milliSecondsToTimer(
                    StorageUtils.getMediaDuration(
                        activity,
                        fileUri
                    ).toLong()
                )
                if (MediaPlayerUtils.isPlaying) {
                    binding.btnPlay.setImageDrawable(
                        ContextCompat.getDrawable(
                            activity,
                            R.drawable.ic_pause_white
                        )
                    )
                } else {
                    binding.btnPlay.setImageDrawable(
                        ContextCompat.getDrawable(
                            activity,
                            R.drawable.ic_play_white
                        )
                    )
                }
            } else {
                binding.seekBar.max = 0
                binding.txtDuration.text = StorageUtils.milliSecondsToTimer(0.toLong())
                binding.btnPlay.setImageDrawable(
                    ContextCompat.getDrawable(
                        activity,
                        R.drawable.download_white
                    )
                )
            }

            binding.seekBar.setOnSeekBarChangeListener(object :
                SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(
                    seekBar: SeekBar?,
                    progress: Int,
                    fromUser: Boolean
                ) {
                    if (fromUser && currentMessageId == item.messageId) {
                        MediaPlayerUtils.applySeekBarValue(progress)
                    }
                }

                override fun onStartTrackingTouch(seekBar: SeekBar?) {

                }

                override fun onStopTrackingTouch(seekBar: SeekBar?) {
                    if (MediaPlayerUtils.isPlaying && currentMessageId == item.messageId) {
                        binding.btnPlay.setImageDrawable(
                            ContextCompat.getDrawable(
                                activity,
                                R.drawable.ic_pause_white
                            )
                        )
                    }
                }
            })
            binding.btnPlay.setOnClickListener(View.OnClickListener {
                Dexter.withContext(activity)
                    .withPermissions(
                        permissions
                    )
                    .withListener(object : MultiplePermissionsListener {
                        override fun onPermissionsChecked(report: MultiplePermissionsReport?) {
                            if (report != null) {
                                if (report.areAllPermissionsGranted()) {
                                    if (audioFile.exists()) {
                                        if (currentMessageId == null) {
                                            currentMessageId = item.messageId
                                            binding.btnPlay.setImageDrawable(
                                                ContextCompat.getDrawable(
                                                    activity,
                                                    R.drawable.ic_pause_white
                                                )
                                            )
                                            startPlayer(activity, fileUri, binding.seekBar.progress)
                                        } else if (currentMessageId.equals(item.messageId)) {
                                            if (MediaPlayerUtils.isPlaying) {
                                                binding.btnPlay.setImageDrawable(
                                                    ContextCompat.getDrawable(
                                                        activity,
                                                        R.drawable.ic_play_white
                                                    )
                                                )
                                                MediaPlayerUtils.pauseMediaPlayer()
                                            } else {
                                                binding.btnPlay.setImageDrawable(
                                                    ContextCompat.getDrawable(
                                                        activity,
                                                        R.drawable.ic_pause_white
                                                    )
                                                )
                                                startPlayer(
                                                    activity,
                                                    fileUri,
                                                    binding.seekBar.progress
                                                )
                                            }
                                        } else {
                                            stopAudioViewHolder()
                                            currentMessageId = item.messageId
                                            binding.seekBar.max =
                                                StorageUtils.getMediaDuration(activity, fileUri)
                                            binding.btnPlay.setImageDrawable(
                                                ContextCompat.getDrawable(
                                                    activity,
                                                    R.drawable.ic_pause_white
                                                )
                                            )
                                            startPlayer(activity, fileUri, binding.seekBar.progress)
                                        }
                                    } else {
                                        val destDir = StorageUtils.getDestDirectory(
                                            StorageUtils.TAG_AUDIO,
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                                StorageUtils.TAG_EXTERNAL
                                            } else StorageUtils.TAG_PUBLIC, true
                                        )
                                        if (!destDir.exists()) destDir.mkdirs()
                                        val filePath = File(destDir, fileName)
                                        val audioUri: Uri = FileProvider.getUriForFile(
                                            activity, activity.getString(R.string.file_provider),
                                            filePath
                                        )
                                        binding.btnPlay.visibility = View.GONE
                                        binding.downloadProgress.visibility = View.VISIBLE
                                        binding.seekBar.max = 0
                                        binding.seekBar.isEnabled = false
                                        val result: Deferred<Boolean> = GlobalScope.async {
                                            StorageUtils.downloadUrl(
                                                item.message.attachment,
                                                filePath.absolutePath
                                            )
                                        }
                                        GlobalScope.launch(Dispatchers.Main) {
                                            val fileDownloaded = result.await()
                                            Timber.tag(TAG)
                                                .d("VoiceSentViewHolder: %b", fileDownloaded)
                                            if (fileDownloaded) {
                                                binding.btnPlay.visibility = View.VISIBLE
                                                binding.btnPlay.setImageDrawable(
                                                    ContextCompat.getDrawable(
                                                        activity,
                                                        R.drawable.ic_play_white
                                                    )
                                                )
                                                binding.downloadProgress.visibility = View.GONE
                                                binding.seekBar.max =
                                                    StorageUtils.getMediaDuration(
                                                        activity,
                                                        audioUri
                                                    )
                                                binding.seekBar.isEnabled = true
                                            } else {
                                                binding.seekBar.max = 0
                                                binding.seekBar.isEnabled = false
                                            }
                                        }
                                    }
                                } else if (report.isAnyPermissionPermanentlyDenied) {
                                    AppUtils.showPermissionAlert(
                                        activity,
                                        activity.getString(R.string.permission_rationale_title),
                                        activity.getString(R.string.storage_permission_description)
                                    )
                                }
                            }
                        }

                        override fun onPermissionRationaleShouldBeShown(
                            permissions: MutableList<PermissionRequest>?,
                            token: PermissionToken?
                        ) {
                            token?.continuePermissionRequest()
                        }
                    })
                    .onSameThread()
                    .check()
            })
            binding.txtTime.text = DateUtils.getChatTime(item.date, activity)
        }
    }

    private fun startPlayer(mContext: Context, voiceURI: Uri, progress: Int) {
        try {
            AppUtils.pauseExternalAudio(mContext)
            MediaPlayerUtils.startAndPlayMediaPlayer(
                mContext,
                voiceURI,
                this@ChatAdapter,
                progress
            )
        } catch (e: IOException) {
            Timber.tag(TAG).e("startPlayer: %s", e.message)
            e.printStackTrace()
        }
    }

    override fun onAudioUpdate(currentPosition: Int) {
        if (currentMessageId != null) {
            /*var tempPosition = -1
            var message = itemList.find { it?.messageId.equals(currentMessageId) }
            tempPosition = itemList.indexOf(message)*/
            var tempPosition = -1
            var i = 0
            for (messages in itemList) {
                if (messages != null && currentMessageId.equals(messages.messageId)) {
                    tempPosition = i
                    break
                }
                i++
            }

            if (tempPosition != -1) {
                val tempViewHolder: RecyclerView.ViewHolder? =
                    rvMessages.findViewHolderForAdapterPosition(tempPosition)
                if (tempViewHolder is VoiceSentViewHolder) {
                    val holder: VoiceSentViewHolder =
                        tempViewHolder as VoiceSentViewHolder
                    holder.binding.seekBar.progress = currentPosition
                    holder.binding.txtDuration.text =
                        StorageUtils.milliSecondsToTimer(currentPosition.toLong())
                    holder.binding.btnPlay.setImageDrawable(
                        ContextCompat.getDrawable(
                            activity,
                            R.drawable.ic_pause_white
                        )
                    )
                } else if (tempViewHolder is VoiceReceiveViewHolder) {
                    val holder: VoiceReceiveViewHolder =
                        tempViewHolder as VoiceReceiveViewHolder
                    holder.binding.seekBar.progress = currentPosition
                    holder.binding.txtDuration.text =
                        StorageUtils.milliSecondsToTimer(currentPosition.toLong())
                    holder.binding.btnPlay.setImageDrawable(
                        ContextCompat.getDrawable(
                            activity,
                            R.drawable.ic_pause_white
                        )
                    )
                }
            }
        }
    }

    override fun onAudioComplete() {
        if (currentMessageId != null) {
//            val messages = itemList.find { it?.messageId.equals(currentMessageId) }
            var i = 0
            for (messages in itemList) {
                if (messages != null && currentMessageId.equals(messages.messageId)) {
                    val tempViewHolder: RecyclerView.ViewHolder? =
                        rvMessages.findViewHolderForAdapterPosition(i)
                    if (tempViewHolder is VoiceSentViewHolder) {
                        val holder: VoiceSentViewHolder = tempViewHolder
                        holder.binding.seekBar.progress = 0
                        /*val fileName = FileUriUtils.getFileName(messages.message.attachment)
                        val file: File = StorageUtils.getFile(
                            StorageUtils.TAG_AUDIO_SENT,
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                StorageUtils.TAG_EXTERNAL
                            } else StorageUtils.TAG_PUBLIC,
                            fileName
                        )
                        Timber.tag(TAG).d("onAudioComplete: %s", file.absolutePath)
                        val voiceURI = FileProvider.getUriForFile(
                            activity,
                            activity.getString(R.string.file_provider),
                            file
                        )
                        holder.binding.txtDuration.visibility = View.VISIBLE
                        holder.binding.txtDuration.text = milliSecondsToTimer(
                            StorageUtils.getMediaDuration(
                                activity,
                                voiceURI
                            ).toLong()
                        )*/
                        holder.binding.btnPlay.setImageDrawable(
                            ContextCompat.getDrawable(
                                activity,
                                R.drawable.ic_play_white
                            )
                        )
                    } else if (tempViewHolder is VoiceReceiveViewHolder) {
                        val holder: VoiceReceiveViewHolder =
                            tempViewHolder as VoiceReceiveViewHolder
                        holder.binding.seekBar.progress = 0
                        /*val fileName = FileUriUtils.getFileName(messages.message.attachment)
                        val file: File = StorageUtils.getFile(
                            StorageUtils.TAG_AUDIO,
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                StorageUtils.TAG_EXTERNAL
                            } else StorageUtils.TAG_PUBLIC,
                            fileName
                        )
                        val voiceURI = FileProvider.getUriForFile(
                            activity,
                            activity.getString(R.string.file_provider),
                            file
                        )
                        holder.binding.txtDuration.visibility = View.VISIBLE
                        holder.binding.txtDuration.text = milliSecondsToTimer(
                            StorageUtils.getMediaDuration(
                                activity,
                                voiceURI
                            ).toLong()
                        )*/
                        holder.binding.btnPlay.setImageDrawable(
                            ContextCompat.getDrawable(
                                activity,
                                R.drawable.ic_play_white
                            )
                        )
                    }
                    break
                }
                i++
            }
        }
        AppUtils.resumeExternalAudio(activity);
    }

    fun stopAudioViewHolder() {
        MediaPlayerUtils.pauseMediaPlayer();
        if (currentMessageId != null) {
            var tempPosition = -1
            /*val messages = itemList.find { it?.messageId.equals(currentMessageId) }
            tempPosition = itemList.indexOf(messages)*/
            var i = 0
            for (messages in itemList) {
                if (messages != null && currentMessageId.equals(messages.messageId)) {
                    tempPosition = i
                    break
                }
                i++
            }
            Timber.tag(TAG).d("stopAudioViewHolder: %s", tempPosition)
            if (tempPosition != -1) {
                MediaPlayerUtils.pauseMediaPlayer()
                val tempViewHolder: RecyclerView.ViewHolder? =
                    rvMessages.findViewHolderForAdapterPosition(tempPosition)
                if (tempViewHolder is VoiceSentViewHolder) {
                    val holder: VoiceSentViewHolder =
                        tempViewHolder as VoiceSentViewHolder
                    holder.binding.btnPlay.setImageDrawable(
                        ContextCompat.getDrawable(
                            activity,
                            R.drawable.ic_play_white
                        )
                    )
                } else if (tempViewHolder is VoiceReceiveViewHolder) {
                    val holder: VoiceReceiveViewHolder =
                        tempViewHolder as VoiceReceiveViewHolder
                    holder.binding.btnPlay.setImageDrawable(
                        ContextCompat.getDrawable(
                            activity,
                            R.drawable.ic_play_white
                        )
                    )
                }
            }
        }
    }
}