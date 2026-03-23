package com.vcp.android

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.DataOutputStream

class RootDeviceController : DeviceController {

    override fun getCapabilities(): List<String> {
        return listOf("click", "scroll", "shell")
    }

    override suspend fun executeCommand(toolName: String, parameters: JSONObject): String {
        return withContext(Dispatchers.IO) {
            when (toolName) {
                "AndroidClick" -> {
                    val x = parameters.getDouble("x")
                    val y = parameters.getDouble("y")
                    executeShellCommand("input tap $x $y")
                    "Clicked at $x, $y via root"
                }
                "AndroidScroll" -> {
                    val direction = parameters.getString("direction")
                    // Implement root scroll command logic
                    executeShellCommand("input swipe 500 1500 500 500")
                    "Scrolled $direction via root"
                }
                "AndroidShell" -> {
                    val command = parameters.getString("command")
                    executeShellCommand(command)
                }
                else -> throw IllegalArgumentException("Unknown tool: $toolName")
            }
        }
    }

    private fun executeShellCommand(command: String): String {
        var output = ""
        try {
            val process = Runtime.getRuntime().exec("su")
            val os = DataOutputStream(process.outputStream)
            os.writeBytes("$command\n")
            os.writeBytes("exit\n")
            os.flush()

            // Read output streams if needed
            val reader = java.io.BufferedReader(java.io.InputStreamReader(process.inputStream))
            var line: String?
            while (reader.readLine().also { line = it } != null) {
                output += line + "\n"
            }

            process.waitFor()
            return output
        } catch (e: Exception) {
            return "Error executing shell command: ${e.message}"
        }
    }
}
