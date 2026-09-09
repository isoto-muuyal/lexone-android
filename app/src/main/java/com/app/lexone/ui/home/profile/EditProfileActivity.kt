package com.app.lexone.ui.home.profile

/*import androidx.lifecycle.lifecycleScope*/
import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.icu.text.SimpleDateFormat
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import android.text.Editable
import android.text.InputFilter
import android.text.TextUtils
import android.util.Log
import android.view.MotionEvent
import android.view.View
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.activity.result.ActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.app.lexone.BuildConfig
import com.app.lexone.R
import com.app.lexone.api.ApiConstants
import com.app.lexone.api.ApiInterface
import com.app.lexone.app.BaseActivity
import com.app.lexone.api.ApiClient
import com.app.lexone.api.WebApiInterface
import com.app.lexone.databinding.ActivityEditProfileBinding
import com.app.lexone.databinding.BottomDialogLogoutBinding
import com.app.lexone.external.imageutils.ImagePicker
import com.app.lexone.external.imageutils.compressor.Compressor
import com.app.lexone.helper.LocaleManager
import com.app.lexone.helper.OkayCancelCallback
import com.app.lexone.helper.callback.GetAddressListener
import com.app.lexone.helper.callback.OnOkayCancelClicked
import com.app.lexone.helper.connectivity.NetworkStatus
import com.app.lexone.model.ProfileResponse
import com.app.lexone.ui.DialogLoadingProgress
import com.app.lexone.ui.account.SignupActivity
import com.app.lexone.ui.image.FullScreenImageActivity
import com.app.lexone.ui.image.ImageCropActivity
import com.app.lexone.ui.location.LocationHelper
import com.app.lexone.ui.location.SelectLocationActivity
import com.app.lexone.utils.*
import com.bumptech.glide.Glide
import com.firebase.ui.auth.AuthUI
import com.firebase.ui.auth.IdpResponse
import com.google.android.gms.common.api.ResolvableApiException
import com.google.android.gms.location.*
import com.google.android.gms.location.LocationRequest.PRIORITY_HIGH_ACCURACY
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.android.gms.tasks.Task
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.firebase.auth.FirebaseAuth
import com.google.gson.Gson
import com.karumi.dexter.Dexter
import com.karumi.dexter.MultiplePermissionsReport
import com.karumi.dexter.PermissionToken
import com.karumi.dexter.listener.PermissionRequest
import com.karumi.dexter.listener.multi.CompositeMultiplePermissionsListener
import com.karumi.dexter.listener.multi.DialogOnAnyDeniedMultiplePermissionsListener
import com.karumi.dexter.listener.multi.MultiplePermissionsListener
import com.theartofdev.edmodo.cropper.CropImage
import droidninja.filepicker.FilePickerBuilder
import droidninja.filepicker.FilePickerConst
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.Runnable
import kotlinx.coroutines.launch
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import timber.log.Timber
import java.io.File
import java.io.IOException
import java.util.Date
import java.util.Locale

class EditProfileActivity : BaseActivity(), View.OnClickListener {
    companion object {
        private val TAG = EditProfileActivity::class.simpleName
    }

    private lateinit var binding: ActivityEditProfileBinding
    private lateinit var mContext: Context
    lateinit var apiInterface: ApiInterface
    lateinit var uploadInterface: ApiInterface
    lateinit var cameraStorageDialogListener: MultiplePermissionsListener
    lateinit var cameraStorageListener: MultiplePermissionsListener
    private lateinit var dialogLoading: DialogLoadingProgress
    private var lat: Double = 0.0
    private var lng: Double = 0.0
    private lateinit var locationManager: LocationManager
    private var mLocationRequest: LocationRequest? = null
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private var pressTime = 0L
    private var limit = 500L
    private var mCurrentPhotoUri: Uri? = null
    private  val REQUEST_CODE_PICK_IMAGE: Int = 100
    var fileName: String? = null
//    private var imageStorage: ImageStorage? = null

