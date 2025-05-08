package com.app.tudoayuda.ui.location

import android.Manifest
import android.animation.Animator
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.content.IntentSender.SendIntentException
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.*
import android.provider.Settings
import android.provider.Settings.Secure.LOCATION_MODE_HIGH_ACCURACY
import android.text.Editable
import android.text.TextUtils
import android.text.TextWatcher
import android.util.DisplayMetrics
import android.view.View
import android.view.animation.LinearInterpolator
import android.widget.Toast
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.ResolvableApiException
import com.google.android.gms.location.*
import com.google.android.gms.maps.*
import com.google.android.gms.maps.model.*
import com.google.android.gms.maps.model.JointType.ROUND
import com.google.android.gms.tasks.OnCompleteListener
import com.google.android.gms.tasks.OnFailureListener
import com.google.android.gms.tasks.OnSuccessListener
import com.google.android.gms.tasks.Task
import com.google.android.libraries.places.api.Places
import com.google.android.libraries.places.api.model.AutocompleteSessionToken
import com.google.android.libraries.places.api.model.Place
import com.google.android.libraries.places.api.net.FetchPlaceRequest
import com.google.android.libraries.places.api.net.FetchPlaceResponse
import com.google.android.libraries.places.api.net.PlacesClient
import com.app.tudoayuda.BuildConfig
import com.app.tudoayuda.R
import com.app.tudoayuda.api.ApiInterface
import com.app.tudoayuda.app.BaseActivity
import com.app.tudoayuda.databinding.ActivityMapsBinding
import com.app.tudoayuda.external.imageutils.ImageUtils
import com.app.tudoayuda.helper.LocaleManager
import com.app.tudoayuda.helper.SocketIO
import com.app.tudoayuda.helper.ThemeHelper
import com.app.tudoayuda.helper.callback.OnOkayCancelClicked
import com.app.tudoayuda.model.LocationType
import com.app.tudoayuda.model.PlaceAutocomplete
import com.app.tudoayuda.utils.*
import com.karumi.dexter.Dexter
import com.karumi.dexter.MultiplePermissionsReport
import com.karumi.dexter.PermissionToken
import com.karumi.dexter.listener.PermissionRequest
import com.karumi.dexter.listener.multi.MultiplePermissionsListener
import kotlinx.coroutines.*
import org.json.JSONObject
import timber.log.Timber
import java.lang.Runnable
import java.util.*
import kotlin.math.abs
import kotlin.math.atan


