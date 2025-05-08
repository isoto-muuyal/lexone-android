package com.app.tudoayuda.external.devlomi.recordview

import android.content.Context
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.appcompat.content.res.AppCompatResources
import com.facebook.shimmer.ShimmerFrameLayout
import com.app.tudoayuda.R
import com.app.tudoayuda.external.devlomi.recordview.DpUtil.toPixel
import java.io.IOException


/**
 * Created by Devlomi on 24/08/2017.
 */
class RecordView : RelativeLayout {
    private lateinit var smallBlinkingMic: ImageView
    private lateinit var basketImg: ImageView
    private lateinit var arrow: ImageView
    private lateinit var slideToCancel: TextView
    private lateinit var slideToCancelLayout: ShimmerFrameLayout
    private lateinit var txtCounter: TextView
    private var initialX = 0f
    private var basketInitialY = 0f
    private var difX = 0f
    private var cancelBounds = DEFAULT_CANCEL_BOUNDS.toFloat()
    private var startTime: Long = 0
    private var elapsedTime: Long = 0
    private var mContext: Context
    private var recordListener: OnRecordListener? = null
    private var isSwiped = false
    private var isLessThanSecondAllowed = false
    private var isSoundEnabled = true
    private var RECORD_START = R.raw.record_start
    private var RECORD_FINISHED = R.raw.record_finished
    private var RECORD_ERROR = R.raw.record_error
    private var player: MediaPlayer? = null
    private var animationHelper: AnimationHelper? = null
    var mHandler: Handler = Handler(Looper.getMainLooper())
    private var startSecond = -1
    var mRunnable = object : Runnable {
        override fun run() {
            startSecond++
            //Function call every second
            txtCounter.text = getDurationString(startSecond)
            mHandler.postDelayed(this, 1000)
        }

    }

    constructor(context: Context) : super(context) {
        this.mContext = context
        init(context, null, -1, -1)
    }

    constructor(context: Context, attrs: AttributeSet?) : super(context, attrs) {
        this.mContext = context
        init(context, attrs, -1, -1)
    }

    constructor(context: Context, attrs: AttributeSet?, defStyleAttr: Int) : super(
        context,
        attrs,
        defStyleAttr
    ) {
        this.mContext = context
        init(context, attrs, defStyleAttr, -1)
    }

    private fun init(context: Context, attrs: AttributeSet?, defStyleAttr: Int, defStyleRes: Int) {
        val view = inflate(context, R.layout.record_view_layout, null)
        addView(view)
        val viewGroup = view.parent as ViewGroup
        viewGroup.clipChildren = false
        arrow = view.findViewById(R.id.arrow)
        slideToCancel = view.findViewById(R.id.slide_to_cancel)
        smallBlinkingMic = view.findViewById(R.id.glowing_mic)
        txtCounter = view.findViewById(R.id.txtCounter)
        basketImg = view.findViewById(R.id.basket_img)
        slideToCancelLayout = view.findViewById(R.id.shimmer_layout)
        hideViews(true)
        if (attrs != null && defStyleAttr == -1 && defStyleRes == -1) {
            val typedArray = context.obtainStyledAttributes(
                attrs, R.styleable.RecordView,
                defStyleAttr, defStyleRes
            )
            val slideArrowResource =
                typedArray.getResourceId(R.styleable.RecordView_slide_to_cancel_arrow, -1)
            val slideToCancelText =
                typedArray.getString(R.styleable.RecordView_slide_to_cancel_text)
            val slideMarginRight =
                typedArray.getDimension(R.styleable.RecordView_slide_to_cancel_margin_right, 30f)
                    .toInt()
            val counterTimeColor =
                typedArray.getColor(R.styleable.RecordView_counter_time_color, -1)
            val arrowColor =
                typedArray.getColor(R.styleable.RecordView_slide_to_cancel_arrow_color, -1)
            val cancelBounds =
                typedArray.getDimensionPixelSize(R.styleable.RecordView_slide_to_cancel_bounds, -1)
            if (cancelBounds != -1) setCancelBounds(
                cancelBounds.toFloat(),
                false
            ) //don't convert it to pixels since it's already in pixels
            if (slideArrowResource != -1) {
                val slideArrow = AppCompatResources.getDrawable(getContext(), slideArrowResource)
                arrow.setImageDrawable(slideArrow)
            }
            if (slideToCancelText != null) slideToCancel.text = slideToCancelText
            if (counterTimeColor != -1) setCounterTimeColor(counterTimeColor)
            if (arrowColor != -1) setSlideToCancelArrowColor(arrowColor)
            setMarginRight(slideMarginRight, true)
            typedArray.recycle()
        }
        animationHelper = AnimationHelper(context, basketImg, smallBlinkingMic)
    }

