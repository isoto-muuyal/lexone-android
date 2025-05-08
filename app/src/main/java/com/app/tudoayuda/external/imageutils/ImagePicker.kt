package com.app.tudoayuda.external.imageutils

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.content.res.AssetFileDescriptor
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Parcelable
import android.provider.MediaStore
import androidx.annotation.Nullable
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import com.app.tudoayuda.BuildConfig
import com.app.tudoayuda.utils.FileUriUtils
import com.app.tudoayuda.utils.PermissionUtils
import com.app.tudoayuda.utils.StorageUtils
import timber.log.Timber
import java.io.*


class ImagePicker {

    companion object {
        private const val DEFAULT_REQUEST_CODE: Int = PermissionUtils.IMAGE_REQ_CODE
        private const val DEFAULT_MIN_WIDTH_QUALITY = 400 // min pixels
        private const val DEFAULT_MIN_HEIGHT_QUALITY = 400 // min pixels

        private val TAG = ImagePicker::class.java.simpleName

        private const val minWidthQuality = DEFAULT_MIN_WIDTH_QUALITY
        private const val minHeightQuality = DEFAULT_MIN_HEIGHT_QUALITY

        private var mChooserTitle: String? = null
        private var mPickImageRequestCode = DEFAULT_REQUEST_CODE
        private var mGalleryOnly = false

        /**
         * Launch a dialog to pick an image from camera/gallery apps with custom request code.
         *
         * @param activity    which will launch the dialog.
         * @param requestCode request code that will be returned in result.
         */
        fun pickImage(activity: Activity, chooserTitle: String, requestCode: Int) {
            pickImage(
                activity,
                chooserTitle,
                requestCode,
                false
            )
        }

        fun pickImage(activity: Activity, requestCode: Int, galleryOnly: Boolean) {
            pickImage(
                activity,
                "Select Image",
                requestCode,
                galleryOnly
            )
        }

        /**
         * Launch a dialog to pick an image from camera/gallery apps.
         *
         * @param fragment     which will launch the dialog and will get the result in
         * onActivityResult()
         * @param chooserTitle will appear on the picker dialog.
         * @param requestCode  request code that will be returned in result.
         */
        fun pickImage(
            fragment: Fragment, chooserTitle: String,
            requestCode: Int, galleryOnly: Boolean
        ) {
            mGalleryOnly = galleryOnly
            mPickImageRequestCode = requestCode
            mChooserTitle = chooserTitle
            startChooser(fragment)
        }

        /**
         * Launch a dialog to pick an image from camera/gallery apps.
         *
         * @param activity     which will launch the dialog and will get the result in
         * onActivityResult()
         * @param chooserTitle will appear on the picker dialog.
         */
        fun pickImage(
            activity: Activity, chooserTitle: String,
            requestCode: Int, galleryOnly: Boolean
        ) {
            mGalleryOnly = galleryOnly
            mPickImageRequestCode = requestCode
            mChooserTitle = chooserTitle
            startChooser(activity)
        }

        private fun startChooser(fragment: Fragment) {
            val chooseImageIntent: Intent? =
                getPickImageIntent(fragment.requireContext(), mChooserTitle)
            fragment.startActivityForResult(chooseImageIntent, mPickImageRequestCode)
        }

        private fun startChooser(activityContext: Activity) {
            val chooseImageIntent: Intent? = getPickImageIntent(activityContext, mChooserTitle)
            activityContext.startActivityForResult(chooseImageIntent, mPickImageRequestCode)
        }

        /**
         * Get an Intent which will launch a dialog to pick an image from camera/gallery apps.
         *
         * @param context      context.
         * @param chooserTitle will appear on the picker dialog.
         * @return intent launcher.
         */
        private fun getPickImageIntent(context: Context, chooserTitle: String?): Intent? {
            var chooserIntent: Intent? = null
            var intentList: MutableList<Intent> = ArrayList()

//        Intent pickIntent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
            val pickIntent = Intent(Intent.ACTION_PICK)
            pickIntent.setDataAndType(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, "image/*")
            intentList = addIntentsToList(context, intentList, pickIntent)

            // Check is we want gallery apps only
            if (!mGalleryOnly) {
                // Camera action will fail if the app does not have permission, check before adding intent.
                // We only need to add the camera intent if the app does not use the CAMERA permission
                // in the androidmanifest.xml
                // Or if the user has granted access to the camera.
                // See https://developer.android.com/reference/android/provider/MediaStore.html#ACTION_IMAGE_CAPTURE
                if (!appManifestContainsPermission(
                        context,
                        PermissionUtils.CAMERA_PERMISSION
                    ) || hasCameraAccess(context)
                ) {
                    val takePhotoIntent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
                    takePhotoIntent.putExtra("return-data", true)
                    val fileURI: Uri = FileProvider.getUriForFile(
                        context, BuildConfig.APPLICATION_ID + ".provider",
                        StorageUtils.getTempImage(context, StorageUtils.EXT_TYPE_JPG)
                    )
                    val resolvedIntentActivities: List<ResolveInfo> = context.packageManager
                        .queryIntentActivities(takePhotoIntent, PackageManager.MATCH_DEFAULT_ONLY)
                    for (resolvedIntentInfo in resolvedIntentActivities) {
                        val packageName = resolvedIntentInfo.activityInfo.packageName
                        context.grantUriPermission(
                            packageName,
                            fileURI,
                            Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                    }
                    takePhotoIntent.putExtra(MediaStore.EXTRA_OUTPUT, fileURI)
                    //                takePhotoIntent.putExtra(MediaStore.EXTRA_OUTPUT,
//                        FileProvider.getUriForFile(context, BuildConfig.APPLICATION_ID + ".provider",
//                                ImageUtils.getTemporalFile(context, String.valueOf(mPickImageRequestCode))));
                    //Uri.fromFile(ImageUtils.getTemporalFile(context, String.valueOf(mPickImageRequestCode))));
                    intentList = addIntentsToList(context, intentList, takePhotoIntent)
                }
            }
            if (intentList.size > 0) {
                chooserIntent = Intent.createChooser(
                    intentList.removeAt(intentList.size - 1),
                    chooserTitle
                )
                chooserIntent.putExtra(
                    Intent.EXTRA_INITIAL_INTENTS,
                    intentList.toTypedArray<Parcelable>()
                )
            }
            return chooserIntent
        }

        private fun addIntentsToList(
            context: Context,
            list: MutableList<Intent>,
            intent: Intent
        ): MutableList<Intent> {
            Timber.tag(TAG).i("Adding intents of type: %s", intent.action)
            val resInfo: List<ResolveInfo> =
                context.packageManager.queryIntentActivities(intent, 0)
            for (resolveInfo in resInfo) {
                val packageName = resolveInfo.activityInfo.packageName
                val targetedIntent = Intent(intent)
                targetedIntent.setPackage(packageName)
                list.add(targetedIntent)
                Timber.tag(TAG).i("App package: $packageName")
            }
            return list
        }

        /**
         * Checks if the androidmanifest.xml contains the given permission.
         *
         * @param context context.
         * @return Boolean, indicating if the permission is present.
         */
        private fun appManifestContainsPermission(context: Context, permission: String): Boolean {
            val pm = context.packageManager
           // if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
            try {
                val packageInfo =
                    pm.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
                var requestedPermissions: Array<String>? = null
                if (packageInfo != null) {
                    requestedPermissions = packageInfo.requestedPermissions
                }
                if (requestedPermissions == null) {
                    return false
                }
                if (requestedPermissions.isNotEmpty()) {
                    val requestedPermissionsList: Array<String>? =
                        requestedPermissions
                    if (requestedPermissionsList != null) {
                        return requestedPermissionsList.contains(permission)
                    }
                }
            } catch (e: PackageManager.NameNotFoundException) {
                e.printStackTrace()
            }
            return false
        }

        /**
         * Checks if the current context has permission to access the camera.
         *
         * @param context context.
         */
        private fun hasCameraAccess(context: Context): Boolean {
            return ContextCompat.checkSelfPermission(
                context,
                PermissionUtils.CAMERA_PERMISSION
            ) == PackageManager.PERMISSION_GRANTED
        }

        /**
         * Called after launching the picker with the same values of Activity.getImageFromResult
         * in order to resolve the result and get the image.
         *
         * @param context             context.
         * @param requestCode         used to identify the pick image action.
         * @param resultCode          -1 means the result is OK.
         * @param imageReturnedIntent returned intent where is the image data.
         * @return image.
         */
        @Nullable
        fun getImageFromResult(
            context: Context, requestCode: Int, resultCode: Int,
            imageReturnedIntent: Intent?
        ): Bitmap? {
            Timber.tag(TAG).i("getImageFromResult() called with: resultCode = [$resultCode]")
            var bm: Bitmap? = null
            if (resultCode == Activity.RESULT_OK && requestCode == mPickImageRequestCode) {
                val imageFile: File =
                    StorageUtils.getTempImage(context, StorageUtils.EXT_TYPE_JPG)
                val selectedImage: Uri?
                val isCamera =
                    imageReturnedIntent == null || imageReturnedIntent.data == null || imageReturnedIntent.data.toString()
                        .contains(imageFile.toString())
                selectedImage = if (isCamera) {
                    /** CAMERA  */
                    //selectedImage = Uri.fromFile(imageFile);
                    FileProvider.getUriForFile(
                        context,
                        BuildConfig.APPLICATION_ID + ".provider", imageFile
                    )
                } else {
                    /** ALBUM  */
                    imageReturnedIntent?.data
                }
                Timber.tag(TAG).i(TAG, "selectedImage: $selectedImage")
                bm = decodeBitmap(context, selectedImage)
                val rotation: Int = ImageUtils.getRotation(context, selectedImage, isCamera)
                bm = bm?.let { ImageUtils.rotate(it, rotation) }
            }
            return bm
        }

        /**
         * Called after launching the picker with the same values of Activity.getImageFromResult
         * in order to resolve the result and get the image path.
         *
         * @param context             context.
         * @param requestCode         used to identify the pick image action.
         * @param resultCode          -1 means the result is OK.
         * @param imageReturnedIntent returned intent where is the image data.
         * @return path to the saved image.
         */
        @Nullable
        fun getImagePathFromResult(
            context: Context, requestCode: Int, resultCode: Int,
            imageReturnedIntent: Intent?
        ): String? {
            Timber.tag(TAG).i("getImagePathFromResult() called with: resultCode = [$resultCode]")
            var selectedImage: Uri? = null
            if (resultCode == Activity.RESULT_OK && requestCode == mPickImageRequestCode) {
                val imageFile: File =
                    StorageUtils.getTempImage(context, StorageUtils.EXT_TYPE_JPG)
                val isCamera =
                    imageReturnedIntent == null || imageReturnedIntent.data == null || imageReturnedIntent.data.toString()
                        .contains(imageFile.toString())
                selectedImage = if (isCamera) {
                    return imageFile.absolutePath
                } else {
                    /** ALBUM  */
                    imageReturnedIntent!!.data
                }
                Timber.tag(TAG).i("selectedImage: $selectedImage")
            }
            return selectedImage?.let { FileUriUtils.getRealPath(context, it) }
        }

        /**
         * Called after launching the picker with the same values of Activity.getImageFromResult
         * in order to resolve the result and get the input stream for the image.
         *
         * @param context             context.
         * @param requestCode         used to identify the pick image action.
         * @param resultCode          -1 means the result is OK.
         * @param imageReturnedIntent returned intent where is the image data.
         * @return stream.
         */
        fun getInputStreamFromResult(
            context: Context, requestCode: Int, resultCode: Int,
            imageReturnedIntent: Intent?
        ): InputStream? {
            Timber.tag(TAG).i("getFileFromResult() called with: resultCode = [$resultCode]")
            if (resultCode == Activity.RESULT_OK && requestCode == mPickImageRequestCode) {
                val imageFile: File =
                    StorageUtils.getTempImage(context, StorageUtils.EXT_TYPE_JPG)
                val selectedImage: Uri?
                val isCamera =
                    imageReturnedIntent == null || imageReturnedIntent.data == null || imageReturnedIntent.data.toString()
                        .contains(imageFile.toString())
                selectedImage = if (isCamera) {
                    /** CAMERA  */
                    //selectedImage = Uri.fromFile(imageFile);
                    FileProvider.getUriForFile(
                        context,
                        BuildConfig.APPLICATION_ID + ".provider", imageFile
                    )
                } else {
                    /** ALBUM  */
                    imageReturnedIntent!!.data
                }
                Timber.tag(TAG).i("selectedImage: $selectedImage")
                return try {
                    if (isCamera) {
                        // We can just open the temporary file stream and return it
                        FileInputStream(imageFile)
                    } else {
                        // Otherwise use the ContentResolver
                        context.contentResolver.openInputStream(selectedImage!!)
                    }
                } catch (ex: FileNotFoundException) {
                    Timber.tag(TAG).e("Could not open input stream for: $selectedImage")
                    null
                }
            }
            return null
        }

        /**
         * Loads a bitmap and avoids using too much memory loading big images (e.g.: 2560*1920)
         */
        private fun decodeBitmap(context: Context, theUri: Uri?): Bitmap? {
            var outputBitmap: Bitmap? = null
            var fileDescriptor: AssetFileDescriptor? = null
            try {
                fileDescriptor = context.contentResolver.openAssetFileDescriptor(theUri!!, "r")

                // Get size of bitmap file
                val boundsOptions = BitmapFactory.Options()
                boundsOptions.inJustDecodeBounds = true
                BitmapFactory.decodeFileDescriptor(
                    fileDescriptor!!.fileDescriptor,
                    null,
                    boundsOptions
                )

                // Get desired sample size. Note that these must be powers-of-two.
                val sampleSizes = intArrayOf(8, 4, 2, 1)
                var selectedSampleSize = 1 // 1 by default (original image)
                for (sampleSize in sampleSizes) {
                    selectedSampleSize = sampleSize
                    val targetWidth = boundsOptions.outWidth / sampleSize
                    val targetHeight = boundsOptions.outHeight / sampleSize
                    if (targetWidth >= minWidthQuality && targetHeight >= minHeightQuality) {
                        break
                    }
                }

                // Decode bitmap at desired size
                val decodeOptions = BitmapFactory.Options()
                decodeOptions.inSampleSize = selectedSampleSize
                outputBitmap = BitmapFactory.decodeFileDescriptor(
                    fileDescriptor.fileDescriptor,
                    null,
                    decodeOptions
                )
                if (outputBitmap != null) {
                    Timber.tag(TAG).i(
                        "Loaded image with sample size " + decodeOptions.inSampleSize + "\t\t"
                                + "Bitmap width: " + outputBitmap.width
                                + "\theight: " + outputBitmap.height
                    )
                }
                fileDescriptor.close()
            } catch (e: FileNotFoundException) {
                e.printStackTrace()
            } catch (e: IOException) {
                e.printStackTrace()
            }
            return outputBitmap
        }
    }
}