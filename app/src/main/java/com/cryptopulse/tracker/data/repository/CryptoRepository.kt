package com.cryptopulse.tracker.data.repository

import com.cryptopulse.tracker.data.model.CapitalFlowMetrics
import com.cryptopulse.tracker.data.model.CoinDashboardState
import com.cryptopulse.tracker.data.model.ExchangeTicker
import com.cryptopulse.tracker.data.model.LiquidationEvent
import com.cryptopulse.tracker.data.model.LiquidationSummary
import com.cryptopulse.tracker.data.model.LongShortMetrics
import com.cryptopulse.tracker.data.remote.ExchangeApiClient
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import java.time.Instant

class CryptoRepository {
    private val okx = ExchangeApiClient.okxApi
    private val coinbase = ExchangeApiClient.coinbaseApi
    private val gate = ExchangeApiClient.gateApi

    suspend fun fetchCoinDashboard(symbolRaw: String, period: String): CoinDashboardState =
        coroutineScope {
            val symbol = symbolRaw.trim().uppercase().ifEmpty { "BTC" }
            val okxSpotId = "$symbol-USDT"
            val okxSwapId = "$symbol-USDT-SWAP"
            val cbProductId = "$symbol-USD"
            val gatePair = "${symbol}_USDT"
            val okxPeriod = when (period) {
                "5m" -> "5m"
                "1H" -> "1H"
                "1D" -> "1D"
                else -> "1H"
            }
            val gateInterval = when (period) {
                "5m" -> "5m"
                "1H" -> "1h"
                "1D" -> "1d"
                else -> "1h"
            }

            val warnings = mutableListOf<String>()

            val okxTickerDef = async {
                runCatching {
                    val resp = okx.getTicker(okxSpotId)
                    val t = resp.data.firstOrNull() ?: error("Empty OKX ticker")
                    val last = t.last.toDoubleOrNull() ?: 0.0
                    val open = t.open24h.toDoubleOrNull() ?: last
                    val pct = if (open > 0) ((last - open) / open) * 100.0 else 0.0
                    ExchangeTicker(
                        exchange = "OKX",
                        pair = okxSpotId,
                        lastPrice = last,
                        bidPrice = t.bidPx.toDoubleOrNull() ?: 0.0,
                        askPrice = t.askPx.toDoubleOrNull() ?: 0.0,
                        change24hPercent = pct,
                        high24h = t.high24h.toDoubleOrNull(),
                        low24h = t.low24h.toDoubleOrNull(),
                        volume24hQuote = t.volCcy24h.toDoubleOrNull(),
                        timestampMs = t.ts.toLongOrNull() ?: System.currentTimeMillis()
                    )
                }.getOrElse { e ->
                    warnings.add("OKX行情: ${e.message}")
                    ExchangeTicker("OKX", okxSpotId, 0.0, 0.0, 0.0, null, null, null, null, 0L, e.message)
                }
            }

            val cbTickerDef = async {
                runCatching {
                    val t = coinbase.getProductTicker(cbProductId)
                    val last = t.price.toDoubleOrNull() ?: 0.0
                    val ts = runCatching { Instant.parse(t.time).toEpochMilli() }
                        .getOrDefault(System.currentTimeMillis())
                    ExchangeTicker(
                        exchange = "Coinbase",
                        pair = cbProductId,
                        lastPrice = last,
                        bidPrice = t.bid.toDoubleOrNull() ?: 0.0,
                        askPrice = t.ask.toDoubleOrNull() ?: 0.0,
                        change24hPercent = null,
                        high24h = null,
                        low24h = null,
                        volume24hQuote = (t.volume.toDoubleOrNull() ?: 0.0) * last,
                        timestampMs = ts
                    )
                }.getOrElse { e ->
                    warnings.add("Coinbase行情: ${e.message}")
                    ExchangeTicker("Coinbase", cbProductId, 0.0, 0.0, 0.0, null, null, null, null, 0L, e.message)
                }
            }

            val gateTickerDef = async {
                runCatching {
                    val list = gate.getSpotTickers(gatePair)
                    val t = list.firstOrNull() ?: error("Empty Gate ticker")
                    ExchangeTicker(
                        exchange = "Gate.io",
                        pair = gatePair,
                        lastPrice = t.last.toDoubleOrNull() ?: 0.0,
                        bidPrice = t.highestBid.toDoubleOrNull() ?: 0.0,
                        askPrice = t.lowestAsk.toDoubleOrNull() ?: 0.0,
                        change24hPercent = t.changePercentage.toDoubleOrNull(),
                        high24h = t.high24h.toDoubleOrNull(),
                        low24h = t.low24h.toDoubleOrNull(),
                        volume24hQuote = t.quoteVolume.toDoubleOrNull(),
                        timestampMs = System.currentTimeMillis()
                    )
                }.getOrElse { e ->
                    warnings.add("Gate行情: ${e.message}")
                    ExchangeTicker("Gate.io", gatePair, 0.0, 0.0, 0.0, null, null, null, null, 0L, e.message)
                }
            }

            val okxLiqDef = async {
                runCatching { okx.getLiquidationOrders(uly = okxSpotId).data }.getOrDefault(emptyList())
            }
            val gateLiqDef = async {
                runCatching { gate.getLiquidationOrders(contract = gatePair) }.getOrDefault(emptyList())
            }
            val gateStatsDef = async {
                runCatching { gate.getContractStats(contract = gatePair, interval = gateInterval, limit = 24) }
                    .getOrDefault(emptyList())
            }
            val okxAllLsrDef = async {
                runCatching { okx.getLongShortAccountRatio(instId = okxSwapId, period = okxPeriod).data }
                    .getOrDefault(emptyList())
            }
            val okxTopLsrDef = async {
                runCatching { okx.getTopTraderAccountRatio(instId = okxSwapId, period = okxPeriod).data }
                    .getOrDefault(emptyList())
            }
            val okxSpotTakerDef = async {
                runCatching { okx.getTakerVolume(ccy = symbol, instType = "SPOT", period = okxPeriod).data }
                    .getOrDefault(emptyList())
            }
            val okxContractTakerDef = async {
                runCatching { okx.getTakerVolume(ccy = symbol, instType = "CONTRACTS", period = okxPeriod).data }
                    .getOrDefault(emptyList())
            }

            val tickers = listOf(okxTickerDef.await(), cbTickerDef.await(), gateTickerDef.await())
            val refPrice = tickers.firstOrNull { it.lastPrice > 0 }?.lastPrice ?: 0.0

            val gateStats = gateStatsDef.await()
            val latestGateStat = gateStats.lastOrNull()

            // Parse liquidation events
            val liqEvents = mutableListOf<LiquidationEvent>()
            okxLiqDef.await().forEach { wrapper ->
                wrapper.details.forEach { d ->
                    val px = d.bkPx.toDoubleOrNull() ?: 0.0
                    val sz = d.sz.toDoubleOrNull() ?: 0.0
                    val sideLabel = if (d.posSide.equals("long", true) || d.side.equals("sell", true)) {
                        "LONG_LIQ"
                    } else {
                        "SHORT_LIQ"
                    }
                    liqEvents.add(
                        LiquidationEvent(
                            exchange = "OKX",
                            symbol = wrapper.instId.ifEmpty { okxSwapId },
                            side = sideLabel,
                            liqPrice = px,
                            quantity = sz,
                            usdValue = sz * px,
                            timestampMs = d.ts.toLongOrNull() ?: System.currentTimeMillis()
                        )
                    )
                }
            }

            gateLiqDef.await().forEach { g ->
                val px = g.fillPrice.toDoubleOrNull() ?: refPrice
                val qty = kotlin.math.abs(g.size)
                val sideLabel = if (g.size < 0) "LONG_LIQ" else "SHORT_LIQ"
                liqEvents.add(
                    LiquidationEvent(
                        exchange = "Gate.io",
                        symbol = g.contract,
                        side = sideLabel,
                        liqPrice = px,
                        quantity = qty,
                        usdValue = qty * px * 0.0001, // Gate BTC contract multiplier fallback
                        timestampMs = g.time * 1000L
                    )
                )
            }

            val sortedLiqs = liqEvents.sortedByDescending { it.timestampMs }.take(30)
            val longLiq24h = gateStats.sumOf { it.longLiqUsd }
                .takeIf { it > 0 }
                ?: sortedLiqs.filter { it.side == "LONG_LIQ" }.sumOf { it.usdValue }
            val shortLiq24h = gateStats.sumOf { it.shortLiqUsd }
                .takeIf { it > 0 }
                ?: sortedLiqs.filter { it.side == "SHORT_LIQ" }.sumOf { it.usdValue }

            // Parse Long/Short Ratios
            val okxAllSeries = okxAllLsrDef.await().mapNotNull { row ->
                row.getOrNull(1)?.toDoubleOrNull()
            }.reversed()
            val okxTopLatest = okxTopLsrDef.await().firstOrNull()?.getOrNull(1)?.toDoubleOrNull()

            val longShortMetrics = LongShortMetrics(
                okxAllAccountRatio = okxAllSeries.lastOrNull(),
                okxTopTraderRatio = okxTopLatest,
                gateAccountRatio = latestGateStat?.lsrAccount,
                gateTakerRatio = latestGateStat?.lsrTaker,
                gateTopTraderRatio = latestGateStat?.topLsrAccount,
                historyRatios = if (okxAllSeries.isNotEmpty()) okxAllSeries else gateStats.map { it.lsrAccount }
            )

            // Parse Spot & Contracts Capital Flow (Taker Buy/Sell Volume)
            val spotRows = okxSpotTakerDef.await().reversed()
            val contractRows = okxContractTakerDef.await().reversed()

            val latestSpot = spotRows.lastOrNull()
            val spotSell = latestSpot?.getOrNull(1)?.toDoubleOrNull() ?: 0.0
            val spotBuy = latestSpot?.getOrNull(2)?.toDoubleOrNull() ?: 0.0

            val latestContract = contractRows.lastOrNull()
            val contractSell = latestContract?.getOrNull(1)?.toDoubleOrNull() ?: 0.0
            val contractBuy = latestContract?.getOrNull(2)?.toDoubleOrNull() ?: 0.0

            val capitalFlowMetrics = CapitalFlowMetrics(
                spotBuyVolumeUsd = spotBuy,
                spotSellVolumeUsd = spotSell,
                futuresBuyVolumeUsd = contractBuy,
                futuresSellVolumeUsd = contractSell,
                openInterestUsd = latestGateStat?.openInterestUsd ?: 0.0,
                spotFlowHistory = spotRows.map { row ->
                    val s = row.getOrNull(1)?.toDoubleOrNull() ?: 0.0
                    val b = row.getOrNull(2)?.toDoubleOrNull() ?: 0.0
                    b - s
                },
                futuresFlowHistory = contractRows.map { row ->
                    val s = row.getOrNull(1)?.toDoubleOrNull() ?: 0.0
                    val b = row.getOrNull(2)?.toDoubleOrNull() ?: 0.0
                    b - s
                }
            )

            CoinDashboardState(
                symbol = symbol,
                period = period,
                isLoading = false,
                lastUpdatedMs = System.currentTimeMillis(),
                tickers = tickers,
                liquidationSummary = LiquidationSummary(
                    longLiqUsd24h = longLiq24h,
                    shortLiqUsd24h = shortLiq24h,
                    totalLiqUsd24h = longLiq24h + shortLiq24h,
                    events = sortedLiqs
                ),
                longShortMetrics = longShortMetrics,
                capitalFlowMetrics = capitalFlowMetrics,
                warnings = warnings
            )
        }
}
