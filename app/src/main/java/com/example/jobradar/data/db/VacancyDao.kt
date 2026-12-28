package com.example.jobradar.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface VacancyDao {

    /**
     * Результаты запроса с фильтрами. Если фильтр равен null, условие отключается.
     * Зарплата сравнивается по верхней границе вилки, все суммы уже в тенге.
     */
    @Query(
        """
        SELECT vacancies.* FROM vacancies
        INNER JOIN search_results ON search_results.vacancyId = vacancies.id
        WHERE search_results.queryKey = :queryKey
          AND (vacancies.expiresAt IS NULL OR vacancies.expiresAt > :now)
          AND (:onlyWithSalary = 0 OR vacancies.currency IS NOT NULL)
          AND (:onlyKazakhstan = 0 OR vacancies.forKazakhstan = 1)
          AND (:level IS NULL OR vacancies.level = :level)
          AND (:minSalary IS NULL OR (vacancies.currency = :currency
               AND COALESCE(vacancies.salaryTo, vacancies.salaryFrom) >= :minSalary))
          AND (:maxSalary IS NULL OR vacancies.currency IS NULL
               OR COALESCE(vacancies.salaryTo, vacancies.salaryFrom) <= :maxSalary)
        ORDER BY CASE WHEN :sortBySalary = 1 AND vacancies.currency = :currency
                 THEN COALESCE(vacancies.salaryTo, vacancies.salaryFrom) ELSE 0 END DESC,
                 search_results.position
        """,
    )
    fun observeResults(
        queryKey: String,
        now: Long,
        onlyWithSalary: Boolean,
        onlyKazakhstan: Boolean,
        level: String?,
        minSalary: Int?,
        maxSalary: Int?,
        currency: String,
        sortBySalary: Boolean,
    ): Flow<List<VacancyEntity>>

    /** Всё, что есть на телефоне из этого источника, новые сверху. */
    @Query("SELECT * FROM vacancies WHERE source = :source ORDER BY publishedAt DESC")
    fun observeSaved(source: String): Flow<List<VacancyEntity>>

    @Query("SELECT * FROM searches WHERE queryKey = :queryKey")
    fun observeSearch(queryKey: String): Flow<SearchEntity?>

    @Query("SELECT * FROM searches WHERE queryKey = :queryKey")
    suspend fun getSearch(queryKey: String): SearchEntity?

    @Query("SELECT vacancyId FROM search_results WHERE queryKey = :queryKey")
    suspend fun getResultIds(queryKey: String): List<String>

    @Upsert
    suspend fun upsertVacancies(vacancies: List<VacancyEntity>)

    @Upsert
    suspend fun upsertSearch(search: SearchEntity)

    /** IGNORE: вакансия, которая уже есть в списке, остаётся на своём месте. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertResults(results: List<SearchResultEntity>)

    @Query("DELETE FROM search_results WHERE queryKey = :queryKey")
    suspend fun deleteResults(queryKey: String)

    /** Удаляет вакансии, которых больше нет ни в одном поиске и на которые ни у кого нет отклика. */
    @Query(
        """
        DELETE FROM vacancies
        WHERE id NOT IN (SELECT vacancyId FROM search_results)
          AND id NOT IN (SELECT vacancyId FROM applications)
        """,
    )
    suspend fun deleteUnused()

    /**
     * Сохраняет страницу целиком или не сохраняет ничего (транзакция).
     * При [replace] = true старые результаты запроса заменяются новыми.
     */
    @Transaction
    suspend fun savePage(search: SearchEntity, vacancies: List<VacancyEntity>, replace: Boolean) {
        upsertSearch(search)
        upsertVacancies(vacancies)
        if (replace) deleteResults(search.queryKey)
        val offset = getResultIds(search.queryKey).size
        insertResults(
            vacancies.mapIndexed { index, vacancy ->
                SearchResultEntity(search.queryKey, vacancy.id, offset + index)
            },
        )
        if (replace) deleteUnused()
    }
}
