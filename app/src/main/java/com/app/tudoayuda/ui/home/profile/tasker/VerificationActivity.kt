package com.app.tudoayuda.ui.home.profile.tasker

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.app.Dialog
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.graphics.Rect
import android.icu.text.SimpleDateFormat
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import android.text.Html
import android.text.method.LinkMovementMethod
import android.util.DisplayMetrics
import android.util.Log
import android.view.View
import android.view.Window
import android.view.WindowManager
import android.webkit.MimeTypeMap
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.ActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
/*import androidx.lifecycle.lifecycleScope*/
import androidx.recyclerview.widget.RecyclerView
import com.app.tudoayuda.BuildConfig
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.app.tudoayuda.R
import com.app.tudoayuda.api.*
import com.app.tudoayuda.app.BaseActivity
import com.app.tudoayuda.databinding.ActivityVerificationBinding
import com.app.tudoayuda.databinding.BottomDialogFilePickerBinding
import com.app.tudoayuda.external.imageutils.ImagePicker
import com.app.tudoayuda.external.imageutils.compressor.Compressor
import com.app.tudoayuda.helper.LocaleManager
import com.app.tudoayuda.helper.OkayCancelCallback
import com.app.tudoayuda.helper.callback.OnItemClicked
import com.app.tudoayuda.helper.connectivity.NetworkStatus
import com.app.tudoayuda.model.AppDefaultResponse
import com.app.tudoayuda.model.FilesResponse
import com.app.tudoayuda.model.TaskerProfileResponse
import com.app.tudoayuda.ui.DialogLoadingProgress
import com.app.tudoayuda.ui.home.profile.tasker.PortfolioActivity.Companion
import com.app.tudoayuda.ui.splash.SplashActivity
import com.app.tudoayuda.utils.*
import com.google.gson.Gson
import com.karumi.dexter.Dexter
import com.karumi.dexter.MultiplePermissionsReport
import com.karumi.dexter.PermissionToken
import com.karumi.dexter.listener.PermissionRequest
import com.karumi.dexter.listener.multi.MultiplePermissionsListener
import droidninja.filepicker.FilePickerBuilder
import droidninja.filepicker.FilePickerConst
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import timber.log.Timber
import java.io.*
import java.util.Date
import java.util.Locale

class VerificationActivity : BaseActivity(), OnItemClicked, UploadRequestBody.UploadCallback {
    companion object {
        val TAG = VerificationActivity::class.java.simpleName
    }

    private lateinit var binding: ActivityVerificationBinding
    private lateinit var apiInterface: ApiInterface
    private lateinit var uploadInterface: ApiInterface
    private var uploadCall: Call<HashMap<String, String>>? = null
    private lateinit var mContext: Context
    private var from: String? = null
    private var filesList: MutableList<FilesResponse.Items> = ArrayList()
    private var adapter: VerificationAdapter? = null
    private var selectedPosition: Int = -1
    private lateinit var bottomPickerDialog: BottomSheetDialog
    private lateinit var dialogLoading: DialogLoadingProgress
    private var isUploading: Boolean = false
    private lateinit var galleryLauncherResult: ActivityResultLauncher<Intent>
    private lateinit var storagePermissionLauncher: ActivityResultLauncher<Array<String>>

    private var mCurrentPhotoUri: Uri? = null
    private  val REQUEST_CODE_PICK_IMAGE: Int = 100
    var fileName: String? = null
//    private var imageStorage: ImageStorage? = null

