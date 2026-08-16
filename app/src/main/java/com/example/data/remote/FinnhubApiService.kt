package com.example.data.remote

import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

interface FinnhubApiService {
    @GET("forex/candle")
    suspend fun forexCandle(@Query("symbol") symbol: String, @Query("resolution") resolution: String, @Query("from") from: Long, @Query("to") to: Long, @Query("token") token: String): Response<FinnhubCandleResponse>

    @GET("crypto/candle")
    suspend fun cryptoCandle(@Query("symbol") symbol: String, @Query("resolution") resolution: String, @Query("from") from: Long, @Query("to") to: Long, @Query("token") token: String): Response<FinnhubCandleResponse>

    @GET("stock/candle")
    suspend fun stockCandle(@Query("symbol") symbol: String, @Query("resolution") resolution: String, @Query("from") from: Long, @Query("to") to: Long, @Query("token") token: String): Response<FinnhubCandleResponse>

    companion object {
        fun create(): FinnhubApiService = Retrofit.Builder()
            .baseUrl("https://finnhub.io/api/v1/")
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
            .create(FinnhubApiService::class.java)
    }
}
