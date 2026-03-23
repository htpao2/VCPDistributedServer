package com.vcp.android

import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import okhttp3.*
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class VcpClient(
    private val mainServerUrl: String,
    private val vcpKey: String,
    private val serverName: String,
    private val debugMode: Boolean,
    private val deviceController: DeviceController
) {
    private val client = OkHttpClient.Builder()
        .readTimeout(0, TimeUnit.MILLISECONDS) // Important for WebSocket
        .build()

    private var webSocket: WebSocket? = null
    private var isConnected = false
    private val scope = CoroutineScope(Dispatchers.IO)
    private var reconnectAttempt = 0

    fun connect() {
        val request = Request.Builder()
            .url(mainServerUrl)
            .build()

        webSocket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                isConnected = true
                reconnectAttempt = 0
                log("Connected to VCP Server")
                registerNode(webSocket)
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                log("Received message: $text")
                handleMessage(webSocket, text)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                isConnected = false
                log("Disconnected from VCP Server: $reason")
                scheduleReconnect()
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                isConnected = false
                log("WebSocket failure: ${t.message}")
                scheduleReconnect()
            }
        })
    }

    private fun registerNode(ws: WebSocket) {
        val pluginList = JSONArray()
        val capabilities = deviceController.getCapabilities()

        // Define standard VCP tool schemas for Android abilities
        if (capabilities.contains("click")) {
            val clickPlugin = JSONObject().apply {
                put("name", "AndroidClick")
                put("type", "synchronous")
                put("description", "Clicks on the screen at given coordinates.")
                put("protocol", "stdio") // Mock protocol format expected by VCP
                put("parameters", JSONObject().apply {
                    put("type", "object")
                    put("properties", JSONObject().apply {
                        put("x", JSONObject().apply { put("type", "number"); put("description", "X coordinate") })
                        put("y", JSONObject().apply { put("type", "number"); put("description", "Y coordinate") })
                    })
                    put("required", JSONArray().put("x").put("y"))
                })
            }
            pluginList.put(clickPlugin)
        }

        if (capabilities.contains("scroll")) {
            val scrollPlugin = JSONObject().apply {
                put("name", "AndroidScroll")
                put("type", "synchronous")
                put("description", "Scrolls the screen.")
                put("protocol", "stdio")
                put("parameters", JSONObject().apply {
                    put("type", "object")
                    put("properties", JSONObject().apply {
                         put("direction", JSONObject().apply { put("type", "string"); put("description", "up, down, left, right") })
                    })
                    put("required", JSONArray().put("direction"))
                })
            }
            pluginList.put(scrollPlugin)
        }

        val registerData = JSONObject().apply {
            put("key", vcpKey)
            put("nodeName", serverName)
            put("tools", pluginList)
        }

        val registerMsg = JSONObject().apply {
            put("type", "register_tools")
            put("data", registerData)
        }

        ws.send(registerMsg.toString())
        log("Sent registration: $registerMsg")
    }

    private fun handleMessage(ws: WebSocket, message: String) {
        try {
            val jsonMsg = JSONObject(message)
            val type = jsonMsg.optString("type")

            if (type == "execute_tool") {
                val data = jsonMsg.getJSONObject("data")
                val toolName = data.getString("toolName")
                val requestId = data.getString("requestId")
                val parameters = data.optJSONObject("toolArgs") ?: JSONObject()

                log("Executing tool $toolName with parameters $parameters")

                // Execute on main thread or background depending on requirements
                scope.launch {
                    try {
                        val result = deviceController.executeCommand(toolName, parameters)

                        val responseData = JSONObject().apply {
                            put("requestId", requestId)
                            put("result", result.toString())
                            put("success", true)
                        }
                        val responseMsg = JSONObject().apply {
                            put("type", "tool_result")
                            put("data", responseData)
                        }
                        ws.send(responseMsg.toString())
                        log("Sent result for $requestId: $result")
                    } catch (e: Exception) {
                        log("Error executing tool: ${e.message}")

                        val errorData = JSONObject().apply {
                            put("requestId", requestId)
                            put("error", e.message ?: "Unknown execution error")
                            put("success", false)
                        }
                        val errorMsg = JSONObject().apply {
                            put("type", "tool_result")
                            put("data", errorData)
                        }
                        ws.send(errorMsg.toString())
                    }
                }
            } else if (type == "ping") {
                // Handle ping if needed
                val pongMsg = JSONObject().apply {
                    put("type", "pong")
                }
                ws.send(pongMsg.toString())
            }
        } catch (e: Exception) {
            log("Error parsing message: ${e.message}")
        }
    }

    private fun scheduleReconnect() {
        if (isConnected) return
        reconnectAttempt++
        val delayTime = Math.min(reconnectAttempt * 5000L, 30000L) // Max 30s delay
        log("Reconnecting in ${delayTime}ms...")
        scope.launch {
            delay(delayTime)
            connect()
        }
    }

    fun disconnect() {
        webSocket?.close(1000, "Client shut down")
        client.dispatcher.executorService.shutdown()
    }

    private fun log(msg: String) {
        if (debugMode) {
            Log.d("VcpClient", msg)
        }
    }
}
