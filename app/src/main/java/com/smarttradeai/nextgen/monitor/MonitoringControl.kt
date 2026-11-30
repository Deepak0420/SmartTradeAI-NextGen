package com.smarttradeai.nextgen.monitor

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat

@Composable
fun MonitoringControl() {

    val context = LocalContext.current

    var enabled by remember {
        mutableStateOf(
            MonitoringPrefs.isEnabled(context)
        )
    }

    fun startMonitoring() {

        MonitoringPrefs.setEnabled(context, true)

        val intent = Intent(
            context,
            MonitoringService::class.java
        ).setAction(MonitoringService.ACTION_START)

        try {

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }

            enabled = true

        } catch (_: Exception) {

            MonitoringPrefs.setEnabled(context, false)

            Toast.makeText(
                context,
                "Monitoring शुरू नहीं हो पाई। दोबारा कोशिश करें।",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    val permissionLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->

            if (granted) {
                startMonitoring()
            } else {
                Toast.makeText(
                    context,
                    "Notification की अनुमति जरूरी है।",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF1C2635)
        )
    ) {

        Column(
            modifier = Modifier.padding(16.dp)
        ) {

            Text(
                text = if (enabled)
                    "BACKGROUND MONITORING: ON"
                else
                    "BACKGROUND MONITORING: OFF",
                color = if (enabled)
                    Color(0xFF00D395)
                else
                    Color.White
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = "ऐप स्क्रीन बंद होने पर BTCUSDT Spot और Futures डेटा मॉनिटर करने की सुविधा।",
                color = Color(0xFF9BA8B8)
            )

            Spacer(Modifier.height(12.dp))

            Button(
                modifier = Modifier.fillMaxWidth(),

                onClick = {

                    if (enabled) {

                        MonitoringPrefs.setEnabled(
                            context,
                            false
                        )

                        context.stopService(
                            Intent(
                                context,
                                MonitoringService::class.java
                            )
                        )

                        enabled = false

                    } else {

                        if (
                            Build.VERSION.SDK_INT >= 33 &&
                            ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS
                            ) != PackageManager.PERMISSION_GRANTED
                        ) {

                            permissionLauncher.launch(
                                Manifest.permission.POST_NOTIFICATIONS
                            )

                        } else {

                            startMonitoring()
                        }
                    }
                }
            ) {

                Text(
                    if (enabled)
                        "STOP MONITORING"
                    else
                        "START MONITORING"
                )
            }
        }
    }
}

