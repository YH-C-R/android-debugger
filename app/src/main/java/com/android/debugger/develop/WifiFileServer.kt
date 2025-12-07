package com.android.debugger.develop

import android.content.Context
import android.graphics.Bitmap
import android.net.wifi.WifiManager
import android.util.Log
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import fi.iki.elonen.NanoHTTPD
import java.io.File
import java.io.FileInputStream

/**
 * WiFi file sharing server with QR code generation.
 * Creates local HTTP server for file downloads.
 */
class WifiFileServer(
    private val context: Context,
    private val port: Int = 8080
) : NanoHTTPD(port) {

    private val tag = "WifiFileServer"
    private var fileToShare: File? = null
    private var downloadCount = 0

    /**
     * Start server and prepare file for sharing
     */
    fun startSharing(file: File): WifiShareInfo {
        fileToShare = file
        downloadCount = 0

        return try {
            Log.d(tag, "Starting server for file: ${file.name} (${file.length()} bytes)")

            // Start HTTP server
            start(NanoHTTPD.SOCKET_READ_TIMEOUT, false)
            Log.d(tag, "✅ Server started successfully on port $port")

            // Get IP address
            val ipAddress = getLocalIpAddress()
            Log.d(tag, "IP Address: $ipAddress")

            val downloadUrl = "http://$ipAddress:$port/download"
            Log.d(tag, "Download URL: $downloadUrl")

            // Generate QR code
            val qrCode = generateQRCode(downloadUrl)
            Log.d(tag, "QR code generated successfully")

            WifiShareInfo.Success(
                url = downloadUrl,
                qrCode = qrCode,
                fileName = file.name,
                fileSize = file.length()
            )
        } catch (e: Exception) {
            Log.e(tag, "❌ Failed to start server: ${e.javaClass.simpleName}", e)
            Log.e(tag, "Error message: ${e.message}")
            Log.e(tag, "Stack trace:", e)
            WifiShareInfo.Error("Failed to start server: ${e.message}")
        }
    }

    /**
     * Stop server and cleanup
     */
    fun stopSharing() {
        try {
            stop()
            fileToShare = null
            Log.d(tag, "Server stopped. Downloads: $downloadCount")
        } catch (e: Exception) {
            Log.e(tag, "Error stopping server", e)
        }
    }

    /**
     * Handle HTTP requests
     */
    override fun serve(session: IHTTPSession): Response {
        val uri = session.uri

        return when {
            uri == "/download" -> serveFile()
            uri == "/" -> serveHomePage()
            else -> newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "404 Not Found")
        }
    }

    /**
     * Serve the file for download
     */
    private fun serveFile(): Response {
        val file = fileToShare
        if (file == null || !file.exists()) {
            return newFixedLengthResponse(
                Response.Status.NOT_FOUND,
                "text/plain",
                "File not found"
            )
        }

        downloadCount++
        Log.d(tag, "Serving file: ${file.name} (Download #$downloadCount)")

        return try {
            val mimeType = getMimeType(file.name)
            val inputStream = FileInputStream(file)
            val response = newChunkedResponse(
                Response.Status.OK,
                mimeType,
                inputStream
            )
            response.addHeader("Content-Disposition", "attachment; filename=\"${file.name}\"")
            response.addHeader("Content-Length", file.length().toString())
            response
        } catch (e: Exception) {
            Log.e(tag, "Error serving file", e)
            newFixedLengthResponse(
                Response.Status.INTERNAL_ERROR,
                "text/plain",
                "Error: ${e.message}"
            )
        }
    }

    /**
     * Serve a simple HTML page with download link
     */
    private fun serveHomePage(): Response {
        val file = fileToShare ?: return newFixedLengthResponse(
            Response.Status.NOT_FOUND,
            "text/html",
            "<h1>No file available</h1>"
        )

        val html = """
            <!DOCTYPE html>
            <html>
            <head>
                <meta name="viewport" content="width=device-width, initial-scale=1">
                <title>File Download</title>
                <style>
                    body {
                        font-family: Arial;
                        text-align: center;
                        padding: 50px;
                        background: #f5f5f5;
                    }
                    .container {
                        background: white;
                        padding: 30px;
                        border-radius: 10px;
                        box-shadow: 0 2px 10px rgba(0,0,0,0.1);
                        max-width: 400px;
                        margin: 0 auto;
                    }
                    h1 { color: #333; }
                    .file-info {
                        margin: 20px 0;
                        padding: 15px;
                        background: #f9f9f9;
                        border-radius: 5px;
                    }
                    .download-btn {
                        background: #4CAF50;
                        color: white;
                        padding: 15px 30px;
                        border: none;
                        border-radius: 5px;
                        font-size: 16px;
                        cursor: pointer;
                        text-decoration: none;
                        display: inline-block;
                    }
                    .download-btn:hover { background: #45a049; }
                </style>
            </head>
            <body>
                <div class="container">
                    <h1>📁 File Download</h1>
                    <div class="file-info">
                        <p><strong>File:</strong> ${file.name}</p>
                        <p><strong>Size:</strong> ${formatFileSize(file.length())}</p>
                    </div>
                    <a href="/download" class="download-btn">⬇️ Download File</a>
                </div>
            </body>
            </html>
        """.trimIndent()

        return newFixedLengthResponse(Response.Status.OK, "text/html", html)
    }

    /**
     * Get local IP address
     */
    private fun getLocalIpAddress(): String {
        val wifiManager =
            context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        val ipAddress = wifiManager.connectionInfo.ipAddress

        // Check if running in emulator
        val isEmulator = android.os.Build.FINGERPRINT.contains("generic") ||
                android.os.Build.PRODUCT.contains("sdk") ||
                android.os.Build.MODEL.contains("Emulator")

        if (isEmulator || ipAddress == 0) {
            Log.w(tag, "⚠️ Running in emulator. Use port forwarding:")
            Log.w(tag, "   Run: adb forward tcp:8080 tcp:8080")
            Log.w(tag, "   Then open: http://localhost:8080")
            return "localhost"  // For display in QR dialog
        }

        return String.format(
            java.util.Locale.US,
            "%d.%d.%d.%d",
            ipAddress and 0xff,
            ipAddress shr 8 and 0xff,
            ipAddress shr 16 and 0xff,
            ipAddress shr 24 and 0xff
        )
    }

    /**
     * Generate QR code bitmap from URL
     */
    private fun generateQRCode(url: String, size: Int = 512): Bitmap {
        val writer = QRCodeWriter()
        val bitMatrix = writer.encode(url, BarcodeFormat.QR_CODE, size, size)
        val width = bitMatrix.width
        val height = bitMatrix.height
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.RGB_565)

        for (x in 0 until width) {
            for (y in 0 until height) {
                bitmap.setPixel(
                    x, y,
                    if (bitMatrix[x, y]) android.graphics.Color.BLACK
                    else android.graphics.Color.WHITE
                )
            }
        }

        return bitmap
    }

    /**
     * Get MIME type from file extension
     */
    private fun getMimeType(fileName: String): String {
        return when (fileName.substringAfterLast('.', "").lowercase()) {
            "txt" -> "text/plain"
            "json" -> "application/json"
            "xml" -> "application/xml"
            "zip" -> "application/zip"
            "pdf" -> "application/pdf"
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            else -> "application/octet-stream"
        }
    }

    /**
     * Format file size in human-readable format
     */
    private fun formatFileSize(bytes: Long): String {
        return when {
            bytes < 1024 -> "$bytes B"
            bytes < 1024 * 1024 -> "${bytes / 1024} KB"
            bytes < 1024 * 1024 * 1024 -> "${bytes / (1024 * 1024)} MB"
            else -> "${bytes / (1024 * 1024 * 1024)} GB"
        }
    }
}

/**
 * Result of starting WiFi sharing
 */
sealed class WifiShareInfo {
    data class Success(
        val url: String,
        val qrCode: Bitmap,
        val fileName: String,
        val fileSize: Long
    ) : WifiShareInfo()

    data class Error(val message: String) : WifiShareInfo()
}