class MapsActivity : BaseActivity(), OnMapReadyCallback,
    PlaceAutocompleteAdapter.PlaceAutoCompleteInterface, SocketIO.ChatActivityListener,
    SocketIO.MapActivityListener {
    companion object {
        val TAG = MapsActivity::class.java.simpleName
        var BOUNDS: LatLngBounds = LatLngBounds(
            LatLng(0.0, 0.0),
            LatLng(0.0, 0.0)
        )
        var MYLOCATIONBOUNDS: LatLngBounds = LatLngBounds(
            LatLng(0.0, 0.0),
            LatLng(0.0, 0.0)
        )
    }

    private var isMarkerRotating: Boolean = false
    lateinit var binding: ActivityMapsBinding
    lateinit var mContext: Context
    private var mMap: GoogleMap? = null
    private var mCurrentLocation: Location? = null
    private var selectedLocation: String? = null
    private var myLocationClicked: Boolean = true
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private val KEY_REQUESTING_LOCATION_UPDATES = "requesting-location-updates"
    private val KEY_LOCATION = "location"
    private lateinit var mSettingsClient: SettingsClient
    private lateinit var mLocationRequest: LocationRequest
    private lateinit var mLocationSettingsRequest: LocationSettingsRequest
    private lateinit var mLocationCallback: LocationCallback
    private var mRequestingLocationUpdates = true
    private lateinit var locationManager: LocationManager
    private var center: LatLng = LatLng(0.0, 0.0)
    private var from: String? = null
    private var taskerId: String? = null
    var locationType: String? = null
    var movingCabMarker: Marker? = null
    private var location: String? = null
    private var lat: Double = 0.0
    private var lng: Double = 0.0
    private var destLocation: String? = null
    private var destLat: Double = 0.0
    private var destLng: Double = 0.0
    private var previousLatLng: LatLng? = null
    private var currentLatLng: LatLng? = null
    private var placesClient: PlacesClient? = null
    private var mAdapter: PlaceAutocompleteAdapter? = null
    private var placeSessionToken: AutocompleteSessionToken? = null
    private var isPlaceSelected: Boolean = false
    private var isLatLngBounSet: Boolean = false
    private var countryCode: String? = null
    var builder = LatLngBounds.Builder()
    var countryName: String? = null
    private var latLngList: MutableList<LatLng> = ArrayList()
    private var primaryPolyLine: Polyline? = null
    private var greyPolyLine: Polyline? = null
    var markerPoints: MutableList<LatLng> = ArrayList()
    private lateinit var apiInterface: ApiInterface
    var scope = MainScope()
    var getLocationJob: Job? = null
    private var isPermissionDialogNeeded = true
    var params: PictureInPictureParams? = null
    private var displayWidth: Int = 0
    private var displayHeight: Int = 0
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

    var polyLineAnimationListener: Animator.AnimatorListener = object : Animator.AnimatorListener {
        override fun onAnimationStart(animator: Animator) {}
        override fun onAnimationEnd(animator: Animator) {
            try {
                val blackLatLng = primaryPolyLine!!.points
                val greyLatLng = greyPolyLine!!.points
                greyLatLng.clear()
                greyLatLng.addAll(blackLatLng)
                blackLatLng.clear()
                primaryPolyLine!!.points = blackLatLng
                greyPolyLine!!.points = greyLatLng
                primaryPolyLine!!.zIndex = 2f
                animator.start()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        override fun onAnimationCancel(animator: Animator) {}
        override fun onAnimationRepeat(animator: Animator) {}
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMapsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        initValues()
        initView()
    }

    private fun initValues() {
        mContext = this

        apiInterface = com.app.tudoayuda.api.ApiClient.createService(ApiInterface::class.java)
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        mSettingsClient = LocationServices.getSettingsClient(this);
        locationManager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
//        Places.initialize(this, BuildConfig.API_KEY)
        Places.initialize(this, "AIzaSyCzjAg3-EaZC9AUwmfn1uxJ2rptBHBYhIU")
        placesClient = Places.createClient(this)
        placeSessionToken = AutocompleteSessionToken.newInstance()
        val displayMetrics = DisplayMetrics()
        windowManager.defaultDisplay.getMetrics(displayMetrics)
        displayWidth = displayMetrics.widthPixels
        displayHeight = displayMetrics.heightPixels

        if (intent.hasExtra(Constants.TAG_FROM)) {
            from = intent.getStringExtra(Constants.TAG_FROM)
        }
        if (from.equals(Constants.TAG_TRACK)) {
            locationType = intent.getStringExtra(Constants.TAG_LOCATION_TYPE)
            taskerId = intent.getStringExtra(Constants.TAG_TASKER_ID)
            if (locationType.equals(LocationType.Transport)) {
                location = intent.getStringExtra(Constants.TAG_LOCATION)
                lat = intent.getDoubleExtra(Constants.TAG_LAT, 0.0)
                lng = intent.getDoubleExtra(Constants.TAG_LON, 0.0)
                destLocation = intent.getStringExtra(Constants.TAG_DEST_LOCATION)
                destLat = intent.getDoubleExtra(Constants.TAG_DEST_LAT, 0.0)
                destLng = intent.getDoubleExtra(Constants.TAG_DEST_LON, 0.0)
            } else if (locationType.equals(LocationType.Home)) {
                destLocation = intent.getStringExtra(Constants.TAG_LOCATION)
                destLat = intent.getDoubleExtra(Constants.TAG_LAT, 0.0)
                destLng = intent.getDoubleExtra(Constants.TAG_LON, 0.0)
            }
            SocketIO.getInstance(this)?.setMapActivityListener(this)
        } else if (intent.hasExtra(Constants.TAG_LAT)) {
            lat = intent.getDoubleExtra(Constants.TAG_LAT, 0.0)
            lng = intent.getDoubleExtra(Constants.TAG_LON, 0.0)
        }
        initPictureInParams()
        if (lat != 0.0 && lng != 0.0) {
            myLocationClicked = false
        }
        if (intent.hasExtra(Constants.TAG_LOCATION)) {
            selectedLocation = intent.getStringExtra(Constants.TAG_LOCATION)
        }
        if (!selectedLocation.isNullOrEmpty()) {
            isPlaceSelected = true
        }
    }

    private fun initPictureInParams() {
        /*val rational = Rational(displayWidth, displayHeight)
        if (supportsPiPMode()) {
            params = PictureInPictureParams.Builder()
                .setAspectRatio(rational)
                .build()
        }*/
    }

    private fun initView() {
        enableShareButton(false)
        val mapFragment = supportFragmentManager
            .findFragmentById(R.id.mapFragment) as SupportMapFragment
        mapFragment.getMapAsync(this)
        mAdapter =
            PlaceAutocompleteAdapter(
                this,
                R.layout.layout_auto_complete,
                placesClient,
                this
            )
        binding.searchLay.edtSearch.setAdapter(mAdapter)
        binding.searchLay.edtSearch.hint =
            Editable.Factory.getInstance().newEditable(getString(R.string.search_your_location))
        binding.searchLay.edtSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(p0: CharSequence, p1: Int, p2: Int, p3: Int) {

            }

            override fun onTextChanged(char: CharSequence, p1: Int, p2: Int, p3: Int) {
                binding.searchLay.btnClear.visibility =
                    if (char.isNotEmpty()) View.VISIBLE else View.GONE
                placeSessionToken = AutocompleteSessionToken.newInstance()
            }

            override fun afterTextChanged(editable: Editable) {
                mAdapter?.getAutoComplete(editable.toString(), placeSessionToken, countryCode)
            }
        })

        binding.searchLay.btnClear.setOnClickListener(View.OnClickListener {
            binding.searchLay.edtSearch.text = Editable.Factory.getInstance().newEditable("")
        })

        when {
            from.equals(Constants.TAG_VIEW) -> {
                binding.toolBar.txtTitle.text = getString(R.string.location)
                binding.btnShare.visibility = View.GONE
                binding.btnCurrentLocation.visibility = View.GONE
            }
            from.equals(Constants.TAG_CHAT) -> {
                if (com.app.tudoayuda.api.AdminData.LIVE_TRACKING) {
                    binding.toolBar.txtTitle.text = getString(R.string.location)
                    binding.btnShare.visibility = View.VISIBLE
                    binding.btnShare.text = getString(R.string.share_now)
                    binding.btnCurrentLocation.visibility = View.VISIBLE
                    binding.searchLay.parentLay.visibility = View.VISIBLE
                }
            }
            from.equals(Constants.TAG_TRACK) -> {
                binding.btnShare.visibility = View.GONE
                binding.btnCurrentLocation.visibility = View.VISIBLE
                binding.searchLay.parentLay.visibility = View.GONE
                binding.iconIndicator.visibility = View.GONE
            }
            else -> {
                binding.toolBar.txtTitle.text = getString(R.string.location)
                binding.btnShare.visibility = View.VISIBLE
                binding.btnShare.text = getString(R.string.select_location)
                binding.btnCurrentLocation.visibility = View.VISIBLE
                binding.searchLay.parentLay.visibility = View.VISIBLE
            }
        }
        if (LocaleManager.isRTL()) {
            binding.toolBar.btnBack.rotation = 180F
        } else {
            binding.toolBar.btnBack.rotation = 0F
        }
        binding.toolBar.btnBack.setOnClickListener(View.OnClickListener { onBackPressed() })
        createLocationCallback()
        createLocationRequest()
        buildLocationSettingsRequest()
    }

    /**
     * Manipulates the map once available.
     * This callback is triggered when the map is ready to be used.
     * This is where we can add markers or lines, add listeners or move the camera. In this case,
     * we just add a marker near Sydney, Australia.
     * If Google Play services is not installed on the device, the user will be prompted to install
     * it inside the SupportMapFragment. This method will only be triggered once the user has
     * installed Google Play services and returned to the app.
     */
    override fun onMapReady(googleMap: GoogleMap) {
        mMap = googleMap
        setUpMap()
    }

    private fun setUpMap() {
        if (mMap != null) {//1
            if (ActivityCompat.checkSelfPermission(
                    this,
                    Manifest.permission.ACCESS_FINE_LOCATION
                ) != PackageManager.PERMISSION_GRANTED && ActivityCompat.checkSelfPermission(
                    this,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                // TODO: Consider calling
                //    ActivityCompat#requestPermissions
                // here to request the missing permissions, and then overriding
                //   public void onRequestPermissionsResult(int requestCode, String[] permissions,
                //                                          int[] grantResults)
                // to handle the case where the user grants the permission. See the documentation
                // for ActivityCompat#requestPermissions for more details.
                return
            }
            mMap?.isMyLocationEnabled = true
            mMap?.uiSettings?.isMyLocationButtonEnabled = false
            // 2
            fusedLocationClient.lastLocation.addOnSuccessListener(this) { location ->
                // Got last known location. In some rare situations this can be null.
                // 3
                mCurrentLocation = location
                when {
                    from.equals(Constants.TAG_VIEW) -> {
                        val currentLatLng = LatLng(lat, lng)
                        mMap?.animateCamera(
                            CameraUpdateFactory.newLatLngZoom(
                                currentLatLng,
                                LocationHelper.DEFAULT_MAP_ZOOM
                            )
                        )
                    }
                    from.equals(Constants.TAG_TRACK) -> {
                        if (PrefUtils.getString(Constants.TAG_USER_TYPE, "")
                                .equals(Constants.TAG_USER)
                        ) {
                            if (locationType.equals(LocationType.Transport)) {
                                val pickupLatLng = LatLng(lat, lng)
                                val dropLatLng = LatLng(destLat, destLng)
                                updateMarkers(pickupLatLng, dropLatLng)
                                getDistanceMatrix(pickupLatLng, dropLatLng)
                                getLocationJob = getLocationJob()
                                getLocationJob?.start()
                            } else if (locationType.equals(LocationType.Home)) {
                                getLocationJob = getLocationJob()
                                getLocationJob?.start()
                                Timer().schedule(object : TimerTask() {
                                    override fun run() {
                                        runOnUiThread(Runnable {
                                            AppUtils.hideSoftKeyBoard(this@MapsActivity)
                                            val pickupLatLng = LatLng(lat, lng)
                                            val dropLatLng = LatLng(destLat, destLng)
                                            updateMarkers(pickupLatLng, dropLatLng)
                                            getDistanceMatrix(pickupLatLng, dropLatLng)
                                        })
                                    }
                                }, 1000)
                            }
                        } else {
                            val pickupLatLng = LatLng(lat, lng)
                            val dropLatLng = LatLng(destLat, destLng)
                            updateMarkers(pickupLatLng, dropLatLng)
                        }
                    }
                    lat != 0.0 && lng != 0.0 -> {
                        binding.searchLay.edtSearch.text = Editable.Factory.getInstance()
                            .newEditable(if (selectedLocation != null) selectedLocation else "")
                        val currentLatLng = LatLng(lat, lng)
                        mMap?.animateCamera(
                            CameraUpdateFactory.newLatLngZoom(
                                currentLatLng,
                                LocationHelper.DEFAULT_MAP_ZOOM
                            )
                        )
                    }
                    location != null -> {
                        val currentLatLng = LatLng(location.latitude, location.longitude)
                        mMap?.animateCamera(
                            CameraUpdateFactory.newLatLngZoom(
                                currentLatLng,
                                LocationHelper.DEFAULT_MAP_ZOOM
                            )
                        )
                    }
                }
            }

            val themePref = AppUtils.getThemePref(applicationContext)
            val theme = themePref.getString(AppPref.TAG_THEME_PREF, ThemeHelper.DEFAULT_MODE)
            if (!TextUtils.isEmpty(theme) && theme.equals(ThemeHelper.DARK_MODE)) {
                val style = MapStyleOptions.loadRawResourceStyle(this, R.raw.mapstyle_night)
                mMap?.setMapStyle(style)
            } else {
                if (AppCompatDelegate.getDefaultNightMode() == AppCompatDelegate.MODE_NIGHT_YES) {
                    val style = MapStyleOptions.loadRawResourceStyle(this, R.raw.mapstyle_night)
                    mMap?.setMapStyle(style)
                }
            }

            mMap?.setOnCameraIdleListener(GoogleMap.OnCameraIdleListener {
                if (ActivityCompat.checkSelfPermission(
                        this@MapsActivity,
                        Manifest.permission.ACCESS_FINE_LOCATION
                    ) == PackageManager.PERMISSION_GRANTED && ActivityCompat.checkSelfPermission(
                        this@MapsActivity,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    ) == PackageManager.PERMISSION_GRANTED
                ) {
                    try {
                        center = mMap?.cameraPosition?.target!!
                        BOUNDS = mMap?.projection?.visibleRegion?.latLngBounds!!
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }

                    if (from.equals(Constants.TAG_TRACK)) {

                    } else if (!isPlaceSelected) {
                        lat = center.latitude
                        lng = center.longitude
                        mMap?.clear()
                        if (com.app.tudoayuda.api.AdminData.LIVE_TRACKING) {
                            // GetLocationFromLatLng
                            if (Geocoder.isPresent()) {
                                val geocoder = Geocoder(
                                    this@MapsActivity,
                                    LocaleManager.getLocale(mContext.resources)
                                )
                                var addresses: MutableList<Address> = ArrayList()
                                try {
                                    addresses = geocoder.getFromLocation(lat, lng, 1) as MutableList<Address>
                                    if (!addresses.isNullOrEmpty()) {
                                        if (addresses[0].countryCode != null) {
                                            setCurrentLocationBounds(addresses[0].countryCode)
                                        }
                                        if (addresses[0].getAddressLine(1) != null)
                                            selectedLocation = (addresses[0].getAddressLine(0)
                                                .toString() + ", " + addresses[0].getAddressLine(1) + ", " +
                                                    addresses[0].countryName)
                                        else selectedLocation =
                                            addresses[0].getAddressLine(0).toString() + ", " +
                                                    addresses[0].countryName
                                        binding.searchLay.edtSearch.setText(selectedLocation)
                                        binding.searchLay.edtSearch.dismissDropDown()
                                        binding.searchLay.edtSearch.clearFocus()
                                        enableShareButton(true)
                                    }
                                } catch (e: java.lang.Exception) {
                                    e.printStackTrace()
                                    getLocationFromAPI(LocaleManager.getLocale(mContext.resources))
                                }
                            } else {
                                getLocationFromAPI(LocaleManager.getLocale(mContext.resources))
                            }
                        } else {
                            mMap?.clear()
                            enableShareButton(true)
                        }
                    } else {
                        lat = center.latitude
                        lng = center.longitude
                        mMap?.clear()
                        enableShareButton(true)
                    }
                    isPlaceSelected = false
                }
            })

            mMap?.setOnCameraMoveListener(GoogleMap.OnCameraMoveListener {
                enableShareButton(false)
            })
        }
    }

    private fun setCurrentLocationBounds(mCountryCode: String) {
        if (!isLatLngBounSet) {
            isLatLngBounSet = true
            MYLOCATIONBOUNDS = mMap?.projection?.visibleRegion?.latLngBounds!!
            countryCode = mCountryCode
        }
    }

    private fun initMapPosition() {
        try {
            // begin new code:
            val width = displayWidth
            val height = displayHeight
            val padding = (width * 0.12).toInt() // offset from edges of the map 12% of screen
            val bounds = builder.build()
            val cu = CameraUpdateFactory.newLatLngBounds(bounds, width, height, padding)
            mMap?.moveCamera(cu)
            mMap?.animateCamera(cu)
//            mMap?.setMaxZoomPreference(19.5f)
        } catch (e: java.lang.Exception) {
            Timber.tag(TAG).e("initMapPosition: %s", e.message)
        }

    }

    private fun getLocationJob(): Job {
        //start the loop
        return scope.launch {
            while (isActive) {
                getTaskerLocation()
                delay(LocationHelper.FASTEST_UPDATE_INTERVAL_IN_MILLISECONDS)
            }
        }
    }

    private fun getTaskerLocation() {
        val jsonObject = JSONObject()
        jsonObject.put(Constants.TAG_TYPE, SocketIO.GET_LOCATION)
        jsonObject.put(Constants.TAG_USER_ID, GetSet.getUserId())
        jsonObject.put(Constants.TAG_TASKER_ID, taskerId)
        SocketIO.getInstance(mContext)?.sendSocket(jsonObject)
    }

    override fun onReceiveMessage(jsonObject: JSONObject) {
        val type = jsonObject.getString(Constants.TAG_TYPE)
        runOnUiThread(Runnable {
            if (type == SocketIO.GET_LOCATION) {
                lat = jsonObject.optString(Constants.TAG_LAT, "0.0").toDouble()
                lng = jsonObject.optString(Constants.TAG_LON, "0.0").toDouble()
                location = jsonObject.optString(Constants.TAG_LOCATION, "")
                updateArriving(LatLng(lat, lng))
            }
        })
    }

    private fun addCarMarkerAndGet(latLng: LatLng): Marker? {
        return mMap?.addMarker(
            MarkerOptions()
                .position(
                    latLng
                )
                .anchor(0.5f, 0.5f)
                .flat(true)
                .icon(BitmapDescriptorFactory.fromResource(R.drawable.car))
        )
    }

    private fun updateArriving(
        latLng: LatLng
    ) {
        if (movingCabMarker == null) {
            movingCabMarker = addCarMarkerAndGet(latLng)
        }
        /*if (previousLatLng == null) {
            currentLatLng = latLng
            previousLatLng = currentLatLng
            movingCabMarker?.position = currentLatLng
            movingCabMarker?.setAnchor(0.5f, 0.5f)
//            animateCamera(currentLatLng!!)
        } else {
            previousLatLng = currentLatLng
            currentLatLng = latLng
            val valueAnimator = carAnimator()
            valueAnimator.addUpdateListener { va ->
                if (currentLatLng != null && previousLatLng != null) {
                    val multiplier = va.animatedFraction
                    val nextLocation = LatLng(
                        multiplier * currentLatLng!!.latitude + (1 - multiplier) * previousLatLng!!.latitude,
                        multiplier * currentLatLng!!.longitude + (1 - multiplier) * previousLatLng!!.longitude
                    )
                    movingCabMarker?.position = nextLocation
                    val rotation = getBearing(previousLatLng!!, nextLocation)
                    if (!rotation.isNaN()) {
                        movingCabMarker?.rotation = rotation
                    }
                    movingCabMarker?.setAnchor(0.5f, 0.5f)
//                    animateCamera(nextLocation)
                }
            }
            valueAnimator.start()
        }*/
        try {
            val startPosition = movingCabMarker?.position
            val endPosition = latLng
            if (startPosition != null && endPosition != null && startPosition.latitude != endPosition.latitude) {
                var carAnimator: ValueAnimator = carAnimator()
                carAnimator.addUpdateListener { valueAnimator ->
                    val prevLoc =
                        Location(LocationManager.GPS_PROVIDER)
                    prevLoc.latitude = startPosition.latitude
                    prevLoc.longitude = startPosition.longitude
                    val newLoc =
                        Location(LocationManager.GPS_PROVIDER)
                    newLoc.latitude = endPosition.latitude
                    newLoc.longitude = endPosition.longitude

                    val changeInLocation = prevLoc.distanceTo(newLoc)
                    if (changeInLocation > 2) {
//                        Timber.tag(TAG).d("updateArriving: %s", changeInLocation.toString())
                        val multiplier = valueAnimator.animatedFraction
                        lng =
                            multiplier * endPosition.longitude + (1 - multiplier) * startPosition.longitude
                        lat =
                            multiplier * endPosition.latitude + (1 - multiplier) * startPosition.latitude
                        val nextLocation = LatLng(lat, lng)
                        movingCabMarker?.position = nextLocation
                        movingCabMarker?.setAnchor(0.5f, 0.5f)
                        val rotation = getBearing(startPosition, endPosition)
                        movingCabMarker!!.rotation = rotation
                    }
//                    animateCamera(nextLocation)
                }
                carAnimator.start()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    //Method for finding bearing between two points
    private fun getBearing(begin: LatLng, end: LatLng): Float {
        val lat = Math.abs(begin.latitude - end.latitude)
        val lng = Math.abs(begin.longitude - end.longitude)
        var bearing: Float = -1F
        if (begin.latitude < end.latitude && begin.longitude < end.longitude) {
            bearing = (Math.toDegrees(Math.atan(lng / lat)).toFloat())
        } else if (begin.latitude >= end.latitude && begin.longitude < end.longitude) {
            bearing = ((90 - Math.toDegrees(Math.atan(lng / lat))) + 90).toFloat()
        } else if (begin.latitude >= end.latitude && begin.longitude >= end.longitude) {
            bearing = (Math.toDegrees(Math.atan(lng / lat)) + 180).toFloat()
        } else if (begin.latitude < end.latitude && begin.longitude >= end.longitude) {
            bearing = ((90 - Math.toDegrees(Math.atan(lng / lat))) + 270).toFloat()
        }
//        Timber.tag(TAG).d("getBearing: %s", bearing.toString())
        return bearing
    }

    private fun carAnimator(): ValueAnimator {
        val valueAnimator = ValueAnimator.ofFloat(0f, 1f)
        valueAnimator.duration = 1000
        valueAnimator.interpolator = LinearInterpolator()
        return valueAnimator
    }

    private fun animateCamera(latLng: LatLng) {
        val cameraPosition =
            CameraPosition.Builder().target(latLng).zoom(LocationHelper.DEFAULT_MAP_ZOOM).build()
        mMap?.animateCamera(CameraUpdateFactory.newCameraPosition(cameraPosition))
///        mMap?.animateCamera(CameraUpdateFactory.newLatLng(latLng))
        /*val cameraUpdate: CameraUpdate =
            CameraUpdateFactory.newLatLngZoom(
                LatLng(lat, lng),
                LocationHelper.DEFAULT_MAP_ZOOM
            )
        mMap?.animateCamera(cameraUpdate)*/
    }

    private fun getBearingRotation(start: LatLng, end: LatLng): Float {
        val latDifference: Double = abs(start.latitude - end.latitude)
        val lngDifference: Double = abs(start.longitude - end.longitude)
        var rotation = -1F
        when {
            start.latitude < end.latitude && start.longitude < end.longitude -> {
                rotation = Math.toDegrees(atan(lngDifference / latDifference)).toFloat()
            }
            start.latitude >= end.latitude && start.longitude < end.longitude -> {
                rotation =
                    (90 - Math.toDegrees(atan(lngDifference / latDifference)) + 90).toFloat()
            }
            start.latitude >= end.latitude && start.longitude >= end.longitude -> {
                rotation =
                    (Math.toDegrees(atan(lngDifference / latDifference)) + 180).toFloat()
            }
            start.latitude < end.latitude && start.longitude >= end.longitude -> {
                rotation =
                    (90 - Math.toDegrees(atan(lngDifference / latDifference)) + 270).toFloat()
            }
        }
        return rotation
    }

    private fun enableShareButton(isEnabled: Boolean) {
        binding.searchLay.edtSearch.isEnabled = isEnabled
        binding.btnShare.isEnabled = isEnabled
    }

    private fun getLocationFromAPI(locale: Locale) {
        val result: Deferred<List<Address>> = GlobalScope.async {
            LocationHelper.getLocationFromAPI(mContext, lat, lng, locale)
        }
        GlobalScope.launch(Dispatchers.Main) {
            val addresses = result.await()
            if (!addresses.isNullOrEmpty()) {
                if (addresses[0].countryCode != null) {
                    setCurrentLocationBounds(addresses[0].countryCode)
                }
                if (addresses[0].getAddressLine(1) != null)
                    selectedLocation =
                        (addresses[0].getAddressLine(0).toString() + ", "
                                + addresses[0]
                            .getAddressLine(1) + ", " + addresses[0]
                            .countryName)
                else selectedLocation =
                    addresses[0].getAddressLine(0)
                        .toString() + ", " + addresses[0].countryName
                enableShareButton(true)
            }
            binding.searchLay.edtSearch.dismissDropDown()
            binding.searchLay.edtSearch.clearFocus()
            binding.searchLay.edtSearch.setText(selectedLocation)
        }
    }

    private fun getDistanceMatrix(pickupLatLng: LatLng, dropLatLng: LatLng) {
        isPlaceSelected = true
        val result: Deferred<String> = GlobalScope.async {
            LocationHelper.getDirections(mContext, pickupLatLng, dropLatLng)
        }
        GlobalScope.launch(Dispatchers.Main) {
            val jsonData = result.await()
            val jsonObject = JSONObject(jsonData)
            parseDirections(jsonObject)
        }
    }

    private fun updateMarkers(pickupLatLng: LatLng?, dropLatLng: LatLng) {
        var pickupBitmap = BitmapFactory.decodeResource(resources, R.drawable.pickup_marker)
        pickupBitmap = ImageUtils.scaleBitmap(pickupBitmap, 50, 100)
        var dropBitmap = BitmapFactory.decodeResource(resources, R.drawable.drop_marker)
        dropBitmap = ImageUtils.scaleBitmap(dropBitmap, 50, 100)
        Timber.tag(TAG).d("updateMarkers: %s", pickupLatLng.toString())
        Timber.tag(TAG).d("updateMarkers: %s", dropLatLng.toString())
        markerPoints.clear()
        val options = MarkerOptions()
        if (pickupLatLng != null) {
            markerPoints.add(pickupLatLng)
            options.position(pickupLatLng)
            options.icon(BitmapDescriptorFactory.fromBitmap(pickupBitmap))
            builder.include(pickupLatLng)
            mMap?.addMarker(options)
        }
        if (dropLatLng != null) {
            markerPoints.add(dropLatLng)
            options.position(dropLatLng)
            builder.include(dropLatLng)
            options.icon(BitmapDescriptorFactory.fromBitmap(dropBitmap))
            mMap?.addMarker(options)
        }
        initMapPosition()
    }

    private fun parseDirections(jsonObject: JSONObject) {
        val result: Deferred<List<List<HashMap<String, String>>>> = GlobalScope.async {
            LocationHelper.parseDirections(mContext, jsonObject)
        }
        GlobalScope.launch(Dispatchers.Main) {
            val routes = result.await()
            var points: ArrayList<LatLng>
            latLngList = ArrayList()
            for (path in routes) {
                points = ArrayList()
                for (point in path) {
                    val lat = point["lat"]!!.toDouble()
                    val lng = point["lng"]!!.toDouble()
                    points.add(LatLng(lat, lng))
                }
                latLngList.addAll(points)
                drawPolyLine()
            }
        }
    }

    private fun drawPolyLine() {
        val lineOptions = PolylineOptions()
        lineOptions.width(10f)
        lineOptions.color(ContextCompat.getColor(mContext, R.color.colorPrimary))
        lineOptions.startCap(SquareCap())
        lineOptions.endCap(SquareCap())
        lineOptions.jointType(ROUND)
        lineOptions.addAll(latLngList)
        primaryPolyLine = mMap?.addPolyline(lineOptions)
        /*val greyOptions = PolylineOptions()
        greyOptions.width(10f)
        greyOptions.color(ContextCompat.getColor(mContext, R.color.colorPrimaryDark))
        greyOptions.startCap(SquareCap())
        greyOptions.endCap(SquareCap())
        greyOptions.jointType(ROUND)
    //        lineOptions.addAll(latLngList)
        greyPolyLine = mMap?.addPolyline(greyOptions)
        animatePolyLine()*/
    }

    private fun animatePolyLine() {
        val animator = ValueAnimator.ofInt(0, 100)
        animator.duration = 1000
        animator.interpolator = LinearInterpolator()
        animator.addUpdateListener { animator ->
            if (primaryPolyLine != null) {
                val listLatLng: MutableList<LatLng> = primaryPolyLine!!.points
                val initialPointSize = listLatLng.size
                val animatedValue = animator.animatedValue as Int
                val newPoints: Int = animatedValue * latLngList.size / 100
                if (initialPointSize < newPoints) {
                    listLatLng.addAll(latLngList.subList(initialPointSize, newPoints))
                    primaryPolyLine!!.points = listLatLng
                }
            }
        }
        animator.addListener(polyLineAnimationListener)
        animator.start()
    }


    fun onMyLocationClicked(view: View) {
        Dexter.withContext(this)
            .withPermissions(
                permissions
            )
            .withListener(object : MultiplePermissionsListener {
                @RequiresApi(Build.VERSION_CODES.Q)
                override fun onPermissionsChecked(report: MultiplePermissionsReport?) {
                    if (report != null) {
                        if (report.areAllPermissionsGranted()) {
                            getMyLocationUpdates()
                        } else if (report.isAnyPermissionPermanentlyDenied) {
                            if (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                    report.deniedPermissionResponses.size == 1 && report.deniedPermissionResponses[0].requestedPermission.name ==
                                        PermissionUtils.ACCESS_BACKGROUND_LOCATION
                                } else {
                                    TODO("VERSION.SDK_INT < Q")
                                }
                            ) {
                                getMyLocationUpdates()
                            } else {
                                AppUtils.showPermissionAlert(
                                    this@MapsActivity,
                                    getString(R.string.permission_rationale_title),
                                    getString(R.string.location_permission_description)
                                )
                            }
                        } else {
                            if (report.deniedPermissionResponses.size == 1 && report.deniedPermissionResponses[0].requestedPermission.name ==
                                PermissionUtils.ACCESS_BACKGROUND_LOCATION
                            ) {
                                getMyLocationUpdates()
                            }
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

    private fun getMyLocationUpdates() {
        if (!checkGPS()) {
            turnGPSOn()
        } else {
            myLocationClicked = true
            getLastLocation()
        }
    }

    /**
     * Creates a callback for receiving location events.
     */
    private fun createLocationCallback() {
        mLocationCallback = object : LocationCallback() {
            override fun onLocationResult(locationResult: LocationResult) {
                super.onLocationResult(locationResult)
                mCurrentLocation = locationResult.lastLocation
                if (myLocationClicked && !from.equals(Constants.TAG_VIEW)) {
                    myLocationClicked = false
                    try {
                        val pickupLatLng = LatLng(
                            mCurrentLocation?.latitude!!,
                            mCurrentLocation?.longitude!!
                        )
//                        val dropLatLng = LatLng(10.3624002, 77.9606817)
//                        updateMarkers(pickupLatLng, dropLatLng)
                        val cameraUpdate: CameraUpdate =
                            CameraUpdateFactory.newLatLngZoom(
                                LatLng(
                                    mCurrentLocation?.latitude!!,
                                    mCurrentLocation?.longitude!!
                                ), LocationHelper.DEFAULT_MAP_ZOOM
                            )
                        mMap?.animateCamera(cameraUpdate)
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
                stopLocationUpdates()
            }
        }
    }

    private fun createLocationRequest() {
        mLocationRequest = LocationRequest()

        if (mLocationRequest != null) {// Sets the desired interval for active location updates. This interval is
            // inexact. You may not receive updates at all if no location sources are available, or
            // you may receive them slower than requested. You may also receive updates faster than
            // requested if other applications are requesting location at a faster interval.
            mLocationRequest?.interval = LocationHelper.UPDATE_INTERVAL_IN_MILLISECONDS

            // Sets the fastest rate for active location updates. This interval is exact, and your
            // application will never receive updates faster than this value.
            mLocationRequest?.fastestInterval =
                LocationHelper.FASTEST_UPDATE_INTERVAL_IN_MILLISECONDS
            mLocationRequest?.priority = LocationRequest.PRIORITY_HIGH_ACCURACY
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
            builder.addLocationRequest(mLocationRequest!!)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        mLocationSettingsRequest = builder.build()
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
        fusedLocationClient.lastLocation
            .addOnCompleteListener(this, object : OnCompleteListener<Location> {
                @SuppressLint("ThrowableNotAtBeginning")
                override fun onComplete(task: Task<Location>) {
                    if (task.isSuccessful && task.result != null) {
                        mCurrentLocation = task.result
                        try {
                            lat = mCurrentLocation?.latitude!!
                            lng = mCurrentLocation?.longitude!!
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                        if (myLocationClicked) {
                            animateCamera(LatLng(lat, lng))
                        }
                    } else {
                        if (task.exception != null && task.exception?.message != null
                        ) {
                            Timber.tag(TAG).e(
                                "getLastLocation:getMessage %s", task.exception?.message
                            )
                        } else Timber.tag(TAG).e(
                            "getLastLocation:exception %s", task.exception
                        )
                    }
                }

            })
    }

    fun onShareClicked(view: View) {
        val intent = Intent()
        intent.putExtra(Constants.TAG_LAT, mMap?.cameraPosition?.target?.latitude)
        intent.putExtra(Constants.TAG_LON, mMap?.cameraPosition?.target?.longitude)
        intent.putExtra(Constants.TAG_LOCATION, selectedLocation)
        setResult(RESULT_OK, intent)
        finish()
    }

    override fun onPlaceClick(
        placeAutocomplete: PlaceAutocomplete?,
        position: Int,
        location: String
    ) {
        binding.searchLay.edtSearch.post(Runnable {
            AppUtils.hideSoftKeyBoard(this)
            binding.searchLay.edtSearch.setText(location)
            binding.searchLay.edtSearch.dismissDropDown()
            binding.searchLay.edtSearch.clearFocus()
            isPlaceSelected = true
            selectedLocation = location
            Dexter.withContext(this)
                .withPermissions(
                    permissions
                )
                .withListener(object : MultiplePermissionsListener {
                    @RequiresApi(Build.VERSION_CODES.Q)
                    override fun onPermissionsChecked(report: MultiplePermissionsReport?) {
                        if (report != null) {
                            if (report.areAllPermissionsGranted()) {
                                getLatLngFromLocation(
                                    placeAutocomplete,
                                    binding.searchLay.edtSearch.text.toString()
                                )
                            } else if (report.isAnyPermissionPermanentlyDenied) {
                                if (report.deniedPermissionResponses.size == 1 && report.deniedPermissionResponses[0].requestedPermission.name ==
                                    PermissionUtils.ACCESS_BACKGROUND_LOCATION
                                ) {
                                    getLatLngFromLocation(
                                        placeAutocomplete,
                                        binding.searchLay.edtSearch.text.toString()
                                    )
                                } else {
                                    AppUtils.showPermissionAlert(
                                        this@MapsActivity,
                                        getString(R.string.permission_rationale_title),
                                        getString(R.string.location_permission_description)
                                    )
                                }
                            } else {
                                if (report.deniedPermissionResponses.size == 1 && report.deniedPermissionResponses[0].requestedPermission.name ==
                                    PermissionUtils.ACCESS_BACKGROUND_LOCATION
                                ) {
                                    getLatLngFromLocation(
                                        placeAutocomplete,
                                        binding.searchLay.edtSearch.text.toString()
                                    )
                                }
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
    }

    private fun getLatLngFromLocation(
        placeAutocomplete: PlaceAutocomplete?,
        tempLocation: String
    ) {
        if (!TextUtils.isEmpty(tempLocation)) {
            val latLng = arrayOfNulls<Double>(2)
            if (Geocoder.isPresent()) {
                val gc = Geocoder(this@MapsActivity)
                var list: MutableList<Address> = ArrayList()
                try {
                    list = gc.getFromLocationName(tempLocation, 1) as MutableList<Address>
                    if (list.isNotEmpty()) {
                        val address = list[0]


                        latLng[0] = address.latitude
                        latLng[1] = address.longitude
                        val tempLatLng = LatLng(latLng[0]!!, latLng[1]!!)
                        if (mMap != null) {
                            val cameraUpdate =
                                CameraUpdateFactory.newLatLngZoom(
                                    tempLatLng,
                                    LocationHelper.DEFAULT_MAP_ZOOM
                                )
                            mMap?.animateCamera(cameraUpdate)
                        }
                    } else {
                        fetchFromPlacesClient(placeAutocomplete)
                    }
                } catch (e: java.lang.Exception) {
                    e.printStackTrace()
                    fetchFromPlacesClient(placeAutocomplete)
                }
            } else {
                fetchFromPlacesClient(placeAutocomplete)
            }
        }
    }

    override fun onResume() {
        if (isPermissionDialogNeeded)
            checkLocation()
        super.onResume()
    }

    private fun checkLocation() {
        Dexter.withContext(this)
            .withPermissions(
                permissions
            )
            .withListener(object : MultiplePermissionsListener, OnOkayCancelClicked {
                @RequiresApi(Build.VERSION_CODES.Q)
                override fun onPermissionsChecked(report: MultiplePermissionsReport?) {
                    if (report != null) {
                        if (report.areAllPermissionsGranted()) {
                            if (!checkGPS()) {
                                turnGPSOn()
                            } else if (myLocationClicked) {
                                mRequestingLocationUpdates = true
                                setUpMap()
                                startLocationUpdates()
                            } else if (mRequestingLocationUpdates) {
                                setUpMap()
                                startLocationUpdates()
                            }
                        } else if (report.isAnyPermissionPermanentlyDenied) {
                            if (report.deniedPermissionResponses.size == 1 && report.deniedPermissionResponses[0].requestedPermission.name ==
                                PermissionUtils.ACCESS_BACKGROUND_LOCATION
                            ) {
                                setUpBackgroundLocationDisabled()
                            } else {
                                isPermissionDialogNeeded = false
                                AppUtils.showPermissionAlert(
                                    this@MapsActivity,
                                    getString(R.string.permission_rationale_title),
                                    getString(R.string.tasker_location_permission_description),
                                    this
                                )
                            }
                        } else {
                            setUpBackgroundLocationDisabled()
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

    private fun setUpBackgroundLocationDisabled() {
        isPermissionDialogNeeded = false
        if (!checkGPS()) {
            turnGPSOn()
        } else if (myLocationClicked) {
            mRequestingLocationUpdates = true
            setUpMap()
            startLocationUpdates()
        } else if (mRequestingLocationUpdates) {
            setUpMap()
            startLocationUpdates()
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == PermissionUtils.REQUEST_CHECK_SETTINGS_GPS) {
            when (resultCode) {
                Activity.RESULT_OK -> {
                    Timber.tag(TAG).i("onActivityResult: ")
                    setUpMap()
                    startLocationUpdates()
                }
                Activity.RESULT_CANCELED -> mRequestingLocationUpdates = true
            }
        }
    }

    fun fetchFromPlacesClient(placeAutocomplete: PlaceAutocomplete?) {
        try {
            val placeId = placeAutocomplete?.placeId
            // Specify the fields to return (in this example all fields are returned).
            val placeFields = listOf(
                Place.Field.ID,
                Place.Field.NAME,
                Place.Field.LAT_LNG,
                Place.Field.ADDRESS
            )
            // Construct a request object, passing the place ID and fields array.
            val request =
                FetchPlaceRequest.builder(placeId.toString(), placeFields)
                    .setSessionToken(placeSessionToken)
                    .build()
            placesClient!!.fetchPlace(request)
                .addOnSuccessListener { response: FetchPlaceResponse ->
                    placeSessionToken = AutocompleteSessionToken.newInstance()
                    val place = response.place
                    val cameraUpdate =
                        CameraUpdateFactory.newLatLngZoom(
                            place.latLng,
                            LocationHelper.DEFAULT_MAP_ZOOM
                        )
                    if (mMap != null) {
                        mMap?.animateCamera(cameraUpdate)
                    }
                }.addOnFailureListener { exception: java.lang.Exception ->
                    placeSessionToken = AutocompleteSessionToken.newInstance()
                    if (exception is ApiException) {
                        val statusCode = exception.statusCode
                        // Handle error with given status code.
                        Timber.tag(TAG).e("Place not found: %s", exception.message)
                        Toast.makeText(
                            applicationContext,
                            getString(R.string.something_went_wrong),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
        } catch (e: java.lang.Exception) {
            e.printStackTrace()
        }
    }

    fun checkGPS(): Boolean {
        return locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
    }

    fun turnGPSOn() {
        mSettingsClient
            ?.checkLocationSettings(mLocationSettingsRequest)
            ?.addOnSuccessListener(
                this@MapsActivity,
                object : OnSuccessListener<LocationSettingsResponse?> {
                    override fun onSuccess(p0: LocationSettingsResponse?) {
                        //  GPS is already enable, callback GPS status through listener
                    }

                })
            ?.addOnFailureListener(this@MapsActivity, object : OnFailureListener {
                override fun onFailure(e: java.lang.Exception) {

                    val statusCode: Int = (e as ApiException).getStatusCode()
                    when (statusCode) {
                        LocationSettingsStatusCodes.RESOLUTION_REQUIRED -> try {
                            // Show the dialog by calling startResolutionForResult(), and check the
                            // result in onActivityResult().
                            val rae: ResolvableApiException = e as ResolvableApiException
                            rae.startResolutionForResult(
                                this@MapsActivity,
                                PermissionUtils.REQUEST_CHECK_SETTINGS_GPS
                            )
                        } catch (sie: IntentSender.SendIntentException) {
                            Timber.tag(TAG).i("PendingIntent unable to execute request.")
                        }
                        LocationSettingsStatusCodes.SETTINGS_CHANGE_UNAVAILABLE -> {
                            val errorMessage = "Location settings are inadequate, and cannot be " +
                                    "fixed here. Fix in Settings."
                            AppUtils.makeToast(errorMessage)
                        }
                    }
                }

            })
    }

    private fun startLocationUpdates() {
        // Begin by checking if the device has the necessary location settings.
        mSettingsClient.checkLocationSettings(mLocationSettingsRequest)
            .addOnSuccessListener(this, OnSuccessListener {
                Timber.tag(TAG).i("All location settings are satisfied")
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
                        return@OnSuccessListener
                    }
                }
                Looper.myLooper()?.let { it1 ->
                    fusedLocationClient.requestLocationUpdates(
                        mLocationRequest,
                        mLocationCallback, it1
                    )
                }
            })
            .addOnFailureListener(this) { e ->
                val statusCode = (e as ApiException).statusCode
                when (statusCode) {
                    LocationSettingsStatusCodes.RESOLUTION_REQUIRED -> {
                        Timber.tag(TAG).i(
                            "Location settings are not satisfied. Attempting to upgrade location settings"
                        )
                        if (!locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                            try {
                                // Show the dialog by calling startResolutionForResult(), and check the
                                // result in onActivityResult().
                                val rae = e as ResolvableApiException
                                rae.startResolutionForResult(
                                    this@MapsActivity,
                                    PermissionUtils.REQUEST_CHECK_SETTINGS_GPS
                                )
                            } catch (sie: SendIntentException) {
                                Timber.tag(TAG).e(
                                    "PendingIntent unable to execute request."
                                )
                            }
                        } else {
                            try {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                                    val isLocationEnabled = locationManager.isLocationEnabled
                                    if (!isLocationEnabled) {
                                        startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                                        AppUtils.makeToast("Enable Location Access in High Accuracy Mode")
                                    }
                                } else {
                                    val locationMode: Int =
                                        Settings.Secure.getInt(
                                            contentResolver,
                                            Settings.Secure.LOCATION_MODE
                                        )
                                    if (locationMode != LOCATION_MODE_HIGH_ACCURACY) {
                                        startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                                        AppUtils.makeToast("Enable Location Access in High Accuracy Mode")
                                    }
                                }
                            } catch (e1: Settings.SettingNotFoundException) {
                                e1.printStackTrace()
                            }
                        }
                    }
                    LocationSettingsStatusCodes.SETTINGS_CHANGE_UNAVAILABLE -> Timber.tag(TAG).e(
                        "Location settings are inadequate, and cannot be fixed here. Fix in Settings."
                    )
                }
            }
    }

    /**
     * Removes location updates from the FusedLocationApi.
     */
    private fun stopLocationUpdates() {
        /*if (!mRequestingLocationUpdates) {
            Log.d(TAG, "stopLocationUpdates: updates never requested, no-op.");
            return;
        }*/

        // It is a good practice to remove location requests when the activity is in a paused or
        // stopped state. Doing so helps battery performance and is especially
        // recommended in applications that request frequent location updates.
        fusedLocationClient.removeLocationUpdates(mLocationCallback)
            .addOnCompleteListener(this@MapsActivity, object : OnCompleteListener<Void> {
                override fun onComplete(p0: Task<Void>) {
                    mRequestingLocationUpdates = false
                }

            })
    }

    /**
     * Stores activity data in the Bundle.
     */
    override fun onSaveInstanceState(savedInstanceState: Bundle) {
        savedInstanceState.putBoolean(KEY_REQUESTING_LOCATION_UPDATES, mRequestingLocationUpdates)
        savedInstanceState.putParcelable(KEY_LOCATION, mCurrentLocation)
        super.onSaveInstanceState(savedInstanceState)
    }

    override fun onNetworkStateChanged(isConnected: Boolean) {
        AppUtils.showNoInternetSnack(this, binding.parentLay, isConnected)
    }

/*override fun onUserLeaveHint() {
    if (from.equals(Constants.TAG_TRACK)) {
        if (supportsPiPMode()) {
            params?.let { enterPictureInPictureMode(it) }
        }
    }
}

fun supportsPiPMode(): Boolean {
    return Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
}

override fun onPictureInPictureModeChanged(
    isInPictureInPictureMode: Boolean,
    newConfig: Configuration?
) {
    if (supportsPiPMode()) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
    }
    if (isInPictureInPictureMode) {
        binding.toolBar.toolBarLay.visibility = View.GONE
    } else {
        binding.toolBar.toolBarLay.visibility = View.VISIBLE
    }
}*/

    override fun onDestroy() {
        super.onDestroy()
        SocketIO.getInstance(this)?.setMapActivityListener(null)
        getLocationJob?.cancel()
        getLocationJob = null
        MYLOCATIONBOUNDS = LatLngBounds(
            LatLng(0.0, 0.0),
            LatLng(0.0, 0.0)
        )
    }

}