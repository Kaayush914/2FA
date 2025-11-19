package com.context2fa

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ListView
import androidx.appcompat.app.AppCompatActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class DevicesActivity : AppCompatActivity() {
  private val apiBase = "http://192.168.2.243:8080"
  private var items: List<DeviceItem> = emptyList()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    setContentView(R.layout.activity_devices)
    val list = findViewById<ListView>(R.id.devicesList)
    val refresh = findViewById<Button>(R.id.refreshBtn)
    refresh.setOnClickListener { load(list) }
    list.setOnItemClickListener { _, _, pos, _ ->
      val token = SessionStore.get(this) ?: return@setOnItemClickListener
      val api = Api(apiBase, this)
      val d = items[pos]
      CoroutineScope(Dispatchers.Main).launch {
        withContext(Dispatchers.IO) {
          if (d.blocked) api.unblockDevice(token, d.fingerprint) else api.blockDevice(token, d.fingerprint)
        }
        load(list)
      }
    }
    load(list)
  }

  private fun load(list: ListView) {
    val token = SessionStore.get(this) ?: return
    val api = Api(apiBase, this)
    CoroutineScope(Dispatchers.Main).launch {
      items = withContext(Dispatchers.IO) { api.devices(token) }
      val lines = items.map {
        val t = if (it.trusted) "Trusted" else "Untrusted"
        val b = if (it.blocked) "Blocked" else "Active"
        val fp = if (it.fingerprint.length > 8) it.fingerprint.substring(0, 8) else it.fingerprint
        "$fp • ${it.model ?: ""} • $t • $b"
      }
      list.adapter = ArrayAdapter(this@DevicesActivity, android.R.layout.simple_list_item_1, lines)
    }
  }
}