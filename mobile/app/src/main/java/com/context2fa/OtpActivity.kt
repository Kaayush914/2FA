package com.context2fa

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import androidx.appcompat.app.AppCompatActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class OtpActivity : AppCompatActivity() {
  private val apiBase = "http://192.168.2.243:8080"
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    setContentView(R.layout.activity_otp)
    val sessionId = intent.getStringExtra("sessionId")
    val otpField = findViewById<EditText>(R.id.otp)
    val trust = findViewById<CheckBox>(R.id.trustDevice)
    val btn = findViewById<Button>(R.id.verifyBtn)
    btn.setOnClickListener {
      if (sessionId == null) return@setOnClickListener
      CoroutineScope(Dispatchers.Main).launch {
        val api = Api(apiBase, this@OtpActivity)
        val r = withContext(Dispatchers.IO) { api.verifyOtp(sessionId, otpField.text.toString(), trust.isChecked) }
        SessionStore.save(this@OtpActivity, r.token)
        startActivity(Intent(this@OtpActivity, DashboardActivity::class.java))
        finish()
      }
    }
  }
}