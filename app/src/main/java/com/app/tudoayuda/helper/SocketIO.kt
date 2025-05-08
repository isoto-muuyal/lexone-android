package com.app.tudoayuda.helper

import android.content.Context
import com.github.nkzawa.emitter.Emitter
import com.github.nkzawa.socketio.client.IO
import com.github.nkzawa.socketio.client.Socket
import com.app.tudoayuda.app.App
import com.app.tudoayuda.ui.home.chat.ChatActivity
import com.app.tudoayuda.utils.Constants
import com.app.tudoayuda.utils.GetSet
import org.json.JSONObject
import timber.log.Timber
import java.net.URISyntaxException


class SocketIO private constructor() {

    private var mSocket: Socket? = null
    private var chatFragmentListener: ChatFragmentListener? = null
    private var chatActivityListener: ChatActivityListener? = null
    private var mapActivityListener: MapActivityListener? = null

    companion object {
        private var mContext: Context? = null

        @Volatile
        private var mInstance: SocketIO? = null
        private val TAG = SocketIO::class.java.simpleName
        const val JOIN_CHAT: String = "joinChat"
        const val LIVE_ME: String = "liveMe"
        const val SEND_MESSAGE: String = "sendMessage"
        const val RECEIVE_MESSAGE: String = "receiveMessage"
        const val ONLINE_STATUS: String = "onlineStatus"
        const val ONLINE_USERS: String = "_onlineUsers"
        const val BOOKING_CHAT: String = "bookingchat"
        const val RESET_UNREAD: String = "resetUnread"
        const val REPORT_USER: String = "reportUser"
        const val BLOCK_CHAT: String = "blockChat"
        const val BOOKING_STATUS: String = "bookingStatus"
        const val USERS: String = "users"
        const val QUOTE_CONFIRMED: String = "quoteConfirmed"
        const val ACCEPT_NEED: String = "acceptNeed"
        const val UPDATE_CHAT: String = "updateChat"
        const val POST_LOCATION: String = "postLocation"
        const val GET_LOCATION: String = "getLocation"

        fun getInstance(mContext: Context): SocketIO? {
            mInstance ?: synchronized(this) {
                this.mContext = mContext
                if (mInstance == null && GetSet.getLoggedIn()) {
                    mInstance = SocketIO()
                    mInstance?.initSocket()
                } else {
                    if (mInstance != null) {
                        mInstance as SocketIO
                    } else {
                        mInstance = null
                    }
                }
            }
            return mInstance
        }

        fun sendLocations(mContext: Context, location: String, lat: Double, lng: Double) {
            GetSet.setLat(lat)
            GetSet.setLng(lng)
            GetSet.setLocation(location)
            val jsonObject = JSONObject()
            jsonObject.put(Constants.TAG_TYPE, POST_LOCATION)
            jsonObject.put(Constants.TAG_USER_ID, GetSet.getUserId())
            jsonObject.put(Constants.TAG_LAT, lat.toString())
            jsonObject.put(Constants.TAG_LON, lng.toString())
            jsonObject.put(Constants.TAG_LOCATION, location)
            getInstance(mContext)?.sendSocket(jsonObject)
        }
    }

    fun initSocket() {
        try {
//            Timber.tag(TAG).d("SOCKET_IO_URL %s", Constants.SOCKET_IO_URL)
            mSocket = IO.socket(Constants.SOCKET_IO_URL)
            mSocket?.on(Socket.EVENT_CONNECT) {
                Timber.tag(TAG).d("EVENT_CONNECT")
                joinChat(GetSet.getUserId())
                liveMe()
                if (App.getCurrentActivity() is ChatActivity) {
                    val activity = App.getCurrentActivity() as ChatActivity
                    joinChat(activity.chatId)
                }
            }
            mSocket?.on(Socket.EVENT_DISCONNECT) {
                Timber.tag(TAG).d("EVENT_DISCONNECT")
            }
            mSocket?.on(Socket.EVENT_CONNECT_ERROR) {
                Timber.tag(TAG).d("EVENT_CONNECT_ERROR")
            }
            mSocket?.on(Socket.EVENT_CONNECT_TIMEOUT) {
                Timber.tag(TAG).d("EVENT_CONNECT_TIMEOUT")
            }
            mSocket?.on(RECEIVE_MESSAGE, receiveMessage)
            mSocket?.on(BLOCK_CHAT, blockChat)
            mSocket?.connect()
        } catch (e: URISyntaxException) {
            Timber.tag(TAG).e("SocketIO: %s", e.message)
        } catch (e: Exception) {
            Timber.tag(TAG).e("SocketIO: %s", e.message)
        }
    }

