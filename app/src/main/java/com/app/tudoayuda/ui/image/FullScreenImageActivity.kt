package com.app.tudoayuda.ui.image

import android.content.Context
import android.graphics.BitmapFactory
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import android.webkit.MimeTypeMap
import com.bumptech.glide.Glide
import com.app.tudoayuda.R
import com.app.tudoayuda.app.BaseActivity
import com.app.tudoayuda.databinding.ActivityFullScreenImageBinding
import com.app.tudoayuda.helper.LocaleManager
import com.app.tudoayuda.utils.AppUtils
import com.app.tudoayuda.utils.Constants
import com.app.tudoayuda.utils.PermissionUtils
import com.app.tudoayuda.utils.StorageUtils
import com.karumi.dexter.Dexter
import com.karumi.dexter.MultiplePermissionsReport
import com.karumi.dexter.PermissionToken
import com.karumi.dexter.listener.PermissionRequest
import com.karumi.dexter.listener.multi.MultiplePermissionsListener


class FullScreenImageActivity : BaseActivity() {
    companion object {
        var TAG: String = FullScreenImageActivity::class.java.simpleName
    }

    private lateinit var binding: ActivityFullScreenImageBinding
    lateinit var mContext: Context
    var filePath: String? = null
    var from: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setFlags(
            WindowManager.LayoutParams.FLAG_FULLSCREEN,
            WindowManager.LayoutParams.FLAG_FULLSCREEN
        )
        val inflate: ActivityFullScreenImageBinding =
            ActivityFullScreenImageBinding.inflate(layoutInflater)
        binding = inflate;
        setContentView(inflate.root)
        mContext = this
        if (intent.hasExtra(Constants.TAG_FILE_PATH)) {
            filePath = intent.getStringExtra(Constants.TAG_FILE_PATH)
        }
        if (intent.hasExtra(Constants.TAG_FROM)) {
            from = intent.getStringExtra(Constants.TAG_FROM)
        }

