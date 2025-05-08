package com.app.tudoayuda.ui.location

import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.os.StrictMode
import com.google.android.gms.maps.model.LatLng
import com.google.gson.Gson
import com.app.tudoayuda.helper.callback.GetAddressListener
import kotlinx.coroutines.*
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import timber.log.Timber
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.MalformedURLException
import java.net.URL
import java.util.*
import kotlin.collections.ArrayList
import kotlin.collections.set


class LocationHelper {

    companion object {
        val TAG: String = LocationHelper::class.java.simpleName
        const val GOOGLE_MAPS_API = "https://maps.googleapis.com/maps/api/"
        const val DEFAULT_MAP_ZOOM = 12f
        const val UPDATE_INTERVAL_IN_MILLISECONDS: Long = 10000
        const val FASTEST_UPDATE_INTERVAL_IN_MILLISECONDS = UPDATE_INTERVAL_IN_MILLISECONDS / 2
        const val TAG_ZERO_RESULTS = "ZERO_RESULTS"

        fun getStaticMapUrl(lat: String, lng: String): String {
            return GOOGLE_MAPS_API + "staticmap?center=" + lat + "," + lng +
                    "&zoom=" + DEFAULT_MAP_ZOOM + "&size=" + 640 + "x" + 360 + "&sensor=false&markers=" + lat + "," + lng +
                    "&key=" + "AIzaSyCyypDT-BZMBmbfsLbyomEV52duIJAHbM8"
        }

        fun getAddressFromLatLng(
            mContext: Context,
            lat: Double,
            lng: Double,
            listener: GetAddressListener,
            locale: Locale
        ) {
//        GetLocationFromLatLng
            if (Geocoder.isPresent()) {
//                Timber.tag(TAG).d("getAddressFromLatLng: %s ", locale)
                val geocoder = Geocoder(mContext, locale)
                var addresses: MutableList<Address> = ArrayList()
                try {
                    addresses = geocoder.getFromLocation(lat, lng, 1) as MutableList<Address>
                    if (!addresses.isNullOrEmpty()) {
                        try {
                            val mCurrentLocation: String
                            if (addresses[0].getAddressLine(1) != null) {
                                mCurrentLocation = (addresses[0].getAddressLine(0)
                                    .toString() + ", " + addresses[0].getAddressLine(1))
                            } else {
                                mCurrentLocation =
                                    addresses[0].getAddressLine(0).toString()
                            }
//                            Timber.tag(TAG).d("getAddressFromLatLng: %s", mCurrentLocation)
                            listener.onGetAddress(mContext, mCurrentLocation, lat, lng)
                        } catch (e: java.lang.Exception) {
                            e.printStackTrace()
                        }
                    }
                } catch (e: java.lang.Exception) {
                    e.printStackTrace()
                    getLocationFromAPI(mContext, lat, lng, listener, locale)
                }
            } else {
                getLocationFromAPI(mContext, lat, lng, listener, locale)
            }
        }

        fun getLocationFromAPI(
            mContext: Context,
            lat: Double,
            lng: Double,
            listener: GetAddressListener,
            locale: Locale
        ) {
            var selectedLocation: String
            val result: Deferred<List<Address>> = GlobalScope.async {
                getLocationFromAPI(mContext, lat, lng, locale)
            }
            GlobalScope.launch(Dispatchers.Main) {
                val addresses = result.await()
                if (!addresses.isNullOrEmpty()) {
                    if (addresses[0].getAddressLine(1) != null)
                        selectedLocation =
                            (addresses[0].getAddressLine(0).toString() + ", "
                                    + addresses[0]
                                .getAddressLine(1) + ", " + addresses[0]
                                .countryName)
                    else selectedLocation =
                        addresses[0].getAddressLine(0)
                            .toString() + ", " + addresses[0].countryName
                    listener.onGetAddress(mContext, selectedLocation, lat, lng)
                }
            }
        }

        fun getLocationFromAPI(
            mContext: Context,
            lat: Double,
            lng: Double,
            locale: Locale
        ): List<Address> {
            val policy = StrictMode.ThreadPolicy.Builder().permitAll().build()
            StrictMode.setThreadPolicy(policy)
            val resultList: MutableList<Address> = ArrayList()
            val addressData = Address(locale)
            var conn: HttpURLConnection? = null
            val jsonResults = StringBuilder()
            try {
                val sb: String = GOOGLE_MAPS_API + "geocode/json" + "?latlng=" + lat + "," + lng +
                        "&ka&sensor=true" + "&language=" + locale +
                        "&key=" + "AIzaSyCyypDT-BZMBmbfsLbyomEV52duIJAHbM8"
                val url = URL(sb)
                Timber.tag(TAG).d("getLocationFromAPIURL: %s", url);
                conn = url.openConnection() as HttpURLConnection
                val `in` = InputStreamReader(conn.inputStream)

                // Load the results into a StringBuilder
                var read: Int
                val buff = CharArray(1024)
                while (`in`.read(buff).also { read = it } != -1) {
                    jsonResults.append(buff, 0, read)
                }
            } catch (e: MalformedURLException) {
                Timber.tag(TAG).e("Error processing Places API URL: %s", e.toString())
            } catch (e: IOException) {
                Timber.e("Error connecting to Places API: %s", e.toString())
            } finally {
                conn?.disconnect()
            }
            try {
                val jsonObject = JSONObject(jsonResults.toString())
                Timber.tag(TAG).i("getLocationFromAPI: %s", jsonObject)
                val resultsArray = JSONArray(jsonObject.optString("results"))
                val result = JSONObject("" + resultsArray.get(0))
                addressData.latitude =
                    (result.getJSONObject("geometry").getJSONObject("location")
                        .get("lat") as Double)
                addressData.longitude =
                    (result.getJSONObject("geometry").getJSONObject("location")
                        .get("lng") as Double)
                val addressArray: JSONArray = result.getJSONArray("address_components")
                val size: Int = addressArray.length()
                for (i in 0 until size) {
                    val typeArray: JSONArray = addressArray.getJSONObject(i)
                        .getJSONArray("types")
                    if (typeArray.getString(0) == "administrative_area_level_2") {
                        addressData.setAddressLine(
                            0, addressArray.getJSONObject(i).getString(
                                "long_name"
                            )
                        )
                    } else if (typeArray.getString(0) == "locality") {
                        addressData.setAddressLine(
                            0, addressArray.getJSONObject(i).getString(
                                "long_name"
                            )
                        )
                    }
                    if (typeArray.getString(0) == "administrative_area_level_1") {
                        addressData.setAddressLine(
                            1, addressArray.getJSONObject(i).getString(
                                "long_name"
                            )
                        )
                    }
                    if (typeArray.getString(0) == "country") {
                        addressData.countryName = addressArray.getJSONObject(i).getString(
                            "long_name"
                        )
                    }
                    resultList.add(addressData)
                }
            } catch (e: JSONException) {
                e.printStackTrace()
            } catch (e: NullPointerException) {
                e.printStackTrace()
            } catch (e: Exception) {
                e.printStackTrace()
            }
            Timber.tag(TAG).i("getLocationFromAPIResults: %s", Gson().toJson(resultList))
            return resultList
        }

        fun getDirections(mContext: Context, orgin: LatLng, dest: LatLng): String {
            val directionsUrl = getDirectionsUrl(mContext, orgin, dest)
            val policy = StrictMode.ThreadPolicy.Builder().permitAll().build()
            StrictMode.setThreadPolicy(policy)
            var data: String = ""
            var conn: HttpURLConnection? = null
            val jsonResults = StringBuilder()
            Timber.tag(TAG).i("getDirectionsURL: %s", directionsUrl)
            try {
                val url = URL(directionsUrl)
                conn = url.openConnection() as HttpURLConnection
                val inputStream = InputStreamReader(conn.inputStream)
                val br = BufferedReader(inputStream)
                var line: String? = ""
                while (br.readLine().also { line = it } != null) {
                    jsonResults.append(line)
                }
                data = jsonResults.toString()
                br.close()
                Timber.tag(TAG).i("downloadUrl: %s", data)
            } catch (e: MalformedURLException) {
                Timber.tag(TAG).e("MalformedURLException: %s", e.message)
            } catch (e: IOException) {
                Timber.e("IOException: %s", e.message)
            } finally {
                conn?.disconnect()
            }
            return data
        }

        fun getDirectionsUrl(
            mContext: Context,
            origin: LatLng,
            dest: LatLng
        ): String {// Origin of route
            // Origin of route
            val strOrigin = "origin=" + origin.latitude.toString() + "," + origin.longitude

            // Destination of route
            val strDest = "destination=" + dest.latitude.toString() + "," + dest.longitude

            // Sensor enabled
            val sensor = "sensor=false"
            val mode = "mode=driving"

            // Building the parameters to the web service
            val parameters = "$strOrigin&$strDest&$sensor&$mode"
            // Output format
            val output = "json"
            // Building the url to the web service
            return GOOGLE_MAPS_API + "directions/" + "$output?$parameters" + "&language=" +
                    Locale.ENGLISH /*LocaleManager.getLocale(mContext.resources)*/ +
                    "&key=" + "AIzaSyCyypDT-BZMBmbfsLbyomEV52duIJAHbM8"
        }

        fun parseDirections(
            mContext: Context,
            jsonObject: JSONObject
        ): List<List<HashMap<String, String>>> {
            val routes: MutableList<List<HashMap<String, String>>> = ArrayList()
            var jRoutes: JSONArray? = null
            var jLegs: JSONArray? = null
            var jSteps: JSONArray? = null

            try {
                jRoutes = jsonObject.getJSONArray("routes")
                /** Traversing all routes  */
                for (i in 0 until jRoutes.length()) {
                    jLegs = (jRoutes[i] as JSONObject).getJSONArray("legs")
                    val path: MutableList<HashMap<String, String>> = ArrayList()
                    /** Traversing all legs  */
                    for (j in 0 until jLegs.length()) {
                        jSteps = (jLegs[j] as JSONObject).getJSONArray("steps")
                        /** Traversing all steps  */
                        for (k in 0 until jSteps.length()) {
                            var polyline = ""
                            polyline =
                                ((jSteps[k] as JSONObject)["polyline"] as JSONObject)["points"] as String
                            val list: List<*> = decodePoly(polyline)
                            /** Traversing all points  */
                            for (l in list.indices) {
                                val hm = HashMap<String, String>()
                                hm["lat"] = (list[l] as LatLng).latitude.toString()
                                hm["lng"] = (list[l] as LatLng).longitude.toString()
                                path.add(hm)
                            }
                        }
                        routes.add(path)
                    }
                }
            } catch (e: JSONException) {
                e.printStackTrace()
            } catch (e: java.lang.Exception) {
            }
            return routes
        }

        /**
         * Method to decode polyline points
         * Courtesy : jeffreysambells.com/2010/05/27/decoding-polylines-from-google-maps-direction-api-with-java
         */
        private fun decodePoly(encoded: String): List<LatLng> {
            val poly: MutableList<LatLng> = ArrayList()
            var index = 0
            val len = encoded.length
            var lat = 0
            var lng = 0
            while (index < len) {
                var b: Int
                var shift = 0
                var result = 0
                do {
                    b = encoded[index++].toInt() - 63
                    result = result or (b and 0x1f shl shift)
                    shift += 5
                } while (b >= 0x20)
                val dlat = if (result and 1 != 0) (result shr 1).inv() else result shr 1
                lat += dlat
                shift = 0
                result = 0
                do {
                    b = encoded[index++].toInt() - 63
                    result = result or (b and 0x1f shl shift)
                    shift += 5
                } while (b >= 0x20)
                val dlng = if (result and 1 != 0) (result shr 1).inv() else result shr 1
                lng += dlng
                val p = LatLng(
                    lat.toDouble() / 1E5,
                    lng.toDouble() / 1E5
                )
                poly.add(p)
            }
            return poly
        }

        fun getDistanceBetweenLatLang(
            mContext: Context,
            sourceLatLng: LatLng,
            destLatLng: LatLng
        ): String {
            val policy = StrictMode.ThreadPolicy.Builder().permitAll().build()
            StrictMode.setThreadPolicy(policy)
            var conn: HttpURLConnection? = null
            val jsonResults = StringBuilder()
            try {
                val distUrl =
                    GOOGLE_MAPS_API + "distancematrix/json?origins=" + sourceLatLng.latitude.toString() + "," + sourceLatLng.longitude.toString() +
                            "&destinations=" + destLatLng.latitude.toString() + "," + destLatLng.longitude.toString() + "&sensor=false&mode=driving&key=" +
                            "AIzaSyCyypDT-BZMBmbfsLbyomEV52duIJAHbM8"
                Timber.tag(TAG).d("getDistanceBetweenLatLangURL: %s", distUrl)
                val url = URL(distUrl)
                conn = url.openConnection() as HttpURLConnection
                val `in` = InputStreamReader(conn.inputStream)

                // Load the results into a StringBuilder
                var read: Int
                val buff = CharArray(1024)
                while (`in`.read(buff).also { read = it } != -1) {
                    jsonResults.append(buff, 0, read)
                }
            } catch (e: MalformedURLException) {
                Timber.tag(TAG).e("Error processing Distance API URL: %s", e.toString())
            } catch (e: IOException) {
                Timber.e("Error connecting to Distance API: %s", e.toString())
            } finally {
                conn?.disconnect()
            }
            var distanceValue = ""
            try {
//                Timber.tag(TAG).v( "getDistance: %s", jsonResults)
                val jsonObject: JSONObject = JSONObject(jsonResults.toString())
                val rows = jsonObject.optJSONArray("rows")
                if (rows != null) {
                    for (i in 0 until rows.length()) {
                        val rowObj = rows.getJSONObject(i)
                        val elements = rowObj.getJSONArray("elements")
                        for (j in 0 until elements.length()) {
                            val eleObj = elements.getJSONObject(j)
                            val status = eleObj.getString("status")
                            if (status.equals("OK")) {
                                val distance = eleObj.getJSONObject("distance")
                                distanceValue = distance.getString("value")
                            } else {
                                distanceValue = status
                            }
                            break
                        }
                        break
                    }
                }
            } catch (e: JSONException) {
                e.printStackTrace()
            }
            Timber.tag(TAG).d("getDistanceBetweenLatLang: %s", distanceValue)
            return distanceValue
        }
    }
}