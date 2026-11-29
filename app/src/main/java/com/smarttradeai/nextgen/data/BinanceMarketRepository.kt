
package com.smarttradeai.nextgen.data

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.util.concurrent.TimeUnit

class BinanceMarketRepository {

    private val client = OkHttpClient.Builder()
        .pingInterval(20, TimeUnit.SECONDS)
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val scope =
        CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var pollingJob: Job? = null

    private val _market =
        MutableStateFlow(MarketSnapshot())

    val market: StateFlow<MarketSnapshot> =
        _market.asStateFlow()

    private var spotSocket: WebSocket? = null
    private var futuresSocket: WebSocket? = null
    private var started = false

    fun start() {
        if (started) return

        started = true

        connectSpot()
        connectFutures()

        pollingJob = scope.launch {
            while (isActive) {
                refreshFuturesRest()
                delay(3000)
            }
        }
    }

    fun stop() {
        started = false

        pollingJob?.cancel()
        pollingJob = null

        spotSocket?.close(1000, "Stopped")
        futuresSocket?.close(1000, "Stopped")

        spotSocket = null
        futuresSocket = null

        _market.value = _market.value.copy(
            spotConnected = false,
            futuresConnected = false
        )
    }

    private fun connectSpot() {
        val url =
            "wss://stream.binance.com:9443/stream?streams=" +
            "btcusdt@trade/btcusdt@kline_1m/" +
            "btcusdt@kline_5m/btcusdt@kline_15m/" +
            "btcusdt@kline_1h"

        spotSocket = client.newWebSocket(
            Request.Builder().url(url).build(),
            createListener(true)
        )
    }

    private fun connectFutures() {
        val url =
            "wss://fstream.binance.com/stream?streams=" +
            "btcusdt@aggTrade/btcusdt@markPrice@1s/" +
            "btcusdt@kline_1m/btcusdt@kline_5m/" +
            "btcusdt@kline_15m/btcusdt@kline_1h/" +
            "btcusdt@forceOrder"

        futuresSocket = client.newWebSocket(
            Request.Builder().url(url).build(),
            createListener(false)
        )
    }

    private fun createListener(
        isSpot: Boolean
    ): WebSocketListener {

        return object : WebSocketListener() {

            override fun onOpen(
                webSocket: WebSocket,
                response: Response
            ) {
                _market.value = if (isSpot) {
                    _market.value.copy(
                        spotConnected = true
                    )
                } else {
                    _market.value.copy(
                        futuresConnected = true
                    )
                }
            }

            override fun onMessage(
                webSocket: WebSocket,
                text: String
            ) {
                try {
                    val root =
                        JsonParser.parseString(text).asJsonObject

                    val data =
                        root.getAsJsonObject("data") ?: root

                    val stream =
                        root.get("stream")?.asString ?: ""

                    processMessage(data, stream, isSpot)

                } catch (_: Exception) {
                    // Ignore malformed messages.
                }
            }

            override fun onFailure(
                webSocket: WebSocket,
                t: Throwable,
                response: Response?
            ) {
                _market.value = if (isSpot) {
                    _market.value.copy(
                        spotConnected = false
                    )
                } else {
                    _market.value.copy(
                        futuresConnected = false,
                        futuresDataError =
                            t.message ?: "Futures WebSocket error"
                    )
                }
            }

            override fun onClosed(
                webSocket: WebSocket,
                code: Int,
                reason: String
            ) {
                _market.value = if (isSpot) {
                    _market.value.copy(
                        spotConnected = false
                    )
                } else {
                    _market.value.copy(
                        futuresConnected = false
                    )
                }
            }
        }
    }

    private fun processMessage(
        data: JsonObject,
        stream: String,
        isSpot: Boolean
    ) {
        val eventType =
            data.get("e")?.asString ?: ""

        val eventTime =
            data.get("E")?.asLong
                ?: System.currentTimeMillis()

        when {

            isSpot && eventType == "trade" -> {
                val price =
                    data.get("p")?.asDouble ?: return

                _market.value = _market.value.copy(
                    spotPrice = price,
                    lastUpdateTime = eventTime
                )
            }

            !isSpot && eventType == "aggTrade" -> {
                val price =
                    data.get("p")?.asDouble ?: return

                _market.value = _market.value.copy(
                    futuresPrice = price,
                    lastUpdateTime = eventTime,
                    futuresDataError = ""
                )
            }

            !isSpot &&
                eventType == "markPriceUpdate" -> {

                val price =
                    data.get("p")?.asDouble ?: return

                _market.value = _market.value.copy(
                    markPrice = price,
                    lastUpdateTime = eventTime,
                    futuresDataError = ""
                )
            }

            eventType == "kline" -> {
                val candle =
                    data.getAsJsonObject("k") ?: return

                val interval =
                    candle.get("i")?.asString
                        ?: stream.substringAfter(
                            "@kline_", ""
                        )

                if (interval.isBlank()) return

                val snapshot = KlineSnapshot(
                    symbol = data.get("s")?.asString
                        ?: "BTCUSDT",

                    timeframe = interval,

                    openTime =
                        candle.get("t")?.asLong ?: 0L,

                    open =
                        candle.get("o")?.asDouble ?: 0.0,

                    high =
                        candle.get("h")?.asDouble ?: 0.0,

                    low =
                        candle.get("l")?.asDouble ?: 0.0,

                    close =
                        candle.get("c")?.asDouble ?: 0.0,

                    volume =
                        candle.get("v")?.asDouble ?: 0.0,

                    closeTime =
                        candle.get("T")?.asLong ?: 0L,

                    isClosed =
                        candle.get("x")?.asBoolean ?: false
                )

                _market.value = _market.value.copy(
                    candles = _market.value.candles +
                        (interval to snapshot)
                )
            }

            eventType == "forceOrder" -> {
                // Liquidation engine will be added separately.
            }
        }
    }

    private fun refreshFuturesRest() {

        try {
            val tickerRequest = Request.Builder()
                .url(
                    "https://fapi.binance.com/fapi/v1/ticker/price?symbol=BTCUSDT"
                )
                .get()
                .build()

            client.newCall(tickerRequest).execute().use { response ->

                val body = response.body?.string()

                if (response.isSuccessful &&
                    !body.isNullOrBlank()
                ) {
                    val ticker =
                        JsonParser.parseString(body).asJsonObject

                    val price =
                        ticker.get("price")?.asDouble ?: 0.0

                    if (price > 0.0) {
                        _market.value = _market.value.copy(
                            futuresPrice = price,
                            lastFuturesRestUpdate =
                                System.currentTimeMillis(),
                            futuresDataError = ""
                        )
                    }
                }
            }

            val markRequest = Request.Builder()
                .url(
                    "https://fapi.binance.com/fapi/v1/premiumIndex?symbol=BTCUSDT"
                )
                .get()
                .build()

            client.newCall(markRequest).execute().use { response ->

                val body = response.body?.string()

                if (response.isSuccessful &&
                    !body.isNullOrBlank()
                ) {
                    val premium =
                        JsonParser.parseString(body).asJsonObject

                    val mark =
                        premium.get("markPrice")?.asDouble ?: 0.0

                    if (mark > 0.0) {
                        _market.value = _market.value.copy(
                            markPrice = mark,
                            lastFuturesRestUpdate =
                                System.currentTimeMillis(),
                            futuresDataError = ""
                        )
                    }
                }
            }

        } catch (e: Exception) {

            _market.value = _market.value.copy(
                futuresDataError =
                    e.message ?: "REST data unavailable"
            )
        }
    }
}
