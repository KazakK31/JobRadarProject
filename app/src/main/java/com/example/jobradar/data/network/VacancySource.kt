package com.example.jobradar.data.network

import com.example.jobradar.model.SourceId
import com.example.jobradar.model.Vacancy
import com.google.gson.Gson

/** Одна страница результатов. [nextPage] равен null, если дальше ничего нет. */
class VacancyPage(val vacancies: List<Vacancy>, val nextPage: Int?)

/**
 * Общий вид любого сайта с вакансиями. Репозиторий не знает, hh это или Himalayas.
 * Чтобы добавить третий сайт, достаточно написать ещё один такой класс.
 */
interface VacancySource {
    val id: SourceId

    /** Страницы считаются с 1. */
    suspend fun search(text: String, page: Int): VacancyPage
}

class HimalayasSource(private val api: HimalayasApi) : VacancySource {
    override val id = SourceId.HIMALAYAS

    override suspend fun search(text: String, page: Int): VacancyPage {
        val jobs = api.search(text, page).jobs ?: throw BadDataException("Нет поля jobs")
        return VacancyPage(
            vacancies = jobs.mapNotNull { it?.toVacancy() },
            // По документации конец списка определяется только пустой страницей.
            nextPage = if (jobs.isEmpty()) null else page + 1,
        )
    }
}

class HeadHunterSource(private val api: HeadHunterApi) : VacancySource {
    override val id = SourceId.HEADHUNTER

    override suspend fun search(text: String, page: Int): VacancyPage {
        // У hh первая страница имеет номер 0.
        val response = api.search(text, page - 1)
        val items = response.items ?: throw BadDataException("Нет поля items")
        return VacancyPage(
            vacancies = items.mapNotNull { it?.toVacancy() },
            nextPage = if (page < (response.pages ?: 0)) page + 1 else null,
        )
    }
}

/** Учебные примеры из файла assets/example_vacancies.json. Работают без интернета. */
class ExampleSource(private val readJson: () -> String) : VacancySource {
    override val id = SourceId.EXAMPLES

    override suspend fun search(text: String, page: Int): VacancyPage {
        val words = text.trim().split(Regex("\\s+"))
        val vacancies = Gson().fromJson(readJson(), HhResponse::class.java).items.orEmpty()
            .mapNotNull { it?.toVacancy(SourceId.EXAMPLES) }
            .filter { vacancy ->
                val content = "${vacancy.title} ${vacancy.description}"
                words.all { content.contains(it, ignoreCase = true) }
            }
            .sortedByDescending { it.publishedAt }
        return VacancyPage(vacancies, nextPage = null)
    }
}
