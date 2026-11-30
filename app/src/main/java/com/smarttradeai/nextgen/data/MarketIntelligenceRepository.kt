package com.smarttradeai.nextgen.data

import com.google.gson.JsonParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

data class FuturesIntelligenceSnapshot(
    val symbol: String = "BTCUSDT",
    val openInterest: Double = 0.0,
    val previousOpenInterest: Double = 0.0,
    val openInterestChangePercent: Double = 0.0,
    val fundingRate: Double = 0.0,
    val markPrice: Double = 0.0,
    val nextFundingTime: Long = 0L,
    val updatedAt: Long = 0L,
    val connected: Boolean = false,
    val error: String = ""
)

class MarketIntelligenceRepository {

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val scope =
        CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _snapshot =
        MutableStateFlow(FuturesIntelligenceSnapshot())

    val snapshot: StateFlow<FuturesIntelligenceSnapshot> =
        _snapshot.asStateFlow()

    private var pollingJob: Job? = null

    @Volatile
    private var started = false

    fun start() {
        if (started) return

        started = true

        pollingJob = scope.launch {
            while (isActive && started) {
                refresh()
                delay(30_000)
            }
        }
    }

    fun stop() {
        started = false
        pollingJob?.cancel()
        pollingJob = null

        _snapshot.value = _snapshot.value.copy(
            connected = false
        )
    }

    private fun refresh() {

        try {
            val openInterestJson = getJson(
                "https://fapi.binance.com/fapi/v1/openInterest?symbol=BTCUSDT"
            )

            val premiumJson = getJson(
                "https://fapi.binance.com/fapi/v1/premiumIndex?symbol=BTCUSDT"
            )

            val currentOI =
                openInterestJson.get("openInterest")
                    ?.asDouble ?: 0.0

            val fundingRate =
                premiumJson.get("lastFundingRate")
                    ?.asDouble ?: 0.0

            val markPrice =
                premiumJson.get("markPrice")
                    ?.asDouble ?: 0.0

            val nextFundingTime =
                premiumJson.get("nextFundingTime")
                    ?.asLong ?: 0L

            if (currentOI <= 0.0 || markPrice <= 0.0) {
                throw Exception("Invalid Futures intelligence data.")
            }

            val old = _snapshot.value

            val previousOI =
                if (old.openInterest > 0.0) {
                    old.openInterest
                } else {
                    currentOI
                }

            val changePercent =
                if (previousOI > 0.0) {
                    ((currentOI - previousOI) / previousOI) * 100.0
                } else {
                    0.0
                }

            _snapshot.value = FuturesIntelligenceSnapshot(
                symbol = "BTCUSDT",
                openInterest = currentOI,
                previousOpenInterest = previousOI,
                openInterestChangePercent = changePercent,
                fundingRate = fundingRate,
                markPrice = markPrice,
                nextFundingTime = nextFundingTime,
                updatedAt = System.currentTimeMillis(),
                connected = true,
                error = ""
            )

        } catch (e: Exception) {

            _snapshot.value = _snapshot.value.copy(
                connected = false,
                error = e.message
                    ?: "Futures intelligence data unavailable."
            )
        }
    }

    private fun getJson(url: String) =
        run {
            val request = Request.Builder()
                .url(url)
                .get()
                .build()

            client.newCall(request).execute().use { response ->

                val body = response.body?.string()
                    ?: throw Exception("Empty Binance response.")

                if (!response.isSuccessful) {
                    throw Exception(
                        "Binance API error: HTTP ${response.code}"
                    )
                }

                JsonParser.parseString(body).asJsonObject
            }
        }
}

