package com.example.jobradar.data.db

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** Отклики. Каждый запрос получает accountId, поэтому чужие отклики увидеть нельзя. */
@Dao
interface ApplicationDao {

    /** Свежие сверху. */
    @Query("SELECT * FROM applications WHERE accountId = :accountId ORDER BY updatedAt DESC")
    fun observeAll(accountId: Long): Flow<List<ApplicationEntity>>

    /** Вакансии, на которые есть отклик этого аккаунта. */
    @Query(
        """
        SELECT vacancies.* FROM vacancies
        INNER JOIN applications ON applications.vacancyId = vacancies.id
        WHERE applications.accountId = :accountId
        """,
    )
    fun observeVacancies(accountId: Long): Flow<List<VacancyEntity>>

    @Query("SELECT * FROM vacancies WHERE id = :vacancyId")
    fun observeVacancy(vacancyId: String): Flow<VacancyEntity?>

    @Query("SELECT * FROM applications WHERE accountId = :accountId AND vacancyId = :vacancyId")
    suspend fun get(accountId: Long, vacancyId: String): ApplicationEntity?

    @Upsert
    suspend fun upsert(application: ApplicationEntity)

    @Query("DELETE FROM applications WHERE accountId = :accountId AND vacancyId = :vacancyId")
    suspend fun delete(accountId: Long, vacancyId: String)
}
