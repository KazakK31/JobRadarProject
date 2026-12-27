package com.example.jobradar.data.repository

import com.example.jobradar.data.db.SearchEntity
import com.example.jobradar.data.db.VacancyDao
import com.example.jobradar.data.db.toEntity
import com.example.jobradar.data.db.toModel
import com.example.jobradar.data.network.VacancySource
import com.example.jobradar.data.network.toLoadError
import com.example.jobradar.model.LoadResult
import com.example.jobradar.model.SearchInfo
import com.example.jobradar.model.SearchQuery
import com.example.jobradar.model.SourceId
import com.example.jobradar.model.TENGE
import com.example.jobradar.model.Vacancy
import com.example.jobradar.model.VacancyFilter
import java.time.Clock
import java.time.Instant
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * Главное правило (offline-first): экран читает вакансии ТОЛЬКО из Room (observe...),
 * а интернет ТОЛЬКО пополняет Room (load). Нет сети: на экране остаётся сохранённое.
 */
class VacancyRepository(
    sources: List<VacancySource>,
    private val dao: VacancyDao,
    private val rates: TengeRates,
    private val clock: Clock = Clock.systemUTC(),
    private val io: CoroutineDispatcher = Dispatchers.IO,
) {
    private val sources: Map<SourceId, VacancySource> = sources.associateBy { it.id }

    fun observeVacancies(query: SearchQuery, filter: VacancyFilter): Flow<List<Vacancy>> =
        dao.observeResults(
            queryKey = query.key,
            now = clock.millis(),
            onlyWithSalary = filter.onlyWithSalary,
            onlyKazakhstan = filter.onlyKazakhstan,
            level = filter.level?.name,
            minSalary = filter.minSalary,
            maxSalary = filter.maxSalary,
            currency = TENGE,
            sortBySalary = filter.sortBySalary,
        ).map { rows -> rows.map { it.toModel() } }

    /**
     * Поиск среди всего, что уже лежит в Room. Нужен, когда нет интернета,
     * а именно такой запрос раньше не загружали.
     */
    fun observeSaved(query: SearchQuery, filter: VacancyFilter): Flow<List<Vacancy>> {
        val words = query.text.trim().split(Regex("\\s+"))
        return dao.observeSaved(query.source.name).map { rows ->
            rows.map { it.toModel() }.filter { vacancy ->
                val text = "${vacancy.title} ${vacancy.company} ${vacancy.description}"
                words.all { text.contains(it, ignoreCase = true) } && filter.accepts(vacancy)
            }
        }
    }

    fun observeInfo(query: SearchQuery): Flow<SearchInfo?> =
        dao.observeSearch(query.key).map { row ->
            row?.let { SearchInfo(Instant.ofEpochMilli(it.updatedAt), it.nextPage) }
        }

    /** Загружает первую страницу и заменяет ею старый кэш запроса. */
    suspend fun refresh(query: SearchQuery): LoadResult = load(query, page = 1)

    /** Догружает следующую страницу в конец списка. */
    suspend fun loadMore(query: SearchQuery): LoadResult {
        val page = withContext(io) { dao.getSearch(query.key)?.nextPage }
            ?: return LoadResult.Success(emptySet())
        return load(query, page)
    }

    private suspend fun load(query: SearchQuery, page: Int): LoadResult = withContext(io) {
        try {
            val result = sources.getValue(query.source).search(query.text.trim(), page)
            val tenge = rates.get()
            val oldIds = dao.getResultIds(query.key).toSet()
            dao.savePage(
                search = SearchEntity(query.key, clock.millis(), result.nextPage),
                vacancies = result.vacancies.distinctBy { it.id }
                    .map { it.withSalaryInTenge(tenge).toEntity() },
                replace = page == 1,
            )
            LoadResult.Success(result.vacancies.map { it.id }.toSet() - oldIds)
        } catch (e: CancellationException) {
            throw e // корутину отменили, это не ошибка
        } catch (e: Exception) {
            LoadResult.Failure(e.toLoadError())
        }
    }
}