    fun sendSocket(jsonObject: JSONObject) {
        try {
            if (mSocket != null && mSocket!!.connected()) {
                Timber.tag(TAG).d("sendSocket: %s", jsonObject.toString())
                mSocket?.emit(SEND_MESSAGE, jsonObject)
            }
        } catch (e: Exception) {
            Timber.tag(TAG).e("sendSocket: %s", e.message)
        }
    }

    fun joinChat(chatId: String?) {
        try {
            if (mSocket != null && mSocket!!.connected()) {
                val jsonObject = JSONObject()
                jsonObject.put(Constants.TAG_CHAT_ID, chatId)
                Timber.tag(TAG).d("joinChat: %s", jsonObject.toString())
                mSocket?.emit(JOIN_CHAT, jsonObject)
            }
        } catch (e: Exception) {
            Timber.tag(TAG).e("joinChat: %s", e.message)
        }
    }

    fun liveMe() {
        try {
            if (mSocket != null && mSocket!!.connected()) {
                val jsonObject = JSONObject()
                jsonObject.put(Constants.TAG_USER_ID, GetSet.getUserId())
                Timber.tag(TAG).d("liveMe: %s", jsonObject.toString())
                mSocket?.emit(LIVE_ME, jsonObject)
            }
        } catch (e: Exception) {
            Timber.tag(TAG).e("liveMe: %s", e.message)
        }
    }

    private val receiveMessage = Emitter.Listener() {
        val jsonObject = it[0] as JSONObject
        Timber.tag(TAG).d("receiveMessage1: %s", jsonObject.toString())
        if (chatFragmentListener != null) {
            chatFragmentListener?.onMessageReceived(jsonObject)
        }
        if (chatActivityListener != null) {
            chatActivityListener?.onReceiveMessage(jsonObject)
        }
        if (mapActivityListener != null) {
            mapActivityListener?.onReceiveMessage(jsonObject)
        }
    }

    private val blockChat = Emitter.Listener() {
        val jsonObject = it[0] as JSONObject
        Timber.tag(TAG).d("receiveMessage2: %s", jsonObject.toString())
        if (chatFragmentListener != null) {
            chatFragmentListener?.onMessageReceived(jsonObject)
        }
        if (chatActivityListener != null) {
            chatActivityListener?.onReceiveMessage(jsonObject)
        }
    }

    fun setChatFragmentListener(listener: ChatFragmentListener) {
        chatFragmentListener = listener
    }

    fun setChatActivityListener(listener: ChatActivityListener?) {
        chatActivityListener = listener
    }

    fun setMapActivityListener(listener: MapActivityListener?) {
        mapActivityListener = listener
    }

    interface ChatFragmentListener {
        fun onMessageReceived(jsonObject: JSONObject)
    }

    interface ChatActivityListener {
        fun onReceiveMessage(jsonObject: JSONObject)
    }

    interface MapActivityListener {
        fun onReceiveMessage(jsonObject: JSONObject)
    }

    fun disconnect() {
        mSocket?.disconnect()
        mSocket?.off(Socket.EVENT_CONNECT)
        mSocket?.off(Socket.EVENT_DISCONNECT)
        mSocket?.off(Socket.EVENT_CONNECT_ERROR)
        mSocket?.off(Socket.EVENT_CONNECT_TIMEOUT)
        mSocket?.off(RECEIVE_MESSAGE, receiveMessage)
        mSocket?.off(BLOCK_CHAT, blockChat)
        mInstance = null
    }

}
