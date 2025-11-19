package com.context2fa

import android.content.Context
import android.provider.Settings
import android.util.DisplayMetrics
import android.view.WindowManager
import java.security.MessageDigest

data class DeviceContext(
  val fingerprint: String,
  val model: String?,
  val manufacturer: String?,
  val board: String?,
  val screenResolution: String?,
  val storageBytes: Long?,
  val integrity: IntegrityResult,
  val networkType: String?,
  val networkSsid: String?
)

fun sha256(s: String): String {
  val d = MessageDigest.getInstance("SHA-256").digest(s.toByteArray())
  return d.joinToString("") { String.format("%02x", it) }
}

fun buildFingerprint(ctx: Context): String {
  val id = Settings.Secure.getString(ctx.contentResolver, Settings.Secure.ANDROID_ID) ?: ""
  val model = android.os.Build.MODEL ?: ""
  val manufacturer = android.os.Build.MANUFACTURER ?: ""
  val board = android.os.Build.BOARD ?: ""
  val wm = ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager
  val dm = DisplayMetrics()
  wm.defaultDisplay.getMetrics(dm)
  val res = "${dm.widthPixels}x${dm.heightPixels}"
  val storage = StorageInfo.totalInternalBytes(ctx)
  val raw = listOf(id, model, manufacturer, board, res, storage.toString()).joinToString("|")
  return sha256(raw)
}

object StorageInfo {
  fun totalInternalBytes(ctx: Context): Long {
    val p = android.os.Environment.getDataDirectory().path
    val stat = android.os.StatFs(p)
    val b = stat.blockCountLong
    val s = stat.blockSizeLong
    return b * s
  }
}