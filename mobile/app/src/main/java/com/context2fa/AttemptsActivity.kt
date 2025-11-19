package com.context2fa

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.ListView
import androidx.appcompat.app.AppCompatActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AttemptsActivity : AppCompatActivity() {
  private val apiBase = "http://192.168.2.243:8080"
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    setContentView(R.layout.activity_attempts)
    val list = findViewById<ListView>(R.id.attemptsList)
    val token = SessionStore.get(this) ?: return
    val api = Api(apiBase, this)
    CoroutineScope(Dispatchers.Main).launch {
      val items = withContext(Dispatchers.IO) { api.attempts(token) }
      val lines = items.map {
        val fp = it.fingerprint ?: ""
        val short = if (fp.length > 8) fp.substring(0, 8) else fp
        val method = it.method ?: ""
        val net = it.network_type ?: ""
        "$short • $method • $net"
      }
      list.adapter = ArrayAdapter(this@AttemptsActivity, android.R.layout.simple_list_item_1, lines)
    }
  }
}