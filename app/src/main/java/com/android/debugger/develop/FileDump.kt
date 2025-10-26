package com.android.debugger.develop

import android.content.Context
import android.util.Log
import java.io.File
import java.io.IOException


sealed class FileInfo {
    data class Success(val file: File) : FileInfo()
    data class Error(val error: String) : FileInfo()
}

sealed class ExportResult {
    data class Success(val files: List<File>) : ExportResult()
    data class Error(val error: String) : ExportResult()
}

class FileDump {
    private val tag: String = "FileDump"

    /**
     * Collects all files from a file or directory for export.
     * @param sourceFile The file or directory to collect files from.
     * @return ExportResult with list of files or error message.
     */
    fun collectFilesForExport(sourceFile: File): ExportResult {
        if (!sourceFile.exists()) {
            return ExportResult.Error("Source does not exist: ${sourceFile.absolutePath}")
        }

        if (!sourceFile.canRead()) {
            return ExportResult.Error("Cannot read source: ${sourceFile.absolutePath}")
        }

        return try {
            val fileList = mutableListOf<File>()

            if (sourceFile.isFile) {
                // Single file
                fileList.add(sourceFile)
            } else if (sourceFile.isDirectory) {
                // Collect all files recursively
                collectFilesRecursively(sourceFile, fileList)
            }

            if (fileList.isEmpty()) {
                ExportResult.Error("No files found to export")
            } else {
                ExportResult.Success(fileList)
            }
        } catch (e: Exception) {
            Log.e(tag, "Error collecting files", e)
            ExportResult.Error("Error collecting files: ${e.message}")
        }
    }

    private fun collectFilesRecursively(directory: File, fileList: MutableList<File>) {
        val files = directory.listFiles() ?: return

        for (file in files) {
            if (file.isFile && file.canRead()) {
                fileList.add(file)
            } else if (file.isDirectory) {
                collectFilesRecursively(file, fileList)
            }
        }
    }

    /**
     * Loads a file or directory from the given path.
     * @param path The absolute path to the file or directory.
     * @return FileInfo with the file or error message.
     */
    fun getFileInfo(path: String): FileInfo {
        if (path.isBlank()) {
            return FileInfo.Error("File path cannot be empty.")
        }

        return try {
            val file = File(path)
            if (file.exists()) {
                if (file.canRead()) {
                    FileInfo.Success(file)
                } else {
                    FileInfo.Error("Read Permission denied for path: $path")
                }
            } else {
                FileInfo.Error("File does not exist at path: $path")
            }
        } catch (e: Exception) {
            FileInfo.Error("Error loading file at path: $path due to ${e.message}")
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
