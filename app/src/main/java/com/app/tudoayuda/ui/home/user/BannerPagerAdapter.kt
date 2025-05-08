package com.app.tudoayuda.ui.home.user

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.viewpager.widget.PagerAdapter
import com.bumptech.glide.Glide
import com.app.tudoayuda.databinding.ItemHomeBannerBinding
import com.app.tudoayuda.helper.callback.OnHomeItemClicked
import com.app.tudoayuda.model.HomeItemResponse
import com.app.tudoayuda.utils.AppUtils
import com.app.tudoayuda.utils.Constants


class BannerPagerAdapter(
    val context: Context, private val itemList: List<HomeItemResponse.BannerItems>,
    val onItemClicked: OnHomeItemClicked
) :
    PagerAdapter() {

    companion object {
        val TAG: String = BannerPagerAdapter::class.java.simpleName
    }

    override fun instantiateItem(container: ViewGroup, position: Int): Any {
        val binding = ItemHomeBannerBinding.inflate(LayoutInflater.from(context), container, false)
        val item = itemList[position]
        Glide.with(context.applicationContext)
            .load(item.itemImage)
            .error(AppUtils.getErrorImage())
            .placeholder(AppUtils.getPlaceHolderImage())
            .into(binding.itemImage)
        binding.itemLay.setOnClickListener(View.OnClickListener {
            onItemClicked.onHomeItemClicked(item, Constants.TAG_BANNER)
        })
        container.addView(binding.root)
        return binding.root
    }

    override fun getCount(): Int {
        return itemList.size
    }

    override fun destroyItem(container: ViewGroup, position: Int, `object`: Any) {
        container.removeView(`object` as ConstraintLayout)
    }

    override fun isViewFromObject(view: View, `object`: Any): Boolean {
        return view == `object`
    }
}