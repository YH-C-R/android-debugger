package com.android.debugger.develop

import android.content.Context
import android.util.Log
import java.io.File
import java.io.IOException

public class FileDump {
    private val TAG: String = "FileDump"

    /**
     * Loads a file or directory from the given path.
     * @param path The absolute path to the file or directory.
     * @return A File object if it exists and is accessible, otherwise null.
     */
    public fun loadFile(path: String): File? {
        return try {
            val file = File(path)
            if (file.exists()) {
                file
            } else {
                Log.d(TAG, "File does not exist at path: $path")
                null
            }
        } catch (e: SecurityException) {
            Log.e(TAG, "Permission denied for path: $path", e)
            null
        } catch (e: Exception) {
            Log.e(TAG, "Error loading file at path: $path", e)
            null
        }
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
