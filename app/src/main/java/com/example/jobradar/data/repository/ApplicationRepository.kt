package com.example.jobradar.data.repository

import com.example.jobradar.data.db.ApplicationDao
import com.example.jobradar.data.db.ApplicationEntity
import com.example.jobradar.data.db.toModel
import com.example.jobradar.model.Application
import com.example.jobradar.model.ApplicationStatus
import com.example.jobradar.model.VacancyItem
import java.time.Clock
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

/**
 * Отклики и заметки текущего аккаунта. Хранятся на телефоне, интернет не нужен.
 * flatMapLatest: после входа в другой аккаунт список сразу меняется на его отклики.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ApplicationRepository(
    private val dao: ApplicationDao,
    private val accountId: Flow<Long>,
    private val clock: Clock = Clock.systemUTC(),
) {
    /** Ключ: id вакансии. */
    val byVacancy: Flow<Map<String, Application>> = accountId
        .flatMapLatest { dao.observeAll(it) }
        .map { rows -> rows.associate { it.vacancyId to it.toModel() } }

    fun observeAll(): Flow<List<VacancyItem>> = accountId.flatMapLatest { id ->
        combine(dao.observeAll(id), dao.observeVacancies(id)) { applications, vacancies ->
            val vacancyById = vacancies.associateBy { it.id }
            applications.mapNotNull { application ->
                vacancyById[application.vacancyId]
                    ?.let { VacancyItem(it.toModel(), application.toModel()) }
            }
        }
    }

    fun observeVacancy(vacancyId: String): Flow<VacancyItem?> =
        combine(dao.observeVacancy(vacancyId), byVacancy) { vacancy, applications ->
            vacancy?.let { VacancyItem(it.toModel(), applications[vacancyId]) }
        }

    /** Меняет этап, заметка остаётся прежней. */
    suspend fun setStatus(vacancyId: String, status: ApplicationStatus) {
        save(vacancyId, status.name, find(vacancyId)?.note.orEmpty())
    }

    /** Отмечает отправленный отклик. Более поздний этап (интервью, оффер) не сбрасывает. */
    suspend fun markApplied(vacancyId: String) {
        val status = find(vacancyId)?.status
        if (status == null || status == ApplicationStatus.SAVED.name) {
            setStatus(vacancyId, ApplicationStatus.APPLIED)
        }
    }

    /** Нажали «Откликнуться» без интернета: вакансия ждёт в «Избранном». */
    suspend fun saveForLater(vacancyId: String) {
        if (find(vacancyId) == null) setStatus(vacancyId, ApplicationStatus.SAVED)
    }

    /** Сохраняет заметку. Если отклика ещё нет, вакансия попадает в «Избранное». */
    suspend fun setNote(vacancyId: String, note: String) {
        save(vacancyId, find(vacancyId)?.status ?: ApplicationStatus.SAVED.name, note.trim())
    }

    suspend fun remove(vacancyId: String) = dao.delete(accountId.first(), vacancyId)

    private suspend fun find(vacancyId: String) = dao.get(accountId.first(), vacancyId)

    private suspend fun save(vacancyId: String, status: String, note: String) =
        dao.upsert(ApplicationEntity(accountId.first(), vacancyId, status, note, clock.millis()))
}
