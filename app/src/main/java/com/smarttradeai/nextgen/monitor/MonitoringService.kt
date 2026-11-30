
package com.smarttradeai.nextgen.monitor

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import com.smarttradeai.nextgen.data.BinanceMarketRepository

class MonitoringService : Service() {

    private var repository: BinanceMarketRepository? = null

    override fun onCreate() {
        super.onCreate()

        createNotificationChannel()

        startForeground(
            NOTIFICATION_ID,
            buildNotification()
        )

        repository = BinanceMarketRepository().also {
            it.start()
        }
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {

        if (intent?.action == ACTION_STOP) {
            MonitoringPrefs.setEnabled(this, false)
            stopSelf()
            return START_NOT_STICKY
        }

        return START_STICKY
    }

    override fun onDestroy() {
        repository?.stop()
        repository = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            val channel = NotificationChannel(
                CHANNEL_ID,
                "SmartTradeAI Monitoring",
                NotificationManager.IMPORTANCE_LOW
            )

            channel.description =
                "BTCUSDT background market monitoring"

            channel.setShowBadge(false)

            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {

        val builder =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Notification.Builder(this, CHANNEL_ID)
            } else {
                @Suppress("DEPRECATION")
                Notification.Builder(this)
            }

        return builder
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setContentTitle("SmartTradeAI Monitoring Active")
            .setContentText(
                "BTCUSDT Spot & Futures monitoring is running."
            )
            .setOngoing(true)
            .setCategory(Notification.CATEGORY_SERVICE)
            .build()
    }

    companion object {
        const val ACTION_START =
            "com.smarttradeai.nextgen.monitor.START"

        const val ACTION_STOP =
            "com.smarttradeai.nextgen.monitor.STOP"

        private const val CHANNEL_ID =
            "smarttrade_monitoring_channel"

        private const val NOTIFICATION_ID = 4101
    }
}
