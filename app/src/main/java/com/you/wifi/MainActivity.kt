package com.you.wifi

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.*
import android.graphics.Color

class MainActivity : Activity() {
    private lateinit var wifi: WifiManager
    private lateinit var list: LinearLayout
    private lateinit var status: TextView
    private val navy = Color.rgb(12, 20, 38)
    private val card = Color.rgb(25, 38, 62)
    private val cyan = Color.rgb(64, 200, 220)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        wifi = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        buildUi()
        requestNeededPermissions()
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 28, 22, 18)
            setBackgroundColor(navy)
        }
        root.addView(TextView(this).apply {
            text = "YOU WiFi"; textSize = 30f; setTextColor(Color.WHITE); gravity = Gravity.CENTER
        })
        root.addView(TextView(this).apply {
            text = "Wi-Fi scanner • WPS information"; textSize = 14f
            setTextColor(cyan); gravity = Gravity.CENTER
        })
        status = TextView(this).apply {
            text = "Ready to scan nearby networks"; textSize = 14f
            setTextColor(Color.LTGRAY); setPadding(4, 22, 4, 14)
        }
        root.addView(status)
        root.addView(Button(this).apply {
            text = "SCAN NEARBY WI-FI"; setOnClickListener { scanNetworks() }
        }, LinearLayout.LayoutParams(-1, -2))
        root.addView(Button(this).apply {
            text = "OPEN WI-FI SETTINGS"
            setOnClickListener { startActivity(android.content.Intent(Settings.ACTION_WIFI_SETTINGS)) }
        }, LinearLayout.LayoutParams(-1, -2))
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(ScrollView(this).apply { addView(list) }, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun requestNeededPermissions() {
        val perms = mutableListOf(Manifest.permission.ACCESS_FINE_LOCATION)
        if (Build.VERSION.SDK_INT >= 33) perms.add(Manifest.permission.NEARBY_WIFI_DEVICES)
        val missing = perms.filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
        if (missing.isNotEmpty()) requestPermissions(missing.toTypedArray(), 101)
    }

    @Suppress("DEPRECATION")
    private fun scanNetworks() {
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            status.text = "Location permission is needed for Wi-Fi scan results."
            requestNeededPermissions(); return
        }
        if (!wifi.isWifiEnabled) { status.text = "Turn on Wi-Fi, then scan again."; return }
        status.text = "Scanning nearby Wi-Fi…"
        val started = wifi.startScan()
        val results = wifi.scanResults
        list.removeAllViews()
        if (results.isEmpty()) {
            status.text = "No scan results available. Enable Location and Wi-Fi, then retry."; return
        }
        status.text = "${results.size} network(s) found • Android may return cached results"
        results.sortedByDescending { it.level }.forEach { ap ->
            val caps = ap.capabilities ?: "Unknown security"
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; setPadding(16, 14, 16, 14); setBackgroundColor(card)
            }
            item.addView(TextView(this).apply {
                text = if (ap.SSID.isNullOrBlank()) "(Hidden network)" else ap.SSID
                textSize = 18f; setTextColor(Color.WHITE)
            })
            item.addView(TextView(this).apply {
                text = "Signal: ${ap.level} dBm • ${WifiManager.calculateSignalLevel(ap.level, 5) + 1}/5 bars\nSecurity: $caps"
                textSize = 12f; setTextColor(Color.LTGRAY)
            })
            item.addView(TextView(this).apply {
                text = "WPS: Android scan data does not reliably expose WPS PIN availability."
                textSize = 12f; setTextColor(cyan)
            })
            list.addView(item, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 10 })
        }
        if (!started) status.text = "Showing available scan cache (${results.size} networks). Android may throttle scans."
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 101 && grantResults.any { it != PackageManager.PERMISSION_GRANTED }) {
            status.text = "Permission denied. Wi-Fi scan results may be unavailable."
        }
    }
}
