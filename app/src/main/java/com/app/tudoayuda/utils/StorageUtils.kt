package com.app.tudoayuda.utils

import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Build.VERSION
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import com.google.android.datatransport.runtime.logging.Logging
import com.app.tudoayuda.R
import kotlinx.coroutines.*
import timber.log.Timber
import java.io.*
import java.net.URL
import java.nio.channels.FileChannel


class StorageUtils {

    companion object {
        lateinit var mContext: Context
        const val TAG_CACHE = "cache"
        const val TAG_EXTERNAL = "external"
        const val TAG_PUBLIC = "public"
        const val TAG_DOCUMENTS = "Documents"
        const val TAG_IMAGES = "Images"
        const val TAG_AUDIO = "Audio"
        const val TAG_AUDIO_SENT = "audio_sent"
        const val TAG_SENT = "Sent"
        const val EXT_TYPE_JPG = ".jpg"
        const val EXT_TYPE_PNG = ".png"
        const val EXT_TYPE_GIF = ".gif"
        const val EXT_TYPE_PDF = ".pdf"
        const val MIME_TYPE_PDF = "pdf"
        const val TAG_NO_MEDIA = ".nomedia"
        val TAG = StorageUtils::class.java.simpleName
        private lateinit var BASE_IMAGE_NAME: String

        fun init(context: Context) {
            mContext = context
            BASE_IMAGE_NAME = context.getString(R.string.app_name)
        }

        fun getDestDirectory(
            fileType: String,
            storageType: String,
            isCreateDir: Boolean
        ): File {
            val destDir: File = if (VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                getDirectoryQ(fileType, storageType, isCreateDir)
            } else {
                getDirectory(fileType, storageType, isCreateDir)
            }
            Timber.tag(TAG).d("getDestDirectory: %s", destDir.absolutePath)
            return destDir
        }

        @RequiresApi(Build.VERSION_CODES.Q)
        private fun getDirectoryQ(
            fileType: String,
            storageType: String,
            isCreateDir: Boolean
        ): File {
            var destDir: File
            if (storageType == TAG_CACHE) {
                destDir = getCacheDir(fileType, isCreateDir)
            } else {
                var relativeLocation = if (fileType == TAG_IMAGES) Environment.DIRECTORY_PICTURES
                else if (fileType == TAG_AUDIO) Environment.DIRECTORY_MUSIC
                else if (fileType == TAG_AUDIO_SENT) Environment.DIRECTORY_MUSIC + File.separator + TAG_SENT
                else Environment.DIRECTORY_DOCUMENTS
                relativeLocation += File.separator
                destDir = mContext.getExternalFilesDir(relativeLocation)!!
                if (isCreateDir) {
                    if (!destDir.exists()) {
                        if (destDir.mkdirs()) {
                        }
                    }
                    if (fileType == TAG_AUDIO_SENT) {
                        val noMediaFile = File(destDir.absoluteFile, TAG_NO_MEDIA)
                        try {
                            if (!noMediaFile.exists()) {
                                noMediaFile.createNewFile()
                            }
                        } catch (e: IOException) {
                            e.printStackTrace()
                        }
                    }
                }
            }
//            Timber.tag(TAG).d("getDirectoryQ: %s", destDir.absolutePath)
            return destDir
        }

        private fun getDirectory(
            from: String,
            storageType: String,
            isCreateDir: Boolean
        ): File {
            val filesDir: File
            if (storageType == TAG_CACHE) {
                filesDir = getCacheDir(from, isCreateDir)
            } else if (storageType == TAG_EXTERNAL) {
                filesDir = ContextCompat.getExternalFilesDirs(
                    mContext,
                    when (from) {
                        TAG_IMAGES -> TAG_IMAGES
                        TAG_AUDIO -> TAG_AUDIO
                        TAG_AUDIO_SENT -> TAG_AUDIO + File.separator + TAG_SENT
                        else -> TAG_DOCUMENTS
                    }
                )[0]
                if (!filesDir.exists()) {
                    filesDir.mkdirs()
                }
                if (filesDir.exists()) {
//                    Timber.tag(TAG).d("getDirectory: %s", filesDir.absolutePath)
                    return filesDir
                }
            } else {
                val sb = StringBuilder()
                sb.append(Environment.getExternalStorageDirectory().toString())
                sb.append(File.separator)
                sb.append(mContext.getString(R.string.app_name))
                sb.append(File.separator)
                sb.append(mContext.getString(R.string.app_name))
                when (from) {
                    TAG_IMAGES -> {
                        sb.append(TAG_IMAGES)
                    }
                    TAG_DOCUMENTS -> {
                        sb.append(TAG_DOCUMENTS)
                    }
                    TAG_AUDIO -> sb.append(TAG_AUDIO)
                    TAG_AUDIO_SENT -> sb.append(TAG_AUDIO + File.separator + TAG_SENT)
                    else -> {

                    }
                }
                filesDir = File(sb.toString())
                if (isCreateDir) {
                    if (!filesDir.exists()) {
                        filesDir.mkdirs()
                    }
                    if (from == TAG_AUDIO_SENT) {
                        val noMediaFile = File(filesDir.absoluteFile, TAG_NO_MEDIA)
                        try {
                            if (!noMediaFile.exists()) {
                                noMediaFile.createNewFile()
                            }
                        } catch (e: IOException) {
                            e.printStackTrace()
                        }
                    }
                }
            }
//            Timber.tag(TAG).d("getDirectory: %s", filesDir.absolutePath)
            return filesDir
        }

        fun createNewFile(
            destDir: File,
            fileName: String
        ): File {
            val destFile = File(destDir, fileName)
            if (!destFile.exists()) {
                destFile.createNewFile()
            }
            return destFile
        }

        fun getTempImage(context: Context, imageSuffix: String): File {
            return File(getCacheDir(TAG_IMAGES, true), BASE_IMAGE_NAME + imageSuffix)
        }

        fun getTempFile(destDir: File, fileName: String): File {
            return File(destDir, fileName)
        }

        fun getCacheDir(from: String, isCreateDir: Boolean): File {
            val filesDir = File(
                mContext.externalCacheDir,
                if (from == TAG_IMAGES) TAG_IMAGES else if (from == TAG_AUDIO) TAG_AUDIO else TAG_DOCUMENTS
            )
            if (isCreateDir) {
                if (!filesDir.exists()) {
                    filesDir.mkdirs()
                }
            }
            return filesDir
        }

        @Throws(IOException::class)
        private fun copyFile(sourceFile: File, destFile: File) {
            if (!sourceFile.exists()) {
                return
            }
            val source: FileChannel = FileInputStream(sourceFile).channel
            val destination: FileChannel = FileOutputStream(destFile).channel
            destination.transferFrom(source, 0, source.size())
            source.close()
            destination.close()
        }

        fun saveBitmap(
            bitmap: Bitmap,
            storageType: String,
            fileName: String,
            isCreateDir: Boolean
        ): File {
            if (VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                if (storageType == TAG_PUBLIC) {
                    val contentValues = getImageContentValues(fileName, "image/png")
                    val resolver = mContext.contentResolver
                    val uri: Uri? = getPublicImageUri(contentValues, resolver)
                    if (uri != null && contentValues != null) {
                        try {
                            saveBitmapToStream(
                                bitmap, resolver.openOutputStream(uri)!!
                            )
                            contentValues.put(MediaStore.Images.Media.IS_PENDING, false)
                            resolver.update(uri, contentValues, null, null)
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }
                    if (uri != null) {
                        val realPath = FileUriUtils.getRealPath(mContext, uri)
                        if (realPath != null) {
                            val file = File(realPath)
                            Timber.tag(TAG).d("saveBitmap: %s", uri).toString()
                            Timber.tag(TAG).d("saveBitmap: %s", realPath)
                            return file
                        }
                    }
                    return File("")
                } else {
                    val filesDir = getDirectoryQ(TAG_IMAGES, storageType, isCreateDir)
                    val file = File(filesDir, fileName)
                    try {
                        FileOutputStream(file).use { out ->
                            bitmap.compress(
                                Bitmap.CompressFormat.JPEG,
                                90,
                                out
                            ) // bmp is your Bitmap instance
                        }
                    } catch (e: IOException) {
                        e.printStackTrace()
                    }
                    return file
                }
            } else {
                val destDir = getDirectory(TAG_IMAGES, storageType, isCreateDir)
                val destFile = createNewFile(destDir, fileName)
                //Convert bitmap to byte array
                val bos: ByteArrayOutputStream = ByteArrayOutputStream()
                bitmap.compress(Bitmap.CompressFormat.JPEG, 90 /*ignored for PNG*/, bos);
                //write the bytes in file
                val fos: FileOutputStream = FileOutputStream(destFile)
                fos.write(bos.toByteArray())
                fos.flush()
                fos.close()
                return destFile.absoluteFile
            }
        }

        @RequiresApi(Build.VERSION_CODES.Q)
        private fun getImageContentValues(fileName: String, mimeType: String): ContentValues? {
            val contentValues: ContentValues = ContentValues()
            contentValues.put(
                MediaStore.MediaColumns.DISPLAY_NAME, fileName
            )
            contentValues.put(
                MediaStore.MediaColumns.MIME_TYPE, mimeType
            )
            contentValues.put(MediaStore.Images.Media.IS_PENDING, true)
            contentValues.put(
                MediaStore.MediaColumns.RELATIVE_PATH,
                Environment.DIRECTORY_PICTURES + File.separator + mContext.getString(R.string.app_name) + TAG_IMAGES
            )
            return contentValues
        }

        @RequiresApi(Build.VERSION_CODES.Q)
        public fun getAudioContentValues(fileName: String, mimeType: String): ContentValues? {
            val contentValues: ContentValues = ContentValues()
            contentValues.put(
                MediaStore.Audio.Media.TITLE, fileName
            )
            contentValues.put(
                MediaStore.Audio.Media.DISPLAY_NAME, fileName
            )
            contentValues.put(
                MediaStore.Audio.Media.MIME_TYPE, mimeType
            )
            contentValues.put(
                MediaStore.MediaColumns.RELATIVE_PATH,
                Environment.DIRECTORY_MUSIC + File.separator + mContext.getString(R.string.app_name) + TAG_AUDIO
            )
            return contentValues
        }

        private fun getPublicImageUri(
            contentValues: ContentValues?,
            resolver: ContentResolver
        ): Uri? {
            var uri: Uri? = null
            try {
                uri = resolver.insert(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    contentValues
                )
            } catch (e: Exception) {
                Timber.tag(TAG).e("Error inserting picture in MediaStore: %s", e.message);
            }
            return uri
        }

        fun saveImageUrlToGallery(mContext: Context, imageUrl: String, mimeType: String) {
            if (!imageUrl.isNullOrEmpty()) {
                val urlImage: URL = URL(imageUrl)
                // async task to get bitmap from url
                val result: Deferred<Bitmap?> = GlobalScope.async {
                    urlImage.toBitmap()
                }
                GlobalScope.launch(Dispatchers.Main) {
                    val bitmap = result.await()
                    if (VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        val contentValues = getImageContentValues(
                            FileUriUtils.getFileName(imageUrl),
                            if (mimeType.isNotEmpty()) mimeType else "image/jpeg"
                        )
                        val resolver = mContext.contentResolver
                        val uri: Uri? = getPublicImageUri(contentValues, resolver)

                        if (uri != null && bitmap != null && contentValues != null) {
                            try {
                                saveBitmapToStream(bitmap, resolver.openOutputStream(uri)!!)
                                contentValues.put(MediaStore.Images.Media.IS_PENDING, false)
                                mContext.contentResolver.update(uri, contentValues, null, null)
                                AppUtils.makeToast(mContext.getString(R.string.image_saved_in_galley_successfully))
                            } catch (e: Exception) {
                                AppUtils.makeToast(mContext.getString(R.string.invalid_image))
                                e.printStackTrace()
                            }
                        } else {
                            val bitmap = BitmapFactory.decodeResource(
                                mContext.resources,
                                R.drawable.default_user_image
                            )
                            saveBitmap(mContext, bitmap)
                        }
                    } else {
                        try {
                            val destDir = getDestDirectory(
                                TAG_IMAGES,
                                TAG_PUBLIC,
                                true
                            )
                            val destFile =
                                createNewFile(destDir, FileUriUtils.getFileName(imageUrl))
                            if (bitmap != null) {
                                saveBitmapToStream(bitmap, FileOutputStream(destFile))
                                refreshGallery(destFile)
                                AppUtils.makeToast(mContext.getString(R.string.image_saved_in_galley_successfully))
                            } else {
                                val bitmap = BitmapFactory.decodeResource(
                                    mContext.resources,
                                    R.drawable.default_user_image
                                )
                                saveBitmap(mContext, bitmap)
                            }
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }
                }
            } else {
                AppUtils.makeToast(mContext.getString(R.string.invalid_image))
            }
        }

        fun saveImageFileToGallery(mContext: Context, file: File, mimeType: String) {
            if (VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val contentValues = getImageContentValues(
                    FileUriUtils.getFileName(file.absolutePath),
                    if (mimeType.isNotEmpty()) mimeType else "image/jpeg"
                )
                val resolver = mContext.contentResolver
                val uri: Uri? = getPublicImageUri(contentValues, resolver)
                val bitmap: Bitmap = BitmapFactory.decodeFile(file.absolutePath)
                if (uri != null && contentValues != null) {
                    try {
                        saveBitmapToStream(bitmap, resolver.openOutputStream(uri))
                        contentValues.put(MediaStore.Images.Media.IS_PENDING, false)
                        mContext.contentResolver.update(uri, contentValues, null, null)
                        AppUtils.makeToast(mContext.getString(R.string.image_saved_in_galley_successfully))
                    } catch (e: Exception) {
                        resolver.delete(uri, null, null)
                        Timber.tag(TAG).e("Error adding picture to gallery: %s", e.message);
                    }
                }
            } else {
                val destFile: File
                val bitmap = BitmapFactory.decodeFile(file.absolutePath)
                try {
                    destFile = saveBitmap(
                        bitmap,
                        TAG_PUBLIC,
                        FileUriUtils.getFileName(file.absolutePath),
                        true
                    )
                    refreshGallery(destFile)
                    AppUtils.makeToast(mContext.getString(R.string.image_saved_in_galley_successfully))
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }

        private fun saveBitmapToStream(bitmap: Bitmap, outputStream: OutputStream?) {
            if (outputStream != null) {
                try {
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 90, outputStream)
                    outputStream.close()
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }

        // extension function to get bitmap from url
        private fun URL.toBitmap(): Bitmap? {
            return try {
                BitmapFactory.decodeStream(openStream())
            } catch (e: IOException) {
                null
            }
        }

        fun refreshGallery(file: File) {
            try {
                val scanIntent = Intent(Intent.ACTION_MEDIA_SCANNER_SCAN_FILE)
                val contentUri = Uri.fromFile(file)
                scanIntent.data = contentUri
                mContext.sendBroadcast(scanIntent)
                MediaScannerConnection.scanFile(
                    mContext, arrayOf(file.absolutePath), null
                ) { path, uri ->
                    Logging.i(
                        TAG,
                        "Finished scanning " + file.absolutePath
                    ,"")
                }
            } catch (e: java.lang.Exception) {
                e.printStackTrace()
            }
        }

        fun savePDF(file: File, mimeType: String) {
            val fileName = FileUriUtils.getFileName(file.absolutePath)
            if (VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val contentValues: ContentValues = ContentValues()
                contentValues.put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                contentValues.put(
                    MediaStore.Downloads.MIME_TYPE,
                    if (mimeType.isNotEmpty()) mimeType else "application/pdf"
                )
                contentValues.put(
                    MediaStore.Downloads.RELATIVE_PATH,
                    Environment.DIRECTORY_DOWNLOADS + File.separator + mContext.getString(R.string.app_name) + TAG_DOCUMENTS
                )
                contentValues.put(MediaStore.Downloads.IS_PENDING, true)
                val resolver: ContentResolver = mContext.contentResolver
                val insertUri: Uri?
                try {
                    insertUri =
                        resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
                    val outputStream = resolver.openOutputStream(insertUri!!)
                    val inputStream = FileInputStream(file)
                    writeFileStream(outputStream, inputStream)
                } catch (e: Exception) {
                    Timber.tag(TAG).e("savePDF: %s", e.message);
                    return
                }

                try {
                    contentValues.put(MediaStore.Downloads.IS_PENDING, false)
                    mContext.contentResolver.update(insertUri, contentValues, null, null)
                    AppUtils.makeToast(mContext.getString(R.string.document_saved_successfully))
                } catch (e: Exception) {
                    resolver.delete(insertUri, null, null)
                    Timber.tag(TAG).e("savePDFUpdate: %s", e.message);
                }
            } else {
                try {
                    val destDir = getDestDirectory(
                        TAG_DOCUMENTS,
                        TAG_PUBLIC,
                        true
                    )
                    val destFile = createNewFile(destDir, fileName)
                    val outputStream = FileOutputStream(destFile)
                    val inputStream = FileInputStream(file)
                    writeFileStream(outputStream, inputStream)
                    AppUtils.makeToast(mContext.getString(R.string.document_saved_successfully))
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }

        private fun writeFileStream(outputStream: OutputStream?, inputStream: FileInputStream) {
            var bytesRead = -1
            val buffer = ByteArray(1024)
            while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                outputStream?.write(buffer, 0, bytesRead)
            }
            outputStream?.close()
            inputStream.close()
        }

        public fun saveBitmap(mContext: Context, bitmap: Bitmap) {
            if (VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val contentValues = getImageContentValues(
                    mContext.getString(R.string.app_name) + System.currentTimeMillis()
                        .toString() + EXT_TYPE_JPG,
                    "image/jpeg"
                )
                val resolver = mContext.contentResolver
                val uri: Uri? = getPublicImageUri(contentValues, resolver)

                if (uri != null && contentValues != null) {
                    try {
                        saveBitmapToStream(bitmap, resolver.openOutputStream(uri)!!)
                        contentValues.put(MediaStore.Images.Media.IS_PENDING, false)
                        mContext.contentResolver.update(uri, contentValues, null, null)
                        AppUtils.makeToast(mContext.getString(R.string.image_saved_in_galley_successfully))
                    } catch (e: Exception) {
                        AppUtils.makeToast(mContext.getString(R.string.invalid_image))
                        e.printStackTrace()
                    }
                } else {
                    AppUtils.makeToast(mContext.getString(R.string.invalid_image))
                }
            } else {
                try {
                    val destDir = getDestDirectory(
                        TAG_IMAGES,
                        TAG_PUBLIC,
                        true
                    )
                    val destFile = createNewFile(
                        destDir, mContext.getString(R.string.app_name) + System.currentTimeMillis()
                            .toString() + EXT_TYPE_JPG
                    )
                    if (bitmap != null) {
                        saveBitmapToStream(bitmap, FileOutputStream(destFile))
                        refreshGallery(destFile)
                        AppUtils.makeToast(mContext.getString(R.string.image_saved_in_galley_successfully))
                    } else {
                        AppUtils.makeToast(mContext.getString(R.string.invalid_image))
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }

        fun deleteFile(recordVoicePath: String?) {
            val file = File(recordVoicePath)
            if (file.exists()) file.delete()
        }

        fun checkIfFileExists(fileType: String, storageType: String, fileName: String): Boolean {
            val destDir = getDestDirectory(fileType, storageType, false)
            val file = File(destDir, fileName)
            Timber.tag(TAG).d("checkIfFileExists: %s", file.absolutePath)
            Timber.tag(TAG).d("checkIfFileExists: %b", file.exists())
            return file.exists()
        }

        fun getFile(fileType: String, storageType: String, fileName: String): File {
            val destDir = getDestDirectory(fileType, storageType, false)
            val file = File(destDir, fileName)
            return file
        }

        fun downloadUrl(fileUrl: String, filePath: String): Boolean {
            URL(fileUrl).openStream().use { input ->
                FileOutputStream(File(filePath)).use { output ->
                    input.copyTo(output)
                    return true
                }
            }
        }

        fun getMediaDuration(context: Context?, fileUri: Uri?): Int {
            try {
                val mmr = MediaMetadataRetriever()
                mmr.setDataSource(context, fileUri)
                val durationStr = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                return durationStr!!.toInt()
            } catch (e: Exception) {
                e.printStackTrace()
            }
            return 0
        }

        fun milliSecondsToTimer(milliseconds: Long): String {
            var finalTimerString = ""
            var secondsString = ""

            // Convert total duration into time
            val hours = (milliseconds / (1000 * 60 * 60)).toInt()
            val minutes = (milliseconds % (1000 * 60 * 60)).toInt() / (1000 * 60)
            val seconds = (milliseconds % (1000 * 60 * 60) % (1000 * 60) / 1000).toInt()
            // Add hours if there
            if (hours > 0) {
                finalTimerString = "$hours:"
            }

            // Prepending 0 to seconds if it is one digit
            secondsString = if (seconds < 10) {
                "0$seconds"
            } else {
                "" + seconds
            }
            finalTimerString = "$finalTimerString$minutes:$secondsString"

            // return timer string
            return finalTimerString
        }
    }
}