package com.app.tudoayuda.api

/**
 * Modified from the source
 * https://medium.com/impulsiveweb/retrofit-multiple-file-upload-with-progress-in-android-82634b494df3
 * */
import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import com.app.tudoayuda.utils.Constants
import com.app.tudoayuda.utils.FileUriUtils
import com.app.tudoayuda.utils.GetSet
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okio.BufferedSink
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.io.File
import java.io.FileInputStream
import java.io.IOException

class FileUploader internal constructor(
    val mContext: Context,
    val fileType: String,
    val fileUploaderCallback: FileUploaderCallback
) {
    var uploadIndex = -1
    private var totalFileLength: Long = 0
    private var totalFileUploaded: Long = 0
    private val uploadInterface: ApiInterface =
        com.app.tudoayuda.api.ApiClient.createUploadService(ApiInterface::class.java)
    private var uploadResponse: HashMap<String, String> = HashMap()

    companion object {
        private const val DEFAULT_BUFFER_SIZE = 2048
    }

    interface FileUploaderCallback {
        fun onError()
        fun onFinish(responses: HashMap<String, String>)
        fun onProgressUpdate(currentpercent: Int, totalpercent: Int, filenumber: Int)
    }

    inner class PRRequestBody(private val mFile: File) : RequestBody() {
        override fun contentType(): MediaType? {
            return fileType.toMediaTypeOrNull()
        }

        @Throws(IOException::class)
        override fun contentLength(): Long {
            return mFile.length()
        }

        @Throws(IOException::class)
        override fun writeTo(sink: BufferedSink) {
            val fileLength = mFile.length()
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            val `in` = FileInputStream(mFile)
            var uploaded: Long = 0
            try {
                var read: Int
                val handler = Handler(Looper.getMainLooper())
                while (`in`.read(buffer).also { read = it } != -1) {

                    // update progress on UI thread
                    handler.postDelayed(ProgressUpdater(uploaded, fileLength), 300)
                    uploaded += read.toLong()
                    sink.write(buffer, 0, read)
                }
            } finally {
                `in`.close()
            }
        }
    }

    fun uploadSingleFile(fileUri: Uri) {
        val realPath: String = FileUriUtils.getRealPath(mContext, fileUri).toString()
        val file: File = File(realPath)
        val fileName: String = FileUriUtils.getFileName(fileUri)
        totalFileLength = file.length()
        val fileBody = PRRequestBody(file)
        val mimeType: String = mContext.contentResolver.getType(fileUri).toString()
        // create RequestBody instance from file
        val requestBody: RequestBody = com.app.tudoayuda.api.ApiClient.createUploadRequestBody(
            file, mimeType
        )
        val filePart: MultipartBody.Part =
            MultipartBody.Part.createFormData(
                Constants.TAG_IMAGE,
                fileName,
                fileBody
            )
        val userIdRequestBody: RequestBody = com.app.tudoayuda.api.ApiClient.toPlainTextBody(GetSet.getUserId())
        val typeRequestBody: RequestBody = com.app.tudoayuda.api.ApiClient.toPlainTextBody(fileType)
        val nameRequestBody: RequestBody = com.app.tudoayuda.api.ApiClient.toPlainTextBody(fileName)

        val call: Call<HashMap<String, String>> = uploadInterface.uploadFile(
            filePart, userIdRequestBody, typeRequestBody, nameRequestBody
        )
        call.enqueue(object : Callback<HashMap<String, String>> {
            override fun onResponse(
                call: Call<HashMap<String, String>>,
                response: Response<HashMap<String, String>>
            ) {
                if (response.isSuccessful) {
                    try {
                        uploadResponse = response.body()!!
                        this@FileUploader.fileUploaderCallback.onFinish(uploadResponse)
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            }

            override fun onFailure(call: Call<HashMap<String, String>>, t: Throwable) {
                this@FileUploader.fileUploaderCallback.onError()
            }
        })
    }

    private inner class ProgressUpdater(private val mUploaded: Long, private val mTotal: Long) :
        Runnable {
        override fun run() {
            val currentPercent = (100 * mUploaded / mTotal).toInt()
            val totalPercent = (100 * (totalFileUploaded + mUploaded) / totalFileLength).toInt()
            fileUploaderCallback.onProgressUpdate(currentPercent, totalPercent, uploadIndex + 1)
        }
    }

}