package com.android.debugger.develop

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.util.Log
import androidx.core.content.FileProvider
import java.io.File

sealed class ExportResult {
    data class Success(val hint: String) : ExportResult()
    data class Error(val error: String) : ExportResult()
}

class Export {

    private val tag = "Export"
    private var wifiServer: WifiFileServer? = null

    /**
     * Share file to cloud storage using Android's share intent.
     * Works with Google Drive, Dropbox, OneDrive, and any cloud app.
     * No server needed - user chooses where to save.
     */
    fun shareByCould(context: Application, fileSource: File): ExportResult {
        return try {
            val uri = getFileUri(context, fileSource)

            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "*/*"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Debugger Export: ${fileSource.name}")
                putExtra(Intent.EXTRA_TEXT, "Exported from Debugger app")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

            val chooser = Intent.createChooser(intent, "Save to Cloud Storage")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

            context.startActivity(chooser)
            Log.d(tag, "Launched cloud share for: ${fileSource.name}")

            ExportResult.Success("Choose cloud storage app")
        } catch (e: Exception) {
            Log.e(tag, "Failed to share to cloud", e)
            ExportResult.Error("Failed to share: ${e.message}")
        }
    }

    /**
     * Share file via WiFi using HTTP server and QR code.
     * Returns WifiShareInfo with QR code and download URL.
     */
    fun shareByWifi(context: Application, fileSource: File): WifiShareInfo {
        return try {
            // Stop any existing server
            wifiServer?.stopSharing()

            // Create and start new server
            val server = WifiFileServer(context)
            wifiServer = server

            val shareInfo = server.startSharing(fileSource)
            Log.d(tag, "WiFi sharing started for: ${fileSource.name}")

            shareInfo
        } catch (e: Exception) {
            Log.e(tag, "Failed to start WiFi sharing", e)
            WifiShareInfo.Error("Failed to start WiFi sharing: ${e.message}")
        }
    }

    /**
     * Stop WiFi sharing server
     */
    fun stopWifiSharing() {
        wifiServer?.stopSharing()
        wifiServer = null
        Log.d(tag, "WiFi sharing stopped")
    }

    private fun getFileUri(context: Application, file: File): Uri {
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    fun downLoadToLocal(fileSource: File): ExportResult {
        try {
            val downloadsDir =
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            val exportFolder = File(downloadsDir, "DebuggerExport_${System.currentTimeMillis()}")
            exportFolder.mkdirs()

            val copiedCount = copyFiles(fileSource, exportFolder, 0)

            Log.d(tag, "Successfully copied $copiedCount files to Downloads")
            return ExportResult.Success("$copiedCount files to Downloads")
        } catch (e: Exception) {
            Log.e(tag, "Error copying files to Downloads", e)
            return ExportResult.Error("Error copying files to Downloads")
        }
    }

    private fun copyFiles(source: File, destination: File, copiedNum: Int): Int {
        var count = copiedNum

        if (source.isDirectory) {
            val destDir = File(destination, source.name)
            destDir.mkdirs()
            source.listFiles()?.forEach { file ->
                count = copyFiles(file, destDir, count)
            }
        } else {
            val destFile = File(destination, source.name)
            try {
                source.copyTo(destFile, overwrite = true)
                count++
            } catch (e: Exception) {
                Log.e(tag, "Failed to copy file: ${source.name}", e)
            }
        }

        return count
    }
}