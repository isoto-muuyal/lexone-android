package com.app.tudoayuda.ui.image

import android.content.Context
import android.graphics.Rect
import android.os.Bundle
import android.os.Parcelable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.ProgressBar
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager.widget.PagerAdapter
import androidx.viewpager.widget.ViewPager
import com.bumptech.glide.Glide
import com.app.tudoayuda.R
import com.app.tudoayuda.app.BaseActivity
import com.app.tudoayuda.databinding.ActivityMultiImageBinding
import com.app.tudoayuda.helper.LocaleManager
import com.app.tudoayuda.helper.callback.OnItemClicked
import com.app.tudoayuda.model.TaskerProfileResponse
import com.app.tudoayuda.utils.AppUtils
import com.app.tudoayuda.utils.Constants
import com.app.tudoayuda.utils.MetricsUtils


class MultiImageActivity : BaseActivity(), OnItemClicked {
    companion object {
        val TAG = MultiImageActivity::class.java.simpleName
    }

    lateinit var binding: ActivityMultiImageBinding
    private var imageList: List<TaskerProfileResponse.Portfolio> = ArrayList()
    private var rvAdapter: MultiImageAdapter? = null
    private lateinit var mContext: Context
    private var currentPosition: Int = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMultiImageBinding.inflate(layoutInflater)
        setContentView(binding.root)

        initValues()
        initView()
    }

    private fun initValues() {
        mContext = this
        currentPosition = intent.getIntExtra(Constants.TAG_POSITION, 0)
        imageList =
            intent.getSerializableExtra(Constants.TAG_DATA) as List<TaskerProfileResponse.Portfolio>
    }

    private fun initView() {
        binding.toolBar.btnBack.rotation = if (LocaleManager.isRTL()) 180F else 0F
        binding.toolBar.txtTitle.text = getString(R.string.portfolio)
        binding.toolBar.btnSettings.visibility = View.INVISIBLE
        binding.toolBar.btnSettings.setImageDrawable(
            ContextCompat.getDrawable(
                this,
                R.drawable.menu
            )
        )

        binding.toolBar.btnBack.setOnClickListener(View.OnClickListener {
            onBackPressed()
        })

        binding.fullImageView.visibility = View.GONE
        Glide.with(mContext)
            .load(imageList[currentPosition].itemUrl)
            .error(ContextCompat.getDrawable(mContext, R.drawable.placeholder_image))
            .placeholder(ContextCompat.getDrawable(mContext, R.drawable.placeholder_image))
            .into(binding.fullImageView)
        setRecyclerAdapter()
        setViewPagerAdapter()
    }

    private fun setRecyclerAdapter() {
        val horizontalSpacing =
            resources.getDimension(R.dimen.activity_horizontal_margin).toInt()
        binding.rvImages.addItemDecoration(
            object : RecyclerView.ItemDecoration() {
                override fun getItemOffsets(
                    outRect: Rect,
                    view: View,
                    parent: RecyclerView,
                    state: RecyclerView.State
                ) {
                    val position = parent.getChildViewHolder(view).adapterPosition
                    val itemCount = state.itemCount
                    outRect.left = horizontalSpacing
                    if (position == itemCount - 1) {
                        outRect.right = horizontalSpacing
                    } else {
                        outRect.right = 0
                    }
                }
            }
        )
        rvAdapter = MultiImageAdapter(this, imageList, this, currentPosition)
        binding.rvImages.adapter = rvAdapter
        rvAdapter?.notifyDataSetChanged()
    }

    private fun setViewPagerAdapter() {
        val adapter = ImageAdapter(imageList)
        binding.viewPager.adapter = adapter
        binding.viewPager.currentItem = currentPosition
        binding.viewPager.pageMargin = MetricsUtils.dpToPx(mContext, 1f).toInt()
        binding.viewPager.addOnPageChangeListener(object : ViewPager.OnPageChangeListener {
            override fun onPageScrolled(
                position: Int,
                positionOffset: Float,
                positionOffsetPixels: Int
            ) {

            }

            override fun onPageSelected(position: Int) {
                currentPosition = position
                rvAdapter?.setCurrentPosition(currentPosition)
                binding.rvImages.smoothScrollToPosition(currentPosition)
            }

            override fun onPageScrollStateChanged(state: Int) {

            }

        })
    }

    inner class ImageAdapter(
        private val imageList: List<TaskerProfileResponse.Portfolio>,
    ) : PagerAdapter() {

        lateinit var inflater: LayoutInflater

        override fun getCount(): Int {
            return imageList.size
        }

        override fun instantiateItem(container: ViewGroup, position: Int): Any {
            inflater = mContext.getSystemService(Context.LAYOUT_INFLATER_SERVICE) as LayoutInflater
            val itemView = inflater.inflate(R.layout.item_single_image, container, false)
//            val mBinding = ItemSingleImageBinding.inflate(LayoutInflater.from(mContext))
            val touchImageView: ImageView = itemView.findViewById(R.id.touchImageView)
            val progressBar: ProgressBar = itemView.findViewById(R.id.progressBar)
            progressBar.visibility = View.GONE

            Glide.with(mContext)
                .load(imageList[position].itemUrl)
                .error(ContextCompat.getDrawable(mContext, R.drawable.placeholder_image))
                .placeholder(ContextCompat.getDrawable(mContext, R.drawable.placeholder_image))
                .into(touchImageView)
            container.addView(itemView, 0)
            return itemView
        }

        override fun isViewFromObject(view: View, `object`: Any): Boolean {
            return view === `object`
        }

        override fun destroyItem(container: ViewGroup, position: Int, view: Any) {
            container.removeView(view as View)
        }

        override fun saveState(): Parcelable? {
            return null
        }
    }

    override fun onNetworkStateChanged(isConnected: Boolean) {
        AppUtils.showNoInternetSnack(this, binding.parentLay, isConnected)
    }

    override fun onItemClicked(obj: Any?, itemType: String, position: Int) {
        binding.viewPager.currentItem = position
        currentPosition = position
        /*Glide.with(mContext)
            .load(imageList[currentPosition].itemUrl)
            .error(ContextCompat.getDrawable(mContext, R.drawable.placeholder_image))
            .placeholder(ContextCompat.getDrawable(mContext, R.drawable.placeholder_image))
            .into(binding.fullImageView)*/
    }
}