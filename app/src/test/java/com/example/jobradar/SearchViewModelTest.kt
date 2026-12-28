package com.example.jobradar

import com.example.jobradar.data.account.AccountRepository
import com.example.jobradar.data.account.PasswordHasher
import com.example.jobradar.data.account.SearchHistoryRepository
import com.example.jobradar.data.repository.ApplicationRepository
import com.example.jobradar.data.repository.VacancyRepository
import com.example.jobradar.feature.search.SearchContent
import com.example.jobradar.feature.search.SearchViewModel
import com.example.jobradar.model.LoadError
import com.example.jobradar.model.Salary
import com.example.jobradar.model.VacancyFilter
import java.io.IOException
import java.time.Clock
import java.time.ZoneOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {
    private val source = FakeSource()
    private val settings = FakeSettings()
    private val isOnline = MutableStateFlow(true)

    /** viewModelScope работает на Main, а в обычном тесте главного потока Android нет. */
    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val tables = FakeTables()
    private val clock = Clock.fixed(NOW, ZoneOffset.UTC)
    private val accounts = AccountRepository(
        FakeAccountDao(tables), settings, PasswordHasher(iterations = 1), clock,
        Dispatchers.Unconfined,
    )

    private fun createViewModel(): SearchViewModel {
        return SearchViewModel(
            VacancyRepository(
                listOf(source), FakeVacancyDao(tables), TEST_RATES, clock,
                Dispatchers.Unconfined,
            ),
            ApplicationRepository(FakeApplicationDao(tables), accounts.currentId, clock),
            settings,
            accounts,
            SearchHistoryRepository(FakeSearchHistoryDao(tables), accounts.currentId, clock),
            isOnline,
        )
    }

    private suspend fun SearchViewModel.waitFor(content: SearchContent) =
        uiState.first { it.content == content && !it.isLoading }

    @Test
    fun `starts with the last search`() = runTest {
        source.pages = listOf(listOf(vacancy("a")))
        val state = createViewModel().waitFor(SearchContent.LIST)
        assertEquals("Kotlin", state.text)
        assertEquals(listOf("Kotlin" to 1), source.requests)
    }

    @Test
    fun `typing sends one request, not one per letter`() = runTest {
        source.pages = listOf(listOf(vacancy("a")))
        val viewModel = createViewModel()
        viewModel.waitFor(SearchContent.LIST)

        listOf("J", "Ja", "Jav", "Java").forEach(viewModel::onTextChange)
        viewModel.uiState.first { it.text == "Java" && it.content == SearchContent.LIST && !it.isLoading }

        assertEquals(listOf("Kotlin" to 1, "Java" to 1), source.requests)
        assertEquals("Java", settings.current.lastText)
    }

    @Test
    fun `first start without internet shows an error, retry helps`() = runTest {
        source.error = IOException()
        val viewModel = createViewModel()
        assertEquals(LoadError.NO_INTERNET, viewModel.waitFor(SearchContent.ERROR).error)

        source.error = null
        source.pages = listOf(listOf(vacancy("a")))
        viewModel.refresh()
        assertNull(viewModel.waitFor(SearchContent.LIST).error)
    }

    @Test
    fun `lost internet keeps the list and adds a message`() = runTest {
        source.pages = listOf(listOf(vacancy("a")))
        val viewModel = createViewModel()
        viewModel.waitFor(SearchContent.LIST)

        source.error = IOException()
        viewModel.refresh()
        val state = viewModel.uiState.first { it.error != null }
        assertEquals(SearchContent.LIST, state.content)
        assertEquals(1, state.vacancies.size)
    }

    @Test
    fun `salary filter works on the saved list without a new request`() = runTest {
        source.pages = listOf(
            listOf(
                vacancy("rich", salary = Salary(5000, 7000, "USD")),
                vacancy("poor", salary = Salary(1000, 2000, "USD")),
                vacancy("unknown"),
            ),
        )
        val viewModel = createViewModel()
        viewModel.waitFor(SearchContent.LIST)

        viewModel.onFilterChange(VacancyFilter(minSalary = 3_000_000, maxSalary = null))
        val state = viewModel.uiState.first { it.vacancies.size == 1 }
        assertEquals("rich", state.vacancies.single().vacancy.id)

        viewModel.onFilterChange(VacancyFilter(minSalary = 9_000_000))
        viewModel.waitFor(SearchContent.FILTERED_OUT)
        assertEquals(1, source.requests.size)
    }

    @Test
    fun `when the internet returns the search repeats by itself`() = runTest {
        isOnline.value = false
        source.error = IOException()
        val viewModel = createViewModel()
        viewModel.waitFor(SearchContent.ERROR)

        source.error = null
        source.pages = listOf(listOf(vacancy("a")))
        isOnline.value = true
        assertNull(viewModel.waitFor(SearchContent.LIST).error)
    }

    @Test
    fun `offline search shows saved vacancies for a new text`() = runTest {
        source.pages = listOf(listOf(vacancy("a", title = "Kotlin and Java")))
        val viewModel = createViewModel()
        viewModel.waitFor(SearchContent.LIST)

        source.error = IOException()
        viewModel.onTextChange("java")
        val state = viewModel.uiState.first { it.text == "java" && it.error != null }
        assertEquals(SearchContent.LIST, state.content)
        assertNull(state.updatedAt)
    }

    @Test
    fun `list can be sorted by salary`() = runTest {
        source.pages = listOf(
            listOf(
                vacancy("unknown"),
                vacancy("poor", salary = Salary(1000, null, "USD")),
                vacancy("rich", salary = Salary(5000, null, "USD")),
            ),
        )
        val viewModel = createViewModel()
        viewModel.waitFor(SearchContent.LIST)
        viewModel.onFilterChange(VacancyFilter(sortBySalary = true, maxSalary = null))
        val state = viewModel.uiState.first { it.vacancies.first().vacancy.id == "rich" }
        assertEquals(listOf("rich", "poor", "unknown"), state.vacancies.map { it.vacancy.id })
    }

    @Test
    fun `after sign up the search starts with the desired job`() = runTest {
        source.pages = listOf(listOf(vacancy("a")))
        val viewModel = createViewModel()
        viewModel.waitFor(SearchContent.LIST)

        accounts.register("Асель", "asel@mail.com", "secret1", "Android")
        val state = viewModel.uiState.first {
            it.userName != null && it.text == "Android" && !it.isLoading
        }
        assertEquals("Асель", state.userName)
        assertEquals("Android" to 1, source.requests.last())
    }

    @Test
    fun `useful searches are remembered without repeats`() = runTest {
        source.pages = listOf(listOf(vacancy("a")))
        val viewModel = createViewModel()
        viewModel.waitFor(SearchContent.LIST)
        viewModel.rememberSearch()
        viewModel.rememberSearch()
        assertEquals(listOf("Kotlin"), viewModel.uiState.first { it.recent.isNotEmpty() }.recent)
    }

    @Test
    fun `empty answer and empty text have different messages`() = runTest {
        source.pages = listOf(emptyList())
        val viewModel = createViewModel()
        val emptyAnswerState = viewModel.waitFor(SearchContent.NOTHING_FOUND)

        viewModel.onTextChange("")
        val emptyTextState = viewModel.waitFor(SearchContent.TYPE_SOMETHING)

        assertNotEquals(emptyAnswerState.content, emptyTextState.content)
        advanceUntilIdle()
    }

    @Test
    fun `second tap on the heart removes it`() = runTest {
        source.pages = listOf(listOf(vacancy("a")))
        val viewModel = createViewModel()
        viewModel.onFavoriteClick(viewModel.waitFor(SearchContent.LIST).vacancies.single())
        val saved = viewModel.uiState.first { it.vacancies.singleOrNull()?.application != null }
        assertNotNull(saved.vacancies.single().application)

        viewModel.onFavoriteClick(saved.vacancies.single())
        viewModel.uiState.first { it.vacancies.single().application == null }
    }
}
