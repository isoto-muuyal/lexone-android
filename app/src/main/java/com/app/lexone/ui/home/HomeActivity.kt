package com.app.lexone.ui.home

import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlertDialog
import android.graphics.drawable.Drawable
import androidx.annotation.DrawableRes
import android.app.Dialog
import android.content.*
import android.graphics.drawable.ColorDrawable
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.provider.Settings
import android.util.Log
import android.view.*
import android.widget.Button
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentTransaction
import androidx.lifecycle.ViewModelProvider
import androidx.localbroadcastmanager.content.LocalBroadcastManager
import com.google.android.gms.common.api.ResolvableApiException
import com.google.android.gms.location.*
import com.google.android.gms.tasks.Task
import com.google.gson.Gson
import com.app.lexone.R
import com.app.lexone.api.ApiConstants
import com.app.lexone.api.ApiInterface
import com.app.lexone.app.BaseActivity
import com.app.lexone.databinding.ActivityHomeBinding
import com.app.lexone.eventbus.ProfileVerifiedEvent
import com.app.lexone.helper.DialogOverLayPermission
import com.app.lexone.helper.LocaleManager
import com.app.lexone.helper.SocketIO
import com.app.lexone.helper.callback.GetAddressListener
import com.app.lexone.helper.callback.OnOkayCancelClicked
import com.app.lexone.helper.location.*
import com.app.lexone.model.ProfileResponse
import com.app.lexone.ui.home.category.CategoryFragment
import com.app.lexone.ui.home.chat.ChatFragment
import com.app.lexone.ui.home.profile.ProfileFragment
import com.app.lexone.ui.home.tasker.BrowseTaskFragment
import com.app.lexone.ui.home.tasker.DashboardFragment
import com.app.lexone.ui.home.tasker.DespachoDashboardFragment
import com.app.lexone.ui.home.user.FindLawyerFragment
import com.app.lexone.ui.home.user.HomeFragment
import com.app.lexone.ui.location.LocationHelper
import com.app.lexone.utils.*
import com.karumi.dexter.Dexter
import com.karumi.dexter.MultiplePermissionsReport
import com.karumi.dexter.PermissionToken
import com.karumi.dexter.listener.PermissionRequest
import com.karumi.dexter.listener.multi.MultiplePermissionsListener
import org.greenrobot.eventbus.EventBus
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import timber.log.Timber
import java.util.*
import kotlin.collections.HashMap


class HomeActivity : BaseActivity() {

    companion object {
        private const val HOME_CHAT_TAG = "ClientHomeChat"
        private val TAG = HomeActivity::class.simpleName
    }

    private lateinit var binding: ActivityHomeBinding
    lateinit var mContext: Context
    lateinit var apiInterface: ApiInterface
    private var doubleBackToExit: Boolean = false
    private var mLocationSettingsRequest: LocationSettingsRequest? = null
    private lateinit var locationManager: LocationManager
    private var mLocationRequest: LocationRequest? = null

    // Allows class to cancel the location request if it exits the activity.
    // Typically, you use one cancellation source per lifecycle.
    private var isPermissionDialogNeeded = true
    val permissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
        arrayListOf<String>(
            PermissionUtils.NOTIFICATION,
            PermissionUtils.ACCESS_BACKGROUND_LOCATION,
            PermissionUtils.ACCESS_FINE_LOCATION,
            PermissionUtils.ACCESS_COARSE_LOCATION
        )
    else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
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

    private val locationUpdateViewModel by lazy {
        ViewModelProvider(this).get(LocationUpdateViewModel::class.java)
    }
    private var foregroundOnlyLocationServiceBound = false

    // Provides location updates for while-in-use feature.
    private var foregroundOnlyLocationService: ForegroundOnlyLocationService? = null

    // Listens for location broadcasts from ForegroundOnlyLocationService.
    private lateinit var foregroundOnlyBroadcastReceiver: ForegroundOnlyBroadcastReceiver

