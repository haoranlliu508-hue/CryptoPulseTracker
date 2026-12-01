package com.cryptopulse.tracker.data.model

import com.google.gson.annotations.SerializedName

// ==================== OKX DTOs ====================

data class OkxResponse<T>(
    val code: String = "",
    val msg: String = "",
    val data: List<T> = emptyList()
)

data class OkxTickerDto(
    val instType: String = "",
    val instId: String = "",
    val last: String = "0",
    val lastSz: String = "0",
    val askPx: String = "0",
    val bidPx: String = "0",
    val open24h: String = "0",
    val high24h: String = "0",
    val low24h: String = "0",
    val volCcy24h: String = "0",
    val vol24h: String = "0",
    val ts: String = "0"
)

data class OkxLiquidationWrapperDto(
    val instType: String = "",
    val instId: String = "",
    val uly: String = "",
    val details: List<OkxLiquidationDetailDto> = emptyList()
)

data class OkxLiquidationDetailDto(
    val bkLoss: String = "0",
    val bkPx: String = "0",
    val ccy: String = "",
    val posSide: String = "",
    val side: String = "",
    val sz: String = "0",
    val ts: String = "0"
)

// ==================== Coinbase DTOs ====================

data class CoinbaseTickerDto(
    @SerializedName("trade_id") val tradeId: Long = 0,
    val price: String = "0",
    val size: String = "0",
    val time: String = "",
    val bid: String = "0",
    val ask: String = "0",
    val volume: String = "0"
)

// ==================== Gate.io DTOs ====================

data class GateSpotTickerDto(
    @SerializedName("currency_pair") val currencyPair: String = "",
    val last: String = "0",
    @SerializedName("lowest_ask") val lowestAsk: String = "0",
    @SerializedName("highest_bid") val highestBid: String = "0",
    @SerializedName("change_percentage") val changePercentage: String = "0",
    @SerializedName("base_volume") val baseVolume: String = "0",
    @SerializedName("quote_volume") val quoteVolume: String = "0",
    @SerializedName("high_24h") val high24h: String = "0",
    @SerializedName("low_24h") val low24h: String = "0"
)

data class GateContractStatDto(
    val time: Long = 0,
    @SerializedName("lsr_taker") val lsrTaker: Double = 0.0,
    @SerializedName("lsr_account") val lsrAccount: Double = 0.0,
    @SerializedName("long_liq_size") val longLiqSize: Double = 0.0,
    @SerializedName("long_liq_amount") val longLiqAmount: Double = 0.0,
    @SerializedName("long_liq_usd") val longLiqUsd: Double = 0.0,
    @SerializedName("short_liq_size") val shortLiqSize: Double = 0.0,
    @SerializedName("short_liq_amount") val shortLiqAmount: Double = 0.0,
    @SerializedName("short_liq_usd") val shortLiqUsd: Double = 0.0,
    @SerializedName("open_interest") val openInterest: Double = 0.0,
    @SerializedName("open_interest_usd") val openInterestUsd: Double = 0.0,
    @SerializedName("top_lsr_account") val topLsrAccount: Double = 0.0,
    @SerializedName("top_lsr_size") val topLsrSize: Double = 0.0,
    @SerializedName("mark_price") val markPrice: Double = 0.0
)

data class GateLiqOrderDto(
    val time: Long = 0,
    val contract: String = "",
    val size: Double = 0.0,
    @SerializedName("order_size") val orderSize: Double = 0.0,
    @SerializedName("fill_price") val fillPrice: String = "0",
    val left: Double = 0.0,
    @SerializedName("order_id") val orderId: Long = 0
)

// ==================== Unified Domain Models ====================

data class ExchangeTicker(
    val exchange: String,
    val pair: String,
    val lastPrice: Double,
    val bidPrice: Double,
    val askPrice: Double,
    val change24hPercent: Double?,
    val high24h: Double?,
    val low24h: Double?,
    val volume24hQuote: Double?,
    val timestampMs: Long,
    val error: String? = null
)

data class LiquidationEvent(
    val exchange: String,
    val symbol: String,
    val side: String,          // "LONG_LIQ" (多单爆仓) or "SHORT_LIQ" (空单爆仓)
    val liqPrice: Double,      // 爆仓价格 (bkPx / fill_price)
    val quantity: Double,
    val usdValue: Double,
    val timestampMs: Long
)

data class LiquidationSummary(
    val longLiqUsd24h: Double,
    val shortLiqUsd24h: Double,
    val totalLiqUsd24h: Double,
    val events: List<LiquidationEvent>
)

data class LongShortMetrics(
    val okxAllAccountRatio: Double?,
    val okxTopTraderRatio: Double?,
    val gateAccountRatio: Double?,
    val gateTakerRatio: Double?,
    val gateTopTraderRatio: Double?,
    val historyRatios: List<Double>
) {
    val primaryLongPct: Double
        get() {
            val r = okxAllAccountRatio ?: gateAccountRatio ?: return 50.0
            return if (r <= 0) 50.0 else (r / (1.0 + r)) * 100.0
        }

    val primaryShortPct: Double
        get() = 100.0 - primaryLongPct
}

data class CapitalFlowMetrics(
    val spotBuyVolumeUsd: Double,
    val spotSellVolumeUsd: Double,
    val futuresBuyVolumeUsd: Double,
    val futuresSellVolumeUsd: Double,
    val openInterestUsd: Double,
    val spotFlowHistory: List<Double>,
    val futuresFlowHistory: List<Double>
) {
    val spotNetInflowUsd: Double get() = spotBuyVolumeUsd - spotSellVolumeUsd
    val futuresNetInflowUsd: Double get() = futuresBuyVolumeUsd - futuresSellVolumeUsd
}

data class CoinDashboardState(
    val symbol: String = "BTC",
    val period: String = "1H",
    val isLoading: Boolean = false,
    val lastUpdatedMs: Long = 0L,
    val tickers: List<ExchangeTicker> = emptyList(),
    val liquidationSummary: LiquidationSummary? = null,
    val longShortMetrics: LongShortMetrics? = null,
    val capitalFlowMetrics: CapitalFlowMetrics? = null,
    val warnings: List<String> = emptyList()
)
