package com.app.lexone.ui.home.user

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.app.lexone.R
import com.app.lexone.api.ApiClient
import com.app.lexone.api.WebApiInterface
import com.app.lexone.databinding.FragmentFindLawyerBinding
import com.app.lexone.helper.LocaleManager
import com.app.lexone.model.SearchLawyersResponse
import com.app.lexone.ui.home.HomeActivity
import com.app.lexone.ui.home.profile.tasker.ViewTaskerActivity
import com.app.lexone.utils.AppUtils
import com.app.lexone.utils.Constants
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class FindLawyerFragment : Fragment() {

    private lateinit var binding: FragmentFindLawyerBinding
    private lateinit var activity: HomeActivity
    private lateinit var adapter: FindLawyerAdapter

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
        
        // Initial AI message
        adapter.addMessage(ChatMessage("Hello! I am your LexOne legal assistant. How can I help you find the right lawyer today?", false))
    }

    private fun initView() {
        binding.toolBar.txtTitle.text = getString(R.string.find_lawyers)
        if (LocaleManager.isRTL()) binding.toolBar.btnBack.rotation = 180f
        binding.toolBar.btnBack.setOnClickListener {
            activity.onBackPressed()
        }

        adapter = FindLawyerAdapter { lawyer ->
            val intent = Intent(activity, ViewTaskerActivity::class.java)
            intent.putExtra(Constants.TAG_TASKER_ID, lawyer.userId)
            startActivity(intent)
        }
        binding.rvChat.adapter = adapter

        binding.btnSend.setOnClickListener {
            val message = binding.edtMessage.text.toString().trim()
            if (message.isNotEmpty()) {
                performSearch(message)
            }
        }
    }

    private fun performSearch(query: String) {
        adapter.addMessage(ChatMessage(query, true))
        binding.edtMessage.setText("")
        binding.rvChat.scrollToPosition(adapter.itemCount - 1)

        ApiClient.createWebService(WebApiInterface::class.java)
            .searchLawyers(query)
            .enqueue(object : Callback<SearchLawyersResponse> {
                override fun onResponse(call: Call<SearchLawyersResponse>, response: Response<SearchLawyersResponse>) {
                    if (response.isSuccessful && response.body() != null) {
                        val lawyers = response.body()!!.lawyers
                        if (lawyers.isEmpty()) {
                            adapter.addMessage(ChatMessage("I couldn't find any lawyers matching your criteria. Try different keywords.", false))
                        } else {
                            adapter.addMessage(ChatMessage("I found ${lawyers.size} lawyers that might be able to help you:", false))
                            adapter.addMessage(ChatMessage("", false, lawyers))
                        }
                    } else {
                        adapter.addMessage(ChatMessage("Sorry, I'm having trouble connecting to the network. Please try again later.", false))
                    }
                    binding.rvChat.scrollToPosition(adapter.itemCount - 1)
                }

                override fun onFailure(call: Call<SearchLawyersResponse>, t: Throwable) {
                    adapter.addMessage(ChatMessage("Something went wrong. Please check your connection.", false))
                    binding.rvChat.scrollToPosition(adapter.itemCount - 1)
                }
            })
    }

    companion object {
        @JvmStatic
        fun newInstance() = FindLawyerFragment()
    }
}