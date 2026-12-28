package com.example.jobradar.model

import java.time.Instant

/** Откуда пришла вакансия. */
enum class SourceId {
    HIMALAYAS,

    /** Учебные примеры с выдуманными компаниями. Лежат внутри приложения, интернет не нужен. */
    EXAMPLES,
    HEADHUNTER,
}

enum class Level { JUNIOR, MIDDLE, SENIOR, LEAD }

/** Валюта, в которой приложение показывает и сравнивает все зарплаты. */
const val TENGE = "KZT"

/** Зарплата в месяц. Мапперы приводят к месяцу и годовые, и почасовые суммы. */
data class Salary(val from: Int?, val to: Int?, val currency: String)

data class Vacancy(
    val id: String,
    val source: SourceId,
    val title: String,
    val company: String,
    val logoUrl: String?,
    /** Страны (по-английски) или город. Пусто: можно работать откуда угодно. */
    val locations: List<String>,
    val description: String,
    val salary: Salary?,
    val level: Level?,
    val isRemote: Boolean,
    /** Можно работать из Казахстана. */
    val forKazakhstan: Boolean,
    /** Пусто у учебных примеров: сайта у них нет. */
    val url: String,
    val publishedAt: Instant?,
    val expiresAt: Instant?,
)

/** Вакансия вместе с откликом пользователя. Отклика может не быть. */
data class VacancyItem(val vacancy: Vacancy, val application: Application?)
