package com.example.jobradar.data.network

import retrofit2.http.GET
import retrofit2.http.Query

/** Вакансии на удалёнку со всего мира. Ключ не нужен. Описание: https://himalayas.app/api */
interface HimalayasApi {
    @GET("jobs/api/search")
    suspend fun search(
        @Query("q") text: String,
        @Query("page") page: Int,
        @Query("sort") sort: String = "recent",
    ): HimalayasResponse
}

// Все поля nullable: сервер может что-то не прислать, а Gson не проверяет типы Kotlin.
class HimalayasResponse(val jobs: List<HimalayasJob?>?)

class HimalayasJob(
    val guid: String?,
    val title: String?,
    val companyName: String?,
    val companyLogo: String?,
    val description: String?,
    val excerpt: String?,
    val minSalary: Double?,
    val maxSalary: Double?,
    val salaryPeriod: String?,
    val currency: String?,
    val seniority: List<String?>?,
    val locationRestrictions: List<String?>?,
    val applicationLink: String?,
    val pubDate: Long?,
    val expiryDate: Long?,
)
