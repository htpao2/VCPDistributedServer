package com.vcp.android

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

class BaseAccessibilityService : AccessibilityService(), DeviceController {

    companion object {
        var instance: BaseAccessibilityService? = null
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        // Optionally connect to VCP here or in MainActivity
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Implement logic to scrape screen text or layout if needed
    }

    override fun onInterrupt() {
        // Handle service interruption
    }

    override fun getCapabilities(): List<String> {
        return listOf("click", "scroll")
    }

    override suspend fun executeCommand(toolName: String, parameters: JSONObject): String {
        return withContext(Dispatchers.Main) {
            when (toolName) {
                "AndroidClick" -> {
                    val x = parameters.getDouble("x").toFloat()
                    val y = parameters.getDouble("y").toFloat()
                    performClick(x, y)
                    "Clicked at $x, $y"
                }
                "AndroidScroll" -> {
                    val direction = parameters.getString("direction")
                    performScroll(direction)
                    "Scrolled $direction"
                }
                else -> throw IllegalArgumentException("Unknown tool: $toolName")
            }
        }
    }

    private fun performClick(x: Float, y: Float) {
        val path = Path()
        path.moveTo(x, y)
        val gestureBuilder = GestureDescription.Builder()
        gestureBuilder.addStroke(GestureDescription.StrokeDescription(path, 0, 100))
        dispatchGesture(gestureBuilder.build(), null, null)
    }

    private fun performScroll(direction: String) {
        // Simulate a scroll gesture depending on direction
        val displayMetrics = resources.displayMetrics
        val width = displayMetrics.widthPixels
        val height = displayMetrics.heightPixels

        val startX = width / 2f
        var startY = height / 2f
        var endY = height / 2f

        when (direction) {
            "up" -> {
                startY = height * 0.8f
                endY = height * 0.2f
            }
            "down" -> {
                startY = height * 0.2f
                endY = height * 0.8f
            }
            // Implement left/right as needed
        }

        val path = Path()
        path.moveTo(startX, startY)
        path.lineTo(startX, endY)

        val gestureBuilder = GestureDescription.Builder()
        gestureBuilder.addStroke(GestureDescription.StrokeDescription(path, 0, 300))
        dispatchGesture(gestureBuilder.build(), null, null)
    }
}
