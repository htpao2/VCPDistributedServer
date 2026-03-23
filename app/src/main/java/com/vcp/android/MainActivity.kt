package com.vcp.android

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        findViewById<Button>(R.id.btn_accessibility).setOnClickListener {
            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            startActivity(intent)
        }

        findViewById<Button>(R.id.btn_start_non_root).setOnClickListener {
            startVcpService(useRoot = false)
        }

        findViewById<Button>(R.id.btn_start_root).setOnClickListener {
            startVcpService(useRoot = true)
        }
    }

    private fun startVcpService(useRoot: Boolean) {
        if (!useRoot && BaseAccessibilityService.instance == null) {
            Toast.makeText(this, "Please enable Accessibility Service first", Toast.LENGTH_LONG).show()
            return
        }

        val intent = Intent(this, VcpBackgroundService::class.java).apply {
            putExtra("SERVER_URL", "ws://192.168.1.100:8088") // In a real app, read from preferences/UI
            putExtra("VCP_KEY", "your_vcp_key_here")
            putExtra("NODE_NAME", "AndroidDevice")
            putExtra("USE_ROOT", useRoot)
        }
        startService(intent)
        Toast.makeText(this, "VCP Service Started (${if (useRoot) "Root" else "Non-Root"})", Toast.LENGTH_SHORT).show()
    }
}
