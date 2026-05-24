package com.example.networktoolapp

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.util.Log
import android.view.View
import android.widget.RemoteViews
import java.net.DatagramSocket
import java.net.HttpURLConnection
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.URL

class ClncWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { appWidgetId ->
            runCatching {
                updateAppWidget(context, appWidgetManager, appWidgetId)
            }.onFailure {
                Log.e(TAG, "update error", it)
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_START_SERVICE -> {
                updateWidgetLoading(context, showStartLoading = true, showStopLoading = false)
                runWidgetAction(context, ACTION_START_SERVICE, "start")
            }

            ACTION_STOP_SERVICE -> {
                updateWidgetLoading(context, showStartLoading = false, showStopLoading = true)
                runWidgetAction(context, ACTION_STOP_SERVICE, "stop")
            }

            ACTION_REFRESH_WIDGET -> {
                Thread {
                    requestWidgetStatus(context)
                    refreshAllWidgets(context)
                }.start()
            }
        }
    }

    private fun runWidgetAction(context: Context, action: String, webAction: String) {
        Thread {
            val response = requestWebUiAction(webAction)
            Thread.sleep(1200)

            val statusResponse = requestWebUiAction("status")
            val running = when {
                parseRunningState(statusResponse.body) != null -> parseRunningState(statusResponse.body)!!
                parseRunningState(response.body) != null -> parseRunningState(response.body)!!
                action == ACTION_START_SERVICE && response.success -> true
                action == ACTION_STOP_SERVICE && response.success -> false
                else -> getSavedWidgetRunningState(context)
            }

            saveWidgetRunningState(context, running)
            refreshAllWidgets(context)
        }.start()
    }

    private fun updateWidgetLoading(context: Context, showStartLoading: Boolean, showStopLoading: Boolean) {
        val appWidgetManager = AppWidgetManager.getInstance(context)
        val appWidgetIds = appWidgetManager.getAppWidgetIds(ComponentName(context, ClncWidgetProvider::class.java))

        appWidgetIds.forEach { appWidgetId ->
            runCatching {
                val views = RemoteViews(context.packageName, R.layout.widget_layout)
                views.setViewVisibility(R.id.imgStartLoading, if (showStartLoading) View.VISIBLE else View.GONE)
                views.setViewVisibility(R.id.imgStopLoading, if (showStopLoading) View.VISIBLE else View.GONE)
                if (showStartLoading) views.setTextViewText(R.id.btnStart, context.getString(R.string.widget_starting))
                if (showStopLoading) views.setTextViewText(R.id.btnStop, context.getString(R.string.widget_stopping))
                views.setTextViewText(R.id.tvStatus, context.getString(R.string.widget_status_working))
                views.setTextColor(R.id.tvStatus, Color.parseColor("#F59E0B"))
                setupButtonPendingIntents(context, views)
                appWidgetManager.updateAppWidget(appWidgetId, views)
            }.onFailure {
                Log.e(TAG, "loading error", it)
            }
        }
    }

    private fun setupButtonPendingIntents(context: Context, views: RemoteViews) {
        val immutableFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

        views.setOnClickPendingIntent(
            R.id.btnStart,
            PendingIntent.getBroadcast(
                context,
                100,
                Intent(context, ClncWidgetProvider::class.java).setAction(ACTION_START_SERVICE),
                immutableFlags
            )
        )
        views.setOnClickPendingIntent(
            R.id.btnStop,
            PendingIntent.getBroadcast(
                context,
                101,
                Intent(context, ClncWidgetProvider::class.java).setAction(ACTION_STOP_SERVICE),
                immutableFlags
            )
        )
        views.setOnClickPendingIntent(
            R.id.btnRefresh,
            PendingIntent.getBroadcast(
                context,
                102,
                Intent(context, ClncWidgetProvider::class.java).setAction(ACTION_REFRESH_WIDGET),
                immutableFlags
            )
        )
        views.setOnClickPendingIntent(
            R.id.btnOpen,
            PendingIntent.getActivity(
                context,
                103,
                WebViewActivity.createIntent(
                    context,
                    context.getString(R.string.widget_open_console),
                    widgetWebUiUrl()
                ).setFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                immutableFlags
            )
        )
    }

    private fun updateAppWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        val views = RemoteViews(context.packageName, R.layout.widget_layout)
        setupButtonPendingIntents(context, views)
        views.setViewVisibility(R.id.imgStartLoading, View.GONE)
        views.setViewVisibility(R.id.imgStopLoading, View.GONE)
        views.setTextViewText(R.id.btnStart, context.getString(R.string.widget_start))
        views.setTextViewText(R.id.btnStop, context.getString(R.string.widget_stop))
        views.setViewVisibility(R.id.layoutButtons, View.VISIBLE)

        val ip = getIp()
        val location = getLocation(ip)
        views.setTextViewText(
            R.id.tvIp,
            if (ip.isNotBlank()) context.getString(R.string.widget_ip_value, ip) else context.getString(R.string.widget_no_network)
        )
        views.setTextViewText(
            R.id.tvLocation,
            if (location.isNotBlank()) location else context.getString(R.string.widget_no_network)
        )

        val running = getSavedWidgetRunningState(context)
        if (running) {
            views.setTextViewText(R.id.tvStatus, context.getString(R.string.widget_status_running))
            views.setTextColor(R.id.tvStatus, Color.parseColor("#10B981"))
        } else {
            views.setTextViewText(R.id.tvStatus, context.getString(R.string.widget_status_stopped))
            views.setTextColor(R.id.tvStatus, Color.parseColor("#EF4444"))
        }

        appWidgetManager.updateAppWidget(appWidgetId, views)
    }

    private fun getIp(): String {
        runCatching {
            val response = requestText("https://myip.ipip.net")
            if (response.isNotBlank()) {
                response.lineSequence().forEach { line ->
                    val match = IP_REGEX.find(line)
                    if (match != null) {
                        return match.value
                    }
                }
            }
        }

        runCatching {
            val response = requestText("https://cip.cc")
            response.lineSequence().forEach { line ->
                val trimmed = line.trim()
                if (trimmed.startsWith("IP") || trimmed.startsWith("IP	") || trimmed.startsWith("IP	:")) {
                    val value = trimmed.substringAfter(":", "").trim().split(Regex("\\s+")).firstOrNull().orEmpty()
                    if (IP_REGEX.matches(value)) {
                        return value
                    }
                }
                val match = IP_REGEX.find(trimmed)
                if (match != null) {
                    return match.value
                }
            }
        }

        runCatching {
            val response = requestText("https://api.ipify.org")
            val value = response.trim()
            if (IP_REGEX.matches(value)) {
                return value
            }
        }

        return ""
    }

    private fun getLocation(ip: String): String {
        if (ip.isBlank()) return ""

        runCatching {
            val response = requestText("https://myip.ipip.net")
            if (response.isNotBlank()) {
                val clean = response.replace("\r", "")
                val marker = "来自于："
                val index = clean.indexOf(marker)
                if (index >= 0) {
                    return clean.substring(index + marker.length).substringBefore('\n').trim()
                }
            }
        }

        runCatching {
            val response = requestText("https://cip.cc")
            response.lineSequence().forEach { line ->
                val trimmed = line.trim()
                if (trimmed.startsWith("地址") || trimmed.startsWith("归属")) {
                    val value = trimmed.substringAfter(":", "").trim()
                    if (value.isNotBlank()) {
                        return value
                    }
                }
            }
        }

        return ""
    }

    private fun requestWidgetStatus(context: Context) {
        val response = requestWebUiAction("status")
        parseRunningState(response.body)?.let {
            saveWidgetRunningState(context, it)
        }
    }

    private fun parseRunningState(body: String): Boolean? {
        val lower = body.lowercase()
        return when {
            lower.contains("running") ||
                lower.contains("运行中") ||
                lower.contains("已运行") ||
                lower.contains("healthy") ||
                lower.contains("service started successfully") ||
                lower.contains("start skipped because service is already healthy") ||
                lower.contains("tun") -> true

            lower.contains("stopped") ||
                lower.contains("已停止") ||
                lower.contains("not running") ||
                lower.contains("service stopped") ||
                lower.contains("stop skipped because service is already stopped") -> false

            else -> null
        }
    }

    private fun requestWebUiAction(action: String): WebUiResponse {
        return runCatching {
            val endpoint = URL("${widgetWebUiUrl().trimEnd('/')}/cgi-bin/run.sh?action=$action")
            val connection = (endpoint.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5000
                readTimeout = 8000
                useCaches = false
            }
            try {
                val code = connection.responseCode
                val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                WebUiResponse(code in 200..299, body)
            } finally {
                connection.disconnect()
            }
        }.getOrElse {
            Log.e(TAG, "requestWebUiAction error", it)
            WebUiResponse(false, it.message.orEmpty())
        }
    }

    private fun requestText(url: String): String {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 5000
            readTimeout = 5000
            useCaches = false
            setRequestProperty("Accept", "text/plain,text/html,*/*")
        }
        return try {
            connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    private fun refreshAllWidgets(context: Context, delayMillis: Long = 0L) {
        if (delayMillis > 0) Thread.sleep(delayMillis)
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, ClncWidgetProvider::class.java))
        onUpdate(context, manager, ids)
    }

    private data class WebUiResponse(
        val success: Boolean,
        val body: String
    )

    private fun <T> java.util.Enumeration<T>.toList(): List<T> {
        val items = mutableListOf<T>()
        while (hasMoreElements()) {
            items += nextElement()
        }
        return items
    }

    companion object {
        private const val TAG = "ClncWidget"
        private const val PREFS_NAME = "clnc_widget_prefs"
        private const val KEY_IS_RUNNING = "is_running"
        private val IP_REGEX = Regex("\\d{1,3}(?:\\.\\d{1,3}){3}")

        const val ACTION_START_SERVICE = "com.example.networktoolapp.ACTION_START_SERVICE"
        const val ACTION_STOP_SERVICE = "com.example.networktoolapp.ACTION_STOP_SERVICE"
        const val ACTION_REFRESH_WIDGET = "com.example.networktoolapp.ACTION_REFRESH_WIDGET"

        fun widgetWebUiUrl(): String {
            return if (Build.FINGERPRINT.contains("generic") || Build.MODEL.contains("Emulator", true)) {
                "http://10.0.2.2:666"
            } else {
                "http://127.0.0.1:666"
            }
        }
    }

    private fun saveWidgetRunningState(context: Context, isRunning: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_IS_RUNNING, isRunning)
            .apply()
    }

    private fun getSavedWidgetRunningState(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_IS_RUNNING, false)
    }
}
