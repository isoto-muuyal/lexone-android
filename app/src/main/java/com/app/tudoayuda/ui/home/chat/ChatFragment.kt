package com.app.tudoayuda.ui.home.chat

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import com.app.tudoayuda.R
import com.app.tudoayuda.api.ApiConstants
import com.app.tudoayuda.databinding.FragmentChatBinding
import com.app.tudoayuda.eventbus.AdminMessageEvent
import com.app.tudoayuda.eventbus.NewMessageEvent
import com.app.tudoayuda.helper.connectivity.NetworkStatus
import com.app.tudoayuda.helper.EqualSpacingItemDecoration
import com.app.tudoayuda.helper.SocketIO
import com.app.tudoayuda.helper.callback.OnItemClicked
import com.app.tudoayuda.livedata.IDemandViewModel
import com.app.tudoayuda.model.ChatsResponse
import com.app.tudoayuda.ui.home.HomeActivity
import com.app.tudoayuda.utils.*
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import org.greenrobot.eventbus.ThreadMode
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import timber.log.Timber


class ChatFragment() : Fragment(), OnItemClicked,
    SocketIO.ChatFragmentListener {
    companion object {
        val TAG = ChatFragment::class.java.simpleName
    }

    private lateinit var activity: HomeActivity
    private var binding: FragmentChatBinding? = null
    private var chatAdapter: ChatFragmentAdapter? = null
    private var chatList: MutableList<ChatsResponse.Chats> = ArrayList()
    private lateinit var viewModel: IDemandViewModel
    private var onlineCheckDelay = 5000L
    var handler = Handler()
    var onlineRunnable: Runnable = object : Runnable {
        override fun run() {
            if (NetworkStatus.isConnected) {
                try {
                    if (chatList.size > 0) {
                        val jsonArray = JSONArray()
                        for (chats in chatList) {
                            if (chats.userId != null)
                                jsonArray.put(chats.userId)
                        }
                        val jsonObject = JSONObject()
                        jsonObject.put(Constants.TAG_TYPE, SocketIO.ONLINE_USERS)
                        jsonObject.put(Constants.TAG_USER_ID, GetSet.getUserId())
                        jsonObject.put(SocketIO.USERS, jsonArray)
                        if (jsonArray.length() > 0) {
                            SocketIO.getInstance(activity)?.sendSocket(jsonObject)
                        }
                    }
                } catch (e: JSONException) {
                    Timber.tag(TAG).e("onlineRunnable: %s", e.message)
                    e.printStackTrace()
                }
            }
            handler.postDelayed(this, onlineCheckDelay)
        }
    }

    override fun onAttach(context: Context) {
        super.onAttach(context)
        if (context is HomeActivity) {
            activity = context
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // Inflate the layout for this fragment
        return inflater.inflate(R.layout.fragment_chat, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding = FragmentChatBinding.bind(view)
        initValues()
        initView()
        AppUtils.initAd(binding?.adLay?.adView)
        setAdapter()
    }

    private fun initValues() {
        viewModel = ViewModelProvider(this).get(IDemandViewModel::class.java)
        if (requireActivity() is HomeActivity) {
            activity = requireActivity() as HomeActivity
        }
        SocketIO.getInstance(activity)?.setChatFragmentListener(this)
    }

    private fun checkOnlineStatus() {
//        handler.post(onlineRunnable)
    }

    private fun stopOnlineCheck() {
//        handler.removeCallbacks(onlineRunnable)
    }

    private fun initView() {
        binding?.toolBar?.btnBack?.visibility = View.INVISIBLE
        binding?.toolBar?.txtTitle?.text = activity.getString(R.string.messages)
        binding?.nullLay?.txtNull?.text = getString(R.string.no_chats_found)
        binding?.swipeRefreshLay?.setOnRefreshListener {
            getChats()
        }
    }

    private fun setAdapter() {
        chatAdapter = ChatFragmentAdapter(activity, chatList, this)
        binding?.rvChats?.adapter = chatAdapter
        binding?.rvChats?.addItemDecoration(
            EqualSpacingItemDecoration(
                activity.resources.getDimension(R.dimen.activity_vertical_margin).toInt(),
                EqualSpacingItemDecoration.VERTICAL
            )
        )
        chatAdapter?.notifyDataSetChanged()
    }

    override fun onItemClicked(obj: Any?, itemType: String, position: Int) {
        val item = obj as ChatsResponse.Chats
        if (itemType == Constants.TAG_USER) {
            val intent = Intent(activity, ChatActivity::class.java)
            intent.putExtra(Constants.TAG_FROM, Constants.TAG_USER)
//        intent.putExtra(Constants.TAG_CATEGORY_TYPE, Constants.TAG_MARKETPLACE)
            intent.putExtra(Constants.TAG_CHAT_ID, item.chatId)
            intent.putExtra(Constants.TAG_BOOKING_ID, item.bookingId)
            intent.putExtra(Constants.TAG_RECEIVER_ID, item.userId)
            intent.putExtra(Constants.TAG_RECEIVER_NAME, item.name)
            intent.putExtra(Constants.TAG_RECEIVER_IMAGE, item.userImage)
            intent.putExtra(Constants.TAG_BLOCKED, item.block)
            intent.putExtra(Constants.TAG_BLOCKED_BY, item.blockedBy)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            startActivity(intent)
            stopOnlineCheck()
        } else {
            val intent = Intent(activity, ChatActivity::class.java)
            intent.putExtra(Constants.TAG_FROM, Constants.TAG_ADMIN)
  //        intent.putExtra(Constants.TAG_CATEGORY_TYPE, Constants.TAG_MARKETPLACE)
            intent.putExtra(Constants.TAG_CHAT_ID, item.chatId)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            startActivity(intent)
            stopOnlineCheck()
        }
    }

    private fun getChats() {
        if (NetworkStatus.isConnected) {
            viewModel.getChatsRepo(
                PrefUtils.getString(Constants.TAG_USER_TYPE, "").toString(),
                GetSet.getUserId()
            ).observe(activity, Observer { response ->
                if (response != null) {
                    when (response.statusCode) {
                        ApiConstants.OK -> {
                            setSwipeRefresh(false)
                            chatList.clear()
                            chatList.addAll(response.chats)
                            chatAdapter?.notifyDataSetChanged()
                        }
                        ApiConstants.UNAUTHORIZED -> {
                            AppUtils.makeToast(response.message)
                            GetSet.logout(activity)
                        }
                        ApiConstants.INVALID_REQUEST -> {
//                                AppUtils.makeToast(response.message)
                        }
                        else -> {
//                            AppUtils.makeToast(getString(R.string.something_went_wrong))
                        }
                    }
                    setNullLay()
                    setSwipeRefresh(false)
                } else {
                    setNullLay()
                    setSwipeRefresh(false)
//                    AppUtils.makeToast(getString(R.string.something_went_wrong))
                }
            })
        } else {
            activity.onNetworkStateChanged(false)
            setSwipeRefresh(false)
            setNullLay()
        }
    }

    private fun setSwipeRefresh(isRefresh: Boolean) {
        binding?.swipeRefreshLay?.isRefreshing = isRefresh
        if (isRefresh) {
            getChats()
        }
    }

    private fun setNullLay() {
        binding?.nullLay?.parentLay?.visibility =
            if (chatList.isEmpty()) View.VISIBLE else View.GONE
    }

    override fun onMessageReceived(jsonObject: JSONObject) {
        val type = jsonObject.getString(Constants.TAG_TYPE)
        if (type == SocketIO.ONLINE_USERS) {
            val onlineUsers = jsonObject.getString(SocketIO.USERS).split(",")
            chatAdapter?.setOnLineUsers(onlineUsers)
        }
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onNewMessageEvent(event: NewMessageEvent) {
        getChats()
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onAdminMessageEvent(event: AdminMessageEvent) { /* Do something */
        if (chatList.size > 0) {
            val unreadCount = chatList[0].unreadCount
            val service = ChatsResponse.Chats.Service("", "", "", "", 0.0)
            val message =
                ChatsResponse.Chats.Message(event.message, event.messageType, "", "", "", "", "")
            val chat = ChatsResponse.Chats(
                "",
                "", Constants.TAG_ADMIN, "", "", "", "", "",
                DateUtils.getInUTCFormat(System.currentTimeMillis()), "", "", "", "",
                "", false, "", false, service, message
            )
            chatList[0] = chat
            chatAdapter?.notifyItemChanged(0)
        }
    }

    override fun onStart() {
        super.onStart()
        EventBus.getDefault().register(this)
    }

    override fun onStop() {
        super.onStop()
        EventBus.getDefault().unregister(this)
    }

    override fun onResume() {
        super.onResume()
        checkOnlineStatus()
        setSwipeRefresh(true)
    }

    override fun onPause() {
        super.onPause()
        stopOnlineCheck()
    }

    override fun onDestroyView() {
        // Consider not storing the binding instance in a field
        // if not needed.
        binding = null
        stopOnlineCheck()
        super.onDestroyView()
    }
}