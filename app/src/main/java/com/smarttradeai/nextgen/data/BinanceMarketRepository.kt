package com.smarttradeai.nextgen.data

import com.google.gson.JsonObject
import com.google.gson.JsonParser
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
        .build()

    private val _market =
        MutableStateFlow(MarketSnapshot())

    val market: StateFlow<MarketSnapshot> =
        _market.asStateFlow()

    private var spotSocket: WebSocket? = null
    private var futuresSocket: WebSocket? = null

    fun start() {
        connectSpot()
        connectFutures()
    }

    fun stop() {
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
            createListener(isSpot = true)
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
            createListener(isSpot = false)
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

                    val data = root.getAsJsonObject("data")
                        ?: root

                    val stream = root.get("stream")
                        ?.asString ?: ""

                    processMessage(data, stream, isSpot)

                } catch (_: Exception) {
                    // Ignore malformed market messages.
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
                        futuresConnected = false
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
        val eventType = data.get("e")
            ?.asString ?: ""

        val eventTime = data.get("E")
            ?.asLong ?: System.currentTimeMillis()

        when {
            isSpot && eventType == "trade" -> {
                val price = data.get("p")?.asDouble ?: return

                _market.value = _market.value.copy(
                    spotPrice = price,
                    lastUpdateTime = eventTime
                )
            }

            !isSpot && eventType == "aggTrade" -> {
                val price = data.get("p")?.asDouble ?: return

                _market.value = _market.value.copy(
                    futuresPrice = price,
                    lastUpdateTime = eventTime
                )
            }

            !isSpot && eventType == "markPriceUpdate" -> {
                val price = data.get("p")?.asDouble ?: return

                _market.value = _market.value.copy(
                    markPrice = price,
                    lastUpdateTime = eventTime
                )
            }

            eventType == "kline" -> {
                // Kline streams are connected.
                // Candle processing will be added next.
            }

            eventType == "forceOrder" -> {
                // Liquidation event stream is connected.
                // Detection engine will be added later.
            }
        }
    }
}

