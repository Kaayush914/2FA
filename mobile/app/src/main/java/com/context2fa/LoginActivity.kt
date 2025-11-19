package com.context2fa

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class LoginActivity : AppCompatActivity() {
  private val apiBase = "http://192.168.2.243:8080"
  private val reqCode = 100

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    setContentView(R.layout.activity_login)
    if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
      ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), reqCode)
    }
    val idField = findViewById<EditText>(R.id.identifier)
    val pwField = findViewById<EditText>(R.id.password)
    val btn = findViewById<Button>(R.id.loginBtn)
    btn.setOnClickListener {
      CoroutineScope(Dispatchers.Main).launch {
        val dc = collectContext()
        val api = Api(apiBase, this@LoginActivity)
        val r = withContext(Dispatchers.IO) { api.login(idField.text.toString().trim(), pwField.text.toString(), dc) }
        if (r.requireOtp) {
          val i = Intent(this@LoginActivity, OtpActivity::class.java)
          i.putExtra("sessionId", r.otpSessionId)
          startActivity(i)
        } else {
          if (r.token != null) {
            SessionStore.save(this@LoginActivity, r.token)
            startActivity(Intent(this@LoginActivity, DashboardActivity::class.java))
          }
        }
      }
    }
  }

  private fun collectContext(): DeviceContext {
    val fp = buildFingerprint(this)
    val integrity = IntegrityChecker.check(this)
    val nt = NetworkInfoCollector.networkType(this)
    val ssid = if (nt == "wifi") NetworkInfoCollector.wifiSsid(this) else null
    return DeviceContext(
      fp,
      android.os.Build.MODEL,
      android.os.Build.MANUFACTURER,
      android.os.Build.BOARD,
      resources.displayMetrics.widthPixels.toString() + "x" + resources.displayMetrics.heightPixels,
      StorageInfo.totalInternalBytes(this),
      integrity,
      nt,
      ssid
    )
  }
}