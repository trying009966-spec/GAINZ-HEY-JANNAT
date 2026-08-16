package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class FinnhubCandleResponse(
    @Json(name = "c") val close: List<Double>? = null,
    @Json(name = "h") val high: List<Double>? = null,
    @Json(name = "l") val low: List<Double>? = null,
    @Json(name = "o") val open: List<Double>? = null,
    @Json(name = "t") val timestamp: List<Long>? = null,
    @Json(name = "v") val volume: List<Double>? = null,
    @Json(name = "s") val status: String? = null
)
