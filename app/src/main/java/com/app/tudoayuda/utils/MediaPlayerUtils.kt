package com.app.tudoayuda.utils

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaPlayer.OnCompletionListener
import android.net.Uri
import android.os.Handler
import timber.log.Timber
import java.io.IOException

object MediaPlayerUtils {
    private val TAG = MediaPlayerUtils::class.java.simpleName
    var mediaPlayer: MediaPlayer? = null
    private var listener: Listener? = null
    private var mHandler: Handler? = null

    /**
     * Get database instance
     *
     * @return database handler instance
     */
    val instance: Unit
        get() {
            if (mediaPlayer == null) {
                mediaPlayer = MediaPlayer()
            }
            if (mHandler == null) {
                mHandler = Handler()
            }
        }

    /**
     * Release mediaPlayer
     */
    fun releaseMediaPlayer() {
        if (mediaPlayer != null) {
            mediaPlayer?.stop()
            mediaPlayer?.reset()
            mediaPlayer?.release()
            mediaPlayer = null
        }
    }

    fun pauseMediaPlayer() {
        mediaPlayer?.pause()
    }

    fun playMediaPlayer(progress: Int) {
        mediaPlayer?.start()
        mediaPlayer?.seekTo(progress)
        mHandler?.postDelayed(mRunnable, 100)
    }

    fun applySeekBarValue(selectedValue: Int) {
        Timber.tag(TAG).i("applySeekBarValue: $selectedValue")
        mediaPlayer?.seekTo(selectedValue)
        mHandler?.postDelayed(mRunnable, 100)
    }

    /**
     * Start mediaPlayer
     *
     * //     * @param seekBar
     * @param context
     * @param audioUri sd card media file
     * @param progress
     * @throws IOException exception
     */
    @Throws(IOException::class)
    fun startAndPlayMediaPlayer(
        context: Context,
        audioUri: Uri,
        listener: Listener,
        progress: Int
    ) {
        MediaPlayerUtils.listener = listener
        instance
        if (isPlaying) {
            pauseMediaPlayer()
        }
        releaseMediaPlayer()
        instance
        mediaPlayer?.setDataSource(context, audioUri)
        mediaPlayer?.prepareAsync()
        mediaPlayer?.setOnCompletionListener(onCompletionListener)
        mHandler?.postDelayed(mRunnable, 100)
        mediaPlayer?.setOnPreparedListener { mediaPlayer ->
            playMediaPlayer(progress)
        }
    }

    val isPlaying: Boolean
        get() = mediaPlayer != null && mediaPlayer?.isPlaying == true
    val totalDuration: Int
        get() = if (mediaPlayer != null) mediaPlayer!!.duration else 0
    val currentDuration: Int
        get() = if (mediaPlayer != null) mediaPlayer!!.currentPosition else 0

    private val onCompletionListener =
        OnCompletionListener { //            MediaPlayerUtils.releaseMediaPlayer();
            listener?.onAudioComplete()
        }
    private val mRunnable: Runnable = object : Runnable {
        override fun run() {
            try {
                if (isPlaying) {
                    mHandler?.postDelayed(this, 100)
                    listener?.onAudioUpdate(mediaPlayer?.currentPosition!!)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    interface Listener {
        fun onAudioUpdate(currentPosition: Int)
        fun onAudioComplete()
    }
}