    private var cameraResultLauncher: ActivityResultLauncher<Array<String>>? = null
    private lateinit var galleryLauncherResult: ActivityResultLauncher<Intent>
    private lateinit var storagePermissionLauncher: ActivityResultLauncher<Array<String>>
    // Allows class to cancel the location request if it exits the activity.
    // Typically, you use one cancellation source per lifecycle.
    private var cancellationTokenSource: CancellationTokenSource? = null
    private var isPermissionDialogNeeded = true
    val permissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
        arrayListOf<String>(
            PermissionUtils.ACCESS_BACKGROUND_LOCATION,
            PermissionUtils.ACCESS_FINE_LOCATION,
            PermissionUtils.ACCESS_COARSE_LOCATION
        )
    else {
        arrayListOf<String>(
            PermissionUtils.ACCESS_FINE_LOCATION,
            PermissionUtils.ACCESS_COARSE_LOCATION
        )
    }
    private val locationResult =
        (this as EditProfileActivity).registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result: ActivityResult ->
            if (result.resultCode == Activity.RESULT_OK) {
                val data = result.data
                try {
                    if (com.app.lexone.api.AdminData.LIVE_TRACKING && data?.hasExtra(Constants.TAG_LAT)!!) {
                        lat = data.getDoubleExtra(Constants.TAG_LAT, 0.0)
                        lng = data.getDoubleExtra(Constants.TAG_LON, 0.0)
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
                binding.edtLocation.error = null
                binding.edtLocation.text = Editable.Factory.getInstance()
                    .newEditable(data?.getStringExtra(Constants.TAG_LOCATION))

            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEditProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)
//        imageStorage = ImageStorage(this)
        initValues()
        initPermissionListeners()
        initView()
        createLocationRequest()
        initResultLauncher()
    }

    private fun initResultLauncher() {
        galleryLauncherResult = registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result: ActivityResult ->
            if (result.resultCode == RESULT_OK) {
                val selectedPhotos: ArrayList<Uri>? = result.data?.getParcelableArrayListExtra(
                    FilePickerConst.KEY_SELECTED_MEDIA)
                Log.d(TAG, "onActivityResult:222 $selectedPhotos")
                if (selectedPhotos != null && selectedPhotos.isNotEmpty()) {
                    Log.d(TAG, "onActivityResult1: " + Gson().toJson(selectedPhotos))
                    val selectedImageUri = selectedPhotos[0]
                    Log.d(TAG, "onActivityResult33333333: $selectedImageUri")
                    if (selectedImageUri != null) {
                        handleImageSelection(selectedImageUri)
                    } else {
                        Toast.makeText(applicationContext, getString(R.string.something_went_wrong), Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }
    private fun handleImageSelection(uri: Uri) {

        val imagePath: String? = AppUtils.getImagePathFromUri(this,uri)
        if (imagePath != null) {
            val file = File(imagePath)
            val fileURI: Uri = FileProvider.getUriForFile(
                this, getString(R.string.file_provider),
                file
            )
            val intent = Intent(this, ImageCropActivity::class.java)
            intent.data = fileURI
            Log.d(TAG, "handleImageSelection: $uri")
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            startActivityForResult(intent,  CropImage.CROP_IMAGE_ACTIVITY_REQUEST_CODE)
        }

    }
    private fun initValues() {
        mContext = this
        apiInterface = com.app.lexone.api.ApiClient.createService(ApiInterface::class.java)
        uploadInterface = com.app.lexone.api.ApiClient.createUploadService(ApiInterface::class.java)
        dialogLoading = DialogLoadingProgress()
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        locationManager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
    }

    private fun initView() {
        if (LocaleManager.isRTL()) {
            binding.toolBar.btnBack.rotation = 180F
            binding.btnChangePassword.rotation = 180F
            binding.btnMobile.rotation = 180F
            binding.btnLocation.rotation = 180F
            binding.iconEdit.translationX = -8F
        } else {
            binding.toolBar.btnBack.rotation = 0F
            binding.btnChangePassword.rotation = 0F
            binding.btnMobile.rotation = 0F
            binding.btnLocation.rotation = 0F
            binding.iconEdit.translationX = 8F
        }
        binding.toolBar.txtTitle.text = getString(R.string.edit_profile)
        if (PrefUtils.getString(Constants.TAG_USER_TYPE, "") == Constants.TAG_USER) {
            binding.bioLay.visibility = View.GONE
            binding.locationLay.visibility = View.GONE
        } else {
            binding.bioLay.visibility = View.VISIBLE
            binding.locationLay.visibility = View.VISIBLE
            if (PrefUtils.getString(Constants.TAG_USER_TYPE, "") == Constants.TAG_TASKER && com.app.lexone.api.AdminData.LIVE_TRACKING) {
                binding.locationLay.isEnabled = false
            }
        }
        if (PrefUtils.getBoolean(Constants.TAG_PASSWORDLESS_LOGIN, false)) {
            binding.passwordLay.visibility = View.GONE
        } else {
            binding.passwordLay.visibility = View.VISIBLE
        }
        binding.edtName.filters =
            arrayOf<InputFilter>(
                AppUtils.EMOJI_FILTER,
                InputFilter.LengthFilter(30)
            )
        binding.edtEmail.filters =
            arrayOf<InputFilter>(
                AppUtils.EMAIL_FILTER
            )

        setProfile()

        binding.toolBar.btnBack.setOnClickListener(View.OnClickListener {
            onBackPressed()
        })
        binding.edtMobile.setOnClickListener(this)
        binding.edtPassword.setOnClickListener(this)
        binding.btnChangePassword.setOnClickListener(this)
//      binding.edtLocation.setOnClickListener(this)
        binding.locationLay.setOnClickListener(this)
        binding.btnLocation.setOnClickListener(this)
        binding.btnSave.setOnClickListener(this)
        binding.btnDeleteAccount.setOnClickListener(this)
        binding.edtLocation.setOnTouchListener(object : View.OnTouchListener {
            override fun onTouch(v: View?, event: MotionEvent?): Boolean {
                when (event?.action) {
                    MotionEvent.ACTION_DOWN -> {
                        pressTime = System.currentTimeMillis()
                        return false
                    }
                    MotionEvent.ACTION_UP -> {
                        val now = System.currentTimeMillis()
                        val clicked = (now - pressTime) <= limit
                        if (clicked) {
                            checkLocation()
                        }
                        return clicked
                    }
                }
                return false
            }
        })
    }

    private fun initPermissionListeners() {
        cameraStorageDialogListener =
            DialogOnAnyDeniedMultiplePermissionsListener.Builder
                .withContext(mContext)
                .withTitle(getString(R.string.camera_and_storage_permission))
                .withMessage(getString(R.string.camera_storage_permission_description))
                .withButtonText(android.R.string.ok)
                .withIcon(R.mipmap.ic_launcher)
                .build()

        cameraStorageListener = CompositeMultiplePermissionsListener(cameraStorageDialogListener)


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

                Log.d(TAG, "onCreate11111111111111111: ")
              /*  FilePickerBuilder.instance
                    .setMaxCount(1)
                    .enableVideoPicker(false)
                    .enableImagePicker(true)
                    .enableCameraSupport(false)
                    .enableSelectAll(false)
                    .showGifs(false)
                    .showFolderView(false)
                    .withOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED)
                    .pickPhoto(this@EditProfileActivity, galleryLauncherResult)*/
                pickImage();

                // All permissions granted
                // Perform your desired action here
            } else {
                var isOpen = false
                for ((key, value) in result) {
                    if (!value) {
                        /*if (ActivityCompat.shouldShowRequestPermissionRationale(Activity(), key)) {
                            // Request permissions again
                            storagePermissionLauncher.launch(result.keys.toTypedArray())
                        } else {
                            Toast.makeText(
                                mContext,
                                "Permission is required to access more photos",
                                Toast.LENGTH_SHORT
                            ).show()
                        }*/
                        if (this != null && ActivityCompat.shouldShowRequestPermissionRationale(this, key)) {
                            // Safe to request permissions again
                            storagePermissionLauncher.launch(result.keys.toTypedArray())
                        } else {
                            Toast.makeText(
                                mContext ?: applicationContext,
                                "Permission is required to access more photos",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                        break
                    }
                }
            }
        }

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

    private fun setProfile() {
        setProfileImage()
        binding.txtName.text = Editable.Factory.getInstance().newEditable(GetSet.getName())
        binding.txtEmail.text = Editable.Factory.getInstance().newEditable(GetSet.getEmail())
        binding.edtEmail.text = Editable.Factory.getInstance().newEditable(GetSet.getEmail())
        binding.edtName.text = Editable.Factory.getInstance().newEditable(GetSet.getName())
        if (!GetSet.getMobile().isNullOrEmpty())
            binding.edtMobile.text = Editable.Factory.getInstance()
                .newEditable(AppUtils.getFormattedPhoneNumber(GetSet.getMobile()))
        binding.edtLocation.text = Editable.Factory.getInstance().newEditable(GetSet.getLocation())
        if (PrefUtils.getString(Constants.TAG_USER_TYPE, "") != Constants.TAG_USER) {
            binding.edtBio.text = if (GetSet.getAbout().isNullOrEmpty())
                Editable.Factory.getInstance().newEditable("")
            else Editable.Factory.getInstance().newEditable(GetSet.getAbout())
        }
    }

    private fun setProfileImage() {
        Glide.with(applicationContext)
            .load(GetSet.getUserImage())
            .error(AppUtils.getProfilePlaceHolder())
            .placeholder(AppUtils.getProfilePlaceHolder())
            .into(binding.profileImage)
    }

    override fun onNetworkStateChanged(isConnected: Boolean) {
        AppUtils.showNoInternetSnack(
            this@EditProfileActivity,
            binding.parentLay,
            isConnected
        )
    }

    override fun onClick(v: View?) {
        if (v?.id == R.id.edtMobile || v?.id == R.id.btnMobile) {
            onMobileClicked()
        } else if (v?.id == R.id.edtPassword || v?.id == R.id.btnChangePassword) {
            onPasswordClicked()
        } else if (v?.id == R.id.edtLocation || v?.id == R.id.btnLocation) {
            onLocationClicked()
        } else if (v?.id == R.id.btnSave) {
            onSaveClicked()
        } else if (v?.id == R.id.btnDeleteAccount) {
            AppUtils.preventMultiClick(binding.btnDeleteAccount)
            showDeleteDialog()
        }
    }

    private fun showDeleteDialog() {
        val deleteBinding: BottomDialogLogoutBinding =
            BottomDialogLogoutBinding.inflate(layoutInflater)
        val bottomDeleteDialog = BottomSheetDialog(this, R.style.BottomSheetDialog)
        bottomDeleteDialog.setContentView(deleteBinding.root)
        bottomDeleteDialog.setCancelable(false)
        deleteBinding.txtTitle.text = getString(R.string.delete_account)
        deleteBinding.txtMessage.text = getString(R.string.accountdelete)

        if (LocaleManager.isRTL()) {
            deleteBinding.btnYes.background =
                ContextCompat.getDrawable(this, R.drawable.bottom_btn_left)
            deleteBinding.btnYes.backgroundTintList =
                ContextCompat.getColorStateList(this, R.color.colorPrimary)
            deleteBinding.btnCancel.background =
                ContextCompat.getDrawable(this, R.drawable.bottom_btn_right)
            deleteBinding.btnCancel.backgroundTintList =
                ContextCompat.getColorStateList(this, R.color.colorPrimaryDark)
        } else {
            deleteBinding.btnYes.background =
                ContextCompat.getDrawable(this, R.drawable.bottom_btn_right)
            deleteBinding.btnYes.backgroundTintList =
                ContextCompat.getColorStateList(this, R.color.colorPrimary)
            deleteBinding.btnCancel.background =
                ContextCompat.getDrawable(this, R.drawable.bottom_btn_left)
            deleteBinding.btnCancel.backgroundTintList =
                ContextCompat.getColorStateList(this, R.color.colorPrimaryDark)
        }

        deleteBinding.btnYes.setOnClickListener {
            deleteBinding.btnYes.isEnabled = false
            callDeleteAccount(deleteBinding.btnYes, bottomDeleteDialog)
        }

        deleteBinding.btnCancel.setOnClickListener {
            bottomDeleteDialog.dismiss()
        }

        bottomDeleteDialog.show()
    }

    private fun callDeleteAccount(btnYes: View, dialog: BottomSheetDialog) {
        if (NetworkStatus.isConnected) {
            val call: Call<HashMap<String, String>> =
                if (PrefUtils.getString(Constants.TAG_USER_TYPE, "").equals(Constants.TAG_USER))
                    apiInterface.deleteAccount(GetSet.getUserId())
                else
                    apiInterface.deleteAccounttasker(GetSet.getUserId())

            call.enqueue(object : Callback<HashMap<String, String>> {
                override fun onResponse(
                    call: Call<HashMap<String, String>>,
                    response: Response<HashMap<String, String>>
                ) {
                    if (response.isSuccessful) {
                        if (response.body()?.get(ApiConstants.TAG_STATUS_CODE)?.toInt() == ApiConstants.OK) {
                            dialog.dismiss()
                            Toast.makeText(this@EditProfileActivity, getString(R.string.deleted), Toast.LENGTH_LONG).show()
                            GetSet.logout(this@EditProfileActivity)
                        } else if (response.body()?.get(ApiConstants.TAG_STATUS_CODE)?.toInt() == ApiConstants.DELETE_STATUS) {
                            btnYes.isEnabled = true
                            AppUtils.makeToast(getString(R.string.statuscode))
                        } else {
                            btnYes.isEnabled = true
                            AppUtils.makeToast(getString(R.string.something_went_wrong))
                        }
                    } else {
                        btnYes.isEnabled = true
                        AppUtils.makeToast(getString(R.string.something_went_wrong))
                    }
                }

                override fun onFailure(call: Call<HashMap<String, String>>, t: Throwable) {
                    btnYes.isEnabled = true
                    t.printStackTrace()
                    call.cancel()
                }
            })
        } else {
            onNetworkStateChanged(false)
        }
    }

    override fun onResume() {
        super.onResume()
    }

    override fun onStop() {
        super.onStop()
        // Cancels location request (if in flight).
        cancellationTokenSource?.cancel()
    }

    private fun checkLocation() {
        if (com.app.lexone.api.AdminData.LIVE_TRACKING) {
            cancellationTokenSource = CancellationTokenSource()
            Dexter.withContext(this)
                .withPermissions(
                    permissions
                )
                .withListener(object : MultiplePermissionsListener, OnOkayCancelClicked {
                    override fun onPermissionsChecked(report: MultiplePermissionsReport?) {
                        if (report != null) {
                            if (report.areAllPermissionsGranted()) {
                                getLocationUpdates()
                            } else if (report.isAnyPermissionPermanentlyDenied) {
                                if (report.deniedPermissionResponses.size == 1 && report.deniedPermissionResponses[0].requestedPermission.name ==
                                    PermissionUtils.ACCESS_BACKGROUND_LOCATION
                                ) {
                                    isPermissionDialogNeeded = false
                                    getLocationUpdates()
                                } else {
                                    isPermissionDialogNeeded = false
                                    AppUtils.showPermissionAlert(
                                        this@EditProfileActivity,
                                        getString(R.string.permission_rationale_title),
                                        getString(R.string.tasker_location_permission_description),
                                        this
                                    )
                                }
                            } else {
                                if (report.deniedPermissionResponses.size == 1 && report.deniedPermissionResponses[0].requestedPermission.name ==
                                    PermissionUtils.ACCESS_BACKGROUND_LOCATION
                                ) {
                                    isPermissionDialogNeeded = false
                                    getLocationUpdates()
                                }
                            }
                        }
                    }

                    override fun onOkayClicked(obj: Any?) {
                        isPermissionDialogNeeded = true
                    }

                    override fun onCancelClicked(obj: Any?) {
                        isPermissionDialogNeeded = true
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
            val intent: Intent = Intent(mContext, SelectLocationActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            if (!TextUtils.isEmpty(binding.edtLocation.text)) {
                intent.putExtra(Constants.TAG_LOCATION, binding.edtLocation.text.toString())
            }
            locationResult.launch(intent)
        }
    }

    private fun getLocationUpdates() {
        if (!checkGPS()) {
            turnGPSOn()
        } else {
            getLastLocation()
        }
    }

    fun onProfileImageClicked(view: View) {
        val intent: Intent = Intent(mContext, FullScreenImageActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
        intent.putExtra(Constants.TAG_FILE_PATH, GetSet.getUserImage())
        intent.putExtra(Constants.TAG_FROM, Constants.TAG_PROFILE)
        startActivity(intent)
    }

    fun onEditImageClicked(view: View) {

     /*   var permissionStr: String? = null
        if (Build.VERSION.SDK_INT>= Build.VERSION_CODES.TIRAMISU){
            permissionStr = PermissionUtils.STORAGE_PERMISSION13
        }
        else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            permissionStr = PermissionUtils.STORAGE_PERMISSION10
        } else permissionStr = PermissionUtils.STORAGE_PERMISSION


        Dexter.withContext(this)
            .withPermissions(permissionStr, PermissionUtils.CAMERA_PERMISSION)
            .withListener(object : MultiplePermissionsListener {
                override fun onPermissionsChecked(report: MultiplePermissionsReport?) {
                    if (report != null) {
                        if (report.areAllPermissionsGranted()) {
                            ImagePicker.pickImage(
                                this@EditProfileActivity,
                                getString(R.string.open_with),
                                PermissionUtils.IMAGE_REQ_CODE
                            )
                        } else if (report.isAnyPermissionPermanentlyDenied) {
                            AppUtils.showPermissionAlert(
                                this@EditProfileActivity,
                                getString(R.string.permission_rationale_title),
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
            .check()*/
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Log.d(TAG, "onUploadClicked1111111111111: ")

            storagePermissionLauncher.launch(arrayOf(PermissionUtils.STORAGE_PERMISSION13,android.Manifest.permission.CAMERA))
        }
        var permissionStr: String ?= null
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.TIRAMISU && Build.VERSION.SDK_INT>=Build.VERSION_CODES.Q) {
            permissionStr = PermissionUtils.STORAGE_PERMISSION10
        }else permissionStr = PermissionUtils.STORAGE_PERMISSION



        Dexter.withContext(this)
            .withPermissions(permissionStr)
            .withListener(object : MultiplePermissionsListener {
                override fun onPermissionsChecked(report: MultiplePermissionsReport?) {
                    if (report != null) {
                        if (report.areAllPermissionsGranted()) {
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
                                    .pickPhoto(this@EditProfileActivity, galleryLauncherResult)*/
                                pickImage();
                            }
                            else{
                                ImagePicker.pickImage(
                                    this@EditProfileActivity,
                                    getString(R.string.open_with),
                                    PermissionUtils.IMAGE_REQ_CODE
                                )
                            }
                        } else if (report.isAnyPermissionPermanentlyDenied) {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {}
                            else{
                                AppUtils.showPermissionAlert(
                                    this@EditProfileActivity,
                                    getString(R.string.permission_rationale_title),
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
    }

    private fun onLocationClicked() {
        checkLocation()
    }

    fun checkGPS(): Boolean {
        return locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
    }

    fun turnGPSOn() {
        if (mLocationRequest != null) {
            val builder = LocationSettingsRequest.Builder()
                .addLocationRequest(mLocationRequest!!)
            val client: SettingsClient = LocationServices.getSettingsClient(this)
            val task: Task<LocationSettingsResponse> = client.checkLocationSettings(builder.build())
            task.addOnSuccessListener { locationSettingsResponse ->
                // All location settings are satisfied. The client can initialize
                // location requests here.
                // ...
                Timber.tag(TAG).d("turnGPSOn: %s ", Gson().toJson(locationSettingsResponse))
                getLastLocation()
            }

            task.addOnFailureListener { exception ->
                if (exception is ResolvableApiException) {
                    // Location settings are not satisfied, but this can be fixed
                    // by showing the user a dialog.
                    try {
                        // Show the dialog by calling startResolutionForResult(),
                        // and check the result in onActivityResult().
                        exception.startResolutionForResult(
                            this@EditProfileActivity,
                            PermissionUtils.REQUEST_CHECK_SETTINGS_GPS
                        )
                    } catch (sendEx: IntentSender.SendIntentException) {
                        // Ignore the error.
                    }
                }
            }
        }
    }

    private fun createLocationRequest() {
        mLocationRequest = LocationRequest.create()?.apply {
            interval = LocationHelper.UPDATE_INTERVAL_IN_MILLISECONDS
            fastestInterval = LocationHelper.FASTEST_UPDATE_INTERVAL_IN_MILLISECONDS
            priority = LocationRequest.PRIORITY_HIGH_ACCURACY
        }
    }

    private fun getLastLocation() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (checkSelfPermission(PermissionUtils.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED && checkSelfPermission(
                    PermissionUtils.ACCESS_COARSE_LOCATION
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                // TODO: Consider calling
                //    Activity#requestPermissions
                // here to request the missing permissions, and then overriding
                //   public void onRequestPermissionsResult(int requestCode, String[] permissions,
                //                                          int[] grantResults)
                // to handle the case where the user grants the permission. See the documentation
                // for Activity#requestPermissions for more details.
                return
            }
        }
        // Returns a single current location fix on the device. Unlike getLastLocation() that
        // returns a cached location, this method could cause active location computation on the
        // device. A single fresh location will be returned if the device location can be
        // determined within reasonable time (tens of seconds), otherwise null will be returned.
        //
        // Both arguments are required.
        // PRIORITY type is self-explanatory. (Other options are PRIORITY_BALANCED_POWER_ACCURACY,
        // PRIORITY_LOW_POWER, and PRIORITY_NO_POWER.)
        // The second parameter, [CancellationToken] allows the activity to cancel the request
        // before completion.
        if (cancellationTokenSource != null) {
            val currentLocationTask: Task<Location> = fusedLocationClient.getCurrentLocation(
                PRIORITY_HIGH_ACCURACY,
                cancellationTokenSource!!.token
            )

            currentLocationTask.addOnCompleteListener { task: Task<Location> ->
                if (task.isSuccessful && task.result != null) {
                    val result: Location = task.result
                    lat = result.latitude
                    lng = result.longitude
                    LocationHelper.getAddressFromLatLng(
                        mContext,
                        lat,
                        lng,
                        object : GetAddressListener {
                            override fun onGetAddress(
                                mContext: Context,
                                location: String,
                                lat: Double,
                                lng: Double
                            ) {
                                binding.edtLocation.text =
                                    Editable.Factory.getInstance().newEditable(location)
                            }

                        },
                        LocaleManager.getLocale(mContext.resources)
                    )
                } else {
                    val exception = task.exception
                    Timber.tag(TAG).e("getCurrentLocation() result: %s", exception?.message)
                }

            }
        }
    }

    fun onMobileClicked() {
        AppUtils.hideSoftKeyBoard(this)
        // Choose authentication providers
        val providers = arrayListOf(
            AuthUI.IdpConfig.PhoneBuilder().build()
        )
        // Create and launch sign-in intent
        startActivityForResult(
            AuthUI.getInstance()
                .createSignInIntentBuilder()
                .setAvailableProviders(providers)
                .setTheme(R.style.OTPTheme)
                .build(),
            SignupActivity.MOBILE_SIGN_IN
        )
    }

    fun onPasswordClicked() {
        val intent = Intent(mContext, ChangePasswordActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
        startActivity(intent)
    }

    fun onSaveClicked() {
        when {
            TextUtils.isEmpty(binding.edtName.text) -> {
                binding.edtName.error = getString(R.string.enter_name)
            }
            binding.edtName.text.toString().length < 3 -> {
                binding.edtName.error = getString(R.string.name_minimum_characters)
            }
            TextUtils.isEmpty(binding.edtEmail.text) -> {
                binding.edtEmail.error = getString(R.string.enter_email)
            }
            !AppUtils.isValidEmail(binding.edtEmail.text.toString()) -> {
                binding.edtEmail.error = getString(R.string.enter_valid_email)
            }
            TextUtils.isEmpty(binding.edtMobile.text) -> {
                AppUtils.makeToast(getString(R.string.enter_mobile_number))
            }
            PrefUtils.getBoolean(Constants.TAG_PASSWORDLESS_LOGIN, false) -> {
                if (PrefUtils.getString(Constants.TAG_USER_TYPE, "") == Constants.TAG_TASKER) {
                    if (TextUtils.isEmpty(binding.edtLocation.text)) {
                        AppUtils.makeToast(getString(R.string.select_your_location))
                    } else {
                        saveProfile()
                    }
                } else {
                    saveProfile()
                }
            }
            TextUtils.isEmpty(binding.edtPassword.text) -> {
                binding.edtMobile.error = null
                binding.edtPassword.error = getString(R.string.enter_password)
            }
            binding.edtPassword.text.toString().length < Constants.MINIMUM_PASSWORD_LENGTH -> {
                binding.edtMobile.error = null
                binding.edtPassword.error = getString(R.string.password_minimum_characters)
            }
            else -> {
                if (PrefUtils.getString(Constants.TAG_USER_TYPE, "") == Constants.TAG_TASKER) {
                    if (TextUtils.isEmpty(binding.edtLocation.text)) {
                        AppUtils.makeToast(getString(R.string.select_your_location))
                    } else {
                        saveProfile()
                    }
                } else {
                    saveProfile()
                }
            }
        }
    }

    private fun saveProfile() {
        if (NetworkStatus.isConnected) {
            showLoading()
            val requestMap: HashMap<String, String> = HashMap()
            requestMap[Constants.TAG_USER_ID] = GetSet.getUserId().toString()
            requestMap[Constants.TAG_NAME] = binding.edtName.text.toString()
            requestMap[Constants.TAG_MOBILE] =
                AppUtils.getApiPhoneNumber(binding.edtMobile.text.toString())
            
            if (com.app.lexone.api.AdminData.LIVE_TRACKING) {
                if (!TextUtils.isEmpty(binding.edtLocation.text)) {
                    requestMap[Constants.TAG_LOCATION] = binding.edtLocation.text.toString()
                }
                requestMap[Constants.TAG_LAT] = lat.toString()
                requestMap[Constants.TAG_LON] = lng.toString()
            }

            if (!TextUtils.isEmpty(binding.edtBio.text)) {
                requestMap[Constants.TAG_ABOUT] = binding.edtBio.text.toString()
            }
            Timber.tag(TAG).d("saveProfile: %s", Gson().toJson(requestMap))
            
            val call: Call<ProfileResponse> = when (PrefUtils.getString(Constants.TAG_USER_TYPE, "")) {
                Constants.TAG_USER -> apiInterface.userProfile(requestMap)
                Constants.TAG_DESPACHO -> ApiClient.createWebService(WebApiInterface::class.java).updateDespachoProfile(requestMap)
                else -> apiInterface.getTaskerProfile(requestMap)
            }

            call.enqueue(object : Callback<ProfileResponse> {
                override fun onResponse(
                    call: Call<ProfileResponse>,
                    response: Response<ProfileResponse>
                ) {
                    if (response.isSuccessful) {
                        hideLoading()
                        val profileResponse: ProfileResponse? = response.body()
                        if (profileResponse?.statusCode == ApiConstants.OK) {
                            PrefUtils.save(Constants.TAG_USER_ID, profileResponse.userId)
                            PrefUtils.save(Constants.TAG_NAME, profileResponse.name)
                            PrefUtils.save(Constants.TAG_EMAIL, profileResponse.email)
                            PrefUtils.save(
                                Constants.TAG_MOBILE,
                                if (profileResponse.mobile != null) profileResponse.mobile.toString() else ""
                            )
                            PrefUtils.save(
                                Constants.TAG_USER_IMAGE,
                                if (profileResponse.userImage != null) profileResponse.userImage.toString() else ""
                            )
                            PrefUtils.save(Constants.TAG_IS_LOGGED_IN, true)
                            PrefUtils.save(Constants.TAG_RATING, profileResponse.rating)
                            if (profileResponse.passwordlessLogin != null) {
                                PrefUtils.save(
                                    Constants.TAG_PASSWORDLESS_LOGIN,
                                    profileResponse.passwordlessLogin
                                )
                                GetSet.setPasswordlessLogin(
                                    PrefUtils.getBoolean(
                                        Constants.TAG_PASSWORDLESS_LOGIN,
                                        false
                                    )
                                )
                            } else {
                                PrefUtils.save(Constants.TAG_PASSWORDLESS_LOGIN, false)
                                GetSet.setPasswordlessLogin(false)
                            }
                            if (PrefUtils.getString(Constants.TAG_USER_TYPE, "")
                                    .equals(Constants.TAG_TASKER)
                            ) {
                                PrefUtils.save(Constants.TAG_LOCATION, profileResponse.location)
                                if (com.app.lexone.api.AdminData.LIVE_TRACKING) {
                                    profileResponse.lat?.toDouble()?.let { GetSet.setLat(it) }
                                    profileResponse.lng?.toDouble()?.let { GetSet.setLng(it) }
                                }
                                PrefUtils.save(
                                    Constants.TAG_ABOUT,
                                    if (profileResponse.about != null) profileResponse.about else ""
                                )
                                PrefUtils.save(
                                    Constants.TAG_STRIPE_PUBLIC_KEY,
                                    profileResponse.stripePublicKey
                                )
                                PrefUtils.save(
                                    Constants.TAG_STRIPE_PRIVATE_KEY,
                                    profileResponse.stripePrivateKey
                                )
                                PrefUtils.save(
                                    Constants.TAG_PROFILE_VERIFIED,
                                    profileResponse.profileVerified
                                )
                                GetSet.setProfileVerified(
                                    PrefUtils.getBoolean(Constants.TAG_PROFILE_VERIFIED, false)
                                )
                                PrefUtils.save(
                                    Constants.TAG_PAYMENT_VERIFIED,
                                    profileResponse.paymentVerified
                                )
                                GetSet.setPaymentVerified(
                                    PrefUtils.getBoolean(Constants.TAG_PAYMENT_VERIFIED, false)
                                )
                                PrefUtils.save(
                                    Constants.TAG_WORK_MODE,
                                    profileResponse.workMode
                                )
                                GetSet.setWorkMode(
                                    PrefUtils.getBoolean(Constants.TAG_WORK_MODE, false)
                                )
                                GetSet.setLocation(
                                    PrefUtils.getString(Constants.TAG_LOCATION, "").toString()
                                )
                                GetSet.setAbout(
                                    PrefUtils.getString(Constants.TAG_ABOUT, "").toString()
                                )
                                GetSet.setStripePublicKey(
                                    PrefUtils.getString(Constants.TAG_STRIPE_PUBLIC_KEY, "")
                                        .toString()
                                )
                                GetSet.setStripePrivateKey(
                                    PrefUtils.getString(Constants.TAG_STRIPE_PRIVATE_KEY, "")
                                        .toString()
                                )
                                PrefUtils.save(
                                    Constants.TAG_STRIPE_URL,
                                    profileResponse.stripeUrl.toString()
                                )
                                GetSet.setStripeUrl(profileResponse.stripeUrl.toString())
                            }

                            GetSet.setUserId(
                                PrefUtils.getString(Constants.TAG_USER_ID, "").toString()
                            )
                            GetSet.setName(PrefUtils.getString(Constants.TAG_NAME, "").toString())
                            GetSet.setEmail(PrefUtils.getString(Constants.TAG_EMAIL, "").toString())
                            GetSet.setMobile(
                                PrefUtils.getString(Constants.TAG_MOBILE, "").toString()
                            )
                            GetSet.setUserImage(
                                PrefUtils.getString(Constants.TAG_USER_IMAGE, "").toString()
                            )
                            GetSet.setRating(PrefUtils.getFloat(Constants.TAG_RATING, 0F))
                            GetSet.setLoggedIn(
                                PrefUtils.getBoolean(
                                    Constants.TAG_IS_LOGGED_IN,
                                    false
                                )
                            )
                            setProfile()
                            AppUtils.makeToast(mContext.getString(R.string.profile_updated_successfully))
//                            AppUtils.makeToast(profileResponse.message)
                            finish()
                        } else if (profileResponse?.statusCode == ApiConstants.UNAUTHORIZED) {
                            AppUtils.makeToast(profileResponse.message)
                            GetSet.logout(this@EditProfileActivity)
                        } else if (profileResponse?.statusCode == ApiConstants.INVALID_REQUEST) {
                            AppUtils.makeToast(profileResponse.message)
                        } else {
                            AppUtils.makeToast(getString(R.string.something_went_wrong))
                        }
                    }
                }

                override fun onFailure(call: Call<ProfileResponse>, t: Throwable) {
                    call.cancel()
                    t.printStackTrace()
                    hideLoading()
                }

            })
        } else {
            AppUtils.showNoInternetSnack(this@EditProfileActivity, binding.parentLay, false)
        }
    }

    private fun uploadImage(file: File) {
        if (NetworkStatus.isConnected) {
            showLoading()
            val extensionType =
                MimeTypeMap.getFileExtensionFromUrl(file.absolutePath)
            val mimeType = MimeTypeMap.getSingleton()
                .getMimeTypeFromExtension(extensionType)
            // create RequestBody instance from file
            val requestBody: RequestBody = com.app.lexone.api.ApiClient.createUploadRequestBody(
                file, if (mimeType != null) mimeType else "image/jpeg"
            )
            val filePart: MultipartBody.Part =
                MultipartBody.Part.createFormData(
                    Constants.TAG_IMAGE,
                    FileUriUtils.getFileName(file.absolutePath),
                    requestBody
                )
            val userId: RequestBody = com.app.lexone.api.ApiClient.toPlainTextBody(GetSet.getUserId())
            Log.d(TAG, "uploadImage: "+filePart+" "+userId)
            val call: Call<HashMap<String, String>> =
                if (PrefUtils.getString(Constants.TAG_USER_TYPE, "")
                        .equals(Constants.TAG_USER)
                ) {
                    uploadInterface.uploadUserProfile(filePart, userId)
                } else {
                    uploadInterface.uploadTaskerProfile(filePart, userId)
                }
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
                            PrefUtils.save(
                                Constants.TAG_USER_IMAGE,
                                uploadResponse[Constants.TAG_IMAGE].toString()
                            )
                            GetSet.setUserImage(
                                PrefUtils.getString(Constants.TAG_USER_IMAGE, "").toString()
                            )
                            AppUtils.makeToast(mContext.getString(R.string.profile_image_updated_successfully))
                        } else {
                            setProfileImage()
                        }
                    } else {
                        setProfileImage()
                    }
                    hideLoading()
                }

                override fun onFailure(call: Call<HashMap<String, String>>, t: Throwable) {
                    call.cancel()
                    t.printStackTrace()
                    hideLoading()
                    setProfileImage()
                }

            })
        } else {
            AppUtils.showNoInternetSnack(this@EditProfileActivity, binding.parentLay, false)
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        Log.d(TAG, "onActivityResult:  "+requestCode+"   "+resultCode+"   "+data)
        if (requestCode == SignupActivity.MOBILE_SIGN_IN) {
            val response = IdpResponse.fromResultIntent(data)
            if (resultCode == Activity.RESULT_OK) {
                // Successfully signed in
                val user = FirebaseAuth.getInstance().currentUser
                binding.edtMobile.error = null
                binding.edtMobile.text =
                    Editable.Factory.getInstance()
                        .newEditable(AppUtils.getFormattedPhoneNumber(user?.phoneNumber.toString()))
                AuthUI.getInstance()
                    .signOut(this)
                    .addOnCompleteListener {}
            }
        }else if(requestCode == 100){
            if (resultCode == Activity.RESULT_OK) {
                val isCamera = (data == null
                        || data.data == null)
                fileName =
                    (getString(R.string.app_name) + System.currentTimeMillis()).toString() + ".jpg"
                var tempFile: File
                var compressedFile: File
                var bitmap: Bitmap
                Log.d(TAG, "onActivityResult111: "+mCurrentPhotoUri)
                val intent: Intent =
                    Intent(mContext, ImageCropActivity::class.java)
                intent.data = mCurrentPhotoUri
                Log.d(TAG, "onActivityResult: "+data)
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                startActivityForResult(
                    intent,
                    CropImage.CROP_IMAGE_ACTIVITY_REQUEST_CODE
                )


            }
        } else if (requestCode == PermissionUtils.IMAGE_REQ_CODE) {
            if (resultCode == Activity.RESULT_OK) {
                val imagePath: String? =
                    ImagePicker.getImagePathFromResult(this, requestCode, resultCode, data)
                if (imagePath != null) {
                    val file = File(imagePath)
                    // start cropping activity for pre-acquired image saved on the device
                    val fileURI: Uri = FileProvider.getUriForFile(
                        mContext, getString(R.string.file_provider),
                        file
                    )
                    val intent: Intent =
                        Intent(mContext, ImageCropActivity::class.java)
                    intent.data = fileURI
                    Log.d(TAG, "onActivityResult: "+data)
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                    startActivityForResult(
                        intent,
                        CropImage.CROP_IMAGE_ACTIVITY_REQUEST_CODE
                    )
                }
            }
        } else if (requestCode == CropImage.CROP_IMAGE_ACTIVITY_REQUEST_CODE) {
            if (resultCode == RESULT_OK) {
                if (data != null) {
                    val resultUri = data.data
                    if (resultUri != null) {
                        // e.g calling from activity lifecycle scope
                        GlobalScope.launch {
                            val compressedImageFile = Compressor.compress(
                                mContext,
                                File(FileUriUtils.getRealPath(mContext, resultUri).toString())
                            )
                            runOnUiThread(Runnable {
                                Glide.with(mContext)
                                    .load(compressedImageFile.absolutePath)
                                    .error(AppUtils.getProfilePlaceHolder())
                                    .placeholder(AppUtils.getProfilePlaceHolder())
                                    .into(binding.profileImage)
                                if (compressedImageFile != null) {
                                    Log.d(TAG, "onActivityResult: "+compressedImageFile.length())
                                    uploadImage(compressedImageFile)
                                    Log.d(TAG, "image: "+compressedImageFile.absolutePath)
                                }
                            })

                        }
                        /*lifecycleScope.launch {
                            val compressedImageFile = Compressor.compress(
                                mContext,
                                File(FileUriUtils.getRealPath(mContext, resultUri).toString())
                            )
                            Glide.with(mContext)
                                .load(compressedImageFile.absolutePath)
                                .error(AppUtils.getProfilePlaceHolder())
                                .placeholder(AppUtils.getProfilePlaceHolder())
                                .into(binding.profileImage)
                            if (compressedImageFile != null) {
                                uploadImage(compressedImageFile)
                            }
                        }*/
                        /*
                        val filePath = FileUriUtils.getRealPath(mContext, resultUri)
                        val originalFile = File(filePath)
                        Timber.tag(TAG).d("resultUri:%s", originalFile.absolutePath)
                        // Get length of file in bytes
                        var fileSizeInBytes = originalFile.length()
                        // Convert the bytes to Kilobytes (1 KB = 1024 Bytes)
                        var fileSizeInKB = fileSizeInBytes / 1024
                        // Convert the KB to MegaBytes (1 MB = 1024 KBytes)
                        var fileSizeInMB = fileSizeInKB / 1024
                        Timber.tag(TAG).d("originalSize: %s KB", fileSizeInKB.toString())
                        Timber.tag(TAG).d("originalSize: %s MB", fileSizeInMB.toString())
                        if (fileSizeInKB.toFloat() > (1024 * 2)) {
                            val result: Deferred<File?> = GlobalScope.async {
                                ImageUtils.compressImage(
                                    mContext,
                                    filePath.toString(),
                                    StorageUtils.TAG_CACHE
                                )
                            }
                            GlobalScope.launch(Dispatchers.Main) {
                                val compressedFile = result.await()
                                // Get length of file in bytes
                                fileSizeInBytes = compressedFile!!.length()
                                // Convert the bytes to Kilobytes (1 KB = 1024 Bytes)
                                fileSizeInKB = fileSizeInBytes / 1024
                                // Convert the KB to MegaBytes (1 MB = 1024 KBytes)
                                fileSizeInMB = fileSizeInKB / 1024
                                Timber.tag(TAG).d("compressedSize: %s KB", fileSizeInKB.toString())
                                Timber.tag(TAG).d("compressedSize: %s MB", fileSizeInMB.toString())
                                if (compressedFile != null) {
                                    Glide.with(mContext)
                                        .load(compressedFile.absolutePath)
                                        .error(AppUtils.getProfilePlaceHolder())
                                        .placeholder(AppUtils.getProfilePlaceHolder())
                                        .into(binding.profileImage)
                                    uploadImage(compressedFile)
                                }
                            }
                        } else {
                            Glide.with(mContext)
                                .load(originalFile.absolutePath)
                                .error(AppUtils.getProfilePlaceHolder())
                                .placeholder(AppUtils.getProfilePlaceHolder())
                                .into(binding.profileImage)
                            if (originalFile != null) {
                                uploadImage(originalFile)
                            }
                        }
                    */
                    }
                }
            } else {
                setProfileImage()
            }
        } else if (requestCode == PermissionUtils.REQUEST_CHECK_SETTINGS_GPS) {
            checkLocation()
        }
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
                    .pickPhoto(this@EditProfileActivity, galleryLauncherResult)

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