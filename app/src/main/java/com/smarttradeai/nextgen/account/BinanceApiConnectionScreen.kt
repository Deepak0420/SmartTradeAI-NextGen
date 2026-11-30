
package com.smarttradeai.nextgen.account

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import com.smarttradeai.nextgen.data.BinanceAccountRepository
import com.smarttradeai.nextgen.data.BinanceAccountSnapshot
import com.smarttradeai.nextgen.data.SecureApiStorage
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun BinanceApiConnectionScreen() {

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repository = remember { BinanceAccountRepository() }

    var apiKey by remember { mutableStateOf("") }
    var apiSecret by remember { mutableStateOf("") }

    var loading by remember { mutableStateOf(false) }
    var connected by remember {
        mutableStateOf(SecureApiStorage.get(context) != null)
    }

    var errorMessage by remember { mutableStateOf("") }
    var snapshot by remember {
        mutableStateOf<BinanceAccountSnapshot?>(null)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        Text(
            text = "Binance Account Connection",
            style = MaterialTheme.typography.headlineSmall
        )

        Text(
            text = "Read-only connection. SmartTradeAI आपके अकाउंट को केवल देखेगा और विश्लेषण करेगा।",
            style = MaterialTheme.typography.bodyMedium
        )

        Card(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Security Settings")

                Text("Reading permission: ON")
                Text("Spot Trading: OFF")
                Text("Futures Trading: OFF")
                Text("Withdrawals: OFF")
                Text("Transfers: OFF")

                Text(
                    text = "API Key और Secret किसी के साथ शेयर न करें। इन्हें GitHub पर कभी अपलोड न करें।",
                    color = MaterialTheme.colorScheme.error
                )
            }
        }

        OutlinedTextField(
            value = apiKey,
            onValueChange = { apiKey = it },
            label = { Text("Binance API Key") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        OutlinedTextField(
            value = apiSecret,
            onValueChange = { apiSecret = it },
            label = { Text("Binance API Secret") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            visualTransformation = PasswordVisualTransformation()
        )

        Button(
            onClick = {
                errorMessage = ""

                if (apiKey.isNotBlank() && apiSecret.isNotBlank()) {
                    val saved = SecureApiStorage.save(
                        context,
                        apiKey.trim(),
                        apiSecret.trim()
                    )

                    if (!saved) {
                        errorMessage = "API credentials सुरक्षित रूप से save नहीं हो पाए।"
                    }
                } else if (SecureApiStorage.get(context) == null) {
                    errorMessage = "API Key और API Secret डालना जरूरी है।"
                }

                if (errorMessage.isEmpty()) {
                    scope.launch {
                        loading = true

                        val result = repository.loadAccount(context)

                        result.onSuccess {
                            snapshot = it
                            connected = true
                            apiKey = ""
                            apiSecret = ""
                        }

                        result.onFailure {
                            connected = false
                            errorMessage = it.message
                                ?: "Binance connection failed."
                        }

                        loading = false
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !loading
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp
                )
            } else {
                Text("Connect & Test Binance")
            }
        }

        OutlinedButton(
            onClick = {
                SecureApiStorage.clear(context)
                apiKey = ""
                apiSecret = ""
                snapshot = null
                connected = false
                errorMessage = ""
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Disconnect & Clear API")
        }

        if (connected) {
            Text(
                text = "Binance API Connected",
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.titleMedium
            )
        }

        if (errorMessage.isNotBlank()) {
            Text(
                text = errorMessage,
                color = MaterialTheme.colorScheme.error
            )
        }

        snapshot?.let { account ->

            HorizontalDivider()

            Text(
                text = "Spot Account",
                style = MaterialTheme.typography.titleLarge
            )

            if (account.spotAssets.isEmpty()) {
                Text("कोई उपलब्ध Spot Asset नहीं मिला।")
            } else {
                account.spotAssets.forEach { asset ->
                    Text(
                        "${asset.asset}: Free ${
                            String.format(Locale.US, "%.6f", asset.free)
                        } | Locked ${
                            String.format(Locale.US, "%.6f", asset.locked)
                        }"
                    )
                }
            }

            HorizontalDivider()

            Text(
                text = "Futures Account",
                style = MaterialTheme.typography.titleLarge
            )

            Text(
                "Wallet Balance: ${
                    String.format(
                        Locale.US,
                        "%.4f",
                        account.futuresWalletBalance
                    )
                } USDT"
            )

            Text(
                "Available Balance: ${
                    String.format(
                        Locale.US,
                        "%.4f",
                        account.futuresAvailableBalance
                    )
                } USDT"
            )

            HorizontalDivider()

            Text(
                text = "Open Futures Positions",
                style = MaterialTheme.typography.titleLarge
            )

            if (account.positions.isEmpty()) {
                Text("अभी कोई Open Futures Position नहीं है।")
            } else {
                account.positions.forEach { position ->

                    Card(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                position.symbol,
                                style = MaterialTheme.typography.titleMedium
                            )

                            Text("Position Amount: ${position.amount}")
                            Text("Entry Price: ${position.entryPrice}")
                            Text("Mark Price: ${position.markPrice}")
                            Text("Leverage: ${position.leverage}x")

                            Text(
                                "Unrealized P/L: ${
                                    String.format(
                                        Locale.US,
                                        "%.4f",
                                        position.unrealizedPnl
                                    )
                                } USDT",
                                color = if (position.unrealizedPnl >= 0)
                                    MaterialTheme.colorScheme.primary
                                else
                                    MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            Text(
                text = "Last Updated: ${
                    java.text.SimpleDateFormat(
                        "dd-MM-yyyy HH:mm:ss",
                        Locale.getDefault()
                    ).format(account.fetchedAt)
                }",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
