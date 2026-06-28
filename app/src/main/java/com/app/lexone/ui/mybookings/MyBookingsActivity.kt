package com.app.lexone.ui.mybookings

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.FragmentStatePagerAdapter
import com.google.android.material.tabs.TabLayout
import com.app.lexone.R
import com.app.lexone.app.BaseActivity
import com.app.lexone.databinding.ActivityMyBookingsBinding
import com.app.lexone.helper.LocaleManager
import com.app.lexone.ui.home.HomeActivity
import com.app.lexone.utils.AppUtils
import com.app.lexone.utils.Constants
import com.app.lexone.utils.PrefUtils
import java.util.*

class MyBookingsActivity : BaseActivity() {
    companion object {
        val TAG = MyBookingsActivity::class.java.simpleName
    }

    lateinit var binding: ActivityMyBookingsBinding
    lateinit var onGoingFragment: OnGoingFragment
    lateinit var completedFragment: CompletedFragment
    private lateinit var tabTitles: ArrayList<String>
    private var from: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMyBookingsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        tabTitles = arrayListOf<String>(getString(R.string.ongoing), getString(R.string.completed))
        if (intent.hasExtra(Constants.TAG_FROM)) {
            from = intent.getStringExtra(Constants.TAG_FROM)
        }

        initView()
    }

    private fun initView() {
        if (LocaleManager.isRTL())
            binding.toolBar.btnBack.rotation = 180f
        else
            binding.toolBar.btnBack.rotation = 0f

        binding.toolBar.btnBack.setOnClickListener(View.OnClickListener {
            onBackPressed()
        })
        if (PrefUtils.getString(Constants.TAG_USER_TYPE, "").toString() == Constants.TAG_USER) {
            binding.toolBar.txtTitle.text = getString(R.string.my_bookings)
        } else {
            binding.toolBar.txtTitle.text = getString(R.string.my_tasks)
        }

        binding.tabLay.addTab(binding.tabLay.newTab().setText(tabTitles[0]))
        binding.tabLay.addTab(binding.tabLay.newTab().setText(tabTitles[1]))
        binding.viewPager.offscreenPageLimit = 1
        val adapter = BookingsPagerAdapter(supportFragmentManager, binding.tabLay.tabCount)
        binding.viewPager.adapter = adapter
        binding.tabLay.setupWithViewPager(binding.viewPager)

        binding.viewPager.addOnPageChangeListener(TabLayout.TabLayoutOnPageChangeListener(binding.tabLay))
        binding.tabLay.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                if (tab != null) {
                    binding.viewPager.currentItem = tab.position
                }
            }

            override fun onTabUnselected(tab: TabLayout.Tab?) {
                /*if (tab != null) {

                }*/
            }

            override fun onTabReselected(tab: TabLayout.Tab?) {
                /*if (tab != null) {

                }*/
            }

        })
        if (intent.hasExtra(Constants.TAG_POSITION)) {
            binding.viewPager.currentItem = intent.getIntExtra(Constants.TAG_POSITION, 0)
        } else if (from.toString() == Constants.TAG_HOME) {
            binding.viewPager.currentItem = 0
        }
    }

    override fun onBackPressed() {
        if (from.toString() == Constants.TAG_PAYMENT) {
            val intent: Intent = Intent(this, HomeActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
            finish()
        } else {
            super.onBackPressed()
        }
    }

    override fun onNetworkStateChanged(isConnected: Boolean) {
        AppUtils.showNoInternetSnack(this, binding.parentLay, isConnected)
    }

    inner class BookingsPagerAdapter(
        private val fm: FragmentManager,
        private val NUM_OF_TABS: Int
    ) :
        FragmentStatePagerAdapter(
            fm, BEHAVIOR_RESUME_ONLY_CURRENT_FRAGMENT
        ) {
        override fun getCount(): Int {
            return NUM_OF_TABS
        }

        override fun getItem(position: Int): Fragment {
            if (position == 0) {
                onGoingFragment = OnGoingFragment(this@MyBookingsActivity)
                return onGoingFragment
            } else {
                completedFragment = CompletedFragment(this@MyBookingsActivity)
                return completedFragment
            }
        }

        override fun getPageTitle(position: Int): CharSequence? {
            return tabTitles[position]
        }
    }
}