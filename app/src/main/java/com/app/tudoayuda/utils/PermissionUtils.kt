package com.app.tudoayuda.utils

import android.app.AlertDialog
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.app.tudoayuda.R
import com.app.tudoayuda.helper.OkayCancelCallback

class PermissionUtils {

    companion object {
        const val STORAGE_PERMISSION = android.Manifest.permission.WRITE_EXTERNAL_STORAGE
        const val STORAGE_PERMISSION10 = android.Manifest.permission.READ_EXTERNAL_STORAGE
        const val CAMERA_PERMISSION = android.Manifest.permission.CAMERA
        const val STORAGE_PERMISSION13= android.Manifest.permission.READ_MEDIA_IMAGES
        const val NOTIFICATION= android.Manifest.permission.POST_NOTIFICATIONS
        const val CALL_PERMISSION = android.Manifest.permission.CALL_PHONE
        const val RECORD_AUDIO__PERMISSION = android.Manifest.permission.RECORD_AUDIO
        const val ACCESS_FINE_LOCATION = android.Manifest.permission.ACCESS_FINE_LOCATION
        const val ACCESS_COARSE_LOCATION = android.Manifest.permission.ACCESS_COARSE_LOCATION
        @RequiresApi(Build.VERSION_CODES.S)
        const val BLUETOOTH_SCAN = android.Manifest.permission.BLUETOOTH_SCAN
        const val BLUETOOTH_CONNECT = android.Manifest.permission.BLUETOOTH_CONNECT
        const val BLUETOOTH = android.Manifest.permission.BLUETOOTH
        const val BLUETOOTH_ADMIN = android.Manifest.permission.BLUETOOTH_ADMIN
        @RequiresApi(Build.VERSION_CODES.Q)
        val ACCESS_BACKGROUND_LOCATION = android.Manifest.permission.ACCESS_BACKGROUND_LOCATION

        const val REQUEST_CHECK_SETTINGS_GPS = 0x1
        const val SETTINGS_PERMISSION_CODE = 10
        const val CAMERA_PERMISSION_CODE = 100
        const val STORAGE_PERMISSION_CODE = 101
        const val LOCATION_PERMISSION_CODE = 102
        const val BLUETOOTH_PERMISSION_CODE = 103

        const val IMAGE_REQ_CODE = 234
        const val FILE_REQ_CODE = 235
        const val AUDIO_REQ_CODE = 236

        public fun checkPermissions(
            activity: AppCompatActivity, permissionList: Array<String>
        ): Boolean {
            var isPermissionsGranted = false
            for (permission in permissionList) {
                if (ContextCompat.checkSelfPermission(
                        activity, permission
                    ) === PackageManager.PERMISSION_GRANTED
                ) {
                    isPermissionsGranted = true
                } else {
                    isPermissionsGranted = false
                    break
                }
            }
            return isPermissionsGranted
        }

        public fun shouldShowRationale(
            activity: AppCompatActivity,
            permissions: Array<String>
        ): Boolean {
            var showRationale = false
            for (permission in permissions) {
                if (ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)) {
                    showRationale = true
                } else {
                    showRationale = false
                    break
                }
            }
            return showRationale
        }
    }


}