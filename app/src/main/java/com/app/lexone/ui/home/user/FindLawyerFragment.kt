package com.app.lexone.ui.home.user

import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.PagerSnapHelper
import com.app.lexone.ui.notification.NotificationActivity
import com.app.lexone.utils.AppLinks
import com.app.lexone.utils.PermissionUtils
import com.app.lexone.R
import com.app.lexone.api.ApiClient
import com.app.lexone.api.WebApiInterface
import com.app.lexone.databinding.FragmentFindLawyerBinding
import com.app.lexone.helper.LocaleManager
import com.app.lexone.model.AgentChatMessage
import com.app.lexone.model.AgentRequest
import com.app.lexone.model.AgentResponse
import com.app.lexone.ui.home.HomeActivity
import com.app.lexone.ui.home.profile.tasker.ViewTaskerActivity
import com.app.lexone.utils.AppUtils
import com.app.lexone.utils.Constants
import com.app.lexone.utils.GetSet
import com.app.lexone.utils.PrefUtils
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import kotlin.random.Random

class FindLawyerFragment : Fragment() {

    private lateinit var binding: FragmentFindLawyerBinding
    private lateinit var activity: HomeActivity
    private lateinit var adapter: FindLawyerAdapter

    private val chatHistory = mutableListOf<AgentChatMessage>()
    private var isFirstMessage = true

    /** Client home tab: no back button, bell in the toolbar and admin banners on top. */
    private val isHome: Boolean get() = arguments?.getBoolean(ARG_HOME, false) == true

    private val requestNotificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* push permission result: nothing else to do */ }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentFindLawyerBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        activity = requireActivity() as HomeActivity

        initView()

        // Initial AI greeting message
        adapter.addMessage(ChatMessage("Hello! I am your LexOne legal assistant. How can I help you find the right lawyer today?", isUser = false))
    }

    private fun initView() {
        binding.toolBar.txtTitle.text = getString(R.string.find_lawyers)
        if (LocaleManager.isRTL()) binding.toolBar.btnBack.rotation = 180f
        binding.toolBar.btnBack.setOnClickListener {
            activity.onBackPressed()
        }
        if (isHome) setupHome()

        adapter = FindLawyerAdapter { lawyer ->
            lawyer.userId?.let { userId ->
                val intent = Intent(activity, ViewTaskerActivity::class.java)
                intent.putExtra(Constants.TAG_TASKER_ID, userId)
                startActivity(intent)
            }
        }
        binding.rvChat.adapter = adapter

        binding.btnSend.setOnClickListener {
            val message = binding.edtMessage.text.toString().trim()
            if (message.isNotEmpty()) {
                performAgentSearch(message)
            }
        }
    }

    private fun setupHome() {
        binding.toolBar.btnBack.visibility = View.INVISIBLE
        binding.toolBar.btnSettings.visibility = View.VISIBLE
        binding.toolBar.btnSettings.setImageResource(R.drawable.notification_white)
        binding.toolBar.btnSettings.setOnClickListener {
            val intent = Intent(activity, NotificationActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            intent.putExtra(Constants.TAG_FROM, Constants.TAG_VIEW)
            startActivity(intent)
        }
        // Push permission used to be requested by the old home (HomeFragment).
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ActivityCompat.checkSelfPermission(activity, PermissionUtils.NOTIFICATION) != PackageManager.PERMISSION_GRANTED &&
            !shouldShowRequestPermissionRationale(PermissionUtils.NOTIFICATION)
        ) {
            requestNotificationPermission.launch(PermissionUtils.NOTIFICATION)
        }
        PagerSnapHelper().attachToRecyclerView(binding.rvBanners)
        AppLinks.loadBanners { banners ->
            if (!isAdded) return@loadBanners
            binding.rvBanners.visibility = if (banners.isEmpty()) View.GONE else View.VISIBLE
            binding.rvBanners.adapter = HomeBannerAdapter(banners)
        }
    }

    private fun getTypingMessage(): String {
        return if (isFirstMessage) {
            getString(R.string.thinking_first_message)
        } else {
            if (Random.nextBoolean()) {
                getString(R.string.thinking_subsequent_1)
            } else {
                getString(R.string.thinking_subsequent_2)
            }
        }
    }

    private fun performAgentSearch(userMessage: String) {
        adapter.addMessage(ChatMessage(userMessage, isUser = true))
        binding.edtMessage.setText("")
        binding.rvChat.scrollToPosition(adapter.itemCount - 1)

        val typingText = getTypingMessage()
        adapter.addMessage(ChatMessage(typingText, isUser = false, isTyping = true))
        binding.rvChat.scrollToPosition(adapter.itemCount - 1)

        val userLocation = PrefUtils.getString(Constants.TAG_LOCATION, "")
            ?.ifEmpty { GetSet.getLocation() } ?: ""

        val request = AgentRequest(
            message = userMessage,
            history = chatHistory.toList(),
            location = userLocation
        )

        ApiClient.createWebService(WebApiInterface::class.java)
            .sendAgentMessage(request)
            .enqueue(object : Callback<AgentResponse> {
                override fun onResponse(call: Call<AgentResponse>, response: Response<AgentResponse>) {
                    adapter.removeTypingMessage()

                    if (response.isSuccessful && response.body() != null) {
                        val agentResp = response.body()!!
                        if (agentResp.statusCode == 200) {
                            isFirstMessage = false

                            val replyText = agentResp.reply
                            if (!replyText.isNullOrBlank()) {
                                adapter.addMessage(ChatMessage(replyText, isUser = false))
                            }

                            if (agentResp.type == "results" && !agentResp.lawyers.isNullOrEmpty()) {
                                adapter.addMessage(ChatMessage("", isUser = false, lawyers = agentResp.lawyers))
                            }

                            chatHistory.add(AgentChatMessage(role = "user", text = userMessage))
                            chatHistory.add(AgentChatMessage(role = "model", text = replyText ?: ""))
                        } else {
                            adapter.addMessage(ChatMessage(getString(R.string.chat_error_try_again), isUser = false))
                        }
                    } else {
                        adapter.addMessage(ChatMessage(getString(R.string.chat_error_try_again), isUser = false))
                    }
                    binding.rvChat.scrollToPosition(adapter.itemCount - 1)
                }

                override fun onFailure(call: Call<AgentResponse>, t: Throwable) {
                    adapter.removeTypingMessage()
                    adapter.addMessage(ChatMessage(getString(R.string.chat_error_try_again), isUser = false))
                    binding.rvChat.scrollToPosition(adapter.itemCount - 1)
                }
            })
    }

    companion object {
        private const val ARG_HOME = "is_home"

        @JvmStatic
        fun newInstance(home: Boolean = false) = FindLawyerFragment().apply {
            arguments = Bundle().apply { putBoolean(ARG_HOME, home) }
        }
    }
}