    // Monitors connection to the while-in-use service.
    private val foregroundOnlyServiceConnection = object : ServiceConnection {

        override fun onServiceConnected(name: ComponentName, service: IBinder) {
            val binder = service as ForegroundOnlyLocationService.LocalBinder
            foregroundOnlyLocationService = binder.service
            foregroundOnlyLocationServiceBound = true
        }

        override fun onServiceDisconnected(name: ComponentName) {
            foregroundOnlyLocationService = null
            foregroundOnlyLocationServiceBound = false
        }
    }

    val listener: GetAddressListener = object : GetAddressListener {
        override fun onGetAddress(mContext: Context, location: String, lat: Double, lng: Double) {
            Timber.tag(TAG).d("onGetAddress: %s", location)
            if (!GetSet.getUserId().isNullOrEmpty() && PrefUtils.getString(
                    Constants.TAG_USER_TYPE,
                    ""
                ).equals(Constants.TAG_TASKER) && com.app.lexone.api.AdminData.LIVE_TRACKING
            ) {
                SocketIO.sendLocations(mContext, location, lat, lng)
            }
        }
    }


    //Tecno
    var isSettingsIn = false
    var isAutoStartIn = false
    var pref: SharedPreferences? = null
    var SavedPref: SharedPreferences? = null
    var editor: SharedPreferences.Editor? = null

    var permissionDialog: Dialog? = null
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (PrefUtils.getBoolean(Constants.TAG_MUST_CHANGE_PASSWORD, false)) {
            val intent = Intent(this, com.app.lexone.ui.home.profile.ChangePasswordActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
            finish()
            return
        }
        Log.d(
            TAG,
            "Authorization: " + PrefUtils.getString(ApiConstants.TAG_AUTHORIZATION, "").toString()
        )
        val inflate: ActivityHomeBinding = ActivityHomeBinding.inflate(layoutInflater)
        binding = inflate
        setContentView(inflate.root)
        initValues()
        initView()

        if (PrefUtils.getString(Constants.TAG_USER_TYPE, "")
                .equals(Constants.TAG_TASKER) && com.app.lexone.api.AdminData.LIVE_TRACKING
        ) {
            createLocationRequest()
            buildLocationSettingsRequest()
            /*locationUpdateViewModel.receivingLocationUpdates.observe(
                this,
                Observer { receivingLocation ->

                }
            )*/
        } else {
            locationUpdateViewModel.stopLocationUpdates()
        }
    }

    /**
     * Uses a [com.google.android.gms.location.LocationSettingsRequest.Builder] to build
     * a [com.google.android.gms.location.LocationSettingsRequest] that is used for checking
     * if a device has the needed location settings.
     */
    private fun buildLocationSettingsRequest() {
        val builder = LocationSettingsRequest.Builder()
        try {
            builder.addLocationRequest(MyLocationManager.getInstance(this).getLocationRequest())
        } catch (e: Exception) {
            e.printStackTrace()
        }
        mLocationSettingsRequest = builder.build()
    }

    private fun initValues() {
        mContext = this
        apiInterface = com.app.lexone.api.ApiClient.createService(ApiInterface::class.java)
        locationManager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        foregroundOnlyBroadcastReceiver = ForegroundOnlyBroadcastReceiver()

        SavedPref =
            applicationContext.getSharedPreferences(
                "SavedPref",
                MODE_PRIVATE
            )

    }

