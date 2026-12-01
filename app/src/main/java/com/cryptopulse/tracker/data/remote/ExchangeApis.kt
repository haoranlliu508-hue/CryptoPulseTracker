package com.cryptopulse.tracker.data.remote

import com.cryptopulse.tracker.data.model.CoinbaseTickerDto
import com.cryptopulse.tracker.data.model.GateContractStatDto
import com.cryptopulse.tracker.data.model.GateLiqOrderDto
import com.cryptopulse.tracker.data.model.GateSpotTickerDto
import com.cryptopulse.tracker.data.model.OkxLiquidationWrapperDto
import com.cryptopulse.tracker.data.model.OkxResponse
import com.cryptopulse.tracker.data.model.OkxTickerDto
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

interface OkxApiService {
    @GET("api/v5/market/ticker")
    suspend fun getTicker(
        @Query("instId") instId: String
    ): OkxResponse<OkxTickerDto>

    @GET("api/v5/public/liquidation-orders")
    suspend fun getLiquidationOrders(
        @Query("instType") instType: String = "SWAP",
        @Query("uly") uly: String,
        @Query("state") state: String = "filled",
        @Query("limit") limit: Int = 20
    ): OkxResponse<OkxLiquidationWrapperDto>

    @GET("api/v5/rubik/stat/contracts/long-short-account-ratio-contract")
    suspend fun getLongShortAccountRatio(
        @Query("instId") instId: String,
        @Query("period") period: String = "1H"
    ): OkxResponse<List<String>>

    @GET("api/v5/rubik/stat/contracts/long-short-account-ratio-contract-top-trader")
    suspend fun getTopTraderAccountRatio(
        @Query("instId") instId: String,
        @Query("period") period: String = "1H"
    ): OkxResponse<List<String>>

    @GET("api/v5/rubik/stat/taker-volume")
    suspend fun getTakerVolume(
        @Query("ccy") ccy: String,
        @Query("instType") instType: String, // SPOT or CONTRACTS
        @Query("period") period: String = "1H"
    ): OkxResponse<List<String>>
}

interface CoinbaseApiService {
    @GET("products/{product_id}/ticker")
    suspend fun getProductTicker(
        @Path("product_id") productId: String
    ): CoinbaseTickerDto
}

interface GateApiService {
    @GET("api/v4/spot/tickers")
    suspend fun getSpotTickers(
        @Query("currency_pair") currencyPair: String
    ): List<GateSpotTickerDto>

    @GET("api/v4/futures/usdt/contract_stats")
    suspend fun getContractStats(
        @Query("contract") contract: String,
        @Query("interval") interval: String = "1h",
        @Query("limit") limit: Int = 24
    ): List<GateContractStatDto>

    @GET("api/v4/futures/usdt/liq_orders")
    suspend fun getLiquidationOrders(
        @Query("contract") contract: String,
        @Query("limit") limit: Int = 25
    ): List<GateLiqOrderDto>
}

object ExchangeApiClient {
    private val okHttpClient: OkHttpClient by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val req = chain.request().newBuilder()
                    .header("User-Agent", "CryptoPulseTracker/1.0")
                    .header("Accept", "application/json")
                    .build()
                chain.proceed(req)
            }
            .addInterceptor(logging)
            .build()
    }

    val okxApi: OkxApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://www.okx.com/")
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(OkxApiService::class.java)
    }

    val coinbaseApi: CoinbaseApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.exchange.coinbase.com/")
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(CoinbaseApiService::class.java)
    }

    val gateApi: GateApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.gateio.ws/")
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(GateApiService::class.java)
    }
}
