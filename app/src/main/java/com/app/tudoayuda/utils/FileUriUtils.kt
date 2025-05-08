package com.app.tudoayuda.utils

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.database.Cursor
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.text.TextUtils
import android.util.Log
import android.webkit.MimeTypeMap
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.app.tudoayuda.BuildConfig
import org.apache.commons.io.IOUtils
import timber.log.Timber
import java.io.*

/**
 * This file was taken from
 *     https://gist.github.com/HBiSoft/15899990b8cd0723c3a894c1636550a8
 *
 * Later on it was modified from the below resource:
 *     https://raw.githubusercontent.com/iPaulPro/aFileChooser/master/aFileChooser/src/com/ipaulpro/afilechooser/utils/FileUtils.java
 *     https://raw.githubusercontent.com/iPaulPro/aFileChooser/master/aFileChooser/src/com/ipaulpro/afilechooser/utils/FileUtils.java
 */

object FileUriUtils {

    private val TAG = FileUriUtils::class.java.simpleName
    fun getRealPath(context: Context, uri: Uri): String? {
        var path :String ?= null
        if (Build.VERSION.SDK_INT == Build.VERSION_CODES.Q) {
            path = getFilePathFromUri(context,uri)
        }else{
            path = getPathFromLocalUri(context, uri)
            if (path == null) {
                path = getPathFromRemoteUri(context, uri)
            }

        }
        Timber.tag(TAG).d("getRealPath %s", path)
        return path
    }

    private fun getFilePathFromUri(context: Context, uri: Uri): String? {
        var `is`: InputStream? = null
        if (uri.authority != null) {
            try {
                `is` = context.contentResolver.openInputStream(uri)
                val bmp = BitmapFactory.decodeStream(`is`)
                return savePicture(context, bmp, uri.path.hashCode().toString())
                Log.e(TAG, "getFilePathFromUri: "+ uri.path.hashCode().toString() )
            } catch (e: FileNotFoundException) {
                e.printStackTrace()
            } finally {
                try {
                    `is`!!.close()
                } catch (e: IOException) {
                    e.printStackTrace()
                }
            }
        }
        return null
    }

    fun savePicture(context: Context?, bitmap: Bitmap, imageSuffix: String): String? {
        val savedImage: File = getTemporalFile(context!!, "$imageSuffix.jpeg")!!
        var fos: FileOutputStream? = null
        if (savedImage.exists()) {
            savedImage.delete()
        }
        try {
            fos = FileOutputStream(savedImage.path)
            bitmap.compress(Bitmap.CompressFormat.JPEG, 80, fos)
        } catch (e: IOException) {
            e.printStackTrace()
        } finally {
            if (!bitmap.isRecycled) {
                bitmap.recycle()
            }
            if (fos != null) {
                try {
                    fos.close()
                } catch (e: IOException) {
                    e.printStackTrace()
                }
            }
        }
        return savedImage.absolutePath
    }

    fun getExtension(context:Context,uri: Uri): String? {
        val extension: String?

        //Check uri format to avoid null
        extension = if (uri.scheme == ContentResolver.SCHEME_CONTENT) {
            //If scheme is a content
            val mime = MimeTypeMap.getSingleton()
            mime.getExtensionFromMimeType(context.getContentResolver().getType(uri))
        } else {
            //If scheme is a File
            //This will replace white spaces with %20 and also other special characters. This will avoid returning null values on file name with spaces and special characters.
            MimeTypeMap.getFileExtensionFromUrl(
                getUriFromFile(
                    context,
                    File(uri.path)
                ).toString())
        }
        Log.d(StorageUtils.TAG, "getExtension: $extension")
        return extension
    }

    fun getUriFromFile(context:Context,dir: File?): Uri? {
        return if (dir != null && dir.exists()) {
            FileProvider.getUriForFile(context, BuildConfig.APPLICATION_ID + ".provider", dir)
        } else {
            null
        }
    }

    fun getExtCachesDir(context:Context): File? {
        val mDataDir = ContextCompat.getExternalCacheDirs(context)[0]
        if (!mDataDir.exists()) {
            mDataDir.mkdirs()
        }
        return if (mDataDir.exists()) mDataDir else null
    }

    fun getTemporalFile(context: Context, payload: String): File? {
        return File(context.externalCacheDir, "Idemand" + payload)
    }

    fun fileFromContentUri(context: Context, contentUri: Uri?, ext: String): String? {
        // Preparing Temp file name
        val fileName = "TEMP_" + System.currentTimeMillis() + "." + ext
        val tempFile: File = File(getExtCachesDir(context), fileName)
        try {
            // Creating Temp file
            tempFile.createNewFile()
            val oStream = FileOutputStream(tempFile)
            val inputStream = context.contentResolver.openInputStream(contentUri!!)
            IOUtils.copy(inputStream, oStream)
            oStream.flush()
        } catch (e: java.lang.Exception) {
            Log.e(StorageUtils.TAG, "fileFromContentUri: " + e.message)
        }
        if (tempFile != null) {
            Log.d(StorageUtils.TAG, "fileFromContentUri: " + tempFile.absolutePath)
        }
        return tempFile.absolutePath
    }

