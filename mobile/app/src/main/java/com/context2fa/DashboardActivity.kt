package com.context2fa

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class DashboardActivity : AppCompatActivity() {
  private val apiBase = "http://192.168.2.243:8080"
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    setContentView(R.layout.activity_dashboard)
    val t = findViewById<TextView>(R.id.stats)
    val token = SessionStore.get(this)
    if (token != null) {
      CoroutineScope(Dispatchers.Main).launch {
        val api = Api(apiBase, this@DashboardActivity)
        val d = withContext(Dispatchers.IO) { api.dashboard(token) }
        t.text = "Trusted: ${d.trustedDevices}\nSuspicious: ${d.suspiciousAttempts}\nNetwork: ${d.lastLoginNetworkType ?: ""}"
      }
    }
    findViewById<Button>(R.id.devicesBtn).setOnClickListener { startActivity(android.content.Intent(this, DevicesActivity::class.java)) }
    findViewById<Button>(R.id.attemptsBtn).setOnClickListener { startActivity(android.content.Intent(this, AttemptsActivity::class.java)) }
  }
}