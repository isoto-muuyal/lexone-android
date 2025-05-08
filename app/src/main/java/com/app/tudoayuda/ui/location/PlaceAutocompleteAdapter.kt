package com.app.tudoayuda.ui.location

import android.content.Context
import android.graphics.Typeface
import android.text.style.CharacterStyle
import android.text.style.StyleSpan
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.TextView
import com.google.android.gms.common.api.ApiException
import com.google.android.libraries.places.api.model.AutocompleteSessionToken
import com.google.android.libraries.places.api.model.RectangularBounds
import com.google.android.libraries.places.api.net.FindAutocompletePredictionsRequest
import com.google.android.libraries.places.api.net.FindAutocompletePredictionsResponse
import com.google.android.libraries.places.api.net.PlacesClient
import com.app.tudoayuda.model.PlaceAutocomplete
import timber.log.Timber


class PlaceAutocompleteAdapter(
    val mContext: Context,
    private val itemLayout: Int,
    private val placesClient: PlacesClient?,
    private val mListener: PlaceAutoCompleteInterface?
) : ArrayAdapter<PlaceAutocomplete>(
    mContext, itemLayout
) {

    private var resultLists: MutableList<PlaceAutocomplete> = ArrayList()
    private val STYLEBOLD: CharacterStyle = StyleSpan(Typeface.BOLD)

    companion object {
        val TAG: String = PlaceAutocompleteAdapter::class.java.simpleName
    }

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val view: TextView = convertView as TextView? ?: LayoutInflater.from(context)
            .inflate(itemLayout, parent, false) as TextView
        val location = getItem(position).placeName + ", " + getItem(position).placeFullAddress
        view.text = location
        view.setOnClickListener {
            mListener?.onPlaceClick(
                resultLists[position],
                position,
                location
            )
        }
        return view
    }

    override fun getCount(): Int {
        return resultLists.size
    }

    override fun getItem(index: Int): PlaceAutocomplete {
        return resultLists[index]
    }

    fun getAutoComplete(input: String, token: AutocompleteSessionToken?, countryCode: String?) {
        // Create a new token for the autocomplete session. Pass this to FindAutocompletePredictionsRequest,
        // and once again when the user makes a selection (for example when calling fetchPlace()).
        // Create a RectangularBounds object.
        val bounds = RectangularBounds.newInstance(MapsActivity.MYLOCATIONBOUNDS)
        // Use the builder to create a FindAutocompletePredictionsRequest.
        val request: FindAutocompletePredictionsRequest =
            FindAutocompletePredictionsRequest.builder()
                // Call either setLocationBias() OR setLocationRestriction().
                .setLocationBias(bounds)
                .setCountry(countryCode)
//                .setTypeFilter(TypeFilter.REGIONS)
                .setSessionToken(token)
                .setQuery("" + input)
                .build()
        resultLists = ArrayList()
        placesClient!!.findAutocompletePredictions(request)
            .addOnSuccessListener { response: FindAutocompletePredictionsResponse ->
                for (prediction in response.autocompletePredictions) {
                    resultLists.add(
                        PlaceAutocomplete(
                            prediction.placeId,
                            prediction.getPrimaryText(STYLEBOLD).toString(),
                            prediction.getSecondaryText(STYLEBOLD).toString()
                        )
                    )
                }
                notifyDataSetChanged()
            }.addOnFailureListener { exception: Exception? ->
                if (exception is ApiException) {
                    Timber.tag(TAG).e("Place not found: %s", exception.message)
                }
            }
    }

    interface PlaceAutoCompleteInterface {
        fun onPlaceClick(placeAutocomplete: PlaceAutocomplete?, position: Int, location: String)
    }
}