    private fun hideViews(hideSmallMic: Boolean) {
        slideToCancelLayout.visibility = GONE
        txtCounter.visibility = GONE
        if (hideSmallMic) smallBlinkingMic.visibility = GONE
    }

    private fun showViews() {
        slideToCancelLayout.visibility = VISIBLE
        smallBlinkingMic.visibility = VISIBLE
        txtCounter.visibility = VISIBLE
    }

    private fun isLessThanOneSecond(time: Long): Boolean {
        return time <= 1000
    }

    private fun playSound(soundRes: Int) {
        if (isSoundEnabled) {
            if (soundRes == 0) return
            try {
                player = MediaPlayer()
                val afd = context.resources.openRawResourceFd(soundRes) ?: return
                player?.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
                player?.prepare()
                player?.start()
                player?.setOnCompletionListener { mp -> mp.release() }
                player?.isLooping = false
            } catch (e: IOException) {
                e.printStackTrace()
            }
        }
    }

    fun onActionDown(recordBtn: RecordButton, motionEvent: MotionEvent?) {
        if (recordListener != null) recordListener?.onStart()
        animationHelper?.setStartRecorded(true)
        animationHelper?.resetBasketAnimation()
        animationHelper?.resetSmallMic()
        recordBtn.startScale()
        slideToCancelLayout.startShimmer()
        initialX = recordBtn.x
        basketInitialY = basketImg.y + 90
        playSound(RECORD_START)
        showViews()
        animationHelper?.animateSmallMicAlpha()
        startTime = System.currentTimeMillis()
        startCountDown()
        isSwiped = false
    }

    private fun startCountDown() {
        mHandler.post(mRunnable)
    }

    private fun stopCountDown() {
        startSecond = -1
        mHandler.removeCallbacks(mRunnable)
    }

    private fun getDurationString(seconds: Int): String? {
        var seconds = seconds
        val hours = seconds / 3600
        val minutes = seconds % 3600 / 60
        seconds %= 60
        if (hours > 0) {
            return twoDigitString(hours.toLong()).toString() + " : " + twoDigitString(minutes.toLong()) + " : " + twoDigitString(
                seconds.toLong()
            )
        } else {
            return twoDigitString(minutes.toLong()) + " : " + twoDigitString(
                seconds.toLong()
            )
        }
    }

    private fun twoDigitString(number: Long): String? {
        if (number == 0L) {
            return "00"
        } else if (number / 10 == 0L) {
            return "0$number"
        }
        return number.toString()
    }


    fun onActionMove(recordBtn: RecordButton, motionEvent: MotionEvent) {
        val time = System.currentTimeMillis() - startTime
        if (!isSwiped) {

            //Swipe To Cancel
            if (slideToCancelLayout.x != 0f && slideToCancelLayout.x <= txtCounter.right + cancelBounds) {

                //if the time was less than one second then do not start basket animation
                if (isLessThanOneSecond(time)) {
                    hideViews(true)
                    animationHelper?.clearAlphaAnimation(false)
                    animationHelper?.onAnimationEnd()
                } else {
                    hideViews(false)
                    animationHelper?.animateBasket(basketInitialY)
                }
                animationHelper?.moveRecordButtonAndSlideToCancelBack(
                    recordBtn,
                    slideToCancelLayout,
                    initialX,
                    difX
                )
                stopCountDown()
                slideToCancelLayout.stopShimmer()
                isSwiped = true
                animationHelper?.setStartRecorded(false)
                if (recordListener != null) recordListener?.onCancel()
            } else {


                //if statement is to Prevent Swiping out of bounds
                if (motionEvent.rawX < initialX) {
                    recordBtn.animate()
                        .x(motionEvent.rawX)
                        .setDuration(0)
                        .start()
                    if (difX == 0f) difX = initialX - slideToCancelLayout.x
                    slideToCancelLayout.animate()
                        .x(motionEvent.rawX - difX)
                        .setDuration(0)
                        .start()
                }
            }
        }
    }

