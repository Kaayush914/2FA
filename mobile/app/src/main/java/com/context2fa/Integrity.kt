package com.context2fa

import android.content.Context
import android.provider.Settings
import java.io.File

data class IntegrityResult(
  val rooted: Boolean,
  val emulator: Boolean,
  val usbDebug: Boolean,
  val devMode: Boolean
)

object IntegrityChecker {
  fun check(ctx: Context): IntegrityResult {
    val rooted = isRooted()
    val emulator = isEmulator()
    val usb = Settings.Global.getInt(ctx.contentResolver, Settings.Global.ADB_ENABLED, 0) == 1
    val dev = Settings.Global.getInt(ctx.contentResolver, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 0) == 1
    return IntegrityResult(rooted, emulator, usb, dev)
  }

  private fun isRooted(): Boolean {
    val paths = listOf(
      "/system/bin/su",
      "/system/xbin/su",
      "/sbin/su",
      "/system/bin/.ext/su",
      "/system/usr/we-need-root/su",
      "/system/app/Superuser.apk"
    )
    return paths.any { File(it).exists() }
  }

  private fun isEmulator(): Boolean {
    val f = android.os.Build.FINGERPRINT?.lowercase() ?: ""
    val m = android.os.Build.MODEL?.lowercase() ?: ""
    val p = android.os.Build.PRODUCT?.lowercase() ?: ""
    val b = android.os.Build.BRAND?.lowercase() ?: ""
    return f.contains("generic") || f.contains("emulator") || p.contains("sdk") || b.contains("google") && m.contains("sdk") || m.contains("emulator") || m.contains("android sdk built for x86")
  }
}