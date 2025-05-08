package com.app.tudoayuda.helper

import android.os.Parcel
import android.os.Parcelable
import com.google.android.material.datepicker.CalendarConstraints


public  class MyDateValidator(val today: Long) : CalendarConstraints.DateValidator {
    constructor(parcel: Parcel) : this(parcel.readLong()) {
    }

    override fun describeContents(): Int {
        return 0
    }

    override fun writeToParcel(dest: Parcel, flags: Int) {
        TODO("Not yet implemented")
    }

    override fun isValid(date: Long): Boolean {
        return (date >= today)
    }

    companion object CREATOR : Parcelable.Creator<MyDateValidator> {
        override fun createFromParcel(parcel: Parcel): MyDateValidator {
            return MyDateValidator(parcel)
        }

        override fun newArray(size: Int): Array<MyDateValidator?> {
            return arrayOfNulls(size)
        }
    }
}