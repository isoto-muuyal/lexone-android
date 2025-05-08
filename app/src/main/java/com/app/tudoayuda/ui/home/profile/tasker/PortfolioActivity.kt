package com.app.tudoayuda.ui.home.profile.tasker

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.app.Dialog
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Rect
import android.icu.text.SimpleDateFormat
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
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
import androidx.lifecycle.lifecycleScope
/*import androidx.lifecycle.lifecycleScope*/
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.app.tudoayuda.BuildConfig
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.app.tudoayuda.R
import com.app.tudoayuda.api.ApiConstants
import com.app.tudoayuda.api.ApiInterface
import com.app.tudoayuda.app.BaseActivity
import com.app.tudoayuda.databinding.ActivityPortfolioBinding
import com.app.tudoayuda.databinding.BottomDialogAdminBinding
import com.app.tudoayuda.external.imageutils.ImagePicker
import com.app.tudoayuda.external.imageutils.compressor.Compressor
import com.app.tudoayuda.helper.LocaleManager
import com.app.tudoayuda.helper.OkayCancelCallback
import com.app.tudoayuda.helper.callback.OnItemClicked
import com.app.tudoayuda.helper.connectivity.NetworkStatus
import com.app.tudoayuda.model.TaskerProfileResponse
import com.app.tudoayuda.ui.DialogLoadingProgress
import com.app.tudoayuda.ui.home.HomeActivity
import com.app.tudoayuda.ui.home.profile.EditProfileActivity
import com.app.tudoayuda.ui.home.profile.EditProfileActivity.Companion
import com.app.tudoayuda.ui.image.ImageCropActivity
import com.app.tudoayuda.ui.image.MultiImageActivity
import com.app.tudoayuda.utils.*
import com.google.gson.Gson
import com.karumi.dexter.Dexter
import com.karumi.dexter.MultiplePermissionsReport
import com.karumi.dexter.PermissionToken
import com.karumi.dexter.listener.PermissionRequest
import com.karumi.dexter.listener.multi.MultiplePermissionsListener
import com.theartofdev.edmodo.cropper.CropImage
import droidninja.filepicker.FilePickerBuilder
import droidninja.filepicker.FilePickerConst
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import timber.log.Timber
import java.io.File
import java.io.IOException
import java.io.Serializable
import java.util.Date
import java.util.Locale
import kotlin.math.log

class PortfolioActivity : BaseActivity(), OnItemClicked, View.OnClickListener {
    companion object {
        val TAG = PortfolioActivity::class.java.simpleName
    }

    private lateinit var binding: ActivityPortfolioBinding
    private lateinit var apiInterface: ApiInterface
    private lateinit var uploadInterface: ApiInterface
    private lateinit var mContext: Context
    private var from: String? = null
    private var filesList: MutableList<TaskerProfileResponse.Portfolio> = ArrayList()
    private var adapter: UploadPortfolioAdapter? = null
    private var selectedPosition: Int = -1
    private lateinit var dialogLoading: DialogLoadingProgress
    private lateinit var bottomAdminDialog: BottomSheetDialog
    private lateinit var bottomDialogBinding: BottomDialogAdminBinding

    private lateinit var galleryLauncherResult: ActivityResultLauncher<Intent>
    private lateinit var storagePermissionLauncher: ActivityResultLauncher<Array<String>>

    private var mCurrentPhotoUri: Uri? = null
    private  val REQUEST_CODE_PICK_IMAGE: Int = 100
    var fileName: String? = null
//    private var imageStorage: ImageStorage? = null

    private var cameraResultLauncher: ActivityResultLauncher<Array<String>>? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPortfolioBinding.inflate(layoutInflater)
        setContentView(binding.root)
        initValues()
        initView()
initPermissionLauncher()
        initResultLauncher()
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