    private var cameraResultLauncher: ActivityResultLauncher<Array<String>>? = null
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityVerificationBinding.inflate(layoutInflater)
        setContentView(binding.root)
        if (intent.hasExtra(Constants.TAG_FROM))
            from = intent.getStringExtra(Constants.TAG_FROM)
        mContext = this
        apiInterface = com.app.tudoayuda.api.ApiClient.createService(ApiInterface::class.java)
        uploadInterface = com.app.tudoayuda.api.ApiClient.createUploadService(ApiInterface::class.java)
        initView()
initPermissionLauncher()
        initLauncherResult()
    }
    private fun initPermissionLauncher() {
        cameraResultLauncher = registerForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { result: Map<String, Boolean> ->
            Log.d(TAG, "onActivityResult: $result")

            // Check if all permissions are granted
            val granted = result.all { it.value }

            if (granted) {
                // All permissions are granted
                /*
                val intent = Intent(this@EditprofileActivity, AlbumSelectActivity::class.java).apply {
                    putExtra("from", "profile")
                    putExtra("fromEditProfile", true)
                }
                startActivityForResult(intent, REQUEST_CODE)
                */
            } else {
                Log.d(TAG, "requestPermissions: ")

                // Iterate through the permissions to find which ones are not granted
                for ((permission, isGranted) in result) {
                    if (!isGranted) {
                        if (ActivityCompat.shouldShowRequestPermissionRationale(this, permission)) {
                            // Re-request the permissions
                            cameraResultLauncher?.launch(result.keys.toTypedArray())
                        } else {
                            // Permission denied permanently, show a dialog to navigate to app settings
                            openPermissionDialog(
                                this,
                                object : OkayCancelCallback {
                                    override fun onOkayClicked(o: Any?) {
                                        val intent = Intent(
                                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                            Uri.fromParts("package", BuildConfig.APPLICATION_ID, null)
                                        ).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                        startActivity(intent)
                                    }

                                    override fun onCancelClicked(o: Any?) {
                                        // Handle cancel action if needed
                                    }
                                },
                                getString(R.string.camera_and_storage_permission)
                            )
                        }
                        break // Exit the loop after handling the first denied permission
                    }
                }
            }
        }
    }
    fun openPermissionDialog(
        mContext: Context,
        callback: OkayCancelCallback,
        description: String
    ) {
        AlertDialog.Builder(mContext)
            .setMessage(description)
            .setPositiveButton(mContext.getString(R.string.allow)) { dialog, _ ->
                callback.onOkayClicked("")
                dialog.dismiss()
            }
            .setNegativeButton(mContext.getString(R.string.cancel)) { dialog, _ ->
                callback.onCancelClicked("")
                dialog.cancel()
            }
            .create()
            .show()
    }
    private fun initLauncherResult() {
        galleryLauncherResult = registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result: ActivityResult ->
            if (result.resultCode == RESULT_OK) {
                val selectedPhotos: java.util.ArrayList<Uri>? = result.data?.getParcelableArrayListExtra(
                    FilePickerConst.KEY_SELECTED_MEDIA)
                Log.d(VerificationActivity.TAG, "onActivityResult:222 $selectedPhotos")
                if (selectedPhotos != null && selectedPhotos.isNotEmpty()) {
                    Log.d(VerificationActivity.TAG, "onActivityResult1: " + Gson().toJson(selectedPhotos))
                    val selectedImageUri = selectedPhotos[0]
                    Log.d(VerificationActivity.TAG, "onActivityResult33333333: $selectedImageUri")
                    if (selectedImageUri != null) {
                        handleImageSelection(mContext,selectedImageUri)
                    } else {
                        Toast.makeText(applicationContext, getString(R.string.something_went_wrong), Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }

        storagePermissionLauncher = registerForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { result: Map<String, Boolean> ->
            var allGranted = true
            val grantedPermissions = StringBuilder("Granted permissions: ")

            for ((key, value) in result) {
                if (value) {
                    grantedPermissions.append(key).append(" ")
                } else {
                    allGranted = false
                }
            }
            Log.d("YourActivity", grantedPermissions.toString())

            if (allGranted) {
                openBottomPickerDialog()
                /*  Log.d(TAG, "onCreate11111111111111111: ")
                  FilePickerBuilder.instance
                      .setMaxCount(1)
                      .enableVideoPicker(false)
                      .enableImagePicker(true)
                      .enableCameraSupport(true)
                      .enableSelectAll(false)
                      .showGifs(false)
                      .showFolderView(false)
                      .withOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED)
                      .pickPhoto(this@VerificationActivity, galleryLauncherResult)*/

                // All permissions granted
                // Perform your desired action here
            } else {
                var isOpen = false
                for ((key, value) in result) {
                    if (!value) {
                        if (ActivityCompat.shouldShowRequestPermissionRationale(this, key)) {
                            // Request permissions again
                            storagePermissionLauncher.launch(result.keys.toTypedArray())
                        } else {
                            Toast.makeText(
                                mContext,
                                "Permission is required to access more photos",
                                Toast.LENGTH_SHORT
                            ).show()
                            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                            val uri = Uri.fromParts("package", mContext?.packageName, null)
                            intent.data = uri
                            startActivity(intent)
                        }
                        break
                    }
                }
            }
        }
    }
    private fun handleImageSelection(context: Context, uri: Uri) {
        val imagePath: String? = AppUtils.getImagePathFromUri(context, uri)
        if (imagePath != null) {
            if (bottomPickerDialog.isShowing) {
                bottomPickerDialog.dismiss()
            }

            GlobalScope.launch {
                val compressedImageFile = Compressor.compress(context, File(imagePath))
                val item = FilesResponse.Items(
                    "",
                    FileUriUtils.getFileName(imagePath),
                    imagePath,
                    0
                )
                runOnUiThread {
                    filesList.add(item)
                    adapter?.notifyItemInserted(filesList.size - 1)
                    val updatedSelectedPosition = filesList.size - 1
                    uploadFile(compressedImageFile, updatedSelectedPosition)
                }
            }
        }
    }
    private fun initView() {
        dialogLoading = DialogLoadingProgress()
        binding.toolBar.txtTitle.text = getString(R.string.my_verification)
        binding.toolBar.btnBack.setOnClickListener(View.OnClickListener {
            onBackPressed()
        })
        if (LocaleManager.isRTL()) {
            binding.toolBar.btnBack.rotation = 180F
        } else {
            binding.toolBar.btnBack.rotation = 0F
        }
        binding.contentLay.visibility = View.GONE
        if (from.equals(Constants.TAG_SIGNUP)) {
            binding.btnNext.visibility = View.VISIBLE
        } else {
            binding.btnNext.visibility = View.GONE
        }
        initBottomSheet()
        setAdapter()
        getCertificates()
    }

    private fun setAdapter() {
        val horizontalSpacing = resources.getDimension(R.dimen.activity_horizontal_margin).toInt()
        val verticalSpacing = resources.getDimension(R.dimen.activity_vertical_margin).toInt()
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
                    outRect.right = horizontalSpacing
                    outRect.top = verticalSpacing
                    outRect.bottom = verticalSpacing
                }
            }
        )
        if (adapter == null) {
            adapter = VerificationAdapter(this, filesList, this, from.toString())
            binding.rvImages.adapter = adapter
            adapter?.notifyDataSetChanged()
        } else {
            adapter?.notifyDataSetChanged()
        }
    }

    private fun getCertificates() {
        if (NetworkStatus.isConnected) {
            val requestMap: HashMap<String, String> = HashMap()
            requestMap[Constants.TAG_USER_ID] = GetSet.getUserId()
            requestMap[Constants.TAG_TYPE] = Constants.TAG_DOCUMENT

            val call: Call<FilesResponse> = apiInterface.getMyFiles(requestMap);
            call.enqueue(object : Callback<FilesResponse> {
                override fun onResponse(
                    call: Call<FilesResponse>,
                    response: Response<FilesResponse>
                ) {
                    if (response.isSuccessful) {
                        if (response.body()?.statusCode == ApiConstants.OK) {
                            try {
                                filesList.addAll(response.body()!!.items)
                                adapter?.notifyDataSetChanged()
                                binding.contentLay.visibility = View.VISIBLE
                                getAppDefaults()
                                //setDescription(AdminData.taskerVerification.toString())
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }
                        } else {
                            AppUtils.makeToast(response.body()?.message.toString())
                            if (response.body()?.statusCode == ApiConstants.UNAUTHORIZED) {
                                GetSet.logout(this@VerificationActivity)
                            }
                        }
                    }
                }

                override fun onFailure(call: Call<FilesResponse>, t: Throwable) {
                    t.printStackTrace()
                }

            })

        } else {
            onNetworkStateChanged(false)
        }
    }

    private fun getAppDefaults() {
        val call: Call<AppDefaultResponse> = apiInterface.getAppDefaults()
        call.enqueue(object : Callback<AppDefaultResponse> {
            override fun onResponse(
                call: Call<AppDefaultResponse>,
                response: Response<AppDefaultResponse>
            ) {
                if (response.isSuccessful) {
                    if (response.body()?.statusCode == ApiConstants.OK) {
                        com.app.tudoayuda.api.AdminData.currencyCode = response.body()?.currencyCode.toString()
                        com.app.tudoayuda.api.AdminData.currencySymbol = response.body()?.currencySymbol.toString()
                        com.app.tudoayuda.api.AdminData.userTerms = response.body()?.userTerms
                        com.app.tudoayuda.api.AdminData.taskerTerms = response.body()?.taskerTerms
                        com.app.tudoayuda.api.AdminData.cityList = response.body()?.cityList as MutableList<String>
                        com.app.tudoayuda.api.AdminData.taskerVerification = response.body()?.taskerVerification
                        com.app.tudoayuda.api.AdminData.stripePublicKey = response.body()?.stripePublicKey
                        com.app.tudoayuda.api.AdminData.inviteLink = response.body()?.inviteLink
                        try {
                            com.app.tudoayuda.api.AdminData.LIVE_TRACKING = response.body()?.instantLocation!!
                            com.app.tudoayuda.api.AdminData.siteCommission = response.body()?.siteCommission!!
                            com.app.tudoayuda.api.AdminData.siteTax = response.body()?.siteTax!!
                            com.app.tudoayuda.api.AdminData.taskerDocLimit = response.body()?.taskerDocLimit!!
                            com.app.tudoayuda.api.AdminData.taskerPortfolioLimit = response.body()?.taskerPortFolioLimit!!
                            com.app.tudoayuda.api.AdminData.minimumPaymentPrice = response.body()?.minimumPaymentPrice!!
                            com.app.tudoayuda.api.AdminData.maxRideDistance = response.body()?.maxRideDistance!!
                        } catch (e: NullPointerException) {
                            Timber.tag(SplashActivity.TAG).e("NullPointerException: %s", e.message)
                        }
                        setDescription(com.app.tudoayuda.api.AdminData.taskerVerification.toString())
                    } else {
                        AppUtils.makeToast(getString(R.string.something_went_wrong))

                    }
                }
            }

            override fun onFailure(call: Call<AppDefaultResponse>, t: Throwable) {
                call.cancel()
                t.printStackTrace()
            }

        })
    }


    private fun setDescription(htmlString: String) {
        binding.txtDescription.visibility = View.VISIBLE
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
            binding.txtDescription.text = Html.fromHtml(htmlString, Html.FROM_HTML_MODE_LEGACY)
        } else {
            binding.txtDescription.text = Html.fromHtml(htmlString)
        }
        binding.txtDescription.movementMethod = LinkMovementMethod.getInstance();
    }

    fun onNextClicked(view: View) {
        if (filesList.size == 0) {
            AppUtils.makeToast(getString(R.string.upload_the_mentioned_docs))
        } else {
            if (!isUploading) {
                if (from != null) {
                    if (from.equals(Constants.TAG_SIGNUP)) {
                        val intent: Intent =
                            Intent(this@VerificationActivity, PortfolioActivity::class.java)
                        intent.putExtra(Constants.TAG_FROM, from)
                        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                        startActivity(intent)
                    } else if (from.equals(Constants.TAG_PROFILE)) {
                        finish()
                    }
                }
            } else {
                AppUtils.makeToast(getString(R.string.file_uploading_please_wait))
            }
        }
    }

    private fun initBottomSheet() {
        val dialogBinding = BottomDialogFilePickerBinding.inflate(layoutInflater)
        bottomPickerDialog = BottomSheetDialog(this, R.style.BottomSheetDialog)
        bottomPickerDialog.setContentView(dialogBinding.root)
        dialogBinding.galleryLay.visibility = View.VISIBLE
        dialogBinding.pdfLay.visibility = View.VISIBLE
        dialogBinding.locationLay.visibility = View.GONE
        dialogBinding.gifLay.visibility = View.GONE


        dialogBinding.galleryLay.setOnClickListener(View.OnClickListener {
            if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
              /*  FilePickerBuilder.instance
                    .setMaxCount(1)
                    .enableVideoPicker(false)
                    .enableImagePicker(true)
                    .enableCameraSupport(true)
                    .enableSelectAll(false)
                    .showGifs(false)
                    .showFolderView(false)
                    .withOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED)
                    .pickPhoto(this@VerificationActivity, galleryLauncherResult)*/
                pickImage()
            }
            else{
                ImagePicker.pickImage(
                    this@VerificationActivity,
                    getString(R.string.open_with),
                    PermissionUtils.IMAGE_REQ_CODE
                )}
        })

        dialogBinding.pdfLay.setOnClickListener(View.OnClickListener {
            AppUtils.preventMultiClick(dialogBinding.pdfLay)
            openPdf()
        })

        bottomPickerDialog.setOnShowListener { dialogInterface ->
            val dialog = dialogInterface as BottomSheetDialog
            val bottomSheet = dialog.findViewById<View>(R.id.design_bottom_sheet)
            if (bottomSheet != null) {
                BottomSheetBehavior.from(bottomSheet).state =
                    BottomSheetBehavior.STATE_EXPANDED
                BottomSheetBehavior.from(bottomSheet).skipCollapsed = true
                BottomSheetBehavior.from(bottomSheet).isHideable = true
            }
        }

        bottomPickerDialog.setOnDismissListener { dialogInterface ->
            val dialog = dialogInterface as BottomSheetDialog
            val bottomSheet = dialog.findViewById<View>(R.id.design_bottom_sheet)
            if (bottomSheet != null) {
                BottomSheetBehavior.from(bottomSheet).state =
                    BottomSheetBehavior.STATE_COLLAPSED
                BottomSheetBehavior.from(bottomSheet).skipCollapsed = true
                BottomSheetBehavior.from(bottomSheet).isHideable = true
            }
        }
    }

    private fun openPdf() {
       /* var permissionStr: String ?= null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissionStr = PermissionUtils.STORAGE_PERMISSION13
        } else  if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            permissionStr = PermissionUtils.STORAGE_PERMISSION10
        }else permissionStr = PermissionUtils.STORAGE_PERMISSION


        Dexter.withContext(this)
            .withPermissions(
                permissionStr
            )
            .withListener(object : MultiplePermissionsListener {
                override fun onPermissionsChecked(report: MultiplePermissionsReport?) {
                    if (report != null) {
                        if (report.areAllPermissionsGranted()) {
                            val intent = Intent()
                                .setType("application/pdf")
                                .setAction(Intent.ACTION_GET_CONTENT)
                            startActivityForResult(
                                Intent.createChooser(
                                    intent,
                                    "Select a file"
                                ), PermissionUtils.FILE_REQ_CODE
                            )
                        } else if (report.isAnyPermissionPermanentlyDenied) {
                            showAlertDialog(
                                this@VerificationActivity,
                                getString(R.string.permission_rationale_title),
                                getString(R.string.storage_permission_description)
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
            .check()*/
        val intent = Intent()
            .setType("application/pdf")
            .setAction(Intent.ACTION_GET_CONTENT)
        startActivityForResult(
            Intent.createChooser(
                intent,
                "Select a file"
            ), PermissionUtils.FILE_REQ_CODE
        )
    }

    override fun onItemClicked(obj: Any?, type: String, position: Int) {
        selectedPosition = position
        if (type == Constants.TAG_DOWNLOAD) {
            val item = obj as FilesResponse.Items
            Dexter.withContext(this)
                .withPermissions(PermissionUtils.STORAGE_PERMISSION)
                .withListener(object : MultiplePermissionsListener {
                    override fun onPermissionsChecked(report: MultiplePermissionsReport?) {
                        if (report != null) {
                            if (report.areAllPermissionsGranted()) {
                                downloadFile(item.itemUrl)
                            } else if (report.isAnyPermissionPermanentlyDenied) {
                                AppUtils.showPermissionAlert(
                                    this@VerificationActivity,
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
        } else if (type == Constants.TAG_REMOVE) {
            val item = obj as FilesResponse.Items
            removeFile(item.itemId)
        }
    }

    private fun downloadFile(itemUrl: String) {
        if (NetworkStatus.isConnected) {
            showLoading()
            val call: Call<ResponseBody> = apiInterface.downloadFromUrl(itemUrl)
            call.enqueue(object : Callback<ResponseBody> {
                override fun onResponse(
                    call: Call<ResponseBody>,
                    response: Response<ResponseBody>
                ) {
                    if (response.isSuccessful) {
                        val writtenToDisk: Boolean =
                            writeResponseBodyToDisk(response.body(), itemUrl)
                        hideLoading()
                    } else {
                        hideLoading()
                    }
                }

                override fun onFailure(call: Call<ResponseBody?>, t: Throwable) {
                    t.printStackTrace()
                    call.cancel()
                    hideLoading()
                }
            })
        } else {
            AppUtils.showNoInternetSnack(this, binding.parentLay, false)
        }
    }

    private fun writeResponseBodyToDisk(body: ResponseBody?, itemUrl: String): Boolean {
        return try {
            if (body != null) {
                val extensionType = MimeTypeMap.getFileExtensionFromUrl(itemUrl)
                val mimeType = MimeTypeMap.getSingleton().getMimeTypeFromExtension(extensionType)
                Timber.tag(TAG).d("mimeType: %s", mimeType)
                val destFileName =
                    System.currentTimeMillis()
                        .toString() + if (extensionType == StorageUtils.MIME_TYPE_PDF)
                        StorageUtils.EXT_TYPE_PDF else StorageUtils.EXT_TYPE_JPG
                val destDir = StorageUtils.getCacheDir(
                    if (extensionType == StorageUtils.MIME_TYPE_PDF) StorageUtils.TAG_DOCUMENTS else StorageUtils.TAG_IMAGES,
                    true
                )
                val destFile = StorageUtils.createNewFile(destDir, destFileName)
                var inputStream: InputStream? = null
                var outputStream: OutputStream? = null
                try {
                    val fileReader = ByteArray(4096)
                    val fileSize = body.contentLength()
                    var fileSizeDownloaded: Long = 0
                    inputStream = body.byteStream()
                    outputStream = FileOutputStream(destFile)
                    while (true) {
                        val read: Int = inputStream.read(fileReader)
                        if (read == -1) {
                            break
                        }
                        outputStream.write(fileReader, 0, read)
                        fileSizeDownloaded += read.toLong()
                        Timber.tag(TAG).d("file download: $fileSizeDownloaded of $fileSize")
                    }
                    outputStream.flush()
                    if (extensionType == StorageUtils.MIME_TYPE_PDF) {
                        StorageUtils.savePDF(destFile, mimeType ?: "")
//                        AppUtils.makeToast(getString(R.string.file_downloaded_successfully) + ": " + destFile.absolutePath)
                    } else {
                        StorageUtils.saveImageFileToGallery(mContext, destFile, mimeType ?: "")
                    }
                    true
                } catch (e: IOException) {
                    false
                } finally {
                    inputStream?.close()
                    outputStream?.close()
                }
            } else {
                false
            }
        } catch (e: IOException) {
            false
        }
    }

    private fun openBottomPickerDialog() {
        if (!bottomPickerDialog.isShowing) bottomPickerDialog.show()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        Log.d(TAG, "onActivityResult:  "+requestCode+"   "+resultCode+"   "+data)
        if (requestCode == PermissionUtils.IMAGE_REQ_CODE) {

                if (resultCode == Activity.RESULT_OK) {
                    val imagePath: String? =
                        ImagePicker.getImagePathFromResult(this, requestCode, resultCode, data)
                    if (imagePath != null) {
                        if (bottomPickerDialog.isShowing)
                            bottomPickerDialog.dismiss()
                        // e.g calling from activity lifecycle scope

                        GlobalScope.launch {
                            val compressedImageFile = Compressor.compress(mContext, File(imagePath))
                            val item: FilesResponse.Items = FilesResponse.Items(
                                "",
                                FileUriUtils.getFileName(imagePath),
                                imagePath,
                                0
                            )
                            runOnUiThread(Runnable {
                                filesList.add(item)
                                adapter?.notifyItemInserted(filesList.size - 1)
                                selectedPosition = filesList.size - 1
                                uploadFile(compressedImageFile, selectedPosition)
                            })

                        }
                    }
                }
        }
        else if (requestCode == 100) {
            Log.d(PortfolioActivity.TAG, "onActivityResult22222222222222: ")
            if (resultCode == Activity.RESULT_OK) {
                if (bottomPickerDialog.isShowing)
                    bottomPickerDialog.dismiss()
                val isCamera = (data == null || data.data == null)
                fileName = "${getString(R.string.app_name)}${System.currentTimeMillis()}.jpg"

                if (isCamera) {

                    mCurrentPhotoUri?.let { uri ->
                        Log.d(PortfolioActivity.TAG, "onActivityResult camera Uri: $uri")
                        GlobalScope.launch(Dispatchers.IO) {
                            try {
                                // Open InputStream from the URI
                                mContext.contentResolver.openInputStream(uri)?.use { inputStream ->
                                    val tempFile = File(mContext.cacheDir, "temp_image.jpg")
                                    tempFile.outputStream().use { outputStream ->
                                        inputStream.copyTo(outputStream) // Copy the image data to a temporary file
                                    }

                                    // Now compress the temporary file
                                    val compressedFile = Compressor.compress(mContext, tempFile)

                                    withContext(Dispatchers.Main) {
                                        handleImageUpload(compressedFile)
                                    }
                                } ?: run {
                                    Log.e(PortfolioActivity.TAG, "Unable to open InputStream for the URI")
                                }
                            } catch (e: Exception) {
                                Log.e(PortfolioActivity.TAG, "Error in compression", e)
                            }
                        }
                    }
                }

            }
        }
        else if (requestCode == PermissionUtils.FILE_REQ_CODE) {
            if (bottomPickerDialog.isShowing)
                bottomPickerDialog.dismiss()
            val fileURI = data?.data //The uri with the location of the file
            if (fileURI != null) {

                val extensionStr: String = FileUriUtils.getExtension(applicationContext,fileURI)!!
                var filePath =""
                Log.e("extensionStr","-"+filePath)
                if(extensionStr.contains("pdf")) {
                    filePath =
                        FileUriUtils.fileFromContentUri(applicationContext, fileURI, extensionStr)!!
                    Log.e("extensionStr","file -"+File(filePath).exists())
                }else
                     filePath = FileUriUtils.getRealPath(mContext, fileURI)!!
                val item: FilesResponse.Items = FilesResponse.Items(
                    "",
                    FileUriUtils.getFileName(filePath.toString()),
                    filePath.toString(),
                    0
                )
                filesList.add(item)
                adapter?.notifyItemInserted(filesList.size - 1)
                selectedPosition = filesList.size - 1
                Timber.tag(TAG).d("onActivityResult: %s", filePath)
//                Timber.tag(TAG).d("onActivityResult: %s", FileUriUtils.getFileExtension(fileURI))
                uploadFile(File(filePath), selectedPosition)
                if (bottomPickerDialog.isShowing) bottomPickerDialog.dismiss()
            }
        }
    }
    private fun handleImageUpload(compressedFile: File) {
        // Handle the compressed file upload logic here
        val item: FilesResponse.Items = FilesResponse.Items(
            "",
            FileUriUtils.getFileName(compressedFile.path),
            compressedFile.path,
            0
        )

        filesList.add(item)
        adapter?.notifyItemInserted(filesList.size - 1)
        selectedPosition = filesList.size - 1
        uploadFile(compressedFile, selectedPosition)
    }
    fun onUploadClicked(view: View) {
      /*  if (!isUploading) {
            if (filesList.size < (com.app.tudoayuda.api.AdminData.taskerDocLimit)) {

                var permissionStr: String ?= null
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    permissionStr = PermissionUtils.STORAGE_PERMISSION13
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    permissionStr = PermissionUtils.STORAGE_PERMISSION10
                }else permissionStr = PermissionUtils.STORAGE_PERMISSION

                Dexter.withContext(this)
                    .withPermissions(
                        permissionStr,
                        PermissionUtils.CAMERA_PERMISSION
                    )
                    .withListener(object : MultiplePermissionsListener {
                        override fun onPermissionsChecked(report: MultiplePermissionsReport?) {
                            if (report != null) {
                                if (report.areAllPermissionsGranted()) {
                                    openBottomPickerDialog()
                                } else if (report.isAnyPermissionPermanentlyDenied) {
                                    showAlertDialog(
                                        this@VerificationActivity,
                                        getString(R.string.camera_and_storage_permission),
                                        getString(R.string.camera_storage_permission_description)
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
            } else {
                AppUtils.makeToast(getString(R.string.file_upload_limit_reached))
            }
        } else {
            AppUtils.makeToast(getString(R.string.file_already_uploding_please_wait))
        }*/
        if (!isUploading) {
            if (filesList.size < (AdminData.taskerDocLimit)) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    Log.d(TAG, "onUploadClicked1111111111111: ")

                    storagePermissionLauncher.launch(arrayOf(PermissionUtils.STORAGE_PERMISSION13))
                }
                var permissionStr: String ?= null
                if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.TIRAMISU && Build.VERSION.SDK_INT>=Build.VERSION_CODES.Q) {
                    permissionStr = PermissionUtils.STORAGE_PERMISSION10
                }else permissionStr = PermissionUtils.STORAGE_PERMISSION

                Dexter.withContext(this)
                    .withPermissions(
                        permissionStr,
                        PermissionUtils.CAMERA_PERMISSION
                    )
                    .withListener(object : MultiplePermissionsListener {
                        override fun onPermissionsChecked(report: MultiplePermissionsReport?) {
                            if (report != null) {
                                if (report.areAllPermissionsGranted()) {
                                    openBottomPickerDialog()
                                } else if (report.isAnyPermissionPermanentlyDenied) {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {}
                                    else{
                                        Log.d(TAG, "onPermissionsChecked111111111111111: ")
                                        showAlertDialog(
                                            this@VerificationActivity,
                                            getString(R.string.camera_and_storage_permission),
                                            getString(R.string.camera_storage_permission_description)
                                        )}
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
            } else {
                AppUtils.makeToast(getString(R.string.file_upload_limit_reached))
            }
        } else {
            AppUtils.makeToast(getString(R.string.file_already_uploding_please_wait))
        }
    }

    private fun uploadFile(file: File, currentPosition: Int) {
        if (NetworkStatus.isConnected) {
            isUploading = true
            val fileName: String = FileUriUtils.getFileName(file.absolutePath)
            val extensionType =
                MimeTypeMap.getFileExtensionFromUrl(file.absolutePath)
            val mimeType = MimeTypeMap.getSingleton()
                .getMimeTypeFromExtension(extensionType)
            val requestBody = UploadRequestBody(file, mimeType.toString(), this)
            // create RequestBody instance from file
//        val requestBody: RequestBody = ApiClient.createUploadRequestBody(
//            file, mimeType
//        )
            val filePart: MultipartBody.Part =
                MultipartBody.Part.createFormData(
                    Constants.TAG_IMAGE,
                    fileName,
                    requestBody
                )
            val userIdRequestBody: RequestBody = com.app.tudoayuda.api.ApiClient.toPlainTextBody(GetSet.getUserId())
            val typeRequestBody: RequestBody = com.app.tudoayuda.api.ApiClient.toPlainTextBody(Constants.TAG_DOCUMENT)
            val nameRequestBody: RequestBody = com.app.tudoayuda.api.ApiClient.toPlainTextBody(fileName)

            uploadCall = uploadInterface.uploadFile(
                filePart, userIdRequestBody, typeRequestBody, nameRequestBody
            )
            uploadCall?.enqueue(object : Callback<HashMap<String, String>> {
                override fun onResponse(
                    call: Call<HashMap<String, String>>,
                    response: Response<HashMap<String, String>>
                ) {
                    if (response.isSuccessful) {
                        if (response.body()?.get(ApiConstants.TAG_STATUS_CODE)
                                ?.toInt() == ApiConstants.OK
                        ) {
                            val item: FilesResponse.Items = FilesResponse.Items(
                                response.body()?.get(Constants.TAG_MEDIA_ID).toString(),
                                response.body()?.get(Constants.TAG_NAME).toString(),
                                response.body()?.get(Constants.TAG_IMAGE).toString(),
                                100
                            )
                            filesList[currentPosition] = item
                            adapter?.notifyItemChanged(currentPosition)
                            AppUtils.makeToast(getString(R.string.file_updated_successfully))
                        } else {
                            AppUtils.makeToast(
                                response.body()?.get(Constants.TAG_MESSAGE).toString()
                            )
                            if (response.body()?.get(ApiConstants.TAG_STATUS_CODE)
                                    ?.toInt() == ApiConstants.UNAUTHORIZED
                            ) {
                                GetSet.logout(this@VerificationActivity)
                            }
                        }
                    }
                    isUploading = false
                }

                override fun onFailure(call: Call<HashMap<String, String>>, t: Throwable) {
                    call.cancel()
                    t.printStackTrace()
                    isUploading = false
                }
            })
        } else {
            AppUtils.showNoInternetSnack(this, binding.parentLay, false)
        }
    }

    override fun onProgressUpdate(percentage: Int) {
        if (selectedPosition != -1) {
            Timber.tag(TAG).i("percentage: %d", percentage)
            filesList[selectedPosition].progress = percentage
            adapter?.notifyItemChanged(selectedPosition)
        }
    }

    /*override fun onBackPressed() {
        if (!from.isNullOrEmpty() && from.toString() == Constants.TAG_SIGNUP) {
            AppUtils.showSignupAlertDialog(this)
        } else {
            if (uploadCall != null)
                uploadCall?.cancel()
            super.onBackPressed()
        }
    }*/

    private fun removeFile(fileId: String) {
        if (NetworkStatus.isConnected) {
            showLoading()
            val call: Call<HashMap<String, String>> = apiInterface.removeFile(
                GetSet.getUserId(), fileId
            )

            call.enqueue(object : Callback<HashMap<String, String>> {
                override fun onResponse(
                    call: Call<HashMap<String, String>>,
                    response: Response<HashMap<String, String>>
                ) {
                    if (response.isSuccessful) {
                        val uploadResponse: HashMap<String, String>? = response.body()
                        if (uploadResponse?.get(ApiConstants.TAG_STATUS_CODE)
                                ?.toInt() == ApiConstants.OK
                        ) {
                            filesList.removeAt(selectedPosition)
                            adapter?.notifyItemRemoved(selectedPosition)
                            adapter?.notifyItemRangeChanged(selectedPosition, filesList.size)
                            selectedPosition = -1
                            AppUtils.makeToast(mContext.getString(R.string.file_deleted_successfully))
                        } else {
                            AppUtils.makeToast(
                                response.body()?.get(Constants.TAG_MESSAGE).toString()
                            )
                            if (response.body()?.get(ApiConstants.TAG_STATUS_CODE)
                                    ?.toInt() == ApiConstants.UNAUTHORIZED
                            ) {
                                GetSet.logout(this@VerificationActivity)
                            }
                        }
                    } else {
                        AppUtils.makeToast(response.body()?.get(Constants.TAG_MESSAGE).toString())
                    }
                    hideLoading()
                }

                override fun onFailure(call: Call<HashMap<String, String>>, t: Throwable) {
                    call.cancel()
                    t.printStackTrace()
                    hideLoading()
                }

            })
        } else {
            AppUtils.showNoInternetSnack(this@VerificationActivity, binding.parentLay, false)
        }
    }

    private fun showAlertDialog(
        activity: VerificationActivity,
        rationaleTitle: String,
        rationaleMessage: String
    ) {


        val dialog =
            Dialog(activity, com.stripe.android.R.style.Theme_MaterialComponents_Light_Dialog_Alert_Bridge)
        dialog.setCancelable(true)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(R.layout.dialog_permission_alert)
        val displayMetrics = DisplayMetrics()
        activity.windowManager.defaultDisplay.getMetrics(displayMetrics)
        dialog.window?.setLayout(
            displayMetrics.widthPixels * 90 / 100,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )

        dialog.window?.setBackgroundDrawable(
            ContextCompat.getDrawable(
                mContext, R.drawable.rounded_square_white_bg
            )
        )
        dialog.window?.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
        dialog.window?.addFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS)
        val txtTitle = dialog.findViewById(R.id.txtTitle) as TextView
        val txtMessage = dialog.findViewById(R.id.txtMessage) as TextView
        val btnOk = dialog.findViewById(R.id.btnOk) as Button
        val btnCancel = dialog.findViewById(R.id.btnCancel) as Button
        txtTitle.text = rationaleTitle
        txtMessage.text = rationaleMessage
        btnOk.setOnClickListener {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
            val uri: Uri = Uri.fromParts("package", packageName, null)
            intent.data = uri
            startActivityForResult(intent, PermissionUtils.SETTINGS_PERMISSION_CODE)
            dialog.dismiss()
        }
        btnCancel.setOnClickListener {
            dialog.dismiss()
        }
        dialog.show()
    }

    override fun onNetworkStateChanged(isConnected: Boolean) {
        AppUtils.showNoInternetSnack(this, binding.parentLay, isConnected)
    }

    private fun showLoading() {
        if (!dialogLoading.isAdded)
            dialogLoading.show(supportFragmentManager, TAG)
    }

    private fun hideLoading() {
        if (dialogLoading.isAdded)
            dialogLoading.dismissAllowingStateLoss()
    }

    private fun pickImage() {

        val contentView = layoutInflater.inflate(R.layout.bottom_sheet_image_pick_options, findViewById(R.id.parentLay), false)
        val pickerOptionsSheet = BottomSheetDialog(this, R.style.SimpleBottomDialog)
        pickerOptionsSheet.setCanceledOnTouchOutside(true)
        pickerOptionsSheet.setContentView(contentView)

        val layoutCamera = contentView.findViewById<View>(R.id.container_camera_option)
        val layoutGallery = contentView.findViewById<View>(R.id.container_gallery_option)

        layoutCamera.setOnClickListener {

            if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
                cameraResultLauncher?.launch(arrayOf(Manifest.permission.CAMERA))
            } else {
                val captureIntent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
                captureIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)

                if (captureIntent.resolveActivity(packageManager) != null) {
                    var photoFile: File? = null
                    try {
                        photoFile = createImageFile()
                    } catch (ex: IOException) {
                        // Error occurred while creating the File
                        // Timber.e(ex)
                    }
                    if (photoFile != null) {
                        mCurrentPhotoUri = FileProvider.getUriForFile(this,
                            getString(R.string.file_provider), photoFile)
                        captureIntent.putExtra(MediaStore.EXTRA_OUTPUT, mCurrentPhotoUri)
                        startActivityForResult(captureIntent, REQUEST_CODE_PICK_IMAGE)
                    }
                }
            }

            pickerOptionsSheet.dismiss()
        }

        layoutGallery.setOnClickListener {

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Log.d(TAG, "pickImage:11111111111111")
                FilePickerBuilder.instance
                    .setMaxCount(1)
                    .enableVideoPicker(false)
                    .enableImagePicker(true)
                    .enableCameraSupport(false)
                    .showGifs(false)
                    .showFolderView(false)
                    .enableSelectAll(false)
                    .withOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED)
                    .pickPhoto(this@VerificationActivity, galleryLauncherResult)

                pickerOptionsSheet.dismiss()
            } else {
                val collection: Uri = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                val pickIntent = Intent(Intent.ACTION_PICK, collection)
                pickIntent.type = "image/jpeg"

                val chooserIntent = Intent.createChooser(pickIntent, "Select a picture")

                if (chooserIntent.resolveActivity(packageManager) != null) {
                    startActivityForResult(chooserIntent, REQUEST_CODE_PICK_IMAGE)
                }
                pickerOptionsSheet.dismiss()
            }
        }

        pickerOptionsSheet.show()
    }

    @Throws(IOException::class)
    private fun createImageFile(): File {

        val timeStamp : String = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val imageFilename = "JPEG_${timeStamp}_"
        val storageDir: File? = getExternalFilesDir(Environment.DIRECTORY_PICTURES)

        return File.createTempFile(imageFilename,".jpg",storageDir)
    }
}