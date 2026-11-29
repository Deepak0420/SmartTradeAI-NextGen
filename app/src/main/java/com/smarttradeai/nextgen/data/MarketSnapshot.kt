
package com.smarttradeai.nextgen.data

data class MarketSnapshot(
    val symbol: String = "BTCUSDT",
    val spotPrice: Double = 0.0,
    val futuresPrice: Double = 0.0,
    val markPrice: Double = 0.0,
    val lastUpdateTime: Long = 0L,
    val spotConnected: Boolean = false,
    val futuresConnected: Boolean = false,
    val candles: Map<String, KlineSnapshot> = emptyMap(),
    val lastFuturesRestUpdate: Long = 0L,
    val futuresDataError: String = ""
)

data class KlineSnapshot(
    val symbol: String,
    val timeframe: String,
    val openTime: Long,
    val open: Double,
    val high: Double,
    val low: Double,
    val close: Double,
    val volume: Double,
    val closeTime: Long,
    val isClosed: Boolean
)

data class TradeSnapshot(
    val symbol: String,
    val price: Double,
    val quantity: Double,
    val tradeTime: Long,
    val isBuyerMaker: Boolean
)

data class LiquidationSnapshot(
    val symbol: String,
    val side: String,
    val price: Double,
    val quantity: Double,
    val eventTime: Long
)
