package com.example.jobradar.model

import java.time.Instant

/** Что ищем. Один и тот же запрос в разном регистре должен попадать в один кэш. */
data class SearchQuery(val source: SourceId, val text: String) {
    val key: String = "${source.name}:${text.trim().lowercase().replace(Regex("\\s+"), " ")}"
    val isBlank: Boolean = text.isBlank()
}

/** Фильтры применяются к кэшу в Room, поэтому работают и без интернета. */
data class VacancyFilter(
    val minSalary: Int? = null,
    /** Прячет вакансии с очень высокой зарплатой. null отключает ограничение. */
    val maxSalary: Int? = DEFAULT_MAX_SALARY,
    val onlyWithSalary: Boolean = false,
    val level: Level? = null,
    val onlyKazakhstan: Boolean = false,
    /** Сортировка не считается фильтром: она ничего не скрывает. */
    val sortBySalary: Boolean = false,
) {
    val activeCount: Int
        get() = listOf(
            minSalary != null, maxSalary != null, onlyWithSalary, level != null, onlyKazakhstan,
        ).count { it }

    /** Те же условия, что в SQL-запросе. Нужны для поиска среди сохранённых вакансий. */
    fun accepts(vacancy: Vacancy): Boolean {
        val top = vacancy.salary?.let { it.to ?: it.from }
        return (!onlyWithSalary || top != null) &&
            (!onlyKazakhstan || vacancy.forKazakhstan) &&
            (level == null || vacancy.level == level) &&
            (minSalary == null || (top != null && top >= minSalary)) &&
            (maxSalary == null || top == null || top <= maxSalary)
    }

    companion object {
        const val DEFAULT_MAX_SALARY = 1_500_000

        /** Совсем без ограничений. */
        val NONE = VacancyFilter(maxSalary = null)
    }
}

/** Когда запрос обновлялся и есть ли ещё страницы. */
data class SearchInfo(val updatedAt: Instant, val nextPage: Int?)

/** Понятная причина ошибки вместо исключения. */
enum class LoadError { NO_INTERNET, TIMEOUT, SERVER, TOO_MANY_REQUESTS, NO_ACCESS, BAD_DATA }

sealed interface LoadResult {
    /** [newIds]: вакансии, которых раньше не было в этом запросе. */
    data class Success(val newIds: Set<String>) : LoadResult
    data class Failure(val error: LoadError) : LoadResult
}
