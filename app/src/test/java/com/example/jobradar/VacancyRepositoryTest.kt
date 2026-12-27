package com.example.jobradar

import com.example.jobradar.data.network.BadDataException
import com.example.jobradar.data.repository.ApplicationRepository
import com.example.jobradar.data.repository.VacancyRepository
import com.example.jobradar.model.ApplicationStatus
import com.example.jobradar.model.GUEST_ID
import com.example.jobradar.model.LoadError
import com.example.jobradar.model.LoadResult
import com.example.jobradar.model.Salary
import com.example.jobradar.model.SearchQuery
import com.example.jobradar.model.SourceId
import com.example.jobradar.model.VacancyFilter
import java.io.IOException
import java.net.SocketTimeoutException
import java.time.Clock
import java.time.ZoneOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VacancyRepositoryTest {
    private val tables = FakeTables()
    private val source = FakeSource()
    private val clock = Clock.fixed(NOW, ZoneOffset.UTC)
    private val repository =
        VacancyRepository(
            listOf(source), FakeVacancyDao(tables), TEST_RATES, clock, Dispatchers.Unconfined,
        )
    private val applications = ApplicationRepository(FakeApplicationDao(tables), flowOf(GUEST_ID), clock)
    private val query = SearchQuery(SourceId.HIMALAYAS, "Kotlin")

    private suspend fun shownIds() =
        repository.observeVacancies(query, VacancyFilter()).first().map { it.id }

    @Test
    fun `loaded vacancies are saved and shown from the database`() = runTest {
        source.pages = listOf(listOf(vacancy("a"), vacancy("b")))

        assertEquals(LoadResult.Success(setOf("a", "b")), repository.refresh(query))
        assertEquals(listOf("a", "b"), shownIds())
        assertEquals(NOW, repository.observeInfo(query).first()?.updatedAt)
    }

    @Test
    fun `without internet the saved vacancies stay`() = runTest {
        source.pages = listOf(listOf(vacancy("a")))
        repository.refresh(query)

        source.error = IOException("no network")
        assertEquals(LoadResult.Failure(LoadError.NO_INTERNET), repository.refresh(query))
        assertEquals(listOf("a"), shownIds())
    }

    @Test
    fun `timeout and broken answer have their own reasons`() = runTest {
        source.error = SocketTimeoutException()
        assertEquals(LoadResult.Failure(LoadError.TIMEOUT), repository.refresh(query))
        source.error = BadDataException("no jobs")
        assertEquals(LoadResult.Failure(LoadError.BAD_DATA), repository.refresh(query))
    }

    @Test
    fun `empty answer is a success with an empty list`() = runTest {
        source.pages = listOf(emptyList())
        assertEquals(LoadResult.Success(emptySet()), repository.refresh(query))
        assertEquals(emptyList<String>(), shownIds())
    }

    @Test
    fun `next page is added to the end and then paging stops`() = runTest {
        source.pages = listOf(listOf(vacancy("a")), listOf(vacancy("a"), vacancy("b")))
        repository.refresh(query)
        repository.loadMore(query)

        assertEquals(listOf("a", "b"), shownIds())
        assertNull(repository.observeInfo(query).first()?.nextPage)

        repository.loadMore(query)
        assertEquals(2, source.requests.size)
    }

    @Test
    fun `refresh reports only new vacancies`() = runTest {
        source.pages = listOf(listOf(vacancy("a")))
        repository.refresh(query)
        source.pages = listOf(listOf(vacancy("new"), vacancy("a")))
        assertEquals(LoadResult.Success(setOf("new")), repository.refresh(query))
    }

    @Test
    fun `vacancy with an application survives when it leaves the search`() = runTest {
        source.pages = listOf(listOf(vacancy("a"), vacancy("b")))
        repository.refresh(query)
        applications.setStatus("a", ApplicationStatus.APPLIED)

        source.pages = listOf(listOf(vacancy("c")))
        repository.refresh(query)

        assertEquals(setOf("a", "c"), tables.vacancies.value.keys)
        assertEquals(listOf("a"), applications.observeAll().first().map { it.vacancy.id })
    }

    @Test
    fun `salary in dollars is saved in tenge`() = runTest {
        source.pages = listOf(listOf(vacancy("a", salary = Salary(3001, null, "USD"))))
        repository.refresh(query)
        val saved = repository.observeVacancies(query, VacancyFilter.NONE).first().single()
        assertEquals(Salary(1_501_000, null, "KZT"), saved.salary)
    }

    @Test
    fun `very high salaries are hidden until the limit is removed`() = runTest {
        source.pages = listOf(
            listOf(
                vacancy("normal", salary = Salary(500_000, 700_000, "KZT")),
                vacancy("huge", salary = Salary(1_000_000, 4_000_000, "KZT")),
                vacancy("unknown"),
            ),
        )
        repository.refresh(query)
        assertEquals(listOf("normal", "unknown"), shownIds())
        assertEquals(3, repository.observeVacancies(query, VacancyFilter.NONE).first().size)
    }

    @Test
    fun `without internet a new search looks among saved vacancies`() = runTest {
        source.pages = listOf(listOf(vacancy("a", title = "Kotlin Developer"), vacancy("b", title = "QA")))
        repository.refresh(query)

        val offline = SearchQuery(SourceId.HIMALAYAS, "developer kotlin")
        val found = repository.observeSaved(offline, VacancyFilter()).first()
        assertEquals(listOf("a"), found.map { it.id })
    }

    @Test
    fun `postponed response keeps an application that already exists`() = runTest {
        applications.saveForLater("a")
        assertEquals("SAVED", tables.applications.value[GUEST_ID to "a"]?.status)
        applications.setStatus("a", ApplicationStatus.OFFER)
        applications.saveForLater("a")
        assertEquals("OFFER", tables.applications.value[GUEST_ID to "a"]?.status)
    }

    @Test
    fun `respond button does not reset a later stage`() = runTest {
        source.pages = listOf(listOf(vacancy("a")))
        repository.refresh(query)
        applications.markApplied("a")
        assertEquals("APPLIED", tables.applications.value[GUEST_ID to "a"]?.status)

        applications.setStatus("a", ApplicationStatus.OFFER)
        applications.markApplied("a")
        assertEquals("OFFER", tables.applications.value[GUEST_ID to "a"]?.status)
    }

    @Test
    fun `status and note do not erase each other`() = runTest {
        source.pages = listOf(listOf(vacancy("a")))
        repository.refresh(query)

        applications.setNote("a", "  позвонить  ")
        assertEquals(
            ApplicationStatus.SAVED,
            applications.observeVacancy("a").first()?.application?.status,
        )
        applications.setStatus("a", ApplicationStatus.INTERVIEW)

        val application = applications.observeVacancy("a").first()?.application
        assertEquals("позвонить", application?.note)
        assertEquals(ApplicationStatus.INTERVIEW, application?.status)
    }

    @Test
    fun `the same words in another case use the same cache`() {
        assertEquals(query.key, SearchQuery(SourceId.HIMALAYAS, "  KOTLIN ").key)
    }
}
