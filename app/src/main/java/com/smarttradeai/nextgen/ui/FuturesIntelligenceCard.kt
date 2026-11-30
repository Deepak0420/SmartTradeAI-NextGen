
package com.smarttradeai.nextgen.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smarttradeai.nextgen.data.MarketIntelligenceRepository
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun FuturesIntelligenceCard() {

    val repository = remember {
        MarketIntelligenceRepository()
    }

    val data by repository.snapshot.collectAsState()

    DisposableEffect(repository) {
        repository.start()

        onDispose {
            repository.stop()
        }
    }

    val cardColor = Color(0xFF1C2635)
    val white = Color.White
    val grey = Color(0xFF9BA8B8)
    val green = Color(0xFF00D395)
    val red = Color(0xFFFF7373)

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = cardColor
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {

            Row(
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "FUTURES INTELLIGENCE",
                    color = white,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )

                Text(
                    if (data.connected) "LIVE" else "OFFLINE",
                    color = if (data.connected) green else red,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                "BTCUSDT • Binance USDⓈ-M Futures",
                color = grey,
                fontSize = 11.sp
            )

            Spacer(Modifier.height(2.dp))

            IntelligenceValue(
                "OPEN INTEREST",
                if (data.openInterest > 0.0) {
                    String.format(
                        Locale.US,
                        "%,.3f contracts",
                        data.openInterest
                    )
                } else {
                    "Waiting for data..."
                },
                white
            )

            val changeColor = when {
                data.openInterestChangePercent > 0.0 -> green
                data.openInterestChangePercent < 0.0 -> red
                else -> grey
            }

            IntelligenceValue(
                "CHANGE SINCE LAST POLL",
                String.format(
                    Locale.US,
                    "%+.4f%%",
                    data.openInterestChangePercent
                ),
                changeColor
            )

            IntelligenceValue(
                "FUNDING RATE",
                String.format(
                    Locale.US,
                    "%.4f%%",
                    data.fundingRate * 100.0
                ),
                if (data.fundingRate >= 0.0) green else red
            )

            IntelligenceValue(
                "MARK PRICE",
                if (data.markPrice > 0.0) {
                    "$" + String.format(
                        Locale.US,
                        "%,.2f",
                        data.markPrice
                    )
                } else {
                    "Waiting for data..."
                },
                white
            )

            val fundingTime = if (data.nextFundingTime > 0L) {
                SimpleDateFormat(
                    "dd MMM, hh:mm a",
                    Locale.getDefault()
                ).format(Date(data.nextFundingTime))
            } else {
                "Not available"
            }

            IntelligenceValue(
                "NEXT FUNDING TIME",
                fundingTime,
                white
            )

            if (data.error.isNotBlank()) {
                Text(
                    "Data error: ${data.error}",
                    color = Color(0xFFFFB86B),
                    fontSize = 11.sp
                )
            }

            if (data.updatedAt > 0L) {
                Text(
                    "Last update: " +
                        SimpleDateFormat(
                            "hh:mm:ss a",
                            Locale.getDefault()
                        ).format(Date(data.updatedAt)),
                    color = grey,
                    fontSize = 10.sp
                )
            }

            Text(
                "OI change is measured against the previous 30-second poll. " +
                    "It is not a long-term trend or a trade signal.",
                color = grey,
                fontSize = 10.sp
            )
        }
    }
}

@Composable
private fun IntelligenceValue(
    label: String,
    value: String,
    valueColor: Color
) {
    Column {
        Text(
            label,
            color = Color(0xFF9BA8B8),
            fontSize = 10.sp
        )

        Text(
            value,
            color = valueColor,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
