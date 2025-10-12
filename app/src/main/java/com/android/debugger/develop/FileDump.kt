package com.android.debugger.develop

import android.util.Log
import java.io.File
import java.io.IOException

public class FileDump {
    private val TAG: String = "FileDump"
    private val ERROR = "error";
    private var file: File? = null;

    public fun loadFile(fileName: String): Boolean {
        try {
            file = File(fileName)
            return file?.isFile() ?: false;
        } catch (e: IOException) {
            Log.d(TAG, "ERROR: ${e.message}")
            return false;
        }
    }

    public fun getFileContent(): String {  // New method for content
        return try {
            file?.let {
                if (it.exists()) {
                    val tmp = it.readText()
                    Log.d(TAG, "File content: $tmp")
                    tmp
                } else {
                    ERROR
                }
            } ?: ERROR
        } catch (e: IOException) {
            Log.d(TAG, "ERROR reading file: ${e.message}")
            ERROR
        }
    }

    public fun getFileInfo(): String {  // Keep for metadata
        return file?.let {
            when {
                !it.exists() -> ERROR
                it.isDirectory -> "Folder: ${it.name}"
                else -> "File: ${it.name} (${it.length()} bytes)"
            }
        } ?: ERROR
    }
}
