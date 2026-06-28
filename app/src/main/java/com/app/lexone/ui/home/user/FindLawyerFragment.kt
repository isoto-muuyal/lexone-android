package com.app.lexone.ui.home.user

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.app.lexone.R
import com.app.lexone.databinding.FragmentFindLawyerBinding
import com.app.lexone.helper.LocaleManager
import com.app.lexone.ui.home.HomeActivity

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

        adapter = FindLawyerAdapter()
        binding.rvChat.adapter = adapter

        binding.btnSend.setOnClickListener {
            val message = binding.edtMessage.text.toString().trim()
            if (message.isNotEmpty()) {
                adapter.addMessage(ChatMessage(message, true))
                binding.edtMessage.setText("")
                binding.rvChat.scrollToPosition(adapter.itemCount - 1)
                
                // Mock AI response
                binding.root.postDelayed({
                    adapter.addMessage(ChatMessage("I'm looking for lawyers who specialize in that field. One moment...", false))
                    binding.rvChat.scrollToPosition(adapter.itemCount - 1)
                }, 1000)
            }
        }
    }

    companion object {
        @JvmStatic
        fun newInstance() = FindLawyerFragment()
    }
}