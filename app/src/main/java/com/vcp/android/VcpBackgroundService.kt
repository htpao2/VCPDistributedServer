package com.vcp.android

import android.app.Service
import android.content.Intent
import android.os.IBinder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers

class VcpBackgroundService : Service() {

    private var vcpClient: VcpClient? = null
    private val scope = CoroutineScope(Dispatchers.IO)

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val serverUrl = intent?.getStringExtra("SERVER_URL") ?: "ws://192.168.1.100:8088"
        val vcpKey = intent?.getStringExtra("VCP_KEY") ?: "default_key"
        val nodeName = intent?.getStringExtra("NODE_NAME") ?: "AndroidNode"
        val useRoot = intent?.getBooleanExtra("USE_ROOT", false) ?: false

        val deviceController = if (useRoot) {
            RootDeviceController()
        } else {
            BaseAccessibilityService.instance ?: throw IllegalStateException("Accessibility service not connected")
        }

        vcpClient = VcpClient(
            mainServerUrl = serverUrl,
            vcpKey = vcpKey,
            serverName = nodeName,
            debugMode = true,
            deviceController = deviceController
        )

        vcpClient?.connect()

        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        vcpClient?.disconnect()
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }
}
