package com.example.jobradar.data.network

import com.google.gson.annotations.SerializedName
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Поиск вакансий hh.ru. С апреля 2026 без токена сервер отвечает 403,
 * поэтому токен приложения добавляется в заголовок (см. NetworkModule).
 */
interface HeadHunterApi {
    @GET("vacancies")
    suspend fun search(
        @Query("text") text: String,
        @Query("page") page: Int,
        @Query("area") area: Int = AREA_KAZAKHSTAN,
        @Query("per_page") perPage: Int = 50,
        @Query("order_by") orderBy: String = "publication_time",
    ): HhResponse

    companion object {
        const val AREA_KAZAKHSTAN = 40
    }
}

class HhResponse(val items: List<HhVacancy?>?, val pages: Int?)

class HhVacancy(
    val id: String?,
    val name: String?,
    val employer: HhEmployer?,
    val area: HhNamed?,
    val experience: HhNamed?,
    val schedule: HhNamed?,
    val salary: HhSalary?,
    val snippet: HhSnippet?,
    @SerializedName("published_at") val publishedAt: String?,
    @SerializedName("alternate_url") val url: String?,
)

class HhEmployer(val name: String?, @SerializedName("logo_urls") val logos: Map<String, String?>?)
class HhNamed(val id: String?, val name: String?)
class HhSalary(val from: Int?, val to: Int?, val currency: String?)
class HhSnippet(val requirement: String?, val responsibility: String?)
