package com.android.debugger.util

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.hardware.display.VirtualDisplay
import android.media.MediaRecorder
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.util.DisplayMetrics
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import java.io.File

class ScreenRecordHelper(private val activity: ComponentActivity) {

    private val tag = "ScreenRecordHelper"
    private var mediaProjection: MediaProjection? = null
    private var mediaRecorder: MediaRecorder? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var isRecording = false
    private var currentOutputFile: File? = null
    private var onRecordingStoppedCallback: ((File) -> Unit)? = null

    private val mediaProjectionManager by lazy {
        activity.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
    }

    private val displayMetrics: DisplayMetrics
        get() = activity.resources.displayMetrics

    fun setOnRecordingStoppedCallback(callback: (File) -> Unit) {
        onRecordingStoppedCallback = callback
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
        if (isRecording) {
            Log.d(tag, "Already recording, ignoring start request")
            return
        }

        if (mediaProjection == null) {
            val intent = mediaProjectionManager.createScreenCaptureIntent()
            recordLauncher.launch(intent)
        } else {
            startRecording() // already have projection
        }
    }

    private fun startProjection(resultCode: Int, data: Intent) {
        mediaProjection = mediaProjectionManager.getMediaProjection(resultCode, data)
        mediaProjection?.registerCallback(projectionCallback, Handler(Looper.getMainLooper()))
        startRecording()
    }

    private fun startRecording() {
        if (mediaProjection == null) {
            Log.e(tag, "MediaProjection is null, cannot start recording")
            return
        }

        try {
            // Create output directory on SD card
            val outputDir = File(Environment.getExternalStorageDirectory(), "video_record")
            if (!outputDir.exists()) {
                outputDir.mkdirs()
                Log.d(tag, "Created directory: ${outputDir.absolutePath}")
            }

            currentOutputFile = File(outputDir, "screen_record_${System.currentTimeMillis()}.mp4")

            Log.d(tag, "Starting screen recording to: ${currentOutputFile?.absolutePath}")

            // Create and configure MediaRecorder
            mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(activity)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }.apply {
                setVideoSource(MediaRecorder.VideoSource.SURFACE)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setOutputFile(currentOutputFile?.absolutePath)
                setVideoEncoder(MediaRecorder.VideoEncoder.H264)
                setVideoSize(displayMetrics.widthPixels, displayMetrics.heightPixels)
                setVideoFrameRate(30)
                setVideoEncodingBitRate(5 * 1024 * 1024) // 5 Mbps
                prepare()
            }

            // Create virtual display
            virtualDisplay = mediaProjection?.createVirtualDisplay(
                "ScreenRecord",
                displayMetrics.widthPixels,
                displayMetrics.heightPixels,
                displayMetrics.densityDpi,
                0, // flags
                mediaRecorder?.surface,
                null,
                null
            )

            // Start recording
            mediaRecorder?.start()
            isRecording = true

            activity.runOnUiThread {
                Toast.makeText(activity, "Screen recording started", Toast.LENGTH_SHORT).show()
            }
            Log.d(tag, "Screen recording started successfully")
        } catch (e: Exception) {
            Log.e(tag, "Failed to start recording", e)
            activity.runOnUiThread {
                Toast.makeText(
                    activity,
                    "Failed to start recording: ${e.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
            cleanupRecording()
        }
    }

    fun stopRecording() {
        Log.d(tag, "Stopping screen recording")
        if (!isRecording) {
            Log.d(tag, "Not recording, nothing to stop")
            return
        }

        try {
            mediaRecorder?.stop()
            val savedFile = currentOutputFile
            Log.d(tag, "Saved file: ${savedFile?.absolutePath}")
            Log.d(tag, "File exists: ${savedFile?.exists()}")
            Log.d(tag, "Callback set: ${onRecordingStoppedCallback != null}")

            activity.runOnUiThread {
                Toast.makeText(activity, "Screen recording stopped", Toast.LENGTH_SHORT).show()
                // Notify callback with the saved file
                if (savedFile != null && savedFile.exists()) {
                    Log.d(tag, "Invoking callback with file: ${savedFile.absolutePath}")
                    onRecordingStoppedCallback?.invoke(savedFile)
                } else {
                    Log.w(tag, "Not invoking callback - savedFile: $savedFile, exists: ${savedFile?.exists()}")
                }
            }
        } catch (e: Exception) {
            Log.e(tag, "Error stopping recording", e)
        }
        cleanupRecording()
    }

    private fun cleanupRecording() {
        try {
            virtualDisplay?.release()
            virtualDisplay = null

            mediaRecorder?.release()
            mediaRecorder = null

            // Stop and release media projection so it can be requested again
            mediaProjection?.stop()
            mediaProjection = null

            isRecording = false
            Log.d(tag, "Recording resources cleaned up")
        } catch (e: Exception) {
            Log.e(tag, "Error during cleanup", e)
        }
    }

    fun release() {
        stopRecording()
        mediaProjection?.unregisterCallback(projectionCallback)
        mediaProjection?.stop()
        mediaProjection = null
    }

    fun isRecording(): Boolean {
        return isRecording
    }
}
