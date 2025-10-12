package com.android.debugger.develop

import android.content.Context
import android.util.Log
import java.io.File
import java.io.IOException

public class FileDump {
    private val TAG: String = "FileDump"
    private val ERROR = "error";
    private var file: File? = null;

    public fun checkFileExist(fileName: String): Boolean {
        try {
            file = File(fileName)
            return file?.exists() ?: false;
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

    public fun getFiles(): String {  // Keep for metadata
        return file?.let {
            when {
                !it.exists() -> ERROR
                it.isDirectory -> "Folder: ${it.name} \nFiles: ${it.list()?.joinToString(", ")}"
                else -> "File: ${it.name} (${it.length()} bytes)"
            }
        } ?: ERROR
    }

    // test only
    companion object {
        fun createFakeFile(context: Context, fileName: String) {
            val testFolder = File(context.filesDir, "test/")
            if (!testFolder.exists()) testFolder.mkdirs()
            val testFile = File(testFolder, fileName)

            try {
                // .use is the idiomatic Kotlin equivalent of try-with-resources.
                // It automatically closes the FileOutputStream.
                testFile.outputStream().use { outputStream ->
                    outputStream.write("fakeContent".toByteArray())
                }
                Log.d("FileDump", "Test file created at ${testFile.absolutePath}")
            } catch (e: IOException) {
                // If we can't create the file, something is very wrong with the test setup.
                // The original exception 'e' should be included as the cause.
                throw RuntimeException("Failed to create test file", e)
            }
        }
    }
}