    private fun getPathFromLocalUri(context: Context, uri: Uri): String? {

        val isKitKat = Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT

        // DocumentProvider
        if (isKitKat && DocumentsContract.isDocumentUri(context, uri)) {
            // ExternalStorageProvider
            when {
                isExternalStorageDocument(uri) -> {
                    val docId = DocumentsContract.getDocumentId(uri)
                    val split = docId.split(":".toRegex()).toTypedArray()
                    val type = split[0]

                    // This is for checking Main Memory
                    if ("primary".equals(type, ignoreCase = true)) {
                        return Environment.getExternalStorageDirectory().toString() + "/" + split[1]
                    }
                }
                isDownloadsDocument(uri) -> {
                    var cursor: Cursor? = null
                    try {
                        cursor = context.contentResolver.query(
                            uri,
                            arrayOf(MediaStore.MediaColumns.DISPLAY_NAME),
                            null,
                            null,
                            null
                        )
                        cursor!!.moveToNext()
                        val fileName = cursor.getString(0)
                        val path = Environment.getExternalStorageDirectory()
                            .toString() + "/Download/" + fileName
                        if (!TextUtils.isEmpty(path)) {
                            return path
                        }
                    } finally {
                        cursor?.close()
                    }
                    val id = DocumentsContract.getDocumentId(uri)
                    if (id.startsWith("raw:")) {
                        return id.replaceFirst("raw:".toRegex(), "")
                    }
                    val contentUri = ContentUris.withAppendedId(
                        Uri.parse("content://downloads"),
                        java.lang.Long.valueOf(id)
                    )
                    return getDataColumn(context, contentUri, null, null)
                }
                isMediaDocument(uri) -> {
                    val docId = DocumentsContract.getDocumentId(uri)
                    val split =
                        docId.split(":".toRegex()).dropLastWhile { it.isEmpty() }.toTypedArray()
                    val type = split[0]

                    var contentUri: Uri? = null
                    when (type) {
                        "image" -> {
                            contentUri = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                        }
                        "video" -> {
                            contentUri = MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                        }
                        "audio" -> {
                            contentUri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
                        }
                    }

                    val selection = "_id=?"
                    val selectionArgs = arrayOf(split[1])

                    return getDataColumn(context, contentUri, selection, selectionArgs)
                }
            } // MediaProvider
            // DownloadsProvider
        } else if ("content".equals(uri.scheme!!, ignoreCase = true)) {

            // Return the remote address
            return if (isGooglePhotosUri(uri)) uri.lastPathSegment else getDataColumn(
                context,
                uri,
                null,
                null
            )
        } else if ("file".equals(uri.scheme!!, ignoreCase = true)) {
            return uri.path
        } // File
        // MediaStore (and general)

        return null
    }

    private fun getDataColumn(
        context: Context,
        uri: Uri?,
        selection: String?,
        selectionArgs: Array<String>?
    ): String? {

        var cursor: Cursor? = null
        val column = "_data"
        val projection = arrayOf(column)

        try {
            cursor =
                context.contentResolver.query(uri!!, projection, selection, selectionArgs, null)
            if (cursor != null && cursor.moveToFirst()) {
                val index = cursor.getColumnIndexOrThrow(column)
                return cursor.getString(index)
            }
        } catch (ex: Exception) {
        } finally {
            cursor?.close()
        }
        return null
    }

    public fun getFilePath(context: Context, uri: Uri): String? {

        var cursor: Cursor? = null
        val projection = arrayOf(MediaStore.MediaColumns.DISPLAY_NAME)

        try {
            cursor = context.contentResolver.query(uri, projection, null, null, null)
            if (cursor != null && cursor.moveToFirst()) {
                val index = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
                return cursor.getString(index)
            }
        } finally {
            cursor?.close()
        }
        return null
    }

    private fun getPathFromRemoteUri(context: Context, uri: Uri): String? {
        // The code below is why Java now has try-with-resources and the Files utility.
        var file: File? = null
        var inputStream: InputStream? = null
        var outputStream: OutputStream? = null
        var success = false
        try {
            val extension = getFileExtension(uri)
            inputStream = context.contentResolver.openInputStream(uri)
            val fileName = System.currentTimeMillis().toString() + extension
            val fileDir = StorageUtils.getDestDirectory(
                StorageUtils.TAG_IMAGES,
                StorageUtils.TAG_CACHE,
                true
            )
            file = StorageUtils.createNewFile(fileDir, fileName)
            if (file == null) return null
            outputStream = FileOutputStream(file)
            if (inputStream != null) {
                inputStream.copyTo(outputStream, bufferSize = 4 * 1024)
                success = true
            }
        } catch (ignored: IOException) {
        } finally {
            try {
                inputStream?.close()
            } catch (ignored: IOException) {
            }

            try {
                outputStream?.close()
            } catch (ignored: IOException) {
                // If closing the output stream fails, we cannot be sure that the
                // target file was written in full. Flushing the stream merely moves
                // the bytes into the OS, not necessarily to the file.
                success = false
            }
        }
        return if (success) file!!.path else null
    }

    fun getFileName(fileUri: Uri): String {
        var fileName: String = ""
        if (fileUri.scheme.equals("content")) {
            val cursor: Cursor? =
                StorageUtils.mContext.contentResolver.query(fileUri, null, null, null, null);
            try {
                if (cursor != null && cursor.moveToFirst()) {
                    fileName =
                        cursor.getString(cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME));
                }
            } finally {
                cursor?.close();
            }
        } else {
            fileName = fileUri.path.toString();
            val cut: Int = fileName.lastIndexOf('/');
            if (cut != -1) {
                fileName = fileName.substring(cut + 1);
            }
        }

        return fileName;
    }

    fun getFileName(filePath: String): String {
        val fileName = filePath.substringAfterLast("/")
        return fileName;
    }

    /**
     * Get Image Extension i.e. .png, .jpg
     *
     * @return extension of image with dot, or default .jpg if it none.
     */
    fun getFileExtension(fileUri: Uri): String {
        var extension: String? = null

        try {
            val filePath = fileUri.path
            if (filePath != null && filePath.lastIndexOf(".") != -1) {
                extension = filePath.substring(filePath.lastIndexOf(".") + 1)
            }
        } catch (e: Exception) {
            extension = null
        }

        if (extension == null || extension.isEmpty()) {
            // default extension for matches the previous behavior of the plugin
            extension = ""
        }

        return ".$extension"
    }

    /**
     * Get Image Extension i.e. .png, .jpg
     *
     * @return extension of image with dot, or default .jpg if it none.
     */
    fun getFileExtension(fileName: String): String {
        var extension: String? = null

        try {
            if (fileName.lastIndexOf(".") != -1) {
                extension = fileName.substring(fileName.lastIndexOf(".") + 1)
            }
        } catch (e: Exception) {
            extension = null
        }

        if (extension == null || extension.isEmpty()) {
            // default extension for matches the previous behavior of the plugin
            extension = ""
        }

        return ".$extension"
    }

    /**
     * Get Image Extension i.e. .png, .jpg
     *
     * @return extension of image with dot, or default .jpg if it none.
     */
    fun getFileExtension(file: File): String {
        return getFileExtension(Uri.fromFile(file))
    }

    /**
     * @param uri The Uri to check.
     * @return Whether the Uri authority is ExternalStorageProvider.
     */
    private fun isExternalStorageDocument(uri: Uri): Boolean {
        return "com.android.externalstorage.documents" == uri.authority
    }

    /**
     * @param uri The Uri to check.
     * @return Whether the Uri authority is DownloadsProvider.
     */
    private fun isDownloadsDocument(uri: Uri): Boolean {
        return "com.android.providers.downloads.documents" == uri.authority
    }

    /**
     * @param uri The Uri to check.
     * @return Whether the Uri authority is MediaProvider.
     */
    private fun isMediaDocument(uri: Uri): Boolean {
        return "com.android.providers.media.documents" == uri.authority
    }

    /**
     * @param uri The Uri to check.
     * @return Whether the Uri authority is Google Photos.
     */
    private fun isGooglePhotosUri(uri: Uri): Boolean {
        return "com.google.android.apps.photos.content" == uri.authority
    }

    fun printFileSize(file: File?): String {
        if (file != null && file.exists()) {
            // size of a file (in bytes)
            val bytes = file.length()
            val kilobytes = bytes / 1024
            val megabytes = kilobytes / 1024
            return "$kilobytes KB $megabytes MB"
        } else {
            return ""
        }
    }

    fun getFileBytes(file: File): ByteArray {
        val size = file.length().toInt()
        val bytes = ByteArray(size)
        try {
            val buf = BufferedInputStream(FileInputStream(file))
            buf.read(bytes, 0, bytes.size)
            buf.close()
        } catch (e: IOException) {
            // TODO Auto-generated catch block
            e.printStackTrace()
        }
        return bytes
    }
    fun getPathFromUri(context: Context, uri: Uri): String? {
        // Handle file URIs directly
        if (DocumentsContract.isDocumentUri(context, uri)) {
            // Handle the documents provider
            val docId = DocumentsContract.getDocumentId(uri)
            val split = docId.split(":")
            val type = split[0]

            // Handle images based on the type
            when (type) {
                "primary" -> {
                    return "${Environment.getExternalStorageDirectory()}/${split[1]}"
                }
                else -> {
                    // Handle non-primary volumes if necessary
                }
            }
        } else if (uri.scheme.equals("content", true)) {
            // Handle content URIs
            val projection = arrayOf(MediaStore.Images.Media.DATA)
            context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                val columnIndex = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATA)
                if (cursor.moveToFirst()) {
                    return cursor.getString(columnIndex) // Return the file path as a String
                }
            }
        } else if (uri.scheme.equals("file", true)) {
            return uri.path // Directly return the path for file URIs
        }

        // Return null if no path is found
        return null
    }


}