    private fun initView() {
        binding.bottomNavigation.itemIconTintList = null
        binding.bottomNavigation.setOnNavigationItemSelectedListener { item ->
            when (item.itemId) {
                R.id.menuHome -> {
                    setNavigationIcon(item)
                    setHomeFragment()
                }
                R.id.menuCategory -> {
                    setNavigationIcon(item)
                    if (PrefUtils.getString(Constants.TAG_USER_TYPE, "")
                            .equals(Constants.TAG_USER)
                    ) {
                        // Client second tab: "Mis documentos" (was categories).
                        changeFragment(
                            com.app.lexone.ui.home.documents.ClientDocumentsFragment(),
                            com.app.lexone.ui.home.documents.ClientDocumentsFragment::class.java.simpleName
                        )
                    } else {
                        changeFragment(
                            BrowseTaskFragment(),
                            BrowseTaskFragment::class.java.simpleName
                        )
                        EventBus.getDefault()
                            .post(ProfileVerifiedEvent(GetSet.getProfileVerified()))
                    }
                }
                R.id.menuChat -> {
                    setNavigationIcon(item)
                    changeFragment(
                        ChatFragment(),
                        ChatFragment::class.java.simpleName
                    )
                }
                R.id.menuProfile -> {
                    setNavigationIcon(item)
                    changeFragment(
                        ProfileFragment(),
                        ProfileFragment::class.java.simpleName
                    )
                }
            }
            setNavigationIcon(item)

            true
        }
        if (PrefUtils.getString(Constants.TAG_USER_TYPE, "")
                .equals(Constants.TAG_USER)
        ) {
            binding.bottomNavigation.menu.getItem(1).icon =
                ContextCompat.getDrawable(mContext, R.drawable.documents_gray)
        } else {
            binding.bottomNavigation.menu.getItem(1).icon =
                ContextCompat.getDrawable(mContext, R.drawable.browse_task_gray)
        }
        if (PrefUtils.getString(Constants.TAG_USER_TYPE, "").equals(Constants.TAG_USER)) {
            binding.bottomNavigation.menu.getItem(1).title = getString(R.string.my_documents)
        }
        binding.bottomNavigation.menu.getItem(0).icon = selectedNavIcon(R.drawable.home_color)
        setHomeFragment()
    }

    private fun setHomeFragment() {
        when (PrefUtils.getString(Constants.TAG_USER_TYPE, "")) {
            Constants.TAG_USER -> {
                // Client home is the AI lawyer chat, with admin banners on top.
                changeFragment(
                    FindLawyerFragment.newInstance(home = true),
                    HOME_CHAT_TAG
                )
            }
            Constants.TAG_DESPACHO -> {
                changeFragment(
                    DespachoDashboardFragment(),
                    DespachoDashboardFragment::class.java.simpleName
                )
            }
            else -> {
                changeFragment(
                    DashboardFragment(),
                    DashboardFragment::class.java.simpleName
                )
                EventBus.getDefault().post(ProfileVerifiedEvent(GetSet.getProfileVerified()))
            }
        }
    }


    private fun setNavigationIcon(menuItem: MenuItem) {
        resetIcons()
        when (menuItem.itemId) {
            R.id.menuHome -> {
                menuItem.icon = selectedNavIcon(R.drawable.home_color)
            }
            R.id.menuCategory -> {
                if (PrefUtils.getString(Constants.TAG_USER_TYPE, "")
                        .equals(Constants.TAG_USER)
                ) {
                    menuItem.icon = selectedNavIcon(R.drawable.documents_color)
                } else {
                    menuItem.icon =
                        selectedNavIcon(R.drawable.browse_task_color)
                }
            }
            R.id.menuChat -> {
                menuItem.icon = selectedNavIcon(R.drawable.chat_color)
            }
            R.id.menuProfile -> {
                menuItem.icon = selectedNavIcon(R.drawable.profile_color)
            }
        }
    }

    /** Selected bottom-nav icon tinted legal blue (source PNGs are legacy green). */
    private fun selectedNavIcon(@DrawableRes resId: Int): Drawable? =
        ContextCompat.getDrawable(mContext, resId)?.mutate()?.apply {
            setTint(ContextCompat.getColor(mContext, R.color.colorNavSelected))
        }

