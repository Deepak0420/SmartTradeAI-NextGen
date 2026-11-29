package com.smarttradeai.nextgen

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smarttradeai.nextgen.data.BinanceMarketRepository
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MaterialTheme {
                SmartTradeDashboard()
            }
        }
    }
}

@Composable
fun SmartTradeDashboard() {
    val repository = remember {
        BinanceMarketRepository()
    }

    val market by repository.market.collectAsState()

    DisposableEffect(repository) {
        repository.start()
        onDispose {
            repository.stop()
        }
    }

    val dark = Color(0xFF10151F)
    val card = Color(0xFF1C2635)
    val green = Color(0xFF00D395)
    val white = Color.White
    val grey = Color(0xFF9BA8B8)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(dark)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text(
            "SmartTradeAI",
            color = white,
            fontSize = 27.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            "Binance AI Market Assistant",
            color = grey,
            fontSize = 13.sp
        )

        Spacer(Modifier.height(20.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = card
            ),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(Modifier.padding(18.dp)) {
                Text(
                    "BTCUSDT",
                    color = white,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(14.dp))

                Text("SPOT PRICE", color = grey)

                Text(
                    if (market.spotPrice > 0)
                        "$" + String.format(
                            Locale.US, "%,.2f", market.spotPrice
                        )
                    else "Waiting for data...",
                    color = green,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(14.dp))

                Text("FUTURES PRICE", color = grey)

                Text(
                    if (market.futuresPrice > 0)
                        "$" + String.format(
                            Locale.US, "%,.2f", market.futuresPrice
                        )
                    else "Waiting for data...",
                    color = white,
                    fontSize = 22.sp
                )

                Spacer(Modifier.height(14.dp))

                Text("MARK PRICE", color = grey)

                Text(
                    if (market.markPrice > 0)
                        "$" + String.format(
                            Locale.US, "%,.2f", market.markPrice
                        )
                    else "Waiting for data...",
                    color = white,
                    fontSize = 20.sp
                )
            }
        }

        Spacer(Modifier.height(18.dp))

        Text(
            "CONNECTION STATUS",
            color = white,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(10.dp))

        StatusRow("Binance Spot", market.spotConnected, green, grey, white)
        StatusRow("Binance Futures", market.futuresConnected, green, grey, white)

        Spacer(Modifier.height(20.dp))

        Text(
            "AI Intelligence Engines",
            color = white,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )

        val engines = listOf(
            "Whale Activity Detector",
            "Liquidity Sweep Detector",
            "Order Flow & CVD",
            "Liquidation Risk Detector",
            "Open Interest & Funding",
            "AI Decision Engine"
        )

        engines.forEach { engine ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 5.dp),
                colors = CardDefaults.cardColors(
                    containerColor = card
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(engine, color = white)
                    Spacer(Modifier.weight(1f))
                    Text("Pending", color = grey, fontSize = 12.sp)
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        Text(
            "Timeframes: 1m • 5m • 15m • 1h",
            color = grey
        )

        Spacer(Modifier.height(10.dp))

        Text(
            "READ-ONLY ADVISORY • NO AUTO TRADING",
            color = green,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun StatusRow(
    title: String,
    connected: Boolean,
    green: Color,
    grey: Color,
    white: Color
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF1C2635)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, color = white)
            Spacer(Modifier.weight(1f))
            Text(
                if (connected) "Connected" else "Disconnected",
                color = if (connected) green else grey,
                fontSize = 12.sp
            )
        }
    }
}

