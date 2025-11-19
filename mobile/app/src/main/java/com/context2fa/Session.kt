package com.context2fa

import android.content.Context

object SessionStore {
  private const val P = "sess"
  private const val K = "jwt"
  fun save(ctx: Context, token: String) {
    ctx.getSharedPreferences(P, Context.MODE_PRIVATE).edit().putString(K, token).apply()
  }
  fun get(ctx: Context): String? {
    return ctx.getSharedPreferences(P, Context.MODE_PRIVATE).getString(K, null)
  }
  fun clear(ctx: Context) {
    ctx.getSharedPreferences(P, Context.MODE_PRIVATE).edit().remove(K).apply()
  }
}