package com.context2fa

import android.content.Context
import com.google.gson.Gson
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

data class LoginResponse(val requireOtp: Boolean, val token: String?, val otpSessionId: String?)
data class VerifyResponse(val token: String)
data class Dashboard(val trustedDevices: Int, val suspiciousAttempts: Int, val lastLoginNetworkType: String?)
data class DeviceItem(val fingerprint: String, val model: String?, val manufacturer: String?, val trusted: Boolean, val blocked: Boolean, val last_seen: String?, val last_network_type: String?, val last_network_ssid: String?)
data class AttemptItem(val fingerprint: String?, val device_model: String?, val network_type: String?, val network_ssid: String?, val suspicious_reasons: Any?, val method: String?, val created_at: String?)
data class DevicesResponse(val devices: List<DeviceItem>)
data class AttemptsResponse(val attempts: List<AttemptItem>)

class Api(private val baseUrl: String, private val ctx: Context) {
  private val client = OkHttpClient.Builder().connectTimeout(10, TimeUnit.SECONDS).readTimeout(10, TimeUnit.SECONDS).build()
  private val gson = Gson()

  fun login(identifier: String, password: String, dc: DeviceContext): LoginResponse {
    val body = mapOf(
      "identifier" to identifier,
      "password" to password,
      "context" to mapOf(
        "fingerprint" to dc.fingerprint,
        "model" to dc.model,
        "manufacturer" to dc.manufacturer,
        "board" to dc.board,
        "screen_resolution" to dc.screenResolution,
        "storage_bytes" to dc.storageBytes,
        "integrity" to mapOf(
          "rooted" to dc.integrity.rooted,
          "emulator" to dc.integrity.emulator,
          "usb_debug" to dc.integrity.usbDebug,
          "dev_mode" to dc.integrity.devMode
        ),
        "network_type" to dc.networkType,
        "network_ssid" to dc.networkSsid
      )
    )
    val req = Request.Builder().url("$baseUrl/api/auth/login").post(gson.toJson(body).toRequestBody("application/json".toMediaType())).build()
    val res = client.newCall(req).execute()
    val b = res.body?.string() ?: "{}"
    return gson.fromJson(b, LoginResponse::class.java)
  }

  fun verifyOtp(sessionId: String, otp: String, trustDevice: Boolean): VerifyResponse {
    val body = mapOf("otpSessionId" to sessionId, "otp" to otp, "trustDevice" to trustDevice)
    val req = Request.Builder().url("$baseUrl/api/auth/verify-otp").post(gson.toJson(body).toRequestBody("application/json".toMediaType())).build()
    val res = client.newCall(req).execute()
    val b = res.body?.string() ?: "{}"
    return gson.fromJson(b, VerifyResponse::class.java)
  }

  fun dashboard(token: String): Dashboard {
    val req = Request.Builder().url("$baseUrl/api/dashboard").get().addHeader("Authorization", "Bearer $token").build()
    val res = client.newCall(req).execute()
    val b = res.body?.string() ?: "{}"
    return gson.fromJson(b, Dashboard::class.java)
  }

  fun devices(token: String): List<DeviceItem> {
    val req = Request.Builder().url("$baseUrl/api/devices").get().addHeader("Authorization", "Bearer $token").build()
    val res = client.newCall(req).execute()
    val b = res.body?.string() ?: "{}"
    val r = gson.fromJson(b, DevicesResponse::class.java)
    return r.devices
  }

  fun blockDevice(token: String, fingerprint: String) {
    val body = gson.toJson(mapOf("fingerprint" to fingerprint)).toRequestBody("application/json".toMediaType())
    val req = Request.Builder().url("$baseUrl/api/devices/block").post(body).addHeader("Authorization", "Bearer $token").build()
    client.newCall(req).execute().close()
  }

  fun unblockDevice(token: String, fingerprint: String) {
    val body = gson.toJson(mapOf("fingerprint" to fingerprint)).toRequestBody("application/json".toMediaType())
    val req = Request.Builder().url("$baseUrl/api/devices/unblock").post(body).addHeader("Authorization", "Bearer $token").build()
    client.newCall(req).execute().close()
  }

  fun attempts(token: String): List<AttemptItem> {
    val req = Request.Builder().url("$baseUrl/api/attempts").get().addHeader("Authorization", "Bearer $token").build()
    val res = client.newCall(req).execute()
    val b = res.body?.string() ?: "{}"
    val r = gson.fromJson(b, AttemptsResponse::class.java)
    return r.attempts
  }
}