        initView()
    }

    private fun initView() {
        if (LocaleManager.isRTL()) {
            binding.btnBack.rotation = 180F
        } else {
            binding.btnBack.rotation = 0F
        }

        if (from.isNullOrEmpty()) {
            Glide.with(mContext.applicationContext)
                .load(filePath)
                .into(binding.touchImageView)
        } else {
            if (from.equals(Constants.TAG_PROFILE)) {
                Glide.with(mContext.applicationContext)
                    .load(filePath)
                    .error(AppUtils.getProfilePlaceHolder())
                    .placeholder(AppUtils.getProfilePlaceHolder())
                    .into(binding.touchImageView)
            } else if (from.equals(Constants.TAG_CHAT)) {
                Glide.with(mContext.applicationContext)
                    .load(filePath)
                    .error(AppUtils.getErrorImage())
                    .placeholder(AppUtils.getPlaceHolderImage())
                    .into(binding.touchImageView)
            }
        }
    }

    override fun onNetworkStateChanged(isConnected: Boolean) {
        AppUtils.showNoInternetSnack(
            this@FullScreenImageActivity,
            binding.parentLay,
            isConnected
        )
    }

    fun onBackClicked(view: View) {
        onBackPressed()
    }

    fun onMenuClicked(view: View) {
        showPopUpMenu(view)
    }

    fun onDownloadClicked(view: View) {
        var permissionStr: String ?= null
        if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU){
            permissionStr = PermissionUtils.STORAGE_PERMISSION13
        }else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            permissionStr = PermissionUtils.STORAGE_PERMISSION10
        }else permissionStr = PermissionUtils.STORAGE_PERMISSION


        Dexter.withContext(this)
            .withPermissions(permissionStr)
            .withListener(object : MultiplePermissionsListener {
                override fun onPermissionsChecked(report: MultiplePermissionsReport?) {
                    if (report != null) {
                        if (report.areAllPermissionsGranted()) {
                            if (filePath.isNullOrEmpty()) {
                                if (from != null && from.equals(Constants.TAG_PROFILE)) {
                                    val extensionType =
                                        MimeTypeMap.getFileExtensionFromUrl(filePath)
                                    val mimeType = MimeTypeMap.getSingleton()
                                        .getMimeTypeFromExtension(extensionType)
                                    val bitmap = BitmapFactory.decodeResource(
                                        resources,
                                        R.drawable.default_user_image
                                    )
                                    StorageUtils.saveBitmap(this@FullScreenImageActivity, bitmap)
                                }
                            } else {
                                val extensionType =
                                    MimeTypeMap.getFileExtensionFromUrl(filePath)
                                val mimeType = MimeTypeMap.getSingleton()
                                    .getMimeTypeFromExtension(extensionType)
                                StorageUtils.saveImageUrlToGallery(
                                    this@FullScreenImageActivity, filePath ?: "", mimeType ?: ""
                                )
                            }
                        } else if (report.isAnyPermissionPermanentlyDenied) {
                            AppUtils.showPermissionAlert(
                                this@FullScreenImageActivity,
                                getString(R.string.storage),
                                getString(R.string.enable_storage_permission)
                            )
                        }
                    }
                }

                override fun onPermissionRationaleShouldBeShown(
                    permissions: MutableList<PermissionRequest>?,
                    token: PermissionToken?
                ) {
                    token?.continuePermissionRequest()
                }

            })
            .onSameThread()
            .check()
    }

    private fun showPopUpMenu(view: View) {/*
        val values: MutableList<String> = ArrayList()
        values.add(getString(R.string.save_to_gallery))
        val adapter: ArrayAdapter<String> = ArrayAdapter<String>(
            this,
            R.layout.item_popup_menu, R.id.txtTitle, values
        )
        val inflater = getSystemService(Context.LAYOUT_INFLATER_SERVICE) as LayoutInflater
        val layout = inflater.inflate(R.layout.pop_up_list, null)
        layout.animation =
            AnimationUtils.loadAnimation(this, R.anim.grow_from_topright_to_bottomleft)
        val listView = layout.findViewById<ListView>(R.id.lvMenu)
        listView.adapter = adapter

        // Initialize a new instance of popup window
        val popupWindow = PopupWindow(
            layout, // Custom view to show in popup window
            ViewGroup.LayoutParams.WRAP_CONTENT, // Width of popup window
            ViewGroup.LayoutParams.WRAP_CONTENT // Window height
        )
        // Set an elevation for the popup window
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            popupWindow.elevation = 10.0F
        }

        popupWindow.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        val displayMetrics = DisplayMetrics()
        windowManager.defaultDisplay.getMetrics(displayMetrics)
        popupWindow.width = displayMetrics.widthPixels * 60 / 100
        popupWindow.height = ViewGroup.LayoutParams.WRAP_CONTENT
        popupWindow.isFocusable = true
        popupWindow.isOutsideTouchable = true
        popupWindow.showAtLocation(
            view, // Location to display popup window
            Gravity.TOP or Gravity.END,
            0,
            -view.height + popupWindow.height
        )
        popupWindow.showAsDropDown(view)
        listView.onItemClickListener =
            AdapterView.OnItemClickListener { parent, view, position, id ->
                popupWindow.dismiss()
                Dexter.withContext(this)
                    .withPermissions(PermissionUtils.STORAGE_PERMISSION)
                    .withListener(object : MultiplePermissionsListener {
                        override fun onPermissionsChecked(report: MultiplePermissionsReport?) {
                            if (report != null) {
                                if (report.areAllPermissionsGranted()) {
                                    if (filePath.isNullOrEmpty()) {
                                        if (from != null && from.equals(Constants.TAG_PROFILE)) {
                                            val bitmap = BitmapFactory.decodeResource(
                                                mContext.resources,
                                                R.drawable.default_user_image
                                            )

                                            val destFileName = "User" + StorageUtils.EXT_TYPE_PNG
                                            StorageUtils.saveBitmap(
                                                bitmap, StorageUtils.TAG_PUBLIC, destFileName, true
                                            )
                                            AppUtils.makeToast(StorageUtils.mContext.getString(R.string.image_saved_in_galley_successfully))
                                        }
                                    } else {
                                        val extensionType =
                                            MimeTypeMap.getFileExtensionFromUrl(filePath)
                                        val mimeType = MimeTypeMap.getSingleton()
                                            .getMimeTypeFromExtension(extensionType)
                                        StorageUtils.saveImageUrlToGallery(
                                            filePath ?: "", mimeType ?: ""
                                        )
                                    }
                                } else if (report.isAnyPermissionPermanentlyDenied) {
                                    AppUtils.showPermissionAlert(
                                        this@FullScreenImageActivity,
                                        getString(R.string.storage),
                                        getString(R.string.enable_storage_permission)
                                    )
                                }
                            }
                        }

                        override fun onPermissionRationaleShouldBeShown(
                            permissions: MutableList<PermissionRequest>?,
                            token: PermissionToken?
                        ) {
                            token?.continuePermissionRequest()
                        }

                    })
                    .onSameThread()
                    .check()
            }
    */
    }
}