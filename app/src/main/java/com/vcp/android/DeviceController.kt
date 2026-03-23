package com.vcp.android

import org.json.JSONObject

interface DeviceController {
    fun getCapabilities(): List<String>
    suspend fun executeCommand(toolName: String, parameters: JSONObject): String
}
