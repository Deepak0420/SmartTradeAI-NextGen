
package com.smarttradeai.nextgen.monitor

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(
        context: Context,
        intent: Intent?
    ) {

        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) {
            return
        }

        if (!MonitoringPrefs.isEnabled(context)) {
            return
        }

        val serviceIntent =
            Intent(context, MonitoringService::class.java)
                .setAction(MonitoringService.ACTION_START)

        try {

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(serviceIntent)
            } else {
                context.startService(serviceIntent)
            }

        } catch (_: Exception) {
            // Android background restrictions may block auto-restart.
        }
    }
}
