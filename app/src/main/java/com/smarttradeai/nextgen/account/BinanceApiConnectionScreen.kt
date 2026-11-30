package com.smarttradeai.nextgen.account

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.smarttradeai.nextgen.data.BinanceAccountRepository
import com.smarttradeai.nextgen.data.BinanceAccountSnapshot
import com.smarttradeai.nextgen.data.SecureApiStorage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BinanceApiConnectionScreen() {

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repository = remember { BinanceAccountRepository() }

    var apiKey by remember { mutableStateOf("") }
    var apiSecret by remember { mutableStateOf("") }

    var loading by remember { mutableStateOf(false) }
    var connected by remember { mutableStateOf(false) }

    var errorMessage by remember { mutableStateOf("") }

    var snapshot by remember {
        mutableStateOf<BinanceAccountSnapshot?>(null)
    }

    suspend fun refreshAccount() {

        if (loading) return

        if (SecureApiStorage.get(context) == null) {
            connected = false
            return
        }

        loading = true
        errorMessage = ""

        val result = repository.loadAccount(context)

        result.onSuccess {
            snapshot = it
            connected = true
        }

        result.onFailure {
            connected = false
            errorMessage = it.message
                ?: "Binance account refresh failed."
        }

        loading = false
    }

    // Automatically load and refresh account every 15 seconds.
    LaunchedEffect(Unit) {
        while (true) {
            refreshAccount()
            delay(15_000)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        Text(
            "Binance Account Connection",
            style = MaterialTheme.typography.headlineSmall
        )

        Text(
            "Read-only account access. SmartTradeAI कोई ट्रेड या ऑर्डर नहीं लगाएगा।"
        )

        Card(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    "API Security",
                    style = MaterialTheme.typography.titleMedium
                )

                Text("Reading: ON")
                Text("Spot Trading: OFF")
                Text("Futures Trading: OFF")
                Text("Withdrawals: OFF")
                Text("Transfers: OFF")

                Text(
                    "API Key और Secret किसी के साथ शेयर न करें। GitHub पर कभी न डालें।",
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

                if (apiKey.isBlank() || apiSecret.isBlank()) {
                    errorMessage =
                        "API Key और API Secret दोनों डालना जरूरी है।"
                } else {

                    val saved = SecureApiStorage.save(
                        context,
                        apiKey.trim(),
                        apiSecret.trim()
                    )

                    if (!saved) {
                        errorMessage =
                            "API credentials सुरक्षित रूप से save नहीं हुए।"
                    } else {
                        apiKey = ""
                        apiSecret = ""

                        scope.launch {
                            refreshAccount()
                        }
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !loading
        ) {
            Text("Connect & Test Binance")
        }

        OutlinedButton(
            onClick = {
                scope.launch {
                    refreshAccount()
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !loading && SecureApiStorage.get(context) != null
        ) {
            Text(
                if (loading) "Refreshing Account..."
                else "Refresh Account Now"
            )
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

        if (loading) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (connected) {
            Text(
                "Binance Account Verified",
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.titleMedium
            )

            Text(
                "Automatic refresh: Every 15 seconds",
                style = MaterialTheme.typography.bodySmall
            )
        }

        if (errorMessage.isNotBlank()) {
            Text(
                errorMessage,
                color = MaterialTheme.colorScheme.error
            )
        }

        snapshot?.let { account ->

            HorizontalDivider()

            Text(
                "SPOT ACCOUNT",
                style = MaterialTheme.typography.titleLarge
            )

            if (account.spotAssets.isEmpty()) {
                Text("कोई Spot Asset उपलब्ध नहीं है।")
            } else {
                account.spotAssets.forEach { asset ->

                    Card(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Text(
                                asset.asset,
                                style = MaterialTheme.typography.titleMedium
                            )

                            Text(
                                "Free: ${
                                    String.format(
                                        Locale.US,
                                        "%.6f",
                                        asset.free
                                    )
                                }"
                            )

                            Text(
                                "Locked: ${
                                    String.format(
                                        Locale.US,
                                        "%.6f",
                                        asset.locked
                                    )
                                }"
                            )
                        }
                    }
                }
            }

            HorizontalDivider()

            Text(
                "FUTURES ACCOUNT",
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
                "OPEN FUTURES POSITIONS",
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
                            verticalArrangement =
                                Arrangement.spacedBy(5.dp)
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
                                color =
                                    if (position.unrealizedPnl >= 0)
                                        MaterialTheme.colorScheme.primary
                                    else
                                        MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            Text(
                "Last Updated: ${
                    SimpleDateFormat(
                        "dd-MM-yyyy HH:mm:ss",
                        Locale.getDefault()
                    ).format(Date(account.fetchedAt))
                }",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

