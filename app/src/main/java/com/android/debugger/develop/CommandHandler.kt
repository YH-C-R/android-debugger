package com.android.debugger.develop

import android.util.Log
import java.io.BufferedReader
import java.io.InputStreamReader

class CommandHandler {

    fun runShellCommand(command: String) {
        // Run the command
        val process = Runtime.getRuntime().exec(command)
        val bufferedReader = BufferedReader(
            InputStreamReader(process.inputStream)
        )

        // Grab the results
        val log = StringBuilder()
        var line: String?
        line = bufferedReader.readLine()
        while (line != null) {
            log.append(line + "\n")
            line = bufferedReader.readLine()
        }
        val Reader = BufferedReader(
            InputStreamReader(process.errorStream)
        )

        // if we had an error during ex we get here
        val error_log = StringBuilder()
        var error_line: String?
        error_line = Reader.readLine()
        while (error_line != null) {
            error_log.append(error_line + "\n")
            error_line = Reader.readLine()
        }
        if (error_log.toString() != "")
            Log.i("ADB_COMMAND", "command : $command $log error $error_log")
        else
            Log.i("ADB_COMMAND", "command : $command $log")
    }
}