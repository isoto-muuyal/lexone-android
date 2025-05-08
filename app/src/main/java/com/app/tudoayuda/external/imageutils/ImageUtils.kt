package com.app.tudoayuda.external.imageutils

import android.content.Context
import android.database.Cursor
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.provider.MediaStore
import androidx.exifinterface.media.ExifInterface
import timber.log.Timber
import java.io.IOException
import java.io.InputStream
import kotlin.math.roundToInt


class ImageUtils {

    companion object {

        val TAG = ImageUtils::class.java.simpleName

        fun scaleBitmap(bitmap: Bitmap, newWidth: Int, newHeight: Int): Bitmap {
            return Bitmap.createScaledBitmap(
                bitmap,
                newWidth,
                newHeight,
                false
            )
        }

        /**
         * Get rotation degrees of the selected image. E.g.: 0º, 90º, 180º, 240º.
         *
         * @param context    context.
         * @param imageUri   URI of image which will be analyzed.
         * @param fromCamera true if the image was taken from camera,
         * false if it was selected from the gallery.
         * @return degrees of rotation.
         */
        fun getRotation(context: Context, imageUri: Uri?, fromCamera: Boolean): Int {
            val rotation: Int = if (fromCamera) {
                getRotationFromCamera(context, imageUri)
            } else {
                getRotationFromGallery(context, imageUri)
            }
            Timber.tag(TAG).i("Image rotation: $rotation")
            return rotation
        }

        private fun getRotationFromCamera(context: Context, imageFile: Uri?): Int {
            var rotate = 0
            var inputStream: InputStream? = null
            try {
                if (imageFile != null) {
                    context.contentResolver.notifyChange(imageFile, null)
                    inputStream = context.contentResolver.openInputStream(imageFile)
                }
                if (inputStream != null) {
                    val exif = ExifInterface(inputStream) //imageFile.getPath());
                    val orientation: Int = exif.getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                    rotate = when (orientation) {
                        ExifInterface.ORIENTATION_ROTATE_270 -> 270
                        ExifInterface.ORIENTATION_ROTATE_180 -> 180
                        ExifInterface.ORIENTATION_ROTATE_90 -> 90
                        else -> 0
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                if (inputStream != null) {
                    try {
                        inputStream.close()
                    } catch (ignored: IOException) {
                    }
                }
            }
            return rotate
        }

        private fun getRotationFromGallery(context: Context, imageUri: Uri?): Int {
            var result = 0
            if (imageUri != null) {
                val columns = arrayOf(MediaStore.Images.Media.ORIENTATION)
                var cursor: Cursor? = null
                try {
                    cursor = context.contentResolver.query(imageUri, columns, null, null, null)
                    if (cursor != null && cursor.moveToFirst()) {
                        val orientationColumnIndex: Int = cursor.getColumnIndex(columns[0])
                        result = cursor.getInt(orientationColumnIndex)
                    }
                } catch (e: Exception) {
                    //Do nothing
                } finally {
                    if (cursor != null) {
                        cursor.close()
                    }
                } //End of try-catch block
            }
            return result
        }

        /**
         * Rotate image X degrees.
         */
        fun rotate(bitmap: Bitmap, degrees: Int): Bitmap {
            var bitmap = bitmap
            if (degrees != 0) {
                val matrix = Matrix()
                matrix.postRotate(degrees.toFloat())
                bitmap =
                    Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            }
            return bitmap
        }

        private fun calculateInSampleSize(
            options: BitmapFactory.Options,
            reqWidth: Int,
            reqHeight: Int
        ): Int {
            val height = options.outHeight
            val width = options.outWidth
            var inSampleSize = 1
            if (height > reqHeight || width > reqWidth) {
                val heightRatio = (height.toFloat() / reqHeight.toFloat()).roundToInt()
                val widthRatio = (width.toFloat() / reqWidth.toFloat()).roundToInt()
                inSampleSize = if (heightRatio < widthRatio) heightRatio else widthRatio
            }
            val totalPixels = width * height.toFloat()
            val totalReqPixelsCap = reqWidth * reqHeight * 2.toFloat()
            while (totalPixels / (inSampleSize * inSampleSize) > totalReqPixelsCap) {
                inSampleSize++
            }
            return inSampleSize
        }
    }
}