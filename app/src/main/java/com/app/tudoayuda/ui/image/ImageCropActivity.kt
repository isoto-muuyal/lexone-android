package com.app.tudoayuda.ui.image

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.net.Uri
import android.os.Bundle
import android.view.View
import androidx.core.content.FileProvider
import com.app.tudoayuda.R
import com.app.tudoayuda.app.BaseActivity
import com.app.tudoayuda.databinding.ActivityImageCropBinding
import com.app.tudoayuda.helper.LocaleManager
import com.app.tudoayuda.utils.AppUtils
import com.app.tudoayuda.utils.FileUriUtils
import com.app.tudoayuda.utils.StorageUtils
import com.theartofdev.edmodo.cropper.CropImageView
import com.theartofdev.edmodo.cropper.CropImageView.OnCropImageCompleteListener
import timber.log.Timber


class ImageCropActivity : BaseActivity() {
    companion object {
        private val TAG = ImageCropActivity::class.simpleName
    }

    private lateinit var binding: ActivityImageCropBinding
    private lateinit var mContext: Context
    private lateinit var fileUri: Uri
    private var resultUri: Uri? = null
    private lateinit var listener: OnCropImageCompleteListener

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityImageCropBinding.inflate(layoutInflater)
        setContentView(binding.root)
        mContext = this
        fileUri = intent.data!!
        Timber.tag(TAG).d("onCreate: %s", fileUri.toString())
        initView()
    }

    private fun initView() {
        if (LocaleManager.isRTL()) {
            binding.btnBack.rotation = 180f
        } else {
            binding.btnBack.rotation = 0f
        }

        binding.cropImageView.setImageUriAsync(fileUri)
        // subscribe to async event using cropImageView.setOnCropImageCompleteListener(listener)
        listener = OnCropImageCompleteListener { view, result ->
            val intent: Intent = Intent()
            if (result.uri != null) {
                intent.data = result.uri
                Timber.tag(TAG).d("result.uri: %s", result.uri)
            } else {
                val mImage = result.bitmap
                val file = StorageUtils.saveBitmap(
                    mImage,
                    StorageUtils.TAG_CACHE,
                    FileUriUtils.getFileName(result.originalUri),
                    true
                )
                intent.data = FileProvider.getUriForFile(
                    mContext, getString(R.string.file_provider),
                    file
                )
                Timber.tag(TAG).d("result.uri: %s", intent.data)
            }
            setResult(Activity.RESULT_OK, intent)
            finish()
        }
        binding.cropImageView.setOnCropImageCompleteListener(listener)
        binding.cropImageView.setAspectRatio(16, 9);
        binding.cropImageView.setFixedAspectRatio(true);
        binding.cropImageView.cropShape = CropImageView.CropShape.RECTANGLE;
        binding.cropImageView.scaleType = CropImageView.ScaleType.CENTER_CROP
        binding.cropImageView.isAutoZoomEnabled = true
        binding.cropImageView.cropRect = Rect(0, 0, 0, 0)
        binding.btnOkay.setOnClickListener(View.OnClickListener {
            binding.cropImageView.getCroppedImageAsync()
        })
        binding.btnBack.setOnClickListener(View.OnClickListener {
            finish()
        })
    }


    override fun onNetworkStateChanged(isConnected: Boolean) {
        AppUtils.showNoInternetSnack(
            this@ImageCropActivity,
            binding.parentLay,
            isConnected
        )
    }
}