    fun onActionUp(recordBtn: RecordButton?) {
        elapsedTime = System.currentTimeMillis() - startTime
        if (!isLessThanSecondAllowed && isLessThanOneSecond(elapsedTime) && !isSwiped) {
            if (recordListener != null) recordListener?.onLessThanSecond()
            animationHelper?.setStartRecorded(false)
            playSound(RECORD_ERROR)
        } else {
            if (recordListener != null && !isSwiped) recordListener?.onFinish(elapsedTime)
            animationHelper?.setStartRecorded(false)
            if (!isSwiped) playSound(RECORD_FINISHED)
        }


        //if user has swiped then do not hide SmallMic since it will be hidden after swipe Animation
        hideViews(!isSwiped)
        if (!isSwiped) animationHelper?.clearAlphaAnimation(true)
        animationHelper?.moveRecordButtonAndSlideToCancelBack(
            recordBtn,
            slideToCancelLayout,
            initialX,
            difX
        )
        stopCountDown()
        slideToCancelLayout.stopShimmer()
    }

    private fun setMarginRight(marginRight: Int, convertToDp: Boolean) {
        val layoutParams = slideToCancelLayout.layoutParams as LayoutParams
        if (convertToDp) {
            layoutParams.rightMargin = toPixel(marginRight.toFloat(), context).toInt()
        } else layoutParams.rightMargin = marginRight
        slideToCancelLayout.layoutParams = layoutParams
    }

    fun setOnRecordListener(recrodListener: OnRecordListener?) {
        recordListener = recrodListener
    }

    fun setOnBasketAnimationEndListener(onBasketAnimationEndListener: OnBasketAnimationEnd?) {
        animationHelper?.setOnBasketAnimationEndListener(onBasketAnimationEndListener)
    }

    fun setSoundEnabled(isEnabled: Boolean) {
        isSoundEnabled = isEnabled
    }

    fun setLessThanSecondAllowed(isAllowed: Boolean) {
        isLessThanSecondAllowed = isAllowed
    }

    fun setSlideToCancelText(text: String?) {
        slideToCancel.text = text
    }

    fun setSlideToCancelTextColor(color: Int) {
        slideToCancel.setTextColor(color)
    }

    fun setSmallMicColor(color: Int) {
        smallBlinkingMic.setColorFilter(color)
    }

    fun setSmallMicIcon(icon: Int) {
        smallBlinkingMic.setImageResource(icon)
    }

    fun setSlideMarginRight(marginRight: Int) {
        setMarginRight(marginRight, true)
    }

    fun setCustomSounds(startSound: Int, finishedSound: Int, errorSound: Int) {
        //0 means do not play sound
        RECORD_START = startSound
        RECORD_FINISHED = finishedSound
        RECORD_ERROR = errorSound
    }

    fun getCancelBounds(): Float {
        return cancelBounds
    }

    fun setCancelBounds(cancelBounds: Float) {
        setCancelBounds(cancelBounds, true)
    }

    //set Chronometer color
    fun setCounterTimeColor(color: Int) {
        txtCounter.setTextColor(color)
    }

    fun setSlideToCancelArrowColor(color: Int) {
        arrow.setColorFilter(color)
    }

    private fun setCancelBounds(cancelBounds: Float, convertDpToPixel: Boolean) {
        val bounds = if (convertDpToPixel) toPixel(cancelBounds, context) else cancelBounds
        this.cancelBounds = bounds
    }

    companion object {
        const val DEFAULT_CANCEL_BOUNDS = 8 //8dp
    }
}