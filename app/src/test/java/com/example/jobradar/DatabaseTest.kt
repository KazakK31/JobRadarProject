package com.example.jobradar

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.jobradar.data.db.ApplicationEntity
import com.example.jobradar.data.db.JobDatabase
import com.example.jobradar.data.db.SearchEntity
import com.example.jobradar.data.db.toEntity
import com.example.jobradar.model.GUEST_ID
import com.example.jobradar.model.Level
import com.example.jobradar.model.Salary
import com.example.jobradar.model.Vacancy
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Настоящая база Room в памяти. Robolectric запускает её на компьютере без эмулятора. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class DatabaseTest {
    private lateinit var database: JobDatabase
    private val dao get() = database.vacancyDao()

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, JobDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() = database.close()

    private suspend fun save(vararg vacancies: Vacancy, replace: Boolean = true) =
        dao.savePage(SearchEntity("q", 0, null), vacancies.map { it.toEntity() }, replace)

    private suspend fun ids(
        minSalary: Int? = null,
        maxSalary: Int? = null,
        onlyWithSalary: Boolean = false,
        onlyKazakhstan: Boolean = false,
        level: String? = null,
        sortBySalary: Boolean = false,
    ) = dao.observeResults(
        "q", NOW.toEpochMilli(), onlyWithSalary, onlyKazakhstan, level, minSalary, maxSalary,
        "KZT", sortBySalary,
    ).first().map { it.id }

    @Test
    fun `filters work in sql`() = runBlocking {
        save(
            vacancy("low", salary = Salary(300, 500, "KZT"), level = Level.SENIOR),
            vacancy("high", salary = Salary(900, null, "KZT")),
            vacancy("none", level = Level.JUNIOR, forKazakhstan = true),
            vacancy("expired", expiresAt = NOW.minusSeconds(1)),
        )
        assertEquals(listOf("low", "high", "none"), ids())
        assertEquals(listOf("low", "high"), ids(onlyWithSalary = true))
        assertEquals(listOf("high"), ids(minSalary = 600))
        assertEquals(listOf("low", "none"), ids(maxSalary = 600))
        assertEquals(listOf("none"), ids(level = "JUNIOR"))
        assertEquals(listOf("none"), ids(onlyKazakhstan = true))
        assertEquals(listOf("high", "low", "none"), ids(sortBySalary = true))
    }

    /** База первой версии создаётся вручную, потом Room обновляет её до третьей. */
    @Test
    fun `update from version 1 keeps applications`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.openOrCreateDatabase("jobradar.db", Context.MODE_PRIVATE, null).use { old ->
            VERSION_1.forEach(old::execSQL)
            old.version = 1
        }
        val updated = JobDatabase.create(context)
        val application = updated.applicationDao().observeAll(GUEST_ID).first().single()
        val vacancy = updated.applicationDao().observeVacancies(GUEST_ID).first().single()
        updated.close()

        assertEquals("позвонить", application.note)
        assertEquals(460_000, vacancy.salaryFrom)
        assertEquals("KZT", vacancy.currency)
    }

    @Test
    fun `guest data moves into the account and does not replace it`() = runBlocking {
        save(vacancy("a"), vacancy("b"))
        val applications = database.applicationDao()
        applications.upsert(ApplicationEntity(GUEST_ID, "a", "SAVED", "гость", 2))
        applications.upsert(ApplicationEntity(GUEST_ID, "b", "SAVED", "", 1))
        applications.upsert(ApplicationEntity(7, "a", "OFFER", "аккаунт", 1))

        database.accountDao().moveGuestData(7)

        assertEquals(emptyList<ApplicationEntity>(), applications.observeAll(GUEST_ID).first())
        assertEquals(2, applications.observeAll(7).first().size)
        assertEquals("аккаунт", applications.get(7, "a")?.note)
    }

    @Test
    fun `pages keep their order`() = runBlocking {
        save(vacancy("a"), vacancy("b"))
        save(vacancy("b"), vacancy("c"), replace = false)
        assertEquals(listOf("a", "b", "c"), ids())
    }

    @Test
    fun `application keeps its vacancy in the database`() = runBlocking {
        save(vacancy("a"), vacancy("b"))
        database.applicationDao().upsert(ApplicationEntity(5, "a", "APPLIED", "note", 1))
        save(vacancy("c"))

        assertEquals(listOf("c"), ids())
        assertEquals("a", database.applicationDao().observeVacancies(5).first().single().id)
        assertEquals(null, database.applicationDao().observeVacancy("b").first())
    }
}

private val VERSION_1 = listOf(
    "CREATE TABLE vacancies (id TEXT NOT NULL, source TEXT NOT NULL, title TEXT NOT NULL, " +
        "company TEXT NOT NULL, location TEXT NOT NULL, description TEXT NOT NULL, " +
        "salaryFrom INTEGER, salaryTo INTEGER, currency TEXT, level TEXT, url TEXT NOT NULL, " +
        "publishedAt INTEGER, expiresAt INTEGER, PRIMARY KEY(id))",
    "CREATE TABLE searches (queryKey TEXT NOT NULL, updatedAt INTEGER NOT NULL, " +
        "nextPage INTEGER, PRIMARY KEY(queryKey))",
    "CREATE TABLE search_results (queryKey TEXT NOT NULL, vacancyId TEXT NOT NULL, " +
        "position INTEGER NOT NULL, PRIMARY KEY(queryKey, vacancyId), " +
        "FOREIGN KEY(queryKey) REFERENCES searches(queryKey) " +
        "ON UPDATE NO ACTION ON DELETE CASCADE, " +
        "FOREIGN KEY(vacancyId) REFERENCES vacancies(id) ON UPDATE NO ACTION ON DELETE CASCADE)",
    "CREATE INDEX index_search_results_vacancyId ON search_results (vacancyId)",
    "CREATE TABLE applications (vacancyId TEXT NOT NULL, status TEXT NOT NULL, " +
        "note TEXT NOT NULL, updatedAt INTEGER NOT NULL, PRIMARY KEY(vacancyId), " +
        "FOREIGN KEY(vacancyId) REFERENCES vacancies(id) ON UPDATE NO ACTION ON DELETE NO ACTION)",
    "INSERT INTO vacancies VALUES ('a', 'HIMALAYAS', 'Dev', 'Acme', '', '', " +
        "1000, NULL, 'USD', NULL, 'https://example.com', NULL, NULL)",
    "INSERT INTO applications VALUES ('a', 'APPLIED', 'позвонить', 1)",
)
