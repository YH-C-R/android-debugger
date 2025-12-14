package com.android.debugger.util

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.media.Image
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ScreenshotHelper(private val activity: ComponentActivity) {

    private val tag = "ScreenshotHelper"
    private var mediaProjection: MediaProjection? = null
    private var onScreenshotResult: ((File?) -> Unit)? = null

    private val mediaProjectionManager by lazy {
        activity.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
    }

    private val mediaProjectionCallback = object : MediaProjection.Callback() {
        override fun onStop() {
            Log.d(tag, "MediaProjection stopped")
        }
    }

    private val screenshotLauncher: ActivityResultLauncher<Intent> =
        activity.registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->
            if (result.resultCode == Activity.RESULT_OK && result.data != null) {
                mediaProjection =
                    mediaProjectionManager.getMediaProjection(result.resultCode, result.data!!)
                // Register callback before using MediaProjection
                mediaProjection?.registerCallback(
                    mediaProjectionCallback,
                    Handler(Looper.getMainLooper())
                )
                captureScreen()
            } else {
                Log.e(tag, "Screenshot permission denied")
                onScreenshotResult?.invoke(null)
            }
        }

    /**
     * Request screenshot permission and take screenshot
     */
    fun takeScreenshot(onResult: (File?) -> Unit) {
        onScreenshotResult = onResult

        // If we already have permission, capture directly
        if (mediaProjection != null) {
            Log.d(tag, "Using existing MediaProjection")
            captureScreen()
        } else {
            // Request permission first time
            Log.d(tag, "Requesting MediaProjection permission")
            val intent = mediaProjectionManager.createScreenCaptureIntent()
            screenshotLauncher.launch(intent)
        }
    }

    private fun captureScreen() {
        val metrics = activity.resources.displayMetrics
        val width = metrics.widthPixels
        val height = metrics.heightPixels
        val density = metrics.densityDpi

        val imageReader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2)

        val virtualDisplay = mediaProjection?.createVirtualDisplay(
            "ScreenCapture",
            width,
            height,
            density,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            imageReader.surface,
            null,
            null
        )

        // Wait a bit for the display to render
        Handler(Looper.getMainLooper()).postDelayed({
            try {
                val image: Image? = imageReader.acquireLatestImage()
                if (image != null) {
                    val bitmap = imageToBitmap(image, width, height)
                    image.close()

                    val screenshotFile = saveBitmap(bitmap)
                    bitmap.recycle()

                    onScreenshotResult?.invoke(screenshotFile)
                } else {
                    Log.e(tag, "Failed to acquire image")
                    onScreenshotResult?.invoke(null)
                }
            } catch (e: Exception) {
                Log.e(tag, "Failed to capture screenshot", e)
                onScreenshotResult?.invoke(null)
            } finally {
                virtualDisplay?.release()
                imageReader.close()
                // DON'T stop mediaProjection - keep it for next screenshot
                // mediaProjection?.stop()
                // mediaProjection = null
            }
        }, 100) // Small delay to ensure display is ready
    }

    /**
     * Stop the MediaProjection and release resources
     * Call this when you're done taking screenshots
     */
    fun release() {
        mediaProjection?.unregisterCallback(mediaProjectionCallback)
        mediaProjection?.stop()
        mediaProjection = null
        Log.d(tag, "MediaProjection released")
    }

    private fun imageToBitmap(image: Image, width: Int, height: Int): Bitmap {
        val planes = image.planes
        val buffer: ByteBuffer = planes[0].buffer
        val pixelStride = planes[0].pixelStride
        val rowStride = planes[0].rowStride
        val rowPadding = rowStride - pixelStride * width

        val bitmap = Bitmap.createBitmap(
            width + rowPadding / pixelStride,
            height,
            Bitmap.Config.ARGB_8888
        )
        bitmap.copyPixelsFromBuffer(buffer)

        // Crop if needed
        return if (rowPadding == 0) {
            bitmap
        } else {
            val croppedBitmap = Bitmap.createBitmap(bitmap, 0, 0, width, height)
            bitmap.recycle()
            croppedBitmap
        }
    }

    private fun saveBitmap(bitmap: Bitmap): File? {
        return try {
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val downloadsDir =
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            val file = File(downloadsDir, "screenshot_$timestamp.png")

            FileOutputStream(file).use { outputStream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream)
            }

            Log.d(tag, "Screenshot saved to: ${file.absolutePath}")
            file
        } catch (e: Exception) {
            Log.e(tag, "Failed to save screenshot", e)
            null
        }
    }
}