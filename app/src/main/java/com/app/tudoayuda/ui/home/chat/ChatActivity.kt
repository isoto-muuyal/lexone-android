package com.app.tudoayuda.ui.home.chat

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.icu.text.SimpleDateFormat
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.provider.MediaStore
import android.provider.Settings
import android.text.Editable
import android.text.InputFilter
import android.text.TextUtils
import android.text.TextWatcher
import android.util.DisplayMetrics
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.MimeTypeMap
import android.widget.PopupWindow
import android.widget.Toast
import androidx.activity.result.ActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
/*import androidx.lifecycle.lifecycleScope*/
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.transition.TransitionManager
import com.app.tudoayuda.BuildConfig
import com.bumptech.glide.Glide
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.gson.Gson
import com.app.tudoayuda.R
import com.app.tudoayuda.api.ApiConstants
import com.app.tudoayuda.api.ApiInterface
import com.app.tudoayuda.app.BaseActivity
import com.app.tudoayuda.databinding.*
import com.app.tudoayuda.eventbus.AdminMessageEvent
import com.app.tudoayuda.external.imageutils.ImagePicker
import com.app.tudoayuda.external.imageutils.compressor.Compressor
import com.app.tudoayuda.helper.*
import com.app.tudoayuda.helper.callback.OnClicked
import com.app.tudoayuda.helper.callback.OnItemClicked
import com.app.tudoayuda.helper.connectivity.NetworkStatus
import com.app.tudoayuda.livedata.IDemandViewModel
import com.app.tudoayuda.model.BookingStatus
import com.app.tudoayuda.model.ChatInfoResponse
import com.app.tudoayuda.model.MessageResponse
import com.app.tudoayuda.model.MessageType
import com.app.tudoayuda.ui.DialogLoadingProgress
import com.app.tudoayuda.ui.booking.BookingDetailsActivity
import com.app.tudoayuda.ui.booking.TaskerBookingDetailsActivity
import com.app.tudoayuda.ui.help.ContactUsActivity
import com.app.tudoayuda.ui.home.HomeActivity
import com.app.tudoayuda.ui.home.profile.LanguageActivity
import com.app.tudoayuda.ui.home.profile.tasker.PortfolioActivity
import com.app.tudoayuda.ui.home.profile.tasker.VerificationActivity
import com.app.tudoayuda.ui.home.profile.tasker.VerificationActivity.Companion
import com.app.tudoayuda.ui.location.MapsActivity
import com.app.tudoayuda.ui.menu.PopupMenuAdapter
import com.app.tudoayuda.utils.*
import com.app.tudoayuda.utils.FileUriUtils
import com.karumi.dexter.Dexter
import com.karumi.dexter.MultiplePermissionsReport
import com.karumi.dexter.PermissionToken
import com.karumi.dexter.listener.PermissionRequest
import com.karumi.dexter.listener.multi.MultiplePermissionsListener
import droidninja.filepicker.FilePickerBuilder
import droidninja.filepicker.FilePickerConst
import kotlinx.coroutines.*
import okhttp3.MultipartBody
import okhttp3.RequestBody
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import org.greenrobot.eventbus.ThreadMode
import org.json.JSONException
import org.json.JSONObject
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import timber.log.Timber
import java.io.File
import java.io.IOException
import java.lang.Runnable
import java.util.Date
import java.util.Locale
import kotlin.collections.ArrayList
import kotlin.collections.HashMap


class ChatActivity : BaseActivity(), SocketIO.ChatActivityListener, OnItemClicked/*,
    SmartReplyAdapter.ClickListener, GiphyDialogFragment.GifSelectionListener*/ {
    companion object {
        val TAG = ChatActivity::class.java.simpleName
    }

    private lateinit var binding: ActivityChatBinding
    private lateinit var mContext: Context
    lateinit var apiInterface: ApiInterface
    lateinit var uploadInterface: ApiInterface
    var from: String? = null
    var categoryType: String? = null
    private var chatInfo: ChatInfoResponse? = null
    private var bookingDetails: JSONObject = JSONObject()
    private lateinit var viewModel: IDemandViewModel
    var chatId: String? = null
    private var bookingId: String? = null
    var receiverId: String? = null
    private var receiverName: String? = null
    private var receiverImage: String? = null
    private var chatAdapter: ChatAdapter? = null
    private var chatList: MutableList<MessageResponse.Messages?> = ArrayList()
    var currentPage: Int = 0
    private var isLoadedAllItems: Boolean = false
    var limit: Int = 20
    private var blockStatus: Boolean = false
    private var chatActive: Boolean = true
    private var blockedBy: String? = null
    private var bookingType: String? = null
    private var deletestatus:Boolean=false
    private lateinit var dialogLoading: DialogLoadingProgress
    private var popupWindow: PopupWindow? = null
    private var onlineCheckDelay = 5000L
    var handler = Handler()
    private lateinit var bottomPickerDialog: BottomSheetDialog
    private lateinit var galleryLauncherResult: ActivityResultLauncher<Intent>
    private lateinit var storagePermissionLauncher: ActivityResultLauncher<Array<String>>
    /**
     * Ad-On variables
     */
    /*
    private var smartReplyAdapter: SmartReplyAdapter? = null
    var giphyDialogFragment: GiphyDialogFragment? = null
    var settings: GPHSettings = GPHSettings()
    private val smartReply = SmartReply.getClient()
    */
    var mediaRecorder: MediaRecorder? = null
    var recordVoicePath: String? = null
    var audioVisibility: Boolean = false

    private var mCurrentPhotoUri: Uri? = null
    private  val REQUEST_CODE_PICK_IMAGE: Int = 100
    var fileName: String? = null
//    private var imageStorage: ImageStorage? = null

    private var cameraResultLauncher: ActivityResultLauncher<Array<String>>? = null

    private var onlineRunnable: Runnable = object : Runnable {
        override fun run() {
            if (NetworkStatus.isConnected) {
                try {
                    val jsonObject = JSONObject()
                    jsonObject.put(Constants.TAG_TYPE, SocketIO.ONLINE_STATUS)
                    jsonObject.put(Constants.TAG_USER_ID, GetSet.getUserId())
                    jsonObject.put(Constants.TAG_RECEIVER_ID, receiverId)
                    SocketIO.getInstance(this@ChatActivity)?.sendSocket(jsonObject)
                } catch (e: JSONException) {
                    e.printStackTrace()
                }
            }
            handler.postDelayed(this, onlineCheckDelay)
        }
    }
    private val locationResult =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result: ActivityResult ->
            if (result.resultCode == Activity.RESULT_OK) {
                val data = result.data
                if (data != null) {
                    binding.rvSmartReply.visibility = View.GONE
                    val lat = data.getDoubleExtra(Constants.TAG_LAT, 0.0)
                    val lng = data.getDoubleExtra(Constants.TAG_LON, 0.0)
//                    val jsonObject = getLocationMessageObject(lat, lng)
                    val jsonObject = getMessageObject(
                        MessageType.TAG_LOCATION, getString(R.string.location), "", "",
                        lat.toString(), lng.toString(), "", null
                    )
                    SocketIO.getInstance(this)?.sendSocket(jsonObject)
                    insertNewMessage(jsonObject)
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
//        Giphy.configure(this, Constants.GIPHY_API_KEY, true)
        binding = ActivityChatBinding.inflate(layoutInflater)
        setContentView(binding.root)
        initValues()
        initView()
        initResultLauncher()
        initPermissionLauncher()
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
                        handleImageSelection(selectedImageUri)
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
                dismissBottomPickerDialog()
//                openBottomPickerDialog()
                Log.d(TAG, "onCreate11111111111111111: ")
            /*    FilePickerBuilder.instance
                    .setMaxCount(1)
                    .enableVideoPicker(false)
                    .enableImagePicker(true)
                    .enableCameraSupport(true)
                    .enableSelectAll(false)
                    .showGifs(false)
                    .showFolderView(false)
                    .withOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED)
                    .pickPhoto(this@ChatActivity, galleryLauncherResult)*/
                pickImage()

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
    private fun handleImageSelection(uri: Uri) {
        val imagePath: String? = AppUtils.getImagePathFromUri(this, uri)
        if (imagePath != null) {
            GlobalScope.launch {
                val compressedImageFile = Compressor.compress(this@ChatActivity, File(imagePath))
                if (compressedImageFile != null) {
                    uploadImage(compressedImageFile)
                }
            }
        } else {
            Toast.makeText(applicationContext, getString(R.string.something_went_wrong), Toast.LENGTH_SHORT).show()
        }
    }
    private fun initValues() {
        mContext = this
        apiInterface = com.app.tudoayuda.api.ApiClient.createService(ApiInterface::class.java)
        uploadInterface = com.app.tudoayuda.api.ApiClient.createUploadService(ApiInterface::class.java)
        viewModel = ViewModelProvider(this).get(IDemandViewModel::class.java)
        dialogLoading = DialogLoadingProgress()
        from = intent.getStringExtra(Constants.TAG_FROM)
        if (from.equals(Constants.TAG_ADMIN)) {
            setAdapter("admin")
            setAdminUI()
            getAdminMessages(currentPage)
        } else {
            categoryType = intent.getStringExtra(Constants.TAG_TYPE)
            chatId = intent.getStringExtra(Constants.TAG_CHAT_ID)
            bookingId = intent.getStringExtra(Constants.TAG_BOOKING_ID)
            receiverId = intent.getStringExtra(Constants.TAG_RECEIVER_ID)
            receiverName = intent.getStringExtra(Constants.TAG_RECEIVER_NAME)
            receiverImage = intent.getStringExtra(Constants.TAG_RECEIVER_IMAGE)
            blockStatus = intent.getBooleanExtra(Constants.TAG_BLOCKED, false)
            blockedBy = intent.getStringExtra(Constants.TAG_BLOCKED_BY)
            SocketIO.getInstance(this)?.joinChat(chatId.toString())
            setAdapter("user")
//            setSmartReplyAdapter()
            getChatInfo()
            SocketIO.getInstance(this)?.setChatActivityListener(this)
        }
    }

    private fun initBottomSheet() {
        val dialogBinding = BottomDialogFilePickerBinding.inflate(layoutInflater)
        bottomPickerDialog = BottomSheetDialog(this, R.style.BottomSheetDialog)
        bottomPickerDialog.setContentView(dialogBinding.root)
        dialogBinding.locationLay.visibility = View.VISIBLE
        dialogBinding.galleryLay.visibility = View.VISIBLE
        dialogBinding.pdfLay.visibility = View.GONE
        if (Constants.GIF_ENABLED) {
            dialogBinding.gifLay.visibility = View.VISIBLE
        } else {
            dialogBinding.gifLay.visibility = View.GONE
        }

        dialogBinding.galleryLay.setOnClickListener(View.OnClickListener {

          /*  var permissionStr: String? = null
            if (Build.VERSION.SDK_INT>=Build.VERSION_CODES.TIRAMISU){
                permissionStr = PermissionUtils.STORAGE_PERMISSION13
            }
            else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                permissionStr = PermissionUtils.STORAGE_PERMISSION10
            } else permissionStr = PermissionUtils.STORAGE_PERMISSION

            Dexter.withContext(this)
                .withPermissions(
                    permissionStr,
                    PermissionUtils.CAMERA_PERMISSION
                )
                .withListener(object : MultiplePermissionsListener {
                    override fun onPermissionsChecked(report: MultiplePermissionsReport?) {
                        if (report != null) {
                            if (report.areAllPermissionsGranted()) {
                                dismissBottomPickerDialog()
                                ImagePicker.pickImage(
                                    this@ChatActivity,
                                    getString(R.string.open_with),
                                    PermissionUtils.IMAGE_REQ_CODE
                                )
                            } else if (report.isAnyPermissionPermanentlyDenied) {
                                AppUtils.showPermissionAlert(
                                    this@ChatActivity,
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
                                dismissBottomPickerDialog()
                                if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                 /*   FilePickerBuilder.instance
                                        .setMaxCount(1)
                                        .enableVideoPicker(false)
                                        .enableImagePicker(true)
                                        .enableCameraSupport(true)
                                        .enableSelectAll(false)
                                        .showGifs(false)
                                        .showFolderView(false)
                                        .withOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED)
                                        .pickPhoto(this@ChatActivity, galleryLauncherResult)*/
                                    pickImage()
                                }
                                else{
                                    ImagePicker.pickImage(
                                        this@ChatActivity,
                                        getString(R.string.open_with),
                                        PermissionUtils.IMAGE_REQ_CODE
                                    )}
                            } else if (report.isAnyPermissionPermanentlyDenied) {
                                if(Build.VERSION.SDK_INT>=Build.VERSION_CODES.TIRAMISU){

                                }
                                else{
                                    AppUtils.showPermissionAlert(
                                        this@ChatActivity,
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
        })

        dialogBinding.locationLay.setOnClickListener(View.OnClickListener {
            val intent = Intent(mContext, MapsActivity::class.java)
            intent.putExtra(Constants.TAG_FROM, Constants.TAG_CHAT)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            locationResult.launch(intent)
            dismissBottomPickerDialog()
        })

        dialogBinding.gifLay.setOnClickListener(View.OnClickListener {
            /*giphyDialogFragment = GiphyDialogFragment.Companion.newInstance(settings);
            giphyDialogFragment?.show(supportFragmentManager, TAG);
            giphyDialogFragment?.gifSelectionListener = this@ChatActivity
            dismissBottomPickerDialog()
            */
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

    private fun getBookingStatus() {
        val jsonObject = JSONObject()
        jsonObject.put(Constants.TAG_TYPE, SocketIO.BOOKING_STATUS)
        jsonObject.put(Constants.TAG_USER_ID, GetSet.getUserId())
        jsonObject.put(Constants.TAG_BOOKING_ID, bookingId)
        SocketIO.getInstance(this)?.sendSocket(jsonObject)
    }

    private fun initView() {
        if (LocaleManager.isRTL()) {
            binding.toolBar.btnBack.rotation = 180F
        } else {
            binding.toolBar.btnBack.rotation = 0F
        }
        binding.toolBar.btnBack.setOnClickListener(View.OnClickListener {
            onBackPressed()
        })
        binding.toolBar.btnMenu.setOnClickListener(View.OnClickListener {
            if ((!blockStatus || (blockedBy.equals(GetSet.getUserId())))) {
                popupWindow = getPopUpWindow()
                popupWindow?.isOutsideTouchable = true
                popupWindow?.isFocusable = true
                popupWindow?.setBackgroundDrawable(
                    ContextCompat.getDrawable(
                        this,
                        R.drawable.rounded_solid_10dp
                    )
                )
//                popupWindow?.setBackgroundDrawable(ColorDrawable(Color.WHITE))
                // Set an elevation for the popup window
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                    popupWindow?.elevation = 10.0F
                }
                popupWindow?.showAsDropDown(binding.toolBar.btnMenu)
            }
        })
        initBottomSheet()
        if (Constants.VOICE_RECORD_ENABLED) {
            binding.btnSend.visibility = View.GONE
//            binding.btnRecord.visibility = View.VISIBLE
        } else {
            binding.btnSend.visibility = View.VISIBLE
//            binding.btnRecord.visibility = View.GONE
        }
        binding.edtMessage.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {

            }

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                if (Constants.VOICE_RECORD_ENABLED) {
                    if (s != null) {
                        if (s.isNotEmpty()) {
                            binding.btnSend.visibility = View.VISIBLE
//                            binding.btnRecord.visibility = View.GONE
                        } else {
                            binding.btnSend.visibility = View.GONE
//                            binding.btnRecord.visibility = View.VISIBLE
                        }
                    } else {
                        binding.btnSend.visibility = View.GONE
//                        binding.btnRecord.visibility = View.VISIBLE
                    }
                }
            }

            override fun afterTextChanged(s: Editable?) {

            }

        })
        setTranslationLanguages()
        initVoiceRecorder()
        binding.progressBar.visibility = View.VISIBLE
        if (from != null && from.equals(Constants.TAG_ADMIN)) {
            binding.toolBar.btnMenu.visibility = View.INVISIBLE
            binding.toolBar.btnLanguage.visibility = View.INVISIBLE

            binding.chatLay.visibility = View.GONE
            resetReadStatus()
        } else {
            setOtherProfile()
            checkOnlineStatus()
            resetReadStatus()
        }
    }

    private fun setOtherProfile() {
        if (receiverName != null) {
            binding.toolBar.txtName.text = receiverName
            Glide.with(mContext.applicationContext)
                .load(receiverImage)
                .error(AppUtils.getProfilePlaceHolder())
                .into(binding.toolBar.receiverImage)
        }
    }

    private fun setAdminUI() {
        binding.toolBar.txtName.text = getString(R.string.admin_team)
        binding.toolBar.txtOnline.visibility = View.GONE
        binding.nullLay.txtNull.text = getString(R.string.no_messages_found)
        binding.btnContactUs.visibility = View.VISIBLE


        Glide.with(mContext.applicationContext)
            .load(R.drawable.ic_launcher1)
            .error(R.drawable.ic_launcher1)
            .into(binding.toolBar.receiverImage)
    }



    private fun setAdapter(type:String) {
        chatAdapter = ChatAdapter(this, chatList, this, binding.rvMessages,type)
        chatAdapter?.setBookingDetails(bookingDetails)
        val layoutManager = LinearLayoutManager(this, RecyclerView.VERTICAL, true)
        layoutManager.reverseLayout = true
        layoutManager.stackFromEnd = true
        binding.rvMessages.layoutManager = layoutManager
        binding.rvMessages.adapter = chatAdapter
        chatAdapter?.notifyDataSetChanged()

        binding.rvMessages.addOnScrollListener(object : EndlessRecyclerViewScrollListener(
            layoutManager,
            EndlessRecyclerViewScrollListener.LoadOnScrollDirection.BOTTOM
        ) {
            override fun onLoadMore(page: Int, totalItemsCount: Int) {
                if (!isLoadedAllItems) {
                    currentPage = page
                    if (from.equals(Constants.TAG_ADMIN)) {
                        getAdminMessages(currentPage)
                    } else {
                        getMessages(currentPage)
                    }
                }
            }

        })
    }

    private fun getMessages(currentPage: Int) {
        if (NetworkStatus.isConnected) {
            if (currentPage == 0) {
                binding.progressBar.visibility = View.VISIBLE
            }
            
            viewModel.getMessagesRepo(
                PrefUtils.getString(Constants.TAG_USER_TYPE, "").toString(),
                if (from?.toString().equals(Constants.TAG_ADMIN)) "" else chatId.toString(),
                currentPage * limit,
                limit
            ).observe(this, Observer { response ->
                binding.progressBar.visibility = View.GONE
                if (response != null) {
                    when (response.statusCode) {
                        ApiConstants.OK -> {
                            if (currentPage == 0) {
                                chatList.addAll(response.messages)
                                binding.rvMessages.post(Runnable {
                                    chatAdapter?.notifyDataSetChanged()
                                    binding.rvMessages.scrollToPosition(0)
                                })
                                setSmartReplyUI()
                            } else {
                                val prevSize = chatList.size + 1
                                chatList.addAll(response.messages)
                                binding.rvMessages.post(Runnable {
                                    chatAdapter?.notifyItemRangeInserted(
                                        prevSize, chatList.size
                                    )
                                })
                            }
                            setChatStatus()
                        }
                        ApiConstants.UNAUTHORIZED -> {
                            AppUtils.makeToast(response.message)
                            GetSet.logout(this)
                        }
                        ApiConstants.CHAT_STATUS-> {
                            deletestatus=true
                        }
                        ApiConstants.INVALID_REQUEST -> {
                            isLoadedAllItems = true
                            if (currentPage == 0)
                                setChatStatus()
//                                AppUtils.makeToast(response.message)
                        }
                        else -> {
                            isLoadedAllItems = true
                            AppUtils.makeToast(getString(R.string.something_went_wrong))
                        }
                    }
                } else {
                    AppUtils.makeToast(getString(R.string.something_went_wrong))
                }
            })
        } else {
            onNetworkStateChanged(false)
        }
    }

    private fun getAdminMessages(currentPage: Int) {
        if (NetworkStatus.isConnected) {
            if (currentPage == 0) {
                binding.progressBar.visibility = View.VISIBLE

            }
            viewModel.getAdminMessagesRepo(
                PrefUtils.getString(Constants.TAG_USER_TYPE, "").toString(),
                GetSet.getUserId(), currentPage * limit, limit
            ).observe(this, Observer { response ->
                binding.progressBar.visibility = View.GONE
                binding.toolBar.btnLanguage.visibility = View.GONE
                if (response != null) {
                    when (response.statusCode) {
                        ApiConstants.OK -> {
                            try {
                                if (currentPage == 0) {
                                    chatList.addAll(response.messages)
                                    binding.rvMessages.post(Runnable {
                                        chatAdapter?.notifyDataSetChanged()
                                        binding.rvMessages.scrollToPosition(0)
                                    })
                                } else {
                                    val prevSize = chatList.size + 1
                                    chatList.addAll(response.messages)
                                    binding.rvMessages.post(Runnable {
                                        chatAdapter?.notifyItemRangeInserted(
                                            prevSize, chatList.size
                                        )
                                    })
                                }
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }
                        }
                        ApiConstants.UNAUTHORIZED -> {
                            AppUtils.makeToast(response.message)
                            GetSet.logout(this)
                        }
                        ApiConstants.INVALID_REQUEST -> {
                            isLoadedAllItems = true
                        }
                        else -> {
                            isLoadedAllItems = true
                            AppUtils.makeToast(getString(R.string.something_went_wrong))
                        }
                    }
                } else {
                    AppUtils.makeToast(getString(R.string.something_went_wrong))
                }
                setNullLay()
            })
        } else {
            onNetworkStateChanged(false)
        }
    }

    private fun setNullLay() {
        if (chatList.isNullOrEmpty()) {
            binding.nullLay.parentLay.visibility = View.VISIBLE
        } else {
            binding.nullLay.parentLay.visibility = View.GONE
        }
    }

    private fun checkOnlineStatus() {
        handler.post(onlineRunnable)
    }

    private fun stopOnlineCheck() {
        handler.removeCallbacks(onlineRunnable)
    }

    private fun resetReadStatus() {
        if (!from?.toString().equals(Constants.TAG_ADMIN)) {
            val jsonObject = JSONObject()
            jsonObject.put(Constants.TAG_TYPE, SocketIO.RESET_UNREAD)
            jsonObject.put(Constants.TAG_USER_ID, GetSet.getUserId())
            jsonObject.put(Constants.TAG_CHAT_ID, chatId)
            SocketIO.getInstance(this)?.sendSocket(jsonObject)
        }
    }

    override fun onReceiveMessage(jsonObject: JSONObject) {
        val type = jsonObject.getString(Constants.TAG_TYPE)
        runOnUiThread(Runnable {
            if (type == SocketIO.ONLINE_STATUS) {
                if (jsonObject.getString(Constants.TAG_STATUS) == "1") {
                    binding.toolBar.txtOnline.text = getString(R.string.online)
                } else {
                    binding.toolBar.txtOnline.text =
                        DateUtils.getLastSeenTime(
                            mContext,
                            jsonObject.getString(Constants.TAG_LAST_SEEN)
                        )
                }
            } else if (type == SocketIO.BOOKING_STATUS) {
                bookingDetails = jsonObject
                chatAdapter?.setBookingDetails(bookingDetails)
                getMessages(currentPage)
            } else if (type == SocketIO.BOOKING_CHAT) {
                if (chatId.toString() == jsonObject.optString(Constants.TAG_CHAT_ID)) {
                    val messageObject = jsonObject.getJSONObject(Constants.TAG_MESSAGE)
                    val message = MessageResponse.Message(
                        messageObject.optString(Constants.TAG_MESSAGE),
                        messageObject.optString(Constants.TAG_DESCRIPTION, ""),
                        messageObject.optString(Constants.TAG_ATTACHMENT),
                        messageObject.optString(Constants.TAG_LAT),
                        messageObject.optString(Constants.TAG_LON),
                        messageObject.optBoolean(Constants.TAG_IS_ACTIVE, false),
                        messageObject.optString(Constants.TAG_BOOKING_ID, bookingId),
                        messageObject.optString(Constants.TAG_QUOTE_PRICE),
                        messageObject.optString(Constants.TAG_TYPE)
                    )
                    var serviceObject = JSONObject()
                    var service: MessageResponse.Service? = null
                    if (jsonObject.has(Constants.TAG_SERVICE)) {
                        serviceObject = jsonObject.getJSONObject(Constants.TAG_SERVICE)
                        service = MessageResponse.Service(
                            serviceObject.optString(Constants.TAG_BOOKING_ID, bookingId),
                            serviceObject.optString(Constants.TAG_STATUS, ""),
                            serviceObject.optDouble(Constants.TAG_SERVICE_PRICE, 0.0),
                            serviceObject.optString(Constants.TAG_SERVICE_IMAGE, ""),
                            serviceObject.optString(Constants.TAG_DESCRIPTION, "")
                        )
                    }

                    val newMessage = MessageResponse.Messages(
                        if (service != null) service else null,
                        jsonObject.optString(Constants.TAG_USER_ID),
                        jsonObject.optString(Constants.TAG_USER_NAME),
                        jsonObject.optString(Constants.TAG_USER_IMAGE),
                        jsonObject.optString(Constants.TAG_RECEIVER_ID),
                        jsonObject.optString(Constants.TAG_CHAT_ID),
                        jsonObject.optString(Constants.TAG_MESSAGE_ID),
                        jsonObject.optString(Constants.TAG_DATE),
                        jsonObject.optString(Constants.TAG_MESSAGE_TYPE),
                        message
                    )
                    if (newMessage.messageType == MessageType.TAG_TEXT && Constants.TRANSLATION_ENABLED) {
                        addTranslatedMessage(newMessage)
                    } else {
                        chatList.add(0, newMessage)
                        chatAdapter?.notifyItemInserted(0)
                        binding.rvMessages.scrollToPosition(0)
                        setSmartReplyUI()
                        Handler().postDelayed(Runnable {
                            resetReadStatus()
                        }, 500)
                    }
                }
            } else if (type == SocketIO.BLOCK_CHAT) {
                val isBlocked = jsonObject.optString(Constants.TAG_BLOCKED, false.toString())
                blockStatus = if (isBlocked.isNullOrEmpty()) false else isBlocked.toBoolean()
                if (blockStatus) {
                    blockedBy = jsonObject.optString(Constants.TAG_USER_ID, "false")
                    try {
                        if (popupWindow != null && popupWindow?.isShowing!!) popupWindow?.dismiss()
                    } catch (e: java.lang.Exception) {
                        e.printStackTrace()
                    }
                } else blockedBy = ""
//                Timber.tag(TAG).d("blockedBy: %s", blockedBy)
                setChatStatus()
            }
        })
    }

    private fun addTranslatedMessage(newMessage: MessageResponse.Messages) {
        val result: Deferred<String> = GlobalScope.async {
            AppUtils.getTranslatedMessage(mContext, newMessage.message.message)
        }
        GlobalScope.launch(Dispatchers.Main) {
            val translatedMsg = result.await()
            newMessage.message.message = translatedMsg
            chatList.add(0, newMessage)
            chatAdapter?.notifyItemInserted(0)
            binding.rvMessages.scrollToPosition(0)
            setSmartReplyUI()
            Handler().postDelayed(Runnable {
                resetReadStatus()
            }, 500)
        }
    }

    private fun getTranslatedMessage(newMessage: MessageResponse.Messages, position: Int) {
        val result: Deferred<String> = GlobalScope.async {
            AppUtils.getTranslatedMessage(mContext, newMessage.message.message)
        }
        GlobalScope.launch(Dispatchers.Main) {
            val translatedMsg = result.await()
            newMessage.message.message = translatedMsg
            chatAdapter?.notifyItemChanged(position)
        }
    }

    private fun getChatInfo() {
        if (NetworkStatus.isConnected) {
            val requestMap: HashMap<String, String> = HashMap()
            requestMap[Constants.TAG_USER_ID] = GetSet.getUserId()
            requestMap[Constants.TAG_CHAT_ID] = chatId.toString()
            val call: Call<ChatInfoResponse> =
                if (PrefUtils.getString(Constants.TAG_USER_TYPE, "")
                        .toString() == Constants.TAG_USER
                ) {
                    apiInterface.getChatInfo(requestMap)
                } else {
                    apiInterface.getTaskerChatInfo(requestMap)
                }

            call.enqueue(object : Callback<ChatInfoResponse> {
                override fun onResponse(
                    call: Call<ChatInfoResponse>,
                    response: Response<ChatInfoResponse>
                ) {
                    if (response.isSuccessful) {
                        if (response.body()?.statusCode == ApiConstants.OK) {
                            chatInfo = response.body()
                            try {
                                bookingId = chatInfo?.bookingId
                                blockStatus = chatInfo?.block!!
                                blockedBy = chatInfo?.blockedBy
                                bookingType = chatInfo?.bookingType
                                chatAdapter?.setChatInfo(chatInfo)
                                getBookingStatus()
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }
                        } else if (response.body()?.statusCode == ApiConstants.UNAUTHORIZED) {
                            GetSet.logout(this@ChatActivity)
                        } else {
                            AppUtils.makeToast(
                                getString(R.string.something_went_wrong)
                            )
                        }
                    } else {
                        AppUtils.makeToast(getString(R.string.something_went_wrong))
                    }
                }

                override fun onFailure(call: Call<ChatInfoResponse>, t: Throwable) {
                    t.printStackTrace()
                    call.cancel()
                }

            })
        } else {
            onNetworkStateChanged(false)
        }
    }

    override fun onItemClicked(obj: Any?, itemType: String, position: Int) {
        if (!blockStatus && chatActive) {
            when (itemType) {
                MessageType.TAG_ACCEPT -> {
                    val item = obj as MessageResponse.Messages
                    openAcceptPriceDialog(item, position)
                }
                Constants.TAG_TASKER_ACCEPT -> {
                    val item = obj as MessageResponse.Messages
                    val servicePrice = item.message.quotePrice
                    if (bookingType != null && bookingType.equals(Constants.TAG_MARKETPLACE)) {
                        val quoteObject = getQuoteConfirm(servicePrice)
                        SocketIO.getInstance(mContext)?.sendSocket(quoteObject)
                    } else {
                        val needObject =
                            getAcceptNeed(
                                chatInfo?.userId.toString(),
                                GetSet.getUserId(),
                                servicePrice
                            )
                        SocketIO.getInstance(mContext)?.sendSocket(needObject)
                    }
                    chatAdapter?.setBookingStatus(BookingStatus.TAG_ACCEPTED)
                    val updateObject =
                        getUpdateObject(item)
                    SocketIO.getInstance(this)?.sendSocket(updateObject)
                    chatList[position]?.message?.isActive = false
                    chatAdapter?.notifyItemChanged(position)
                    val jsonObject = AppUtils.getBookingObject(
                        this,
                        chatId.toString(),
                        bookingId.toString(),
                        receiverId.toString(),
                        MessageType.TAG_ACCEPT,
                        getString(R.string.service_request_has_been_accepted),
                        item.message.quotePrice,
                        true.toString()
                    )
                    SocketIO.getInstance(this)?.sendSocket(jsonObject)
                    insertNewMessage(jsonObject)
                }
                Constants.TAG_QUOTE_PRICE -> {
                    val item = obj as MessageResponse.Messages
                    openQuotePriceDialog(item)
                }
                MessageType.TAG_CANCEL -> {
                    val item = obj as MessageResponse.Messages
                    var jsonObject = getUpdateObject(item)
                    SocketIO.getInstance(this)?.sendSocket(jsonObject)
                    chatList[position]?.message?.isActive = false
                    chatAdapter?.notifyItemChanged(position)
                    jsonObject =
                        AppUtils.getBookingObject(
                            mContext,
                            chatId.toString(),
                            bookingId.toString(),
                            receiverId.toString(),
                            MessageType.TAG_CANCEL,
                            getString(R.string.service_request_has_been_declined),
                            item.message.quotePrice,
                            false.toString()
                        )
                    SocketIO.getInstance(this)?.sendSocket(jsonObject)
                    insertNewMessage(jsonObject)
                }
                Constants.TAG_PAYMENT -> {
                    if (!deletestatus) {
                        val intent = Intent(this, BookingDetailsActivity::class.java)
                        intent.putExtra(Constants.TAG_FROM, Constants.TAG_CHAT)
                        intent.putExtra(Constants.TAG_BOOKING_ID, bookingId)
                        intent.putExtra(Constants.TAG_CHAT_ID, chatId)
                        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                        startActivity(intent)
                    } else {
                        AppUtils.makeToast(getString(R.string.account_delete))
                    }
                }
                Constants.TAG_VIEW -> {
                    val item = obj as MessageResponse.Messages
                    if (PrefUtils.getString(Constants.TAG_USER_TYPE, "") == Constants.TAG_USER) {
                        if (chatInfo?.bookingType.toString() != Constants.TAG_USER_NEEDS || item.messageType != MessageType.TAG_QUOTE) {
                            val intent = Intent(this, BookingDetailsActivity::class.java)
                            intent.putExtra(Constants.TAG_FROM, Constants.TAG_CHAT)
                            intent.putExtra(Constants.TAG_BOOKING_ID, bookingId)
                            intent.putExtra(Constants.TAG_CHAT_ID, chatId)
                            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                            startActivity(intent)
                        }
                    } else if (PrefUtils.getString(
                            Constants.TAG_USER_TYPE,
                            ""
                        ) == Constants.TAG_TASKER
                    ) {
                        if(! deletestatus) {
                            val intent = Intent(this, TaskerBookingDetailsActivity::class.java)
                            intent.putExtra(Constants.TAG_FROM, Constants.TAG_CHAT)
                            intent.putExtra(
                                Constants.TAG_BOOKING_TYPE,
                                chatInfo?.bookingType.toString()
                            )
                            intent.putExtra(Constants.TAG_BOOKING_ID, bookingId)
                            intent.putExtra(Constants.TAG_CHAT_ID, chatId)
                            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                            startActivity(intent)
                        }else {
                            AppUtils.makeToast(getString(R.string.account_delete))
                        }
                    }
                }
                Constants.TAG_TRANSLATE -> {
                    val item = obj as MessageResponse.Messages
                    getTranslatedMessage(item, position)
                }
            }
        } else {
            /*if (blockedBy != null && blockedBy.equals(GetSet.getUserId())) {
                AppUtils.makeToast(getString(R.string.unblock_chat_description))
            } else if (blockedBy != null && !blockedBy.equals(GetSet.getUserId())) {
                AppUtils.makeToast(getString(R.string.chat_blocked_by) + " " + receiverName)
            }*/
        }
    }

    private fun openQuotePriceDialog(item: MessageResponse.Messages) {
        val dialogBinding = BottomDialogQuotePriceBinding.inflate(layoutInflater)
        val bottomQuoteDialog = BottomSheetDialog(this, R.style.BottomSheetDialog)
        bottomQuoteDialog.setContentView(dialogBinding.root)
        bottomQuoteDialog.setOnShowListener { dialogInterface ->
            val dialog = dialogInterface as BottomSheetDialog
            val bottomSheet = dialog.findViewById<View>(R.id.design_bottom_sheet)
            if (bottomSheet != null) {
                dialog.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
                BottomSheetBehavior.from(bottomSheet).state =
                    BottomSheetBehavior.STATE_EXPANDED
                BottomSheetBehavior.from(bottomSheet).skipCollapsed = true
                BottomSheetBehavior.from(bottomSheet).isHideable = true
            }
        }

        bottomQuoteDialog.setOnDismissListener { dialogInterface ->
            val dialog = dialogInterface as BottomSheetDialog
            val bottomSheet = dialog.findViewById<View>(R.id.design_bottom_sheet)
            if (bottomSheet != null) {
                dialog.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN)
                BottomSheetBehavior.from(bottomSheet).state =
                    BottomSheetBehavior.STATE_COLLAPSED
                BottomSheetBehavior.from(bottomSheet).skipCollapsed = true
                BottomSheetBehavior.from(bottomSheet).isHideable = true
            }
        }

        if (!bottomQuoteDialog.isShowing) bottomQuoteDialog.show()
        Glide.with(this.applicationContext)
            .load(bookingDetails.optString(Constants.TAG_SERVICE_IMAGE, ""))
            .error(AppUtils.getErrorImage())
            .placeholder(AppUtils.getPlaceHolderImage())
            .into(dialogBinding.serviceImage)
        dialogBinding.txtServiceName.text = bookingDetails.optString(Constants.TAG_SERVICE_NAME, "")
        dialogBinding.txtAskPrice.text = com.app.tudoayuda.api.AdminData.currencySymbol + item.message.quotePrice
        dialogBinding.txtCurrency.text = com.app.tudoayuda.api.AdminData.currencySymbol
        dialogBinding.edtAmount.filters = arrayOf<InputFilter>(
            AppUtils.DecimalDigitsInputFilter(com.app.tudoayuda.api.AdminData.beforeDecimal, com.app.tudoayuda.api.AdminData.afterDecimal)
        )
        dialogBinding.edtAmount.hint = Editable.Factory.getInstance()
            .newEditable(getString(R.string.minimum_price_description) + " (" + com.app.tudoayuda.api.AdminData.currencySymbol + com.app.tudoayuda.api.AdminData.minimumPaymentPrice + ")")
        dialogBinding.edtAmount.text =
            Editable.Factory.getInstance().newEditable(item.message.quotePrice)
        dialogBinding.btnSend.setOnClickListener(View.OnClickListener {
            when {
                TextUtils.isEmpty(dialogBinding.edtAmount.text) -> {
                    dialogBinding.edtAmount.error = getString(R.string.enter_amount)
                }
                dialogBinding.edtAmount.text.toString()
                    .toDouble() < com.app.tudoayuda.api.AdminData.minimumPaymentPrice.toDouble() -> {
                    dialogBinding.edtAmount.error =
                        getString(R.string.minimum_price_description) + " (" + com.app.tudoayuda.api.AdminData.currencySymbol + com.app.tudoayuda.api.AdminData.minimumPaymentPrice + ")"
                }
                TextUtils.isEmpty(dialogBinding.edtMessage.text) -> {
                    dialogBinding.edtMessage.error = getString(R.string.enter_message)
                }
                else -> {
                    val jsonObject = AppUtils.getTaskerQuoteObject(
                        this,
                        chatId.toString(),
                        bookingId.toString(),
                        receiverId.toString(),
                        MessageType.TAG_QUOTE,
                        getString(R.string.quoted_price)
                                + " " + com.app.tudoayuda.api.AdminData.currencySymbol + AppUtils.getNumberFormat()
                            ?.format(dialogBinding.edtAmount.text.toString().toDouble())
                            .toString()
                                + " " + getString(R.string.for_your_booking),
                        dialogBinding.edtMessage.text.toString(),
                        true.toString(),
                        AppUtils.getNumberFormat()
                            ?.format(dialogBinding.edtAmount.text.toString().toDouble())
                            .toString()
                    )
                    SocketIO.getInstance(this)?.sendSocket(jsonObject)
                    getBookingStatus()
                    insertNewMessage(jsonObject)
                    bottomQuoteDialog.dismiss()
                }
            }
        })
        if (!bottomQuoteDialog.isShowing)
            bottomQuoteDialog.show()
    }

    private fun openAcceptPriceDialog(item: MessageResponse.Messages, itemPosition: Int) {
        val dialogBinding = BottomDialogAcceptPriceBinding.inflate(layoutInflater)
        val bottomAcceptDialog = BottomSheetDialog(this, R.style.BottomSheetDialog)
        bottomAcceptDialog.setContentView(dialogBinding.root)
        bottomAcceptDialog.setOnShowListener { dialogInterface ->
            val dialog = dialogInterface as BottomSheetDialog
            val bottomSheet = dialog.findViewById<View>(R.id.design_bottom_sheet)
            if (bottomSheet != null) {
                dialog.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
                BottomSheetBehavior.from(bottomSheet).state =
                    BottomSheetBehavior.STATE_EXPANDED
                BottomSheetBehavior.from(bottomSheet).skipCollapsed = true
                BottomSheetBehavior.from(bottomSheet).isHideable = true
            }
        }

        bottomAcceptDialog.setOnDismissListener { dialogInterface ->
            val dialog = dialogInterface as BottomSheetDialog
            val bottomSheet = dialog.findViewById<View>(R.id.design_bottom_sheet)
            if (bottomSheet != null) {
                dialog.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN)
                BottomSheetBehavior.from(bottomSheet).state =
                    BottomSheetBehavior.STATE_COLLAPSED
                BottomSheetBehavior.from(bottomSheet).skipCollapsed = true
                BottomSheetBehavior.from(bottomSheet).isHideable = true
            }
        }
        if (LocaleManager.isRTL()) {
            dialogBinding.btnAccept.background =
                ContextCompat.getDrawable(mContext, R.drawable.bottom_btn_left)
            dialogBinding.btnAccept.backgroundTintList =
                ContextCompat.getColorStateList(
                    this@ChatActivity,
                    R.color.colorPrimary
                )
            dialogBinding.btnCancel.background =
                ContextCompat.getDrawable(mContext, R.drawable.bottom_btn_right)
            dialogBinding.btnCancel.backgroundTintList =
                ContextCompat.getColorStateList(
                    this@ChatActivity,
                    R.color.colorPrimaryDark
                )
        } else {
            dialogBinding.btnAccept.background =
                ContextCompat.getDrawable(mContext, R.drawable.bottom_btn_right)
            dialogBinding.btnAccept.backgroundTintList =
                ContextCompat.getColorStateList(
                    this@ChatActivity,
                    R.color.colorPrimary
                )
            dialogBinding.btnCancel.background =
                ContextCompat.getDrawable(mContext, R.drawable.bottom_btn_left)
            dialogBinding.btnCancel.backgroundTintList =
                ContextCompat.getColorStateList(
                    this@ChatActivity,
                    R.color.colorPrimaryDark
                )
        }
        dialogBinding.txtMessage.text =
            getString(R.string.accept_this_service_for) + " " + com.app.tudoayuda.api.AdminData.currencySymbol + item.message.quotePrice
        dialogBinding.btnAccept.setOnClickListener(View.OnClickListener {
            deleteStatus(item,itemPosition)
     //       if (!.equals("true")) {
               /* val servicePrice = item.message.quotePrice
                if (bookingType != null && bookingType.equals(Constants.TAG_MARKETPLACE)) {
                    val quoteObject = getQuoteConfirm(servicePrice)
                    SocketIO.getInstance(mContext)?.sendSocket(quoteObject)
                } else {
                    val needObject =
                        getAcceptNeed(GetSet.getUserId(), chatInfo?.userId.toString(), servicePrice)
                    SocketIO.getInstance(mContext)?.sendSocket(needObject)
                }
                chatAdapter?.setBookingStatus(BookingStatus.TAG_ACCEPTED)
                getBookingStatus()
                var jsonObject = getUpdateObject(item)
                SocketIO.getInstance(this)?.sendSocket(jsonObject)
                chatList[itemPosition]?.message?.isActive = false
                chatAdapter?.notifyItemChanged(itemPosition)
                jsonObject = AppUtils.getBookingObject(
                    mContext,
                    chatId.toString(),
                    bookingId.toString(),
                    receiverId.toString(),
                    MessageType.TAG_ACCEPT,
                    getString(R.string.service_request_has_been_accepted),
                    item.message.quotePrice,
                    true.toString()
                )
                SocketIO.getInstance(this)?.sendSocket(jsonObject)
                val newMessage = createMessage(jsonObject)
                chatList.add(0, newMessage)
                chatAdapter?.notifyDataSetChanged()
                binding.rvMessages.scrollToPosition(0)
             */   bottomAcceptDialog.dismiss()
           /* } else {
                Toast.makeText(applicationContext,"This Account has been Deleted",Toast.LENGTH_LONG).show()
            }*/
        })

        dialogBinding.btnCancel.setOnClickListener(View.OnClickListener {
            bottomAcceptDialog.dismiss()
        })
        if (!bottomAcceptDialog.isShowing)
            bottomAcceptDialog.show()

    }

    private fun getQuoteConfirm(servicePrice: String): JSONObject {
        val jsonObject = JSONObject()
        jsonObject.put(Constants.TAG_TYPE, SocketIO.QUOTE_CONFIRMED)
        jsonObject.put(Constants.TAG_USER_ID, GetSet.getUserId())
        jsonObject.put(Constants.TAG_BOOKING_ID, bookingId)
        jsonObject.put(Constants.TAG_PRICE, servicePrice)
        return jsonObject
    }

    private fun getAcceptNeed(userId: String, taskerId: String, servicePrice: String): JSONObject {
        val jsonObject = JSONObject()
        jsonObject.put(Constants.TAG_TYPE, SocketIO.ACCEPT_NEED)
        jsonObject.put(Constants.TAG_USER_ID, userId)
        jsonObject.put(Constants.TAG_BOOKING_ID, bookingId)
        jsonObject.put(Constants.TAG_PRICE, servicePrice)
        jsonObject.put(Constants.TAG_TASKER_ID, taskerId)
        return jsonObject
    }

    private fun insertNewMessage(jsonObject: JSONObject) {
        val newMessage = createMessage(jsonObject)
        chatList.add(0, newMessage)
        chatAdapter?.notifyItemInserted(0)
        binding.rvMessages.scrollToPosition(0)
    }

    fun onSendClicked(view: View) {
        if (TextUtils.isEmpty(binding.edtMessage.text.toString().trim())) {
            AppUtils.makeToast(getString(R.string.enter_message))
        } else {
            val message: String = binding.edtMessage.text.toString()
            binding.edtMessage.text = Editable.Factory.getInstance().newEditable("")
            val jsonObject = AppUtils.getBookingObject(
                mContext,
                chatId,
                bookingId.toString(),
                receiverId.toString(),
                MessageType.TAG_TEXT,
                message,
                "",
                true.toString()
            )
            SocketIO.getInstance(this)?.sendSocket(jsonObject)
            insertNewMessage(jsonObject)
        }
    }

    private fun createMessage(jsonObject: JSONObject): MessageResponse.Messages {
        val messageObject = jsonObject.getJSONObject(Constants.TAG_MESSAGE)
        val message = MessageResponse.Message(
            messageObject.optString(Constants.TAG_MESSAGE, ""),
            messageObject.optString(Constants.TAG_DESCRIPTION, ""),
            messageObject.optString(Constants.TAG_ATTACHMENT, ""),
            messageObject.optString(Constants.TAG_LAT, ""),
            messageObject.optString(Constants.TAG_LON, ""),
            messageObject.optBoolean(Constants.TAG_IS_ACTIVE, true),
            messageObject.optString(Constants.TAG_BOOKING_ID, bookingId),
            messageObject.optString(Constants.TAG_QUOTE_PRICE, ""),
            messageObject.optString(Constants.TAG_TYPE, "")
        )
        val serviceObject = MessageResponse.Service(
            messageObject.optString(Constants.TAG_BOOKING_ID, bookingId),
            messageObject.optString(Constants.TAG_STATUS, ""),
            messageObject.optDouble(Constants.TAG_SERVICE_PRICE, 0.0),
            messageObject.optString(Constants.TAG_SERVICE_IMAGE, ""),
            messageObject.optString(Constants.TAG_DESCRIPTION, "")
        )
        val newMessage = MessageResponse.Messages(
            serviceObject, jsonObject.optString(Constants.TAG_USER_ID),
            jsonObject.optString(Constants.TAG_USER_NAME),
            jsonObject.optString(Constants.TAG_USER_IMAGE),
            jsonObject.optString(Constants.TAG_RECEIVER_ID),
            jsonObject.optString(Constants.TAG_CHAT_ID),
            jsonObject.optString(Constants.TAG_MESSAGE_ID),
            jsonObject.optString(Constants.TAG_DATE),
            jsonObject.optString(Constants.TAG_MESSAGE_TYPE),
            message
        )
//        Timber.tag(TAG).d("createMessage: %s", Gson().toJson(newMessage))
        return newMessage
    }

    private fun getMessageObject(
        messageType: String, message: String, attachment: String, duration: String,
        lat: String, lng: String, servicePrice: String, isActive: String?
    ): JSONObject {
        val jsonObject = JSONObject()
        jsonObject.put(Constants.TAG_TYPE, SocketIO.BOOKING_CHAT)
        jsonObject.put(Constants.TAG_USER_ID, GetSet.getUserId())
        jsonObject.put(Constants.TAG_USER_NAME, GetSet.getName())
        jsonObject.put(Constants.TAG_USER_IMAGE, GetSet.getUserImage())
        jsonObject.put(Constants.TAG_RECEIVER_ID, receiverId)
        jsonObject.put(Constants.TAG_CHAT_ID, chatId)
        jsonObject.put(Constants.TAG_MESSAGE_ID, getMessageId())
        jsonObject.put(Constants.TAG_DATE, DateUtils.getInUTCFormat(System.currentTimeMillis()))
        jsonObject.put(Constants.TAG_MESSAGE_TYPE, messageType)
        val messageObject = JSONObject()
        messageObject.put(Constants.TAG_TYPE, messageType)
        messageObject.put(Constants.TAG_MESSAGE, message)
        messageObject.put(Constants.TAG_ATTACHMENT, attachment)
        messageObject.put(Constants.TAG_DURATION, duration)
        messageObject.put(Constants.TAG_LAT, lat)
        messageObject.put(Constants.TAG_LON, lng)
        messageObject.put(Constants.TAG_BOOKING_ID, bookingId)
        messageObject.put(Constants.TAG_QUOTE_PRICE, servicePrice)
        if (!isActive.isNullOrEmpty())
            messageObject.put(Constants.TAG_IS_ACTIVE, isActive)
        jsonObject.put(Constants.TAG_MESSAGE, messageObject)
        return jsonObject
    }

    private fun getBookingObject(
        messageType: String,
        quotePrice: String,
        message: String,
        isActive: String
    ): JSONObject {
        val jsonObject = JSONObject()
        jsonObject.put(Constants.TAG_TYPE, SocketIO.BOOKING_CHAT)
        jsonObject.put(Constants.TAG_USER_ID, GetSet.getUserId())
        jsonObject.put(Constants.TAG_USER_NAME, GetSet.getName())
        jsonObject.put(Constants.TAG_USER_IMAGE, GetSet.getUserImage())
        jsonObject.put(Constants.TAG_RECEIVER_ID, receiverId)
        jsonObject.put(Constants.TAG_CHAT_ID, chatId)
        jsonObject.put(Constants.TAG_MESSAGE_ID, getMessageId())
        jsonObject.put(Constants.TAG_DATE, DateUtils.getInUTCFormat(System.currentTimeMillis()))
        jsonObject.put(Constants.TAG_MESSAGE_TYPE, messageType)
        val messageObject = JSONObject()
        messageObject.put(Constants.TAG_TYPE, messageType)
        messageObject.put(Constants.TAG_MESSAGE, message)
        messageObject.put(Constants.TAG_ATTACHMENT, "")
        messageObject.put(Constants.TAG_LAT, "")
        messageObject.put(Constants.TAG_LON, "")
        messageObject.put(Constants.TAG_BOOKING_ID, bookingId)
        messageObject.put(Constants.TAG_QUOTE_PRICE, quotePrice)
        messageObject.put(Constants.TAG_IS_ACTIVE, isActive)
        jsonObject.put(Constants.TAG_MESSAGE, messageObject)
        return jsonObject
    }

    private fun getUpdateObject(
        item: MessageResponse.Messages
    ): JSONObject {
        item.message.isActive = false
        val jsonObject = JSONObject(Gson().toJson(item))
        jsonObject.put(Constants.TAG_TYPE, SocketIO.UPDATE_CHAT)
//        Timber.tag(TAG).d("updateObject: %s", jsonObject.toString())
        return jsonObject
    }

    private fun getMessageId(): String {
        return GetSet.getUserId() + System.currentTimeMillis().toString()
    }

    private fun getPopUpWindow(): PopupWindow {
        val menuBinding = PopUpListBinding.inflate(layoutInflater)
        /*menuBinding.rvMenu.addItemDecoration(
            DividerItemDecoration(
                menuBinding.rvMenu.context,
                DividerItemDecoration.VERTICAL
            )
        )*/
        val adapter = PopupMenuAdapter(this, object : OnClicked {
            override fun onItemClicked(obj: Any?) {
                val menu = obj as String
                when (menu) {
                    getString(R.string.block) -> {
                        val jsonObject = JSONObject()
                        jsonObject.put(Constants.TAG_TYPE, SocketIO.BLOCK_CHAT)
                        jsonObject.put(Constants.TAG_USER_ID, GetSet.getUserId())
                        jsonObject.put(Constants.TAG_CHAT_ID, chatId)
                        jsonObject.put(Constants.TAG_BLOCKED, true.toString())
                        SocketIO.getInstance(this@ChatActivity)?.sendSocket(jsonObject)
                        blockStatus = true
                        blockedBy = GetSet.getUserId()
                        setChatStatus()
                    }
                    getString(R.string.unblock) -> {
                        val jsonObject = JSONObject()
                        jsonObject.put(Constants.TAG_TYPE, SocketIO.BLOCK_CHAT)
                        jsonObject.put(Constants.TAG_USER_ID, GetSet.getUserId())
                        jsonObject.put(Constants.TAG_CHAT_ID, chatId)
                        jsonObject.put(Constants.TAG_BLOCKED, false.toString())
                        SocketIO.getInstance(this@ChatActivity)?.sendSocket(jsonObject)
                        blockStatus = false
                        blockedBy = ""
                        setChatStatus()
                    }
                    getString(R.string.report) -> {
                        val jsonObject = JSONObject()
                        jsonObject.put(Constants.TAG_TYPE, SocketIO.REPORT_USER)
                        jsonObject.put(Constants.TAG_USER_ID, GetSet.getUserId())
                        jsonObject.put(Constants.TAG_RECEIVER_ID, receiverId)
                        SocketIO.getInstance(this@ChatActivity)?.sendSocket(jsonObject)
                        AppUtils.makeToast(getString(R.string.reported_successfully))
                    }
                    getString(R.string.undo_report) -> {

                    }
                }
                dismissPopup()
            }

        })
        val values: MutableList<String> = ArrayList()
        /*if (bookingDetails.getString(Constants.TAG_STATUS) != Constants.TAG_COMPLETED &&
            bookingDetails.getString(Constants.TAG_STATUS) != Constants.TAG_CANCELLED &&
            bookingDetails.getString(Constants.TAG_STATUS) != Constants.TAG_REFUNDED
        ) {
            if (blockStatus) {
                values.add(getString(R.string.unblock))
            } else {
                values.add(getString(R.string.block))
            }
        }*/
        if (blockStatus) {
            values.add(getString(R.string.unblock))
        } else {
            values.add(getString(R.string.block))
        }
//        values.add(getString(R.string.report))
        adapter.addMenuValues(values)
        menuBinding.rvMenu.adapter = adapter

        val displayMetrics = DisplayMetrics()
        windowManager.defaultDisplay.getMetrics(displayMetrics)
        val popUpWindow = PopupWindow(this)
        popUpWindow.setBackgroundDrawable(null)
        popUpWindow.contentView = menuBinding.root
        popUpWindow.width = displayMetrics.widthPixels * 40 / 100
        popUpWindow.height = ViewGroup.LayoutParams.WRAP_CONTENT
        popUpWindow.softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING
        popUpWindow.isFocusable = true

        return popUpWindow
    }

    private fun setChatStatus() {
        Timber.tag(TAG).d("setChatStatus: %b", blockStatus)
        if (blockStatus) {
            chatActive = false
            binding.chatLay.visibility = View.GONE
            binding.toolBar.txtOnline.visibility = View.GONE
            stopOnlineCheck()
            if (blockedBy.equals(GetSet.getUserId())) {
                showChatStatus(getString(R.string.chat_blocked_by) + " " + getString(R.string.you))
            } else {
                showChatStatus(getString(R.string.chat_blocked_by) + " " + receiverName)
            }
        } else if (bookingDetails.has(Constants.TAG_STATUS) && (bookingDetails.getString(Constants.TAG_STATUS)
                    == BookingStatus.TAG_COMPLETED || bookingDetails.getString(Constants.TAG_STATUS) ==
                    BookingStatus.TAG_REFUNDED || bookingDetails.getString(Constants.TAG_STATUS) ==
                    BookingStatus.TAG_CANCELLED)
        ) {
            chatActive = true
            binding.chatLay.visibility = View.GONE
            stopOnlineCheck()
            showChatStatus(getBottomStatus(bookingDetails.getString(Constants.TAG_STATUS)))
        } else if (chatInfo?.bookingType.toString() == Constants.TAG_USER_NEEDS && (
                    (chatInfo?.dueStatus.toString() == Constants.TAG_EXPIRED))
        ) {
            chatActive = false
            binding.chatLay.visibility = View.GONE
            stopOnlineCheck()
            showChatStatus(getBottomStatus(chatInfo?.dueStatus.toString()))
        } else if (chatInfo?.bookingType.toString() == Constants.TAG_USER_NEEDS && (
                    (chatInfo?.dueStatus.toString() == Constants.TAG_PENDING))
        ) {
            chatActive = false
            binding.chatLay.visibility = View.GONE
            stopOnlineCheck()
            if (PrefUtils.getString(Constants.TAG_USER_TYPE, "") == Constants.TAG_TASKER) {
                if ((bookingDetails.optString(Constants.TAG_ASSIGNED_TO, "").isNullOrEmpty())
                ) {
//                    showChatStatus(getBottomStatus(Constants.TAG_DISABLED))
                    showChatStatus(getBottomStatus(Constants.TAG_PENDING))
                } else if ((bookingDetails.optString(
                        Constants.TAG_ASSIGNED_TO,
                        ""
                    ) != GetSet.getUserId())
                ) {
                    showChatStatus(getBottomStatus(Constants.TAG_EXPIRED))
                } else {
                    chatActive = true
                    showChatLay()
                }
            } else {
                if ((bookingDetails.optString(Constants.TAG_ASSIGNED_TO, "").isNullOrEmpty())) {
                    /*chatActive = true
                    showChatLay()*/
                    showChatStatus(getBottomStatus(Constants.TAG_PENDING))
                } else {
                    if ((bookingDetails.optString(Constants.TAG_ASSIGNED_TO, "") != receiverId)) {
                        showChatStatus(getBottomStatus(Constants.TAG_EXPIRED))
                    } else {
                        chatActive = true
                        showChatLay()
                    }
                }
            }
        } else if (chatInfo?.bookingType.toString() == Constants.TAG_USER_NEEDS) {
            chatActive = false
            binding.chatLay.visibility = View.GONE
            stopOnlineCheck()
            if (PrefUtils.getString(Constants.TAG_USER_TYPE, "") == Constants.TAG_TASKER) {
                if ((bookingDetails.optString(Constants.TAG_ASSIGNED_TO, "").isNullOrEmpty())
                ) {
                    chatActive = true
                    showChatLay()
                } else if ((bookingDetails.optString(
                        Constants.TAG_ASSIGNED_TO,
                        ""
                    ) != GetSet.getUserId())
                ) {
                    showChatStatus(getBottomStatus(Constants.TAG_EXPIRED))
                } else {
                    chatActive = true
                    showChatLay()
                }
            } else {
                if ((bookingDetails.optString(Constants.TAG_ASSIGNED_TO, "").isNullOrEmpty())) {
                    chatActive = true
                    showChatLay()
                } else {
                    if ((bookingDetails.optString(Constants.TAG_ASSIGNED_TO, "") != receiverId)) {
                        showChatStatus(getBottomStatus(Constants.TAG_EXPIRED))
                    } else {
                        chatActive = true
                        showChatLay()
                    }
                }
            }
        } else {
            chatActive = true
            showChatLay()
        }
    }

    private fun showChatLay() {
        binding.chatLay.visibility = View.VISIBLE
        binding.txtBottomStatus.visibility = View.GONE
        binding.toolBar.txtOnline.visibility = View.VISIBLE
        checkOnlineStatus()
    }

    private fun setTranslationLanguages() {
        if (Constants.TRANSLATION_ENABLED) {
            binding.toolBar.btnLanguage.visibility = View.VISIBLE
            binding.toolBar.btnLanguage.setOnClickListener(View.OnClickListener {
                val language = Intent(applicationContext, LanguageActivity::class.java)
                language.putExtra(Constants.TAG_FROM, Constants.TAG_CHAT)
                startActivity(language)
            })
        } else {
            binding.toolBar.btnLanguage.visibility = View.GONE
        }
    }

    private fun initVoiceRecorder() {
        if (Constants.VOICE_RECORD_ENABLED) {
//            binding.recordView.setCounterTimeColor(Color.parseColor("#a3a3a3"));
//            binding.recordView.setSmallMicColor(
             /*   ContextCompat.getColor(
                    mContext,
                    R.color.colorAccent
                )
            );*/
//            binding.recordView.setSlideToCancelTextColor(Color.parseColor("#a3a3a3"));
//            binding.recordView.setLessThanSecondAllowed(false);
//            binding.recordView.setSlideToCancelText(getString(R.string.slide_to_cancel));
            //set Custom sounds onRecord
            //you can pass 0 if you don't want to play sound in certain state
          /*  binding.recordView.setCustomSounds(
                R.raw.record_start,
                R.raw.record_finished,
                R.raw.record_error
            );
            binding.btnRecord.setRecordView(binding.recordView)*/
            setVoiceRecorder()
        }
    }

    private fun setVoiceRecorder() {
    /*    binding.recordView.setOnRecordListener(object : OnRecordListener {
            override fun onStart() {
                Dexter.withContext(mContext)
                    .withPermissions(
                        PermissionUtils.STORAGE_PERMISSION,
                        PermissionUtils.RECORD_AUDIO__PERMISSION
                    )
                    .withListener(object : MultiplePermissionsListener {
                        override fun onPermissionsChecked(report: MultiplePermissionsReport?) {
                            if (report != null) {
                                if (report.areAllPermissionsGranted()) {
                                    if (NetworkStatus.isConnected && chatActive) {
                                        setAudioUI()
                                        startVoice()
                                    }
                                } else if (report.isAnyPermissionPermanentlyDenied) {
//                                    binding.recordView.setOnRecordListener(null)
                                    AppUtils.showPermissionAlert(
                                        this@ChatActivity,
                                        getString(R.string.permission_rationale_title),
                                        getString(R.string.audio_storage_permission_description)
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

            override fun onCancel() {
                mediaRecorder?.stop()
                StorageUtils.deleteFile(recordVoicePath)
                playSound(R.raw.record_error, false)
                Timer().schedule(object : TimerTask() {
                    override fun run() {
                        AppUtils.hideSoftKeyBoard(this@ChatActivity)
                        runOnUiThread(Runnable {
                            setAudioUI()
                        })
                    }
                }, 1000)
            }

            override fun onFinish(recordTime: Long) {
                mediaRecorder?.stop()
                setAudioUI()
                if (recordVoicePath != null) {
                    uploadAudio(File(recordVoicePath))
                }
            }

            override fun onLessThanSecond() {
                setAudioUI()
                AppUtils.hideSoftKeyBoard(this@ChatActivity)
                AppUtils.makeToast(getString(R.string.less_than_second))
            }
        })
    */}

    private fun playSound(soundRes: Int, isRecord: Boolean) {
        try {
            val player = MediaPlayer()
            val afd = resources.openRawResourceFd(soundRes) ?: return
            player.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            afd.close()
            player.prepareAsync()
            player.setOnPreparedListener(object : MediaPlayer.OnPreparedListener {
                override fun onPrepared(mp: MediaPlayer?) {
                    player.start()
                }

            })

            player.setOnCompletionListener { mp ->
                mp.release()
                if (isRecord) {
                    try {
                        setMediaRecorder()
                        mediaRecorder?.start()
                    } catch (e: IOException) {
                        e.printStackTrace()
                    }
                }
            }
            player.isLooping = false
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }

    private fun startVoice() {
//        stopAudioViewHolder()
        if (NetworkStatus.isConnected && chatActive) {
            val fileName =
                (getString(R.string.app_name) + "_" + System.currentTimeMillis() + ".mp3").replace(
                    " ".toRegex(),
                    ""
                )

            val recordVoiceDir: File = StorageUtils.getDestDirectory(
                StorageUtils.TAG_AUDIO_SENT,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    StorageUtils.TAG_EXTERNAL
                } else StorageUtils.TAG_PUBLIC,
                true
            )
            var recordVoiceFile = StorageUtils.createNewFile(recordVoiceDir, fileName)
            recordVoicePath = recordVoiceFile.absolutePath
            playSound(R.raw.record_start, true)
        }
    }

    private fun setAudioUI() {
        audioVisibility = !audioVisibility
        if (audioVisibility) {
            TransitionManager.beginDelayedTransition(binding.bottomLay)
            binding.btnAttachment.visibility = View.GONE
            binding.btnLocation.visibility = View.GONE
            binding.edtMsgLay.visibility = View.GONE
//            binding.recordView.visibility = View.VISIBLE
        } else {
            binding.btnAttachment.visibility = View.VISIBLE
            binding.btnLocation.visibility = View.VISIBLE
            binding.edtMsgLay.visibility = View.VISIBLE
//            binding.recordView.visibility = View.GONE
        }
    }

    private fun setMediaRecorder() {
        if (mediaRecorder != null) {
            mediaRecorder?.release()
            mediaRecorder = null
        }
        mediaRecorder = MediaRecorder()
        mediaRecorder?.setAudioSource(MediaRecorder.AudioSource.MIC)
        mediaRecorder?.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
        mediaRecorder?.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
        mediaRecorder?.setOutputFile(recordVoicePath)
        mediaRecorder?.prepare()
    }

    /*private fun setSmartReplyAdapter() {
        val firstItemSpacing =
            resources.getDimension(R.dimen.activity_horizontal_margin).toInt()
        val itemSpacing =
            resources.getDimension(R.dimen.size_10).toInt()
        binding.rvSmartReply.addItemDecoration(
            object : RecyclerView.ItemDecoration() {
                override fun getItemOffsets(
                    outRect: Rect,
                    view: View,
                    parent: RecyclerView,
                    state: RecyclerView.State
                ) {
                    val position = parent.getChildViewHolder(view).adapterPosition
                    val itemCount = state.itemCount
                    if (position == 0) {
                        outRect.left = firstItemSpacing
                    } else {
                        outRect.left = 0
                    }
                    outRect.right = itemSpacing
                    outRect.top = itemSpacing
                    outRect.bottom = itemSpacing
                }
            }
        )
        smartReplyAdapter = SmartReplyAdapter(this)
        binding.rvSmartReply.adapter = smartReplyAdapter
        chatAdapter?.notifyDataSetChanged()
    }*/

    private fun setSmartReplyUI() {/*
        if (chatActive && !chatList.isNullOrEmpty()) {
            if (chatList[0]?.receiverId.equals(GetSet.getUserId()) &&
                chatList[0]?.messageType.equals(MessageType.TAG_TEXT)
            ) {
                if (chatList[0]?.message?.message != null)
                    generateReplies(chatList[0]?.message?.message)
            } else {
                binding.rvSmartReply.visibility = View.GONE
            }
        } else {
            binding.rvSmartReply.visibility = View.GONE
        }
    */
    }

    /*override fun onChipClick(chipText: String) {
        binding.rvSmartReply.visibility = View.GONE
        val jsonObject = AppUtils.getBookingObject(
            mContext,
            chatId,
            bookingId.toString(),
            receiverId.toString(),
            MessageType.TAG_TEXT,
            chipText,
            "",
            true.toString()
        )
        SocketIO.getInstance(this)?.sendSocket(jsonObject)
        insertNewMessage(jsonObject)
    }

    private fun generateReplies(oldMessage: String?) {
        // If the last message in the chat thread is not sent by the "other" user, don't generate
        // smart replies.
        val chatHistory: MutableList<TextMessage> = ArrayList()
        chatHistory.add(
            TextMessage.createForRemoteUser(
                oldMessage!!,
                System.currentTimeMillis(), GetSet.getUserId()
            )
        )

        smartReply.suggestReplies(chatHistory)
            .addOnSuccessListener { smartReplySuggestionResult ->
                if (smartReplySuggestionResult.status == SmartReplySuggestionResult.STATUS_NOT_SUPPORTED_LANGUAGE) {
                    // The conversation's language isn't supported, so
                    // the result doesn't contain any suggestions.
                    Timber.tag(TAG).e(
                        "generateReplies: %d",
                        SmartReplySuggestionResult.STATUS_NOT_SUPPORTED_LANGUAGE
                    )
                } else if (smartReplySuggestionResult.status == SmartReplySuggestionResult.STATUS_SUCCESS) {
                    // Task completed successfully
                    val suggestion: List<SmartReplySuggestion> =
                        smartReplySuggestionResult.suggestions
                    Timber.tag(TAG).d("generateReplies: %s", Gson().toJson(suggestion))
                    smartReplyAdapter?.setSuggestions(suggestion)
                    binding.rvSmartReply.visibility = View.VISIBLE
                    Handler().postDelayed({ binding.rvMessages.scrollToPosition(0) }, 100)
                }
            }.addOnFailureListener { e -> Timber.tag(TAG).e("generateRepliesEx: %s", e.message) }
    }*/

    /*fun onGifClicked(view: View) {
       giphyDialogFragment = GiphyDialogFragment.Companion.newInstance(settings);
       giphyDialogFragment?.show(supportFragmentManager, TAG);
       giphyDialogFragment?.gifSelectionListener = this
   }

   override fun didSearchTerm(term: String) {

   }

   override fun onDismissed(selectedContentType: GPHContentType) {

   }

   override fun onGifSelected(
       media: Media,
       searchTerm: String?,
       selectedContentType: GPHContentType
   ) {
       binding.rvSmartReply.visibility = View.GONE
       val attachment = media.images.fixedHeightDownsampled?.gifUrl
       val jsonObject = getMessageObject(
           Constants.TAG_GIF, getString(R.string.gif), attachment.toString(), "", "",
           "", ""
       )
       SocketIO.getInstance(this@ChatActivity)?.sendSocket(jsonObject)
       insertNewMessage(jsonObject)
   }*/

    private fun getBottomStatus(status: String): String {
        when (status) {
            BookingStatus.TAG_COMPLETED -> return getString(R.string.service_completed)
            BookingStatus.TAG_REFUNDED -> return getString(R.string.service_cancelled) + " - " + getString(
                R.string.amount_refunded
            )
            BookingStatus.TAG_CANCELLED -> return getString(R.string.service_cancelled)
            Constants.TAG_EXPIRED -> return getString(R.string.service_expired)
            Constants.TAG_PENDING -> return getString(R.string.admin_disabled)
            else -> return ""
        }
    }

    private fun dismissPopup() {
        popupWindow?.let {
            if (it.isShowing) {
                it.dismiss()
            }
            popupWindow = null
        }
    }

    fun onAttachClicked(view: View) {
        openBottomPickerDialog()
    }

    private fun openBottomPickerDialog() {
        if (!bottomPickerDialog.isShowing) bottomPickerDialog.show()
    }

    private fun dismissBottomPickerDialog() {
        if (bottomPickerDialog.isShowing)
            bottomPickerDialog.dismiss()
    }

    fun onLocationClicked(view: View) {

    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        Log.d(com.app.tudoayuda.ui.home.profile.tasker.VerificationActivity.TAG, "onActivityResult:  "+requestCode+"   "+resultCode+"   "+data)
        if (requestCode == PermissionUtils.IMAGE_REQ_CODE) {
            if (resultCode == Activity.RESULT_OK) {
                val imagePath: String? =
                    ImagePicker.getImagePathFromResult(this, requestCode, resultCode, data)
                if (imagePath != null) {
                    GlobalScope.launch {
                        val compressedImageFile = Compressor.compress(mContext, File(imagePath))
                        if (compressedImageFile != null) {
                            uploadImage(compressedImageFile)
                        }
                    }
                    /*lifecycleScope.launch {
                        val compressedImageFile = Compressor.compress(mContext, File(imagePath))
                        if (compressedImageFile != null) {
                            uploadImage(compressedImageFile)
                        }
                    }*/
                }
            }
        }
        else if (requestCode == 100) {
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
                                        uploadImage(compressedFile)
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

    private fun uploadImage(
        fileUri: Uri,
        newMessage: MessageResponse.Messages,
        jsonObject: JSONObject
    ) {
        if (NetworkStatus.isConnected) {
            showLoading()
            val realPath: String =
                FileUriUtils.getRealPath(mContext, fileUri).toString()
            val fileName: String = FileUriUtils.getFileName(fileUri)
            val mimeType: String = contentResolver.getType(fileUri).toString()
            val file: File = File(realPath)
            // create RequestBody instance from file
            val requestBody: RequestBody = com.app.tudoayuda.api.ApiClient.createUploadRequestBody(
                file, mimeType
            )
            val filePart: MultipartBody.Part =
                MultipartBody.Part.createFormData(
                    Constants.TAG_MEDIA,
                    FileUriUtils.getFileName(fileUri),
                    requestBody
                )
            val userIdRequestBody: RequestBody = com.app.tudoayuda.api.ApiClient.toPlainTextBody(GetSet.getUserId())

            val call: Call<HashMap<String, String>> =
                if (PrefUtils.getString(Constants.TAG_USER_TYPE, "")
                        .equals(Constants.TAG_USER)
                ) {
                    uploadInterface.uploadChat(filePart, userIdRequestBody)
                } else {
                    uploadInterface.uploadTaskerChat(filePart, userIdRequestBody)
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
                            val index = chatList.indexOf(newMessage)
                            val attachment = uploadResponse[Constants.TAG_MEDIA_URL].toString()
                            Timber.tag(TAG).d("index: %d", index)
                            val messageObject = jsonObject.getJSONObject(Constants.TAG_MESSAGE)
                            messageObject.put(Constants.TAG_ATTACHMENT, attachment)
                            jsonObject.put(Constants.TAG_MESSAGE, messageObject)
                            SocketIO.getInstance(mContext)?.sendSocket(jsonObject)
                            if (index != -1) {
                                val chat = chatList.get(index)
                                chat?.message?.attachment = attachment
                            }
                        } else {

                        }
                    } else {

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
            AppUtils.showNoInternetSnack(this@ChatActivity, binding.parentLay, false)
        }
    }

    private fun uploadImage(file: File) {
        if (NetworkStatus.isConnected) {
            showLoading()
            val fileName: String = FileUriUtils.getFileName(file.absolutePath)
            val extensionType =
                MimeTypeMap.getFileExtensionFromUrl(file.absolutePath)
            val mimeType = MimeTypeMap.getSingleton()
                .getMimeTypeFromExtension(extensionType)

            // create RequestBody instance from file
            val requestBody: RequestBody = com.app.tudoayuda.api.ApiClient.createUploadRequestBody(
                file, if (mimeType != null) mimeType else "image/jpeg"
            )
            val filePart: MultipartBody.Part =
                MultipartBody.Part.createFormData(
                    Constants.TAG_MEDIA,
                    fileName,
                    requestBody
                )
            val userIdRequestBody: RequestBody = com.app.tudoayuda.api.ApiClient.toPlainTextBody(GetSet.getUserId())

            val call: Call<HashMap<String, String>> =
                if (PrefUtils.getString(Constants.TAG_USER_TYPE, "")
                        .equals(Constants.TAG_USER)
                ) {
                    uploadInterface.uploadChat(filePart, userIdRequestBody)
                } else {
                    uploadInterface.uploadTaskerChat(filePart, userIdRequestBody)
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
                            binding.rvSmartReply.visibility = View.GONE
                            val attachment = uploadResponse[Constants.TAG_MEDIA_URL].toString()
                            val jsonObject = getMessageObject(
                                MessageType.TAG_IMAGE,
                                getString(R.string.image),
                                attachment,
                                "",
                                "",
                                "",
                                "",
                                ""
                            )
                            SocketIO.getInstance(this@ChatActivity)?.sendSocket(jsonObject)
                            insertNewMessage(jsonObject)
                        }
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
            AppUtils.showNoInternetSnack(this@ChatActivity, binding.parentLay, false)
        }
    }

    private fun uploadAudio(audioFile: File) {
        if (NetworkStatus.isConnected) {
            showLoading()
            val fileName: String = FileUriUtils.getFileName(audioFile.absolutePath)
            val filePath: String? = audioFile.parent
            val extensionType =
                MimeTypeMap.getFileExtensionFromUrl(audioFile.absolutePath)
            var mimeType = MimeTypeMap.getSingleton()
                .getMimeTypeFromExtension(extensionType)
            if (mimeType == null) mimeType = "audio/*"
            // create RequestBody instance from file
            val requestBody: RequestBody = com.app.tudoayuda.api.ApiClient.createUploadRequestBody(
                audioFile, mimeType
            )
            val fileUri: Uri = FileProvider.getUriForFile(
                this, getString(R.string.file_provider),
                audioFile
            )
            val audioDuration = StorageUtils.milliSecondsToTimer(
                StorageUtils.getMediaDuration(
                    this,
                    fileUri
                ).toLong()
            )
            val filePart: MultipartBody.Part =
                MultipartBody.Part.createFormData(
                    Constants.TAG_AUDIO,
                    fileName,
                    requestBody
                )
            val userIdRequestBody: RequestBody = com.app.tudoayuda.api.ApiClient.toPlainTextBody(GetSet.getUserId())

            val call: Call<HashMap<String, String>> =
                if (PrefUtils.getString(Constants.TAG_USER_TYPE, "")
                        .equals(Constants.TAG_USER)
                ) {
                    uploadInterface.uploadUserAudio(filePart, userIdRequestBody)
                } else {
                    uploadInterface.uploadTaskerAudio(filePart, userIdRequestBody)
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
                            val attachment = uploadResponse[Constants.TAG_AUDIO].toString()
                            val sourceFile = File(filePath, fileName)
                            val destFile = File(filePath, FileUriUtils.getFileName(attachment))
                            sourceFile.renameTo(destFile);
                            val jsonObject = getMessageObject(
                                MessageType.TAG_AUDIO,
                                getString(R.string.audio),
                                attachment,
                                audioDuration,
                                "",
                                "",
                                "",
                                ""
                            )
                            SocketIO.getInstance(this@ChatActivity)?.sendSocket(jsonObject)
                            insertNewMessage(jsonObject)
                        } else {
                            uploadResponse?.get(Constants.TAG_MESSAGE)
                                ?.let { AppUtils.makeToast(it) }
                        }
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
            AppUtils.showNoInternetSnack(this@ChatActivity, binding.parentLay, false)
        }
    }

    override fun onBackPressed() {
        Timber.tag(TAG).d("onBackPressed: %b", isTaskRoot)
        MediaPlayerUtils.releaseMediaPlayer()
        if (isTaskRoot) {
            val i = Intent(this, HomeActivity::class.java)
            i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            startActivity(i)
            finish()
        } else super.onBackPressed()
    }

    fun showChatStatus(status: String) {
        binding.txtBottomStatus.visibility = View.VISIBLE
        binding.txtBottomStatus.text = status
    }

    override fun onNetworkStateChanged(isConnected: Boolean) {
        AppUtils.showNoInternetSnack(this, binding.parentLay, isConnected)
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onAdminMessageEvent(event: AdminMessageEvent) { /* Do something */
        val messageObject =
            MessageResponse.Message(event.message, "", "", "", "", false, "", "", "")
        val serviceObject = MessageResponse.Service(
            "", "", 0.0, "", ""
        )
        val newMessage = MessageResponse.Messages(
            serviceObject, "", "", "", "",
            "", "", event.date, event.messageType, messageObject
        )
        chatList.add(0, newMessage)
        chatAdapter?.notifyItemInserted(0)
        setNullLay()
        binding.rvMessages.scrollToPosition(0)
    }

    override fun onStart() {
        super.onStart()
        EventBus.getDefault().register(this)
    }

    override fun onStop() {
        super.onStop()
        EventBus.getDefault().unregister(this)
    }

    override fun onDestroy() {
        super.onDestroy()
        SocketIO.getInstance(this)?.setChatActivityListener(null)
        chatId = ""
        handler.removeCallbacks(onlineRunnable)
    }

    private fun showLoading() {
        if (!dialogLoading.isAdded)
            dialogLoading.show(supportFragmentManager, TAG)
    }

    private fun hideLoading() {
        if (dialogLoading.isAdded)
            dialogLoading.dismissAllowingStateLoss()
    }

    fun onContactUsClicked(view: View) {
        val intent: Intent = Intent(mContext, ContactUsActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
        startActivity(intent)
    }
    private fun deleteStatus(item:MessageResponse.Messages,itemPosition: Int) {
        if (NetworkStatus.isConnected) {
            val call: Call<HashMap<String, String>> =
                    apiInterface.deleteStatus(chatInfo?.userId!!, GetSet.getUserId())

            call.enqueue(object : Callback<HashMap<String, String>> {
                override fun onResponse(
                    call: Call<HashMap<String, String>>,
                    response: Response<HashMap<String, String>>
                ) {
                    if (response.isSuccessful) {
                        if (response.body()
                                ?.get(ApiConstants.TAG_STATUS_CODE)?.toInt() == ApiConstants.OK
                        ) {
                            if (PrefUtils.getString(Constants.TAG_USER_TYPE, "")
                                    .equals(Constants.TAG_USER)) {
                                val servicePrice = item.message.quotePrice
                                if (bookingType != null && bookingType.equals(Constants.TAG_MARKETPLACE)) {
                                    val quoteObject = getQuoteConfirm(servicePrice)
                                    SocketIO.getInstance(mContext)?.sendSocket(quoteObject)
                                } else {
                                    val needObject =
                                        getAcceptNeed(
                                            GetSet.getUserId(),
                                            chatInfo?.userId.toString(),
                                            servicePrice
                                        )
                                    SocketIO.getInstance(mContext)?.sendSocket(needObject)
                                }
                                chatAdapter?.setBookingStatus(BookingStatus.TAG_ACCEPTED)
                                getBookingStatus()
                                var jsonObject = getUpdateObject(item)
                                SocketIO.getInstance(applicationContext)?.sendSocket(jsonObject)
                                chatList[itemPosition]?.message?.isActive = false
                                chatAdapter?.notifyItemChanged(itemPosition)
                                jsonObject = AppUtils.getBookingObject(
                                    mContext,
                                    chatId.toString(),
                                    bookingId.toString(),
                                    receiverId.toString(),
                                    MessageType.TAG_ACCEPT,
                                    getString(R.string.service_request_has_been_accepted),
                                    item.message.quotePrice,
                                    true.toString()
                                )
                                SocketIO.getInstance(applicationContext)?.sendSocket(jsonObject)
                                val newMessage = createMessage(jsonObject)
                                chatList.add(0, newMessage)
                                chatAdapter?.notifyDataSetChanged()
                                binding.rvMessages.scrollToPosition(0)
                            } else {

                            }

                        } else if (response.body()
                                ?.get(ApiConstants.TAG_STATUS_CODE).toString().equals(ApiConstants.DELETED.toString())

                        ) {
                           Toast.makeText(applicationContext,"This Account Has Been Deleted", Toast.LENGTH_LONG).show()
                        } else {
                            AppUtils.makeToast(getString(R.string.something_went_wrong))
                        }
                    }

                }

                override fun onFailure(call: Call<HashMap<String, String>>, t: Throwable) {
                    TODO("Not yet implemented")
                }

            })
        } else {

        }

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
                    .pickPhoto(this@ChatActivity, galleryLauncherResult)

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