
package com.smarttradeai.nextgen.data

import android.content.Context
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

data class SpotAsset(
    val asset: String,
    val free: Double,
    val locked: Double
)

data class FuturesPosition(
    val symbol: String,
    val amount: Double,
    val entryPrice: Double,
    val markPrice: Double,
    val unrealizedPnl: Double,
    val leverage: String
)

data class BinanceAccountSnapshot(
    val spotAssets: List<SpotAsset>,
    val futuresWalletBalance: Double,
    val futuresAvailableBalance: Double,
    val positions: List<FuturesPosition>,
    val fetchedAt: Long
)

class BinanceAccountRepository {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    suspend fun loadAccount(
        context: Context
    ): Result<BinanceAccountSnapshot> =
        withContext(Dispatchers.IO) {

            try {
                val credentials = SecureApiStorage.get(context)
                    ?: throw Exception(
                        "Binance API credentials not saved."
                    )

                val spotJson = signedGet(
                    "https://api.binance.com/api/v3/account",
                    credentials.apiKey,
                    credentials.apiSecret
                )

                val futuresJson = signedGet(
                    "https://fapi.binance.com/fapi/v2/account",
                    credentials.apiKey,
                    credentials.apiSecret
                )

                val spotAssets = mutableListOf<SpotAsset>()

                val balances = spotJson
                    .getAsJsonArray("balances")

                balances.forEach { item ->
                    val balance = item.asJsonObject

                    val asset = balance
                        .get("asset")?.asString ?: ""

                    val free = balance
                        .get("free")?.asDouble ?: 0.0

                    val locked = balance
                        .get("locked")?.asDouble ?: 0.0

                    if (free != 0.0 || locked != 0.0) {
                        spotAssets.add(
                            SpotAsset(
                                asset = asset,
                                free = free,
                                locked = locked
                            )
                        )
                    }
                }

                val futuresPositions =
                    mutableListOf<FuturesPosition>()

                val positions = futuresJson
                    .getAsJsonArray("positions")

                positions.forEach { item ->
                    val position = item.asJsonObject

                    val amount = position
                        .get("positionAmt")?.asDouble ?: 0.0

                    if (amount != 0.0) {
                        futuresPositions.add(
                            FuturesPosition(
                                symbol = position
                                    .get("symbol")?.asString ?: "",

                                amount = amount,

                                entryPrice = position
                                    .get("entryPrice")?.asDouble ?: 0.0,

                                markPrice = position
                                    .get("markPrice")?.asDouble ?: 0.0,

                                unrealizedPnl = position
                                    .get("unrealizedProfit")
                                    ?.asDouble ?: 0.0,

                                leverage = position
                                    .get("leverage")?.asString ?: ""
                            )
                        )
                    }
                }

                val snapshot = BinanceAccountSnapshot(
                    spotAssets = spotAssets,

                    futuresWalletBalance = futuresJson
                        .get("totalWalletBalance")?.asDouble ?: 0.0,

                    futuresAvailableBalance = futuresJson
                        .get("availableBalance")?.asDouble ?: 0.0,

                    positions = futuresPositions,

                    fetchedAt = System.currentTimeMillis()
                )

                Result.success(snapshot)

            } catch (e: Exception) {
                Result.failure(
                    Exception(
                        e.message ?: "Binance account connection failed."
                    )
                )
            }
        }

    private fun signedGet(
        endpoint: String,
        apiKey: String,
        apiSecret: String
    ): com.google.gson.JsonObject {

        val query = "recvWindow=5000&timestamp=" +
            System.currentTimeMillis()

        val signature = createSignature(
            query,
            apiSecret
        )

        val url = "$endpoint?$query&signature=$signature"

        val request = Request.Builder()
            .url(url)
            .header("X-MBX-APIKEY", apiKey)
            .get()
            .build()

        client.newCall(request).execute().use { response ->

            val body = response.body?.string()
                ?: throw Exception("Empty Binance response.")

            if (!response.isSuccessful) {
                val message = try {
                    val error = JsonParser
                        .parseString(body)
                        .asJsonObject

                    error.get("msg")?.asString
                        ?: "Binance API error: ${response.code}"

                } catch (_: Exception) {
                    "Binance API error: ${response.code}"
                }

                throw Exception(message)
            }

            return JsonParser
                .parseString(body)
                .asJsonObject
        }
    }

    private fun createSignature(
        query: String,
        secret: String
    ): String {

        val mac = Mac.getInstance("HmacSHA256")

        val key = SecretKeySpec(
            secret.toByteArray(Charsets.UTF_8),
            "HmacSHA256"
        )

        mac.init(key)

        val hash = mac.doFinal(
            query.toByteArray(Charsets.UTF_8)
        )

        return hash.joinToString("") {
            "%02x".format(it)
        }
    }
}