    private fun resetIcons() {
        binding.bottomNavigation.itemIconTintList = null
        binding.bottomNavigation.menu.getItem(0).icon =
            ContextCompat.getDrawable(mContext, R.drawable.home_gray)
        if (PrefUtils.getString(Constants.TAG_USER_TYPE, "")
                .equals(Constants.TAG_USER)
        ) {
            binding.bottomNavigation.menu.getItem(1).icon =
                ContextCompat.getDrawable(mContext, R.drawable.documents_gray)
        } else {
            binding.bottomNavigation.menu.getItem(1).icon =
                ContextCompat.getDrawable(mContext, R.drawable.browse_task_gray)
        }
        binding.bottomNavigation.menu.getItem(2).icon =
            ContextCompat.getDrawable(mContext, R.drawable.chat_gray)
        binding.bottomNavigation.menu.getItem(3).icon =
            ContextCompat.getDrawable(mContext, R.drawable.profile_gray)
    }

    private fun changeFragment(fragment: Fragment?, tagFragmentName: String) {
        val mFragmentManager = supportFragmentManager
        val fragmentTransaction: FragmentTransaction = mFragmentManager.beginTransaction()
        val currentFragment = mFragmentManager.primaryNavigationFragment
        if (currentFragment != null) {
            fragmentTransaction.hide(currentFragment)
        }
        var fragmentTemp = mFragmentManager.findFragmentByTag(tagFragmentName)
        if (fragmentTemp == null && fragment != null && !fragment.isAdded) {
            fragmentTemp = fragment
            fragmentTransaction.add(R.id.fragmentContainer, fragmentTemp, tagFragmentName)
        } else {
            if (fragmentTemp != null) {
                fragmentTransaction.show(fragmentTemp)
            }
        }
        fragmentTransaction.setPrimaryNavigationFragment(fragmentTemp)
        fragmentTransaction.setReorderingAllowed(true)
        fragmentTransaction.commitNowAllowingStateLoss()
    }

    fun goToCategory() {
        resetIcons()
        val menu: Menu = binding.bottomNavigation.menu
        val menuItem = menu.findItem(R.id.menuCategory)
        if (PrefUtils.getString(Constants.TAG_USER_TYPE, "")
                .equals(Constants.TAG_USER)
        ) {
            menuItem.icon = ContextCompat.getDrawable(mContext, R.drawable.categories_color)
            changeFragment(
                CategoryFragment(),
                CategoryFragment::class.java.simpleName
            )
        } else {
            menuItem.icon =
                ContextCompat.getDrawable(mContext, R.drawable.browse_task_color)
            changeFragment(
                BrowseTaskFragment(),
                BrowseTaskFragment::class.java.simpleName
            )
        }
    }

    fun setFindLawyerFragment() {
        changeFragment(
            FindLawyerFragment(),
            FindLawyerFragment::class.java.simpleName
        )
    }

    private fun createLocationRequest() {
        mLocationRequest = LocationRequest.create()?.apply {
            interval = LocationHelper.UPDATE_INTERVAL_IN_MILLISECONDS
            fastestInterval = LocationHelper.FASTEST_UPDATE_INTERVAL_IN_MILLISECONDS
            priority = LocationRequest.PRIORITY_HIGH_ACCURACY
        }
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
                startLocationUpdates()
            }

