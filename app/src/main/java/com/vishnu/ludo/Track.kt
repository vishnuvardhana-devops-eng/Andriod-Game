package com.vishnu.ludo

import android.content.Context
import android.os.Bundle
import com.google.firebase.analytics.FirebaseAnalytics

/** Thin wrapper over Firebase Analytics that does nothing when this build has no Firebase config. */
object Track {
    private var analytics: FirebaseAnalytics? = null

    fun init(context: Context) {
        if (!BuildConfig.HAS_FIREBASE) return
        analytics = runCatching { FirebaseAnalytics.getInstance(context) }.getOrNull()
    }

    fun event(name: String, vararg params: Pair<String, Any>) {
        val a = analytics ?: return
        val b = Bundle()
        for ((k, v) in params) when (v) {
            is Int -> b.putLong(k, v.toLong())
            is Long -> b.putLong(k, v)
            is Double -> b.putDouble(k, v)
            is Boolean -> b.putString(k, v.toString())
            else -> b.putString(k, v.toString().take(100))
        }
        runCatching { a.logEvent(name, b) }
    }
}
