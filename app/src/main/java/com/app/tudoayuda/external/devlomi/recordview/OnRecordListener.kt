package com.app.tudoayuda.external.devlomi.recordview

/**
 * Created by Devlomi on 24/08/2017.
 */
interface OnRecordListener {
    fun onStart()
    fun onCancel()
    fun onFinish(recordTime: Long)
    fun onLessThanSecond()
}