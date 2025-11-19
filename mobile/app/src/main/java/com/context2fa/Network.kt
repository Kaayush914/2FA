package com.context2fa

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import androidx.core.app.ActivityCompat

object NetworkInfoCollector {
  fun networkType(ctx: Context): String? {
    val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val nc = cm.getNetworkCapabilities(cm.activeNetwork) ?: return null
    return when {
      nc.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "wifi"
      nc.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "mobile"
      else -> null
    }
  }

  fun wifiSsid(ctx: Context): String? {
    val wm = ctx.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
    val hasPerm = ActivityCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    if (!hasPerm) return null
    val info = wm.connectionInfo
    val ssid = info.ssid
    if (ssid == null || ssid == "<unknown ssid>") return null
    return ssid.replace("\"", "")
  }
}