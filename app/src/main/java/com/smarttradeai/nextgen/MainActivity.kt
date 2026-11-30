
package com.smarttradeai.nextgen

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import com.smarttradeai.nextgen.account.BinanceApiConnectionScreen
import com.smarttradeai.nextgen.data.BinanceMarketRepository
import com.smarttradeai.nextgen.data.KlineSnapshot
import com.smarttradeai.nextgen.monitor.MonitoringControl
import java.util.Locale

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MaterialTheme {
                SmartTradeRoot()
            }
        }
    }
}

@Composable
fun SmartTradeRoot() {

    var showAccountScreen by remember {
        mutableStateOf(false)
    }

    if (showAccountScreen) {

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF10151F))
        ) {

            TextButton(
                onClick = {
                    showAccountScreen = false
                },
                modifier = Modifier.padding(start = 8.dp)
            ) {
                Text(
                    "← Back to Dashboard",
                    color = Color.White
                )
            }

            BinanceApiConnectionScreen()
        }

    } else {

        SmartTradeDashboard(
            onOpenAccount = {
                showAccountScreen = true
            }
        )
    }
}

@Composable
fun SmartTradeDashboard(
    onOpenAccount: () -> Unit
) {

    val repository = remember {
        BinanceMarketRepository()
    }

    val market by repository.market.collectAsState()

    var selectedTimeframe by remember {
        mutableStateOf("1m")
    }

    var selectedEngine by remember {
        mutableStateOf<String?>(null)
    }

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

    val candle = market.candles[selectedTimeframe]

    val engines = listOf(
        "Whale Activity Detector" to
            "अभी विकासाधीन है। बड़े ट्रेड, वॉल्यूम और औसत ट्रेड साइज का विश्लेषण जरूरी है।",

        "Liquidity Sweep Detector" to
            "अभी विकासाधीन है। पुराने High/Low, Wick और Breakout का विश्लेषण जरूरी है।",

        "Order Flow & CVD" to
            "अभी विकासाधीन है। Buyer और Seller के ट्रेड वॉल्यूम का विश्लेषण जरूरी है।",

        "Liquidation Risk Detector" to
            "Liquidation Stream उपलब्ध है, लेकिन Risk Calculation अभी लागू नहीं है।",

        "Open Interest & Funding" to
            "अभी विकासाधीन है। Open Interest और Funding Rate का डेटा जोड़ना बाकी है।",

        "AI Decision Engine" to
            "अभी विकासाधीन है। सभी Engines के सत्यापित परिणाम मिलने के बाद ही निर्णय बनेगा। अभी कोई BUY/SELL Signal जारी नहीं किया जा रहा।"
    )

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

        Spacer(Modifier.height(4.dp))

        Text(
            "Binance AI Market Assistant",
            color = grey,
            fontSize = 13.sp
        )

        Spacer(Modifier.height(12.dp))

        MonitoringControl()

        Spacer(Modifier.height(12.dp))

        Button(
            onClick = onOpenAccount,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF00A878)
            )
        ) {
            Text("BINANCE ACCOUNT & API CONNECTION")
        }

        Spacer(Modifier.height(20.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = card
            ),
            shape = RoundedCornerShape(16.dp)
        ) {

            Column(
                Modifier.padding(18.dp)
            ) {

                Text(
                    "BTCUSDT",
                    color = white,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(14.dp))

                PriceLine(
                    "SPOT PRICE",
                    market.spotPrice,
                    green,
                    26
                )

                Spacer(Modifier.height(12.dp))

                PriceLine(
                    "FUTURES PRICE",
                    market.futuresPrice,
                    white,
                    22
                )

                Spacer(Modifier.height(12.dp))

                PriceLine(
                    "MARK PRICE",
                    market.markPrice,
                    white,
                    20
                )

                if (market.futuresDataError.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))

                    Text(
                        "Futures Data: ${market.futuresDataError}",
                        color = Color(0xFFFFB86B),
                        fontSize = 11.sp
                    )
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        Text(
            "CONNECTION STATUS",
            color = white,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(8.dp))

        StatusRow(
            "Binance Spot",
            market.spotConnected,
            green,
            grey,
            white
        )

        StatusRow(
            "Binance Futures",
            market.futuresConnected,
            green,
            grey,
            white
        )

        Spacer(Modifier.height(20.dp))

        Text(
            "MARKET CANDLES",
            color = white,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            "Select timeframe to view live candle",
            color = grey,
            fontSize = 12.sp
        )

        Spacer(Modifier.height(8.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {

            listOf("1m", "5m", "15m", "1h").forEach { tf ->

                FilterChip(
                    selected = selectedTimeframe == tf,
                    onClick = {
                        selectedTimeframe = tf
                    },
                    label = {
                        Text(tf)
                    }
                )
            }
        }

        CandleCard(
            candle,
            selectedTimeframe,
            card,
            white,
            grey,
            green
        )

        Spacer(Modifier.height(20.dp))

        Text(
            "AI INTELLIGENCE ENGINES",
            color = white,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            "Tap an engine to see its status",
            color = grey,
            fontSize = 12.sp
        )

        Spacer(Modifier.height(8.dp))

        engines.forEach { (name, detail) ->

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clickable {
                        selectedEngine = name
                    },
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

                    Text(
                        name,
                        color = white,
                        modifier = Modifier.weight(1f)
                    )

                    Text(
                        "In Development",
                        color = grey,
                        fontSize = 11.sp
                    )
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        Text(
            "READ-ONLY ADVISORY • NO AUTO TRADING",
            color = green,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            "Market data only. No orders are placed.",
            color = grey,
            fontSize = 11.sp
        )
    }

    val engineDetail = engines.firstOrNull {
        it.first == selectedEngine
    }?.second

    if (selectedEngine != null && engineDetail != null) {

        AlertDialog(
            onDismissRequest = {
                selectedEngine = null
            },

            title = {
                Text(selectedEngine!!)
            },

            text = {
                Text(engineDetail)
            },

            confirmButton = {
                TextButton(
                    onClick = {
                        selectedEngine = null
                    }
                ) {
                    Text("Close")
                }
            },

            containerColor = card,
            titleContentColor = white,
            textContentColor = grey
        )
    }
}

@Composable
private fun PriceLine(
    label: String,
    price: Double,
    color: Color,
    size: Int
) {

    Text(
        label,
        color = Color(0xFF9BA8B8)
    )

    Text(
        if (price > 0.0)
            "$" + String.format(
                Locale.US,
                "%,.2f",
                price
            )
        else
            "Waiting for data...",

        color = color,
        fontSize = size.sp,
        fontWeight = if (size >= 26)
            FontWeight.Bold
        else
            FontWeight.Normal
    )
}

@Composable
private fun CandleCard(
    candle: KlineSnapshot?,
    timeframe: String,
    card: Color,
    white: Color,
    grey: Color,
    green: Color
) {

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),

        colors = CardDefaults.cardColors(
            containerColor = card
        )
    ) {

        Column(
            Modifier.padding(14.dp)
        ) {

            Text(
                "BTCUSDT • $timeframe",
                color = white,
                fontWeight = FontWeight.Bold
            )

            if (candle == null) {

                Text(
                    "Waiting for candle data...",
                    color = grey,
                    modifier = Modifier.padding(top = 8.dp)
                )

            } else {

                Spacer(Modifier.height(8.dp))

                Text(
                    "Open  ${formatPrice(candle.open)}",
                    color = grey
                )

                Text(
                    "High  ${formatPrice(candle.high)}",
                    color = green
                )

                Text(
                    "Low   ${formatPrice(candle.low)}",
                    color = Color(0xFFFF7373)
                )

                Text(
                    "Close ${formatPrice(candle.close)}",
                    color = white
                )

                Text(
                    "Volume ${
                        String.format(
                            Locale.US,
                            "%.4f",
                            candle.volume
                        )
                    } BTC",
                    color = grey
                )

                Text(
                    if (candle.isClosed)
                        "Candle closed"
                    else
                        "Candle updating",

                    color = green,
                    fontSize = 11.sp
                )
            }
        }
    }
}

private fun formatPrice(value: Double): String {

    return "$" + String.format(
        Locale.US,
        "%,.2f",
        value
    )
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

            Text(
                title,
                color = white
            )

            Spacer(Modifier.weight(1f))

            Text(
                if (connected)
                    "Connected"
                else
                    "Disconnected",

                color = if (connected)
                    green
                else
                    grey,

                fontSize = 12.sp
            )
        }
    }
}
