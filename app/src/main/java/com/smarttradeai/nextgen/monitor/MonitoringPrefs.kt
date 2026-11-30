package com.smarttradeai.nextgen.monitor

import android.content.Context

object MonitoringPrefs {
    private const val FILE = "smarttrade_monitoring"
    private const val KEY_ENABLED = "monitoring_enabled"

    fun isEnabled(context: Context): Boolean =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .getBoolean(KEY_ENABLED, false)

    fun setEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ENABLED, enabled)
            .apply()
    }
}
