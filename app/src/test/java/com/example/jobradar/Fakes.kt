package com.example.jobradar

import com.example.jobradar.data.db.AccountDao
import com.example.jobradar.data.db.AccountEntity
import com.example.jobradar.data.db.ApplicationDao
import com.example.jobradar.data.db.ApplicationEntity
import com.example.jobradar.data.db.SearchEntity
import com.example.jobradar.data.db.SearchHistoryDao
import com.example.jobradar.data.db.SearchHistoryEntity
import com.example.jobradar.data.db.SearchResultEntity
import com.example.jobradar.data.db.VacancyDao
import com.example.jobradar.data.db.VacancyEntity
import com.example.jobradar.data.network.VacancyPage
import com.example.jobradar.data.network.VacancySource
import com.example.jobradar.data.repository.TengeRates
import com.example.jobradar.data.settings.AppSettings
import com.example.jobradar.data.settings.SettingsStore
import com.example.jobradar.model.Level
import com.example.jobradar.model.Salary
import com.example.jobradar.model.SourceId
import com.example.jobradar.model.Vacancy
import java.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

val NOW: Instant = Instant.parse("2026-12-25T10:00:00Z")

fun vacancy(
    id: String,
    title: String = "Android Developer",
    salary: Salary? = null,
    level: Level? = null,
    expiresAt: Instant? = null,
    forKazakhstan: Boolean = false,
) = Vacancy(
    id = id,
    source = SourceId.HIMALAYAS,
    title = title,
    company = "Acme",
    logoUrl = null,
    locations = emptyList(),
    description = "",
    salary = salary,
    level = level,
    isRemote = true,
    forKazakhstan = forKazakhstan,
    url = "https://example.com/$id",
    publishedAt = NOW,
    expiresAt = expiresAt,
)

/** «Интернет» для тестов: отдаёт заданные страницы или бросает заданную ошибку. */
class FakeSource(override val id: SourceId = SourceId.HIMALAYAS) : VacancySource {
    var pages: List<List<Vacancy>> = emptyList()
    var error: Exception? = null
    val requests = mutableListOf<Pair<String, Int>>()

    override suspend fun search(text: String, page: Int): VacancyPage {
        requests += text to page
        error?.let { throw it }
        return VacancyPage(
            vacancies = pages.getOrElse(page - 1) { emptyList() },
            nextPage = if (page < pages.size) page + 1 else null,
        )
    }
}

/** Один доллар стоит 500 тенге, так считать проще. */
val TEST_RATES = TengeRates { mapOf("USD" to 500.0) }

class FakeSettings(initial: AppSettings = AppSettings()) : SettingsStore {
    private val state = MutableStateFlow(initial)
    override val settings: Flow<AppSettings> = state
    val current: AppSettings get() = state.value

    override suspend fun setAccount(accountId: Long?, startSearch: String?) = state.update {
        it.copy(accountId = accountId, lastText = startSearch ?: it.lastText)
    }

    override suspend fun setSource(source: SourceId) = state.update { it.copy(source = source) }
    override suspend fun setLastText(text: String) = state.update { it.copy(lastText = text) }
    override suspend fun setNotificationsOn(isOn: Boolean) =
        state.update { it.copy(notificationsOn = isOn) }
}

/** Таблицы в памяти, общие для всех DAO. */
class FakeTables {
    val vacancies = MutableStateFlow<Map<String, VacancyEntity>>(emptyMap())
    val searches = MutableStateFlow<Map<String, SearchEntity>>(emptyMap())
    val results = MutableStateFlow<List<SearchResultEntity>>(emptyList())
    /** Ключ: аккаунт и вакансия, как в настоящей таблице. */
    val applications = MutableStateFlow<Map<Pair<Long, String>, ApplicationEntity>>(emptyMap())
    val accounts = MutableStateFlow<Map<Long, AccountEntity>>(emptyMap())
    val history = MutableStateFlow<List<SearchHistoryEntity>>(emptyList())
}

class FakeVacancyDao(private val tables: FakeTables) : VacancyDao {
    override fun observeResults(
        queryKey: String,
        now: Long,
        onlyWithSalary: Boolean,
        onlyKazakhstan: Boolean,
        level: String?,
        minSalary: Int?,
        maxSalary: Int?,
        currency: String,
        sortBySalary: Boolean,
    ): Flow<List<VacancyEntity>> =
        combine(tables.vacancies, tables.results) { rows, results ->
            results.filter { it.queryKey == queryKey }
                .sortedBy { it.position }
                .mapNotNull { rows[it.vacancyId] }
                .filter { it.expiresAt == null || it.expiresAt!! > now }
                .filter { !onlyWithSalary || it.currency != null }
                .filter { !onlyKazakhstan || it.forKazakhstan }
                .filter { level == null || it.level == level }
                .filter {
                    minSalary == null ||
                        (it.currency == currency && (it.salaryTo ?: it.salaryFrom ?: 0) >= minSalary)
                }
                .filter {
                    maxSalary == null || it.currency == null ||
                        (it.salaryTo ?: it.salaryFrom ?: 0) <= maxSalary
                }
                .sortedByDescending { if (sortBySalary) it.salaryTo ?: it.salaryFrom ?: 0 else 0 }
        }

    override fun observeSaved(source: String) = tables.vacancies.map { rows ->
        rows.values.filter { it.source == source }.sortedByDescending { it.publishedAt }
    }

    override fun observeSearch(queryKey: String) = tables.searches.map { it[queryKey] }
    override suspend fun getSearch(queryKey: String) = tables.searches.value[queryKey]
    override suspend fun getResultIds(queryKey: String) =
        tables.results.value.filter { it.queryKey == queryKey }.map { it.vacancyId }

    override suspend fun upsertVacancies(vacancies: List<VacancyEntity>) =
        tables.vacancies.update { old -> old + vacancies.associateBy { it.id } }

    override suspend fun upsertSearch(search: SearchEntity) =
        tables.searches.update { it + (search.queryKey to search) }

    override suspend fun insertResults(results: List<SearchResultEntity>) =
        tables.results.update { old ->
            (old + results).distinctBy { it.queryKey to it.vacancyId }
        }

    override suspend fun deleteResults(queryKey: String) =
        tables.results.update { old -> old.filter { it.queryKey != queryKey } }

    override suspend fun deleteUnused() {
        val used = tables.results.value.map { it.vacancyId } + tables.applications.value.values.map { it.vacancyId }
        tables.vacancies.update { old -> old.filterKeys { it in used } }
    }
}

class FakeApplicationDao(private val tables: FakeTables) : ApplicationDao {
    override fun observeAll(accountId: Long) = tables.applications.map { all ->
        all.values.filter { it.accountId == accountId }.sortedByDescending { it.updatedAt }
    }

    override fun observeVacancies(accountId: Long) =
        combine(tables.vacancies, tables.applications) { rows, all ->
            all.values.filter { it.accountId == accountId }.mapNotNull { rows[it.vacancyId] }
        }

    override fun observeVacancy(vacancyId: String) = tables.vacancies.map { it[vacancyId] }

    override suspend fun get(accountId: Long, vacancyId: String) =
        tables.applications.value[accountId to vacancyId]

    override suspend fun upsert(application: ApplicationEntity) = tables.applications.update {
        it + ((application.accountId to application.vacancyId) to application)
    }

    override suspend fun delete(accountId: Long, vacancyId: String) =
        tables.applications.update { it - (accountId to vacancyId) }
}

class FakeAccountDao(private val tables: FakeTables) : AccountDao {
    override fun observe(id: Long) = tables.accounts.map { it[id] }
    override suspend fun findByEmail(email: String) =
        tables.accounts.value.values.find { it.email == email }

    override suspend fun insert(account: AccountEntity): Long {
        val id = tables.accounts.value.size + 1L
        tables.accounts.update { it + (id to account.copy(id = id)) }
        return id
    }

    override suspend fun update(id: Long, name: String, desiredJob: String) =
        tables.accounts.update {
            it + (id to it.getValue(id).copy(name = name, desiredJob = desiredJob))
        }

    override suspend fun lastSearch(id: Long) =
        tables.history.value.filter { it.accountId == id }.maxByOrNull { it.searchedAt }?.text

    override suspend fun moveGuestApplications(id: Long) = tables.applications.update { all ->
        val moved = all.values.filter { it.accountId == 0L && (id to it.vacancyId) !in all }
        all + moved.associate { (id to it.vacancyId) to it.copy(accountId = id) }
    }

    override suspend fun moveGuestHistory(id: Long) = tables.history.update { all ->
        all.map { if (it.accountId == 0L) it.copy(accountId = id) else it }
    }

    override suspend fun deleteApplications(id: Long) =
        tables.applications.update { all -> all.filterKeys { it.first != id } }

    override suspend fun deleteHistory(id: Long) =
        tables.history.update { all -> all.filter { it.accountId != id } }

    override suspend fun delete(id: Long) = tables.accounts.update { it - id }
}

class FakeSearchHistoryDao(private val tables: FakeTables) : SearchHistoryDao {
    override fun observeRecent(accountId: Long, limit: Int) = tables.history.map { all ->
        all.filter { it.accountId == accountId }
            .sortedByDescending { it.searchedAt }.take(limit).map { it.text }
    }

    override suspend fun upsert(search: SearchHistoryEntity) = tables.history.update { all ->
        all.filterNot { it.accountId == search.accountId && it.text == search.text } + search
    }

    override suspend fun clear(accountId: Long) =
        tables.history.update { all -> all.filter { it.accountId != accountId } }
}
