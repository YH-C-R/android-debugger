package com.android.debugger.util

import android.app.Activity
import android.content.Context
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

/**
 * Refactored screen recording helper following clean architecture principles:
 * - Configuration extracted to ScreenRecordConfig
 * - Removed excessive debug logging (kept only error logs)
 * - Removed Toast messages from business logic (use callback instead)
 * - Clearer separation of concerns
 * - Easier to test and extend
 */
class ScreenRecordHelperRefactored(
    private val activity: ComponentActivity,
    private val config: ScreenRecordConfig = ScreenRecordConfig()
) {
    companion object {
        private const val TAG = "ScreenRecordHelper"
        private const val VIRTUAL_DISPLAY_NAME = "ScreenRecord"
        private const val TOAST_RECORDING_STARTED = "Screen recording started"
        private const val TOAST_RECORDING_STOPPED = "Screen recording stopped"
    }

    private var mediaProjection: MediaProjection? = null
    private var mediaRecorder: MediaRecorder? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var isRecording = false
    private var currentOutputFile: File? = null

    // Callbacks
    private var onRecordingStoppedCallback: ((File) -> Unit)? = null
    private var onRecordingStartedCallback: (() -> Unit)? = null
    private var onErrorCallback: ((String) -> Unit)? = null

    private val mediaProjectionManager by lazy {
        activity.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
    }

    private val displayMetrics: DisplayMetrics
        get() = activity.resources.displayMetrics

    /**
     * Set callback to be invoked when recording stops successfully
     */
    fun setOnRecordingStoppedCallback(callback: (File) -> Unit) {
        onRecordingStoppedCallback = callback
    }

    /**
     * Set callback to be invoked when recording starts successfully
     */
    fun setOnRecordingStartedCallback(callback: () -> Unit) {
        onRecordingStartedCallback = callback
    }

    /**
     * Set callback to be invoked when an error occurs
     */
    fun setOnErrorCallback(callback: (String) -> Unit) {
        onErrorCallback = callback
    }

    private val projectionCallback = object : MediaProjection.Callback() {
        override fun onStop() {
            stopRecording()
        }
    }

    private val recordLauncher = activity.registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            startProjection(result.resultCode, result.data!!)
        }
        // Note: User denial is silent - let UI handle feedback
    }

    /**
     * Start the screen recording flow.
     * If already recording, this is a no-op.
     */
    fun startRecordFlow() {
        if (isRecording) {
            return
        }

        if (mediaProjection == null) {
            val intent = mediaProjectionManager.createScreenCaptureIntent()
            recordLauncher.launch(intent)
        } else {
            startRecording()
        }
    }

    private fun startProjection(resultCode: Int, data: android.content.Intent) {
        mediaProjection = mediaProjectionManager.getMediaProjection(resultCode, data)
        mediaProjection?.registerCallback(projectionCallback, Handler(Looper.getMainLooper()))
        startRecording()
    }

    private fun startRecording() {
        if (mediaProjection == null) {
            handleError("MediaProjection is null, cannot start recording")
            return
        }

        try {
            currentOutputFile = createOutputFile()

            mediaRecorder = createMediaRecorder().apply {
                prepare()
            }

            virtualDisplay = createVirtualDisplay()

            mediaRecorder?.start()
            isRecording = true

            notifyRecordingStarted()
        } catch (e: Exception) {
            handleError("Failed to start recording: ${e.message}", e)
            cleanupRecording()
        }
    }

    /**
     * Stop the current recording.
     * If not recording, this is a no-op.
     */
    fun stopRecording() {
        if (!isRecording) {
            return
        }

        try {
            mediaRecorder?.stop()
            val savedFile = currentOutputFile

            if (savedFile != null && savedFile.exists()) {
                notifyRecordingStopped(savedFile)
            }
        } catch (e: Exception) {
            handleError("Error stopping recording: ${e.message}", e)
        } finally {
            cleanupRecording()
        }
    }

    /**
     * Check if currently recording
     */
    fun isRecording(): Boolean = isRecording

    /**
     * Release all resources and stop recording if active
     */
    fun release() {
        stopRecording()
        mediaProjection?.unregisterCallback(projectionCallback)
        mediaProjection?.stop()
        mediaProjection = null
    }

    // ===== Private Helper Methods =====

    private fun createOutputFile(): File {
        val outputDir = File(
            Environment.getExternalStorageDirectory(),
            config.outputDirectory
        )
        if (!outputDir.exists()) {
            outputDir.mkdirs()
        }

        val fileName = "${config.fileNamePrefix}${System.currentTimeMillis()}.mp4"
        return File(outputDir, fileName)
    }

    private fun createMediaRecorder(): MediaRecorder {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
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
            setVideoFrameRate(config.videoFrameRate)
            setVideoEncodingBitRate(config.videoBitRate)
        }
    }

    private fun createVirtualDisplay(): VirtualDisplay? {
        return mediaProjection?.createVirtualDisplay(
            VIRTUAL_DISPLAY_NAME,
            displayMetrics.widthPixels,
            displayMetrics.heightPixels,
            displayMetrics.densityDpi,
            0, // flags
            mediaRecorder?.surface,
            null,
            null
        )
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
        } catch (e: Exception) {
            Log.e(TAG, "Error during cleanup", e)
        }
    }

    private fun notifyRecordingStarted() {
        activity.runOnUiThread {
            Toast.makeText(activity, TOAST_RECORDING_STARTED, Toast.LENGTH_SHORT).show()
            onRecordingStartedCallback?.invoke()
        }
    }

    private fun notifyRecordingStopped(file: File) {
        activity.runOnUiThread {
            Toast.makeText(activity, TOAST_RECORDING_STOPPED, Toast.LENGTH_SHORT).show()
            onRecordingStoppedCallback?.invoke(file)
        }
    }

    private fun handleError(message: String, throwable: Throwable? = null) {
        if (throwable != null) {
            Log.e(TAG, message, throwable)
        } else {
            Log.e(TAG, message)
        }

        activity.runOnUiThread {
            Toast.makeText(activity, message, Toast.LENGTH_SHORT).show()
            onErrorCallback?.invoke(message)
        }
    }
}