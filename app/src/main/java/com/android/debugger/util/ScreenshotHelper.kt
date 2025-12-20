package com.android.debugger.util

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.hardware.display.VirtualDisplay
import android.media.MediaRecorder
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts

class ScreenRecordHelper(private val activity: ComponentActivity) {

    private var mediaProjection: MediaProjection? = null
    private var mediaRecorder: MediaRecorder? = null
    private var virtualDisplay: VirtualDisplay? = null

    private val mediaProjectionManager by lazy {
        activity.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
    }

    private val projectionCallback = object : MediaProjection.Callback() {
        override fun onStop() {
            stopRecording()
        }
    }

    private val recordLauncher =
        activity.registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->
            if (result.resultCode == Activity.RESULT_OK && result.data != null) {
                startProjection(result.resultCode, result.data!!)
            } else {
                // user denied
            }
        }

    fun startRecordFlow() {
        if (mediaProjection == null) {
            val intent = mediaProjectionManager.createScreenCaptureIntent()
            recordLauncher.launch(intent)
        } else {
            startRecording() // already have projection
        }
    }

    private fun startProjection(resultCode: Int, data: Intent) {
        mediaProjection =
            mediaProjectionManager.getMediaProjection(resultCode, data).apply {
                mediaProjection?.registerCallback(
                    projectionCallback,
                    Handler(Looper.getMainLooper())
                )
            }
        startRecording()
    }

    private fun startRecording() {
        // 1) configure mediaRecorder with output file, format, etc.
        // 2) prepare() and start() it
        // 3) createVirtualDisplay with mediaRecorder.surface
    }

    fun stopRecording() {
        // stop mediaRecorder, release virtualDisplay, optionally stop mediaProjection
    }

    fun release() {
        stopRecording()
        mediaProjection?.unregisterCallback(projectionCallback)
        mediaProjection?.stop()
        mediaProjection = null
    }

    fun isRecording(): Boolean {
        return mediaRecorder != null
    }
}
