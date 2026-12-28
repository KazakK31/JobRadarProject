package com.example.jobradar.data.network

import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/** Собирает Retrofit для каждого сайта. */
class NetworkModule(private val hhToken: String, private val contact: String) {

    private val baseClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .callTimeout(30, TimeUnit.SECONDS)
        .build()

    fun himalayasApi(baseUrl: String = "https://himalayas.app/"): HimalayasApi =
        retrofit(baseUrl, baseClient).create(HimalayasApi::class.java)

    fun exchangeApi(baseUrl: String = "https://open.er-api.com/"): ExchangeApi =
        retrofit(baseUrl, baseClient).create(ExchangeApi::class.java)

    fun headHunterApi(baseUrl: String = "https://api.hh.ru/"): HeadHunterApi {
        val client = baseClient.newBuilder()
            .addInterceptor { chain ->
                // hh требует представиться: название приложения и почта для связи.
                val request = chain.request().newBuilder()
                    .header("User-Agent", "JobRadar/1.0 ($contact)")
                if (hhToken.isNotBlank()) request.header("Authorization", "Bearer $hhToken")
                chain.proceed(request.build())
            }
            .build()
        return retrofit(baseUrl, client).create(HeadHunterApi::class.java)
    }

    private fun retrofit(baseUrl: String, client: OkHttpClient): Retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(client)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
}