            task.addOnFailureListener { exception ->
                if (exception is ResolvableApiException) {
                    // Location settings are not satisfied, but this can be fixed
                    // by showing the user a dialog.
                    try {
                        // Show the dialog by calling startResolutionForResult(),
                        // and check the result in onActivityResult().
                        exception.startResolutionForResult(
                            this@HomeActivity,
                            PermissionUtils.REQUEST_CHECK_SETTINGS_GPS
                        )
                    } catch (sendEx: IntentSender.SendIntentException) {
                        // Ignore the error.
                    }
                }
            }
        }
    }

    private fun startLocationUpdates() {
//        locationUpdateViewModel.startLocationUpdates()
        Timber.tag(TAG).d("startLocationUpdates: %b", (foregroundOnlyLocationService == null))
        foregroundOnlyLocationService?.subscribeToLocationUpdates()
            ?: Timber.d(TAG, "Service Not Bound")
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == PermissionUtils.REQUEST_CHECK_SETTINGS_GPS) {
            when (resultCode) {
                Activity.RESULT_OK -> {
                    checkLocation()
                }
                Activity.RESULT_CANCELED -> {
                    locationUpdateViewModel.stopLocationUpdates()
                    checkLocation()
                }
            }
        }
    }

    private fun bindService() {
        val serviceIntent = Intent(this, ForegroundOnlyLocationService::class.java)
        bindService(serviceIntent, foregroundOnlyServiceConnection, Context.BIND_AUTO_CREATE)
    }

    private fun unBindService() {
        if (foregroundOnlyLocationServiceBound) {
            unbindService(foregroundOnlyServiceConnection)
            foregroundOnlyLocationServiceBound = false
        }
    }

    private fun registerReceiver() {
        LocalBroadcastManager.getInstance(this).registerReceiver(
            foregroundOnlyBroadcastReceiver,
            IntentFilter(
                ForegroundOnlyLocationService.ACTION_FOREGROUND_ONLY_LOCATION_BROADCAST
            )
        )
    }

    private fun unregisterReceiver() {
        LocalBroadcastManager.getInstance(this).unregisterReceiver(
            foregroundOnlyBroadcastReceiver
        )
    }

    override fun onStart() {
        super.onStart()
        if (com.app.lexone.api.AdminData.LIVE_TRACKING) {
            bindService()
        }
    }

    override fun onResume() {
        super.onResume()
        if (com.app.lexone.api.AdminData.LIVE_TRACKING) {
            registerReceiver()
        }


        if (checkOverLayPermission()) {
            if (Build.BRAND.equals("TECNO", ignoreCase = true)) {
                enableProtectesApps()
            }
        }

        if (isSettingsIn) {
            if (Build.BRAND.equals("TECNO", ignoreCase = true)) {
                enableAutoStart()
            }
        }


        if (PrefUtils.getString(Constants.TAG_USER_TYPE, "")
                .equals(Constants.TAG_TASKER)
        ) {
            getUserProfile()
            if (com.app.lexone.api.AdminData.LIVE_TRACKING && isPermissionDialogNeeded)
                checkLocation()
        }
    }

    override fun onPause() {
        if (com.app.lexone.api.AdminData.LIVE_TRACKING) {
            unregisterReceiver()
        }
        super.onPause()
    }

    override fun onStop() {
        if (com.app.lexone.api.AdminData.LIVE_TRACKING) {
            unBindService()
        }
        super.onStop()
    }

    override fun onDestroy() {
        super.onDestroy()
        // Stops location updates if background permissions aren't approved. The FusedLocationClient
        // won't trigger any PendingIntents with location updates anyway if you don't have the
        // background permission approved, but it's best practice to unsubscribing anyway.
        // To simplify the sample, we are unsubscribing from updates here in the Fragment, but you
        // could do it at the Activity level if you want to continue receiving location updates
        // while the user is moving between Fragments.
        if (locationUpdateViewModel.receivingLocationUpdates.value == true) {
            locationUpdateViewModel.stopLocationUpdates()
            /*if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                if ((this.hasPermission(Manifest.permission.ACCESS_BACKGROUND_LOCATION))) {
                    locationUpdateViewModel.stopLocationUpdates()
                }
            } else {
                locationUpdateViewModel.stopLocationUpdates()
            }*/
        }
        unsubscribeLocationUpdates()
    }


    @SuppressLint("CommitPrefEdits")
    private fun enableProtectesApps() {
        Log.d("tag", "enableAutoStart: " + Build.BRAND)
        pref = getSharedPreferences("MyPref", 0)
        editor =
            pref!!.edit()
        isSettingsIn =
            pref!!.getBoolean("isSettingsIn", false)
        if (!isSettingsIn) {
            val builder = AlertDialog.Builder(this@HomeActivity)
            val viewGroup: ViewGroup = findViewById(android.R.id.content)
            val dialogView = LayoutInflater.from(viewGroup.context)
                .inflate(R.layout.dialog_overlay_permission_call, viewGroup, false)
            builder.setView(dialogView)
            val alertDialog = builder.create()
            alertDialog.window!!.setBackgroundDrawable(ColorDrawable(resources.getColor(R.color.colorTransparent)))
            val allowButton = dialogView.findViewById<Button>(R.id.btnAllow)
            val denyButton = dialogView.findViewById<Button>(R.id.btnDeny)
            allowButton.setOnClickListener {
                editor!!.putBoolean("isSettingsIn", true)
                editor!!.apply()
                val intent = Intent()
                // com.cyin.himgr.widget.activity.MainSettingGpActivity
                intent.setClassName(
                    "com.transsion.phonemaster",
                    "com.cyin.himgr.widget.activity.MainSettingGpActivity"
                )
                startActivity(intent)
                alertDialog.dismiss()
            }
            denyButton.setOnClickListener {
                alertDialog.dismiss()
                if (!checkOverLayPermission()) {
                    openPermissionDialog()
                    //            miOverLayPermission();
                }
            }
            alertDialog.show()
            /*
            new AlertDialog.Builder(MainActivity.this).setTitle(Build.MANUFACTURER + " Protected Apps")
                    .setMessage(
                            String.format("%s requires to be enabled in 'Protected Apps' to function properly.%n", this.getString(io.antmedia.android.R.string.app_name)))
                    .setPositiveButton("ALLOW", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            editor.putBoolean("isSettingsIn", true);
                            editor.commit();
                            Intent intent = new Intent();
                            // com.cyin.himgr.widget.activity.MainSettingGpActivity
                            intent.setClassName("com.transsion.phonemaster",
                                    "com.cyin.himgr.widget.activity.MainSettingGpActivity");
                            startActivity(intent);
                        }
                    })
                    .show();
*/
        }
    }


    private fun checkOverLayPermission(): Boolean {
        //Android M Or Over
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val isOverLayEnabled = Settings.canDrawOverlays(this)
            if (isOverLayEnabled) editor!!.putBoolean(
                "popup_window_permission",
                false
            ).apply()
            return isOverLayEnabled
        }
        return true
    }

    var dialogOverLayPermission: DialogOverLayPermission? = null
    private fun openPermissionDialog() {
        Log.e(
            "permissionPopu",
            "-" + pref!!.getBoolean(
                "popup_window_permission",
                true
            )
        )
        if (SavedPref!!.getBoolean(
                "popup_window_permission",
                true
            )
        ) {
            if (dialogOverLayPermission != null && !dialogOverLayPermission!!.isAdded()) {
                dialogOverLayPermission!!.show(supportFragmentManager, "PermissionDialog")
            }
        }
    }

    private fun enableAutoStart() {
        Log.d("tag", "enableAutoStart: " + Build.BRAND)
        pref = getSharedPreferences("MyPref", 0)
        editor =
            pref!!.edit()
        isAutoStartIn =
            pref!!.getBoolean("isAutoStartIn", false)
        if (!isAutoStartIn) {
            val builder = AlertDialog.Builder(this@HomeActivity)
            val viewGroup: ViewGroup = findViewById(android.R.id.content)
            val dialogView: View = LayoutInflater.from(viewGroup.context)
                .inflate(R.layout.dialog_overlay_permission_autostart, viewGroup, false)
            builder.setView(dialogView)
            val alertDialog = builder.create()
            alertDialog.window!!.setBackgroundDrawable(ColorDrawable(resources.getColor(R.color.colorTransparent)))
            val allowButton = dialogView.findViewById<Button>(R.id.btnAllow)
            val denyButton = dialogView.findViewById<Button>(R.id.btnDeny)
            allowButton.setOnClickListener {
                editor!!.putBoolean("isAutoStartIn", true)
                editor!!.apply()
                val intent = Intent()
                // com.cyin.himgr.widget.activity.MainSettingGpActivity
                intent.setClassName(
                    "com.transsion.phonemaster",
                    "com.cyin.himgr.widget.activity.MainActivity"
                )
                startActivity(intent)
                alertDialog.dismiss()
            }
            denyButton.setOnClickListener {
                alertDialog.dismiss()
                if (!checkOverLayPermission()) {
                    openPermissionDialog()
                    //            miOverLayPermission();
                }
            }
            alertDialog.show()
            /*
            new AlertDialog.Builder(MainActivity.this).setTitle(Build.MANUFACTURER + " Protected Apps")
                    .setMessage(
                            String.format("%s requires to be enabled in 'Protected Apps' to function properly.%n", this.getString(io.antmedia.android.R.string.app_name)))
                    .setPositiveButton("ALLOW", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            editor.putBoolean("isSettingsIn", true);
                            editor.commit();
                            Intent intent = new Intent();
                            // com.cyin.himgr.widget.activity.MainSettingGpActivity
                            intent.setClassName("com.transsion.phonemaster",
                                    "com.cyin.himgr.widget.activity.MainSettingGpActivity");
                            startActivity(intent);
                        }
                    })
                    .show();
*/
        }
    }


    private fun unsubscribeLocationUpdates() {
        foregroundOnlyLocationService?.unsubscribeToLocationUpdates()
    }

    private fun checkLocation() {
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
                                    this@HomeActivity,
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
    }

    private fun getLocationUpdates() {
        if (!checkGPS()) {
            turnGPSOn()
        } else {
            Timer().schedule(object : TimerTask() {
                override fun run() {
                    runOnUiThread(Runnable {
                        startLocationUpdates()
                    })
                }
            }, 1000)
        }
    }

    private fun getUserProfile() {
        val requestMap: HashMap<String, String> = HashMap()
        requestMap[Constants.TAG_USER_ID] = GetSet.getUserId()
        requestMap[Constants.TAG_LANGUAGE_TYPE] =
            LocaleManager.getLanguageCode(mContext).toString()
        val call: Call<ProfileResponse> =
            if (PrefUtils.getString(Constants.TAG_USER_TYPE, "")
                    .equals(Constants.TAG_USER)
            ) {
                apiInterface.userProfile(requestMap)
            } else {
                apiInterface.getTaskerProfile(requestMap)
            }
        call.enqueue(object : Callback<ProfileResponse> {
            override fun onResponse(
                call: Call<ProfileResponse>,
                response: Response<ProfileResponse>
            ) {
                if (response.isSuccessful) {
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
                        PrefUtils.save(
                            Constants.TAG_CHAT_NOTIFICATION,
                            profileResponse.chatNotification
                        )
                        PrefUtils.save(
                            Constants.TAG_BOOKING_NOTIFICATION,
                            profileResponse.bookingNotification
                        )
                        PrefUtils.save(Constants.TAG_BOOKING_EMAIL, profileResponse.bookingEmail)
                        PrefUtils.save(Constants.TAG_PAYMENT_EMAIL, profileResponse.paymentEmail)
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

                        GetSet.setUserId(PrefUtils.getString(Constants.TAG_USER_ID, "").toString())
                        GetSet.setName(PrefUtils.getString(Constants.TAG_NAME, "").toString())
                        GetSet.setEmail(PrefUtils.getString(Constants.TAG_EMAIL, "").toString())
                        GetSet.setMobile(PrefUtils.getString(Constants.TAG_MOBILE, "").toString())
                        GetSet.setUserImage(
                            PrefUtils.getString(Constants.TAG_USER_IMAGE, "").toString()
                        )
                        GetSet.setRating(PrefUtils.getFloat(Constants.TAG_RATING, 0F))
                        GetSet.setLoggedIn(PrefUtils.getBoolean(Constants.TAG_IS_LOGGED_IN, false))
                        if (PrefUtils.getString(Constants.TAG_USER_TYPE, "")
                                .equals(Constants.TAG_TASKER)
                        ) {
                            PrefUtils.save(
                                Constants.TAG_LOCATION,
                                if (profileResponse.location != null) profileResponse.location else ""
                            )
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
                            GetSet.setLocation(
                                PrefUtils.getString(Constants.TAG_LOCATION, "").toString()
                            )
                            GetSet.setAbout(
                                PrefUtils.getString(Constants.TAG_ABOUT, "").toString()
                            )
                            GetSet.setStripePublicKey(
                                PrefUtils.getString(Constants.TAG_STRIPE_PUBLIC_KEY, "").toString()
                            )
                            GetSet.setStripePrivateKey(
                                PrefUtils.getString(Constants.TAG_STRIPE_PRIVATE_KEY, "").toString()
                            )
                            PrefUtils.save(
                                Constants.TAG_PROFILE_VERIFIED,
                                profileResponse.profileVerified
                            )
                            GetSet.setProfileVerified(
                                PrefUtils.getBoolean(Constants.TAG_PROFILE_VERIFIED, false)
                            )
                            /*PrefUtils.save(
                                Constants.TAG_PAYMENT_VERIFIED,
                                profileResponse.paymentVerified
                            )
                            GetSet.setPaymentVerified(
                                PrefUtils.getBoolean(Constants.TAG_PAYMENT_VERIFIED, false)
                            )*/
                            PrefUtils.save(
                                Constants.TAG_WORK_MODE,
                                profileResponse.workMode
                            )
                            GetSet.setWorkMode(
                                PrefUtils.getBoolean(Constants.TAG_WORK_MODE, false)
                            )
                            PrefUtils.save(
                                Constants.TAG_STRIPE_URL,
                                profileResponse.stripeUrl.toString()
                            )
                            PrefUtils.save(
                                Constants.TAG_PLAN,
                                profileResponse.plan ?: ""
                            )
                            GetSet.setStripeUrl(profileResponse.stripeUrl.toString())
                            GetSet.setPlan(profileResponse.plan ?: "")
                        }
                    } else if (profileResponse?.statusCode == ApiConstants.UNAUTHORIZED) {
                        AppUtils.makeToast(profileResponse.message)
                        GetSet.logout(this@HomeActivity)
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
            }

        })
    }

    override fun onNetworkStateChanged(isConnected: Boolean) {
        AppUtils.showNoInternetSnack(
            this@HomeActivity,
            binding.parentLay,
            isConnected
        )
    }

    override fun onBackPressed() {
        val fragment = supportFragmentManager.primaryNavigationFragment
        if (fragment is FindLawyerFragment) {
            setHomeFragment()
            return
        }

        if (doubleBackToExit) {
            super.onBackPressed()
            return
        }
        this.doubleBackToExit = true
        Toast.makeText(this, getString(R.string.press_again_to_exit), Toast.LENGTH_SHORT).show()
        Handler().postDelayed({ doubleBackToExit = false }, 2000)
    }

    /**
     * Receiver for location broadcasts from [ForegroundOnlyLocationService].
     */
    private inner class ForegroundOnlyBroadcastReceiver : BroadcastReceiver() {

        override fun onReceive(context: Context, intent: Intent) {
            val location = intent.getParcelableExtra<Location>(
                ForegroundOnlyLocationService.EXTRA_LOCATION
            )
            if (location != null) {
                if (com.app.lexone.api.AdminData.LIVE_TRACKING) {
                    LocationHelper.getAddressFromLatLng(
                        mContext,
                        location.latitude,
                        location.longitude,
                        listener,
                        LocaleManager.getLocale(mContext.resources)
                    )
                }
            }
        }
    }
}