    private fun initResultLauncher() {
        galleryLauncherResult = registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result: ActivityResult ->
            if (result.resultCode == RESULT_OK) {
                val selectedPhotos: java.util.ArrayList<Uri>? = result.data?.getParcelableArrayListExtra(
                    FilePickerConst.KEY_SELECTED_MEDIA)
                Log.d(TAG, "onActivityResult:222 $selectedPhotos")
                if (selectedPhotos != null && selectedPhotos.isNotEmpty()) {
                    Log.d(TAG, "onActivityResult1: " + Gson().toJson(selectedPhotos))
                    val selectedImageUri = selectedPhotos[0]
                    Log.d(TAG, "onActivityResult33333333: $selectedImageUri")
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
                pickImage();
                /*Log.d(VerificationActivity.TAG, "onCreate11111111111111111: ")
                FilePickerBuilder.instance
                    .setMaxCount(1)
                    .enableVideoPicker(false)
                    .enableImagePicker(true)
                    .enableCameraSupport(true)
                    .enableSelectAll(false)
                    .showGifs(false)
                    .showFolderView(false)
                    .withOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED)
                    .pickPhoto(this@PortfolioActivity, galleryLauncherResult)*/

                // All permissions granted
                // Perform your desired action here
            } else {
                var isOpen = false
                for ((key, value) in result) {
                    if (!value) {
                        if (ActivityCompat.shouldShowRequestPermissionRationale(Activity(), key)) {
                            // Request permissions again
                            storagePermissionLauncher.launch(result.keys.toTypedArray())
                        } else {
                            Toast.makeText(
                                mContext,
                                "Permission is required to access more photos",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                        break
                    }
                }
            }
        }
    }

    private fun handleImageSelection(context: Context, uri: Uri) {
        val imagePath: String? = AppUtils.getImagePathFromUri(this, uri)
        if (imagePath != null) {
            // Example of using Kotlin Coroutines for asynchronous tasks
            GlobalScope.launch {
                try {
                    // Compress the image
                    val compressedImageFile = Compressor.compress(this@PortfolioActivity, File(imagePath))

                    // Create a new item for the files list
                    val item = TaskerProfileResponse.Portfolio(
                        "",
                        FileUriUtils.getFileName(imagePath),
                        imagePath
                    )

                    // Update the UI on the main thread
                    runOnUiThread {
                        filesList.add(item)
                        adapter?.notifyItemInserted(filesList.size - 1)
                        selectedPosition = filesList.size - 1
                        uploadFile(compressedImageFile, selectedPosition)
                    }
                } catch (e: Exception) {
                    // Handle any errors during compression or file operations
                    e.printStackTrace()
                    runOnUiThread {
                        Toast.makeText(this@PortfolioActivity, "Error processing image", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        } else {
            Toast.makeText(this, "Unable to get image path", Toast.LENGTH_SHORT).show()
        }
    }

    private fun initValues() {
        if (intent.hasExtra(Constants.TAG_FROM))
            from = intent.getStringExtra(Constants.TAG_FROM)
        mContext = this
        apiInterface = com.app.tudoayuda.api.ApiClient.createService(ApiInterface::class.java)
        uploadInterface = com.app.tudoayuda.api.ApiClient.createUploadService(ApiInterface::class.java)
    }

    private fun initView() {
        dialogLoading = DialogLoadingProgress()
        initBottomSheet()
        if (LocaleManager.isRTL()) {
            binding.toolBar.btnBack.rotation = 180F
        } else {
            binding.toolBar.btnBack.rotation = 0F
        }
        binding.toolBar.txtTitle.text = getString(R.string.my_portfolio)
        binding.toolBar.btnBack.setOnClickListener(View.OnClickListener {
            onBackPressed()
        })
        if (!from.isNullOrEmpty() && from.equals(Constants.TAG_PROFILE)) {
            binding.btnSave.visibility = View.GONE
        } else {
            binding.btnSave.visibility = View.VISIBLE
        }
        binding.btnUpload.setOnClickListener(this)
        binding.btnSave.setOnClickListener(this)
        setAdapter()
        getPortfolioImages()
    }

    private fun initBottomSheet() {
        bottomDialogBinding = BottomDialogAdminBinding.inflate(layoutInflater)
        bottomAdminDialog = BottomSheetDialog(this, R.style.BottomSheetDialog)
        bottomAdminDialog.setContentView(bottomDialogBinding.root)
        bottomAdminDialog.setCancelable(false)

        bottomAdminDialog.setOnShowListener { dialogInterface ->
            val dialog = dialogInterface as BottomSheetDialog
            val bottomSheet = dialog.findViewById<View>(R.id.design_bottom_sheet)
            if (bottomSheet != null) {
                BottomSheetBehavior.from(bottomSheet).state =
                    BottomSheetBehavior.STATE_EXPANDED
                BottomSheetBehavior.from(bottomSheet).skipCollapsed = true
                BottomSheetBehavior.from(bottomSheet).isHideable = true
            }
        }

        bottomAdminDialog.setOnDismissListener { dialogInterface ->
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

    private fun setAdapter() {
        val spacing = resources.getDimension(R.dimen.activity_horizontal_margin).toInt()
        val gridSpacing = resources.getDimension(R.dimen.size_10).toInt()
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
                    val layoutManager = parent.layoutManager as GridLayoutManager
                    if (layoutManager != null) {
                        val cols = layoutManager.spanCount
                        val rows = itemCount / cols
                        if (LocaleManager.isRTL()) {
                            outRect.left = if (position % cols == cols - 1) spacing else gridSpacing
                            outRect.right =
                                if (position % cols == cols - 1) gridSpacing else spacing
                            outRect.top = spacing
                            outRect.bottom = if (position / cols == rows - 1) spacing else 0
                        } else {
                            outRect.left = if (position % cols == cols - 1) gridSpacing else spacing
                            outRect.right =
                                if (position % cols == cols - 1) spacing else gridSpacing
                            outRect.top = spacing
                            outRect.bottom = if (position / cols == rows - 1) spacing else 0
                        }
                    }
                }
            }
        )
        if (adapter == null) {
            adapter = UploadPortfolioAdapter(this, filesList, this)
            binding.rvImages.adapter = adapter
            adapter?.notifyDataSetChanged()
        } else {
            adapter?.notifyDataSetChanged()
        }
    }

    override fun onClick(v: View?) {
        if (v?.id == R.id.btnUpload) {
            AppUtils.preventMultiClick(binding.btnUpload)
            onUploadClicked()
        } else if (v?.id == R.id.btnSave) {
            onSaveClicked()
        }
    }

    private fun onSaveClicked() {
        if (filesList.size == 0) {
            AppUtils.makeToast(getString(R.string.upload_your_portfolio_images))
        } else {
            if (from != null) {
                if (from.equals(Constants.TAG_SIGNUP)) {
                    openAdminDialog()
                } else if (from.equals(Constants.TAG_PROFILE)) {
                    finish()
                }
            }
        }
    }

    private fun openAdminDialog() {
        if (!bottomAdminDialog.isShowing) bottomAdminDialog.show()

        bottomDialogBinding.btnOkay.setOnClickListener(View.OnClickListener {
            bottomAdminDialog.dismiss()
            val intent: Intent =
                Intent(this@PortfolioActivity, HomeActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
            finish()
        })
    }

    override fun onNetworkStateChanged(isConnected: Boolean) {
        AppUtils.showNoInternetSnack(this, binding.parentLay, isConnected)
    }

    private fun getPortfolioImages() {
        if (NetworkStatus.isConnected) {
            showLoading()
            val requestMap: HashMap<String, String> = HashMap()
            requestMap[Constants.TAG_USER_ID] = GetSet.getUserId().toString()
            requestMap[Constants.TAG_TYPE] = Constants.TAG_PORTFOLIO

            val call: Call<TaskerProfileResponse> = apiInterface.getPortfolio(requestMap);
            call.enqueue(object : Callback<TaskerProfileResponse> {
                override fun onResponse(
                    call: Call<TaskerProfileResponse>,
                    response: Response<TaskerProfileResponse>
                ) {
                    hideLoading()
                    if (response.isSuccessful) {
                        if (response.body()?.statusCode == ApiConstants.OK) {
                            try {
                                filesList.addAll(response.body()!!.items)
                                adapter?.notifyDataSetChanged()
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }
                        }
                    }
                }

                override fun onFailure(call: Call<TaskerProfileResponse>, t: Throwable) {
                    t.printStackTrace()
                    hideLoading()
                }
            })
        } else {
            onNetworkStateChanged(false)
        }
    }

    private fun onUploadClicked() {
        if (filesList.size < (com.app.tudoayuda.api.AdminData.taskerPortfolioLimit)) {
           /* var permissionStr: String ?= null
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                permissionStr = PermissionUtils.STORAGE_PERMISSION13
            }
            else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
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
                                ImagePicker.pickImage(
                                    this@PortfolioActivity,
                                    getString(R.string.open_with),
                                    PermissionUtils.IMAGE_REQ_CODE
                                )
                            } else if (report.isAnyPermissionPermanentlyDenied) {
                                showAlertDialog(
                                    this@PortfolioActivity,
                                    getString(R.string.permission_rationale_title),
                                    getString(R.string.camera_and_storage_permission)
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
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Log.d(VerificationActivity.TAG, "onUploadClicked1111111111111: ")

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
                                if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    /*FilePickerBuilder.instance
                                        .setMaxCount(1)
                                        .enableVideoPicker(false)
                                        .enableImagePicker(true)
                                        .enableCameraSupport(true)
                                        .enableSelectAll(false)
                                        .showGifs(false)
                                        .showFolderView(false)
                                        .withOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED)
                                        .pickPhoto(this@PortfolioActivity, galleryLauncherResult)*/
                                    pickImage()
                                }
                                else{
                                    ImagePicker.pickImage(
                                        this@PortfolioActivity,
                                        getString(R.string.open_with),
                                        PermissionUtils.IMAGE_REQ_CODE
                                    )}
                            } else if (report.isAnyPermissionPermanentlyDenied) {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {}
                                else{
                                    showAlertDialog(
                                        this@PortfolioActivity,
                                        getString(R.string.permission_rationale_title),
                                        getString(R.string.camera_and_storage_permission)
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
    }

    override fun onItemClicked(obj: Any?, itemType: String, position: Int) {
        selectedPosition = position
        if (itemType == Constants.TAG_VIEW) {
//            val item = obj as TaskerProfileResponse.Portfolio
            val intent: Intent = Intent(this, MultiImageActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            intent.putExtra(Constants.TAG_DATA, filesList as Serializable)
            intent.putExtra(Constants.TAG_POSITION, position)
            startActivity(intent)
        } else if (itemType == Constants.TAG_REMOVE) {
            val item = obj as TaskerProfileResponse.Portfolio
            removeFile(item.itemId)
        }
    }

    /*override fun onBackPressed() {
        if (!from.isNullOrEmpty() && from.toString() == Constants.TAG_SIGNUP) {
            AppUtils.showSignupAlertDialog(this)
        } else {
            super.onBackPressed()
        }
    }*/

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        Log.d(TAG, "onActivityResult:  "+requestCode+"   "+resultCode+"   "+data)
        if (requestCode == PermissionUtils.IMAGE_REQ_CODE) {
            if (resultCode == Activity.RESULT_OK) {
                val imagePath: String? =
                    ImagePicker.getImagePathFromResult(this, requestCode, resultCode, data)
                if (imagePath != null) {
                    // e.g calling from activity lifecycle scope
                    GlobalScope.launch {
                        val compressedImageFile = Compressor.compress(mContext, File(imagePath))
                        val item: TaskerProfileResponse.Portfolio =
                            TaskerProfileResponse.Portfolio(
                                "",
                                FileUriUtils.getFileName(imagePath),
                                imagePath
                            )
                        runOnUiThread(Runnable {
                            filesList.add(item)
                            adapter?.notifyItemInserted(filesList.size - 1)
                            selectedPosition = filesList.size - 1
                            uploadFile(compressedImageFile, selectedPosition) })

                    }
                }
            }
        }else if (requestCode == 100) {
            Log.d(TAG, "onActivityResult22222222222222: ")
            if (resultCode == Activity.RESULT_OK) {
                val isCamera = (data == null || data.data == null)
                fileName = "${getString(R.string.app_name)}${System.currentTimeMillis()}.jpg"

                if (isCamera) {
                    mCurrentPhotoUri?.let { uri ->
                        Log.d(TAG, "onActivityResult camera Uri: $uri")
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
                                    Log.e(TAG, "Unable to open InputStream for the URI")
                                }
                            } catch (e: Exception) {
                                Log.e(TAG, "Error in compression", e)
                            }
                        }
                    }
                }

            }
        }



    }
    // Example function to handle the compressed file upload
    private fun handleImageUpload(compressedFile: File) {
        // Handle the compressed file upload logic here
        val item: TaskerProfileResponse.Portfolio =
            TaskerProfileResponse.Portfolio(
                "",
                FileUriUtils.getFileName(compressedFile.path),
                compressedFile.path
            )

        filesList.add(item)
        adapter?.notifyItemInserted(filesList.size - 1)
        selectedPosition = filesList.size - 1
        uploadFile(compressedFile, selectedPosition)
    }
    private fun uploadFile(file: File, currentPosition: Int) {
        if (NetworkStatus.isConnected) {
            showLoading()
            val fileName: String = FileUriUtils.getFileName(file.absolutePath)
            val extensionType =
                MimeTypeMap.getFileExtensionFromUrl(file.absolutePath)
            val mimeType = MimeTypeMap.getSingleton()
                .getMimeTypeFromExtension(extensionType)
            // create RequestBody instance from file
            val requestBody: RequestBody = com.app.tudoayuda.api.ApiClient.createUploadRequestBody(
                file, if (mimeType != null) mimeType.toString() else "image/jpeg"
            )
            val filePart: MultipartBody.Part =
                MultipartBody.Part.createFormData(
                    Constants.TAG_IMAGE,
                    fileName,
                    requestBody
                )
            val userIdRequestBody: RequestBody = com.app.tudoayuda.api.ApiClient.toPlainTextBody(GetSet.getUserId())
            val typeRequestBody: RequestBody =
                com.app.tudoayuda.api.ApiClient.toPlainTextBody(Constants.TAG_PORTFOLIO)
            val nameRequestBody: RequestBody = com.app.tudoayuda.api.ApiClient.toPlainTextBody(fileName)

            val call: Call<HashMap<String, String>> = uploadInterface.uploadFile(
                filePart, userIdRequestBody, typeRequestBody, nameRequestBody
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
                            val item: TaskerProfileResponse.Portfolio =
                                TaskerProfileResponse.Portfolio(
                                    uploadResponse[Constants.TAG_MEDIA_ID].toString(),
                                    uploadResponse[Constants.TAG_NAME].toString(),
                                    uploadResponse[Constants.TAG_IMAGE].toString()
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
                                GetSet.logout(this@PortfolioActivity)
                            }
                        }
                    }
                    hideLoading()
                }

                override fun onFailure(call: Call<HashMap<String, String>>, t: Throwable) {
                    call.cancel()
                    Timber.tag(TAG).e("uploadFile: %s", t.message)
                }

            })
        } else {
            AppUtils.showNoInternetSnack(this@PortfolioActivity, binding.parentLay, false)
        }
    }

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
                                GetSet.logout(this@PortfolioActivity)
                            }
                        }
                    } else {
                        AppUtils.makeToast(
                            response.body()?.get(Constants.TAG_MESSAGE).toString()
                        )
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
            AppUtils.showNoInternetSnack(this@PortfolioActivity, binding.parentLay, false)
        }
    }

    private fun showAlertDialog(
        activity: PortfolioActivity,
        rationaleTitle: String,
        rationaleMessage: String
    ) {


        val dialog =
//            Dialog(activity, R.style.Theme_MaterialComponents_Light_Dialog_Alert_Bridge)
            Dialog(activity, com.firebase.ui.auth.R.style.Theme_MaterialComponents_Light_Dialog_Alert_Bridge)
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
                    .pickPhoto(this@PortfolioActivity, galleryLauncherResult)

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