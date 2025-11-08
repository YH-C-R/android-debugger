package com.android.debugger.develop

import android.os.Environment
import android.util.Log
import java.io.File

sealed class ExportResult {
    data class Success(val hint: String) : ExportResult()
    data class Error(val error: String) : ExportResult()
}

class Export {

    private val tag = "Export"

    fun shareByCould() {

    }

    fun shareByWifi() {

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