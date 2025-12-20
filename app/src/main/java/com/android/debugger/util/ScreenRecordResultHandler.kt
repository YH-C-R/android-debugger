package com.android.debugger.util

import android.util.Log
import java.io.File

/**
 * Singleton to handle screen recording results and communicate between
 * ScreenRecordHelper and CommandViewModel
 */
object ScreenRecordResultHandler {
    private const val TAG = "ScreenRecordResultHandler"
    private var callback: ((File) -> Unit)? = null

    fun setCallback(callback: (File) -> Unit) {
        this.callback = callback
        Log.d(TAG, "Callback registered")
    }

    fun onRecordingStopped(file: File) {
        Log.d(TAG, "onRecordingStopped called with file: ${file.absolutePath}")
        Log.d(TAG, "Callback is null: ${callback == null}")
        callback?.invoke(file)
        Log.d(TAG, "Callback invoked")
    }
}