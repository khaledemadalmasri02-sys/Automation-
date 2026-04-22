package com.botforge.runner

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Polls the BotForge backend for queued tasks and replays them as touch
 * gestures via the Accessibility Service GestureDescription API.
 *
 * The backend already exposes `/tasks` and `/ai/analyze-screenshot` — this
 * service just turns the normalized 0..1 coordinates from those endpoints
 * into native taps and swipes.
 */
class BotForgeAccessibilityService : AccessibilityService() {

    private val scope = CoroutineScope(Dispatchers.Default)
    private var pollJob: Job? = null
    private val main = Handler(Looper.getMainLooper())

    override fun onServiceConnected() {
        super.onServiceConnected()
        isRunning = true
        Log.i(TAG, "BotForge accessibility service connected")
        startPolling()
    }

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        isRunning = false
        pollJob?.cancel()
        scope.cancel()
        return super.onUnbind(intent)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) { /* unused */ }
    override fun onInterrupt() { pollJob?.cancel() }

    private fun startPolling() {
        pollJob?.cancel()
        pollJob = scope.launch {
            while (isActive) {
                try { pollOnce() } catch (e: Exception) { Log.w(TAG, "poll failed", e) }
                delay(15_000)
            }
        }
    }

    private suspend fun pollOnce() = withContext(Dispatchers.IO) {
        val prefs = getSharedPreferences("botforge", MODE_PRIVATE)
        val base = prefs.getString("apiBase", BuildConfig.DEFAULT_API_BASE) ?: return@withContext
        val tasks = httpGetJsonArray("$base/tasks") ?: return@withContext

        for (i in 0 until tasks.length()) {
            val task = tasks.optJSONObject(i) ?: continue
            if (task.optString("status") != "queued") continue
            val parameters = task.optJSONObject("parameters") ?: JSONObject()
            val actions = parameters.optJSONArray("actions") ?: continue

            for (j in 0 until actions.length()) {
                val a = actions.optJSONObject(j) ?: continue
                val type = a.optString("action", "tap")
                val nx = a.optDouble("x", -1.0)
                val ny = a.optDouble("y", -1.0)
                if (nx in 0.0..1.0 && ny in 0.0..1.0) {
                    when (type) {
                        "tap" -> dispatchTap(nx, ny)
                        "swipe" -> dispatchSwipe(nx, ny, nx, (ny - 0.15).coerceAtLeast(0.0))
                    }
                    delay(700)
                } else if (type == "wait") {
                    delay(a.optLong("durationMs", 1000))
                }
            }
        }
    }

    private fun dispatchTap(nx: Double, ny: Double) {
        val (w, h) = screenSize()
        val path = Path().apply { moveTo((nx * w).toFloat(), (ny * h).toFloat()) }
        val stroke = GestureDescription.StrokeDescription(path, 0, 80)
        main.post {
            dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), null, null)
        }
    }

    private fun dispatchSwipe(x1: Double, y1: Double, x2: Double, y2: Double) {
        val (w, h) = screenSize()
        val path = Path().apply {
            moveTo((x1 * w).toFloat(), (y1 * h).toFloat())
            lineTo((x2 * w).toFloat(), (y2 * h).toFloat())
        }
        val stroke = GestureDescription.StrokeDescription(path, 0, 300)
        main.post {
            dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), null, null)
        }
    }

    private fun screenSize(): Pair<Int, Int> {
        val dm = resources.displayMetrics
        return dm.widthPixels to dm.heightPixels
    }

    private fun httpGetJsonArray(url: String): JSONArray? {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8000
            readTimeout = 12000
            requestMethod = "GET"
        }
        return try {
            if (conn.responseCode != 200) return null
            JSONArray(conn.inputStream.bufferedReader().use { it.readText() })
        } catch (e: Exception) { null } finally { conn.disconnect() }
    }

    companion object {
        private const val TAG = "BotForge"
        @Volatile var isRunning: Boolean = false
    }
}
