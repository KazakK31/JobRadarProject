package com.example.jobradar.data.network

import retrofit2.http.GET

/** Курсы валют к тенге. Ключ не нужен, обновляются раз в сутки. */
interface ExchangeApi {
    @GET("v6/latest/KZT")
    suspend fun latest(): RatesResponse
}

/** [rates]: сколько валюты дают за 1 тенге, например USD = 0.00217. */
class RatesResponse(val rates: Map<String, Double?>?)
