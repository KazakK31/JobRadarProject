package com.example.jobradar

import com.example.jobradar.data.account.AccountRepository
import com.example.jobradar.data.account.PasswordHasher
import com.example.jobradar.data.db.ApplicationEntity
import com.example.jobradar.data.repository.ApplicationRepository
import com.example.jobradar.model.ApplicationStatus
import com.example.jobradar.model.AuthError
import com.example.jobradar.model.GUEST_ID
import java.time.Clock
import java.time.ZoneOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountRepositoryTest {
    private val tables = FakeTables()
    private val settings = FakeSettings()
    private val clock = Clock.fixed(NOW, ZoneOffset.UTC)
    private val accounts = AccountRepository(
        FakeAccountDao(tables), settings, PasswordHasher(iterations = 10), clock,
        Dispatchers.Unconfined,
    )
    private val applications =
        ApplicationRepository(FakeApplicationDao(tables), accounts.currentId, clock)

    private suspend fun register(email: String = "asel@mail.com") =
        accounts.register("Асель", email, "secret1", "Android")

    @Test
    fun `sign up signs the user in`() = runTest {
        assertNull(register(" Asel@Mail.com "))
        val account = accounts.current.first()
        assertEquals("asel@mail.com", account?.email)
        assertEquals("Android", settings.current.lastText)
    }

    @Test
    fun `wrong data is explained`() = runTest {
        assertEquals(AuthError.EMPTY_NAME, accounts.register(" ", "a@b.kz", "secret1", ""))
        assertEquals(AuthError.BAD_EMAIL, accounts.register("A", "a@b", "secret1", ""))
        assertEquals(AuthError.SHORT_PASSWORD, accounts.register("A", "a@b.kz", "12345", ""))
        register()
        assertEquals(AuthError.EMAIL_TAKEN, register("ASEL@mail.com"))
        assertEquals(AuthError.WRONG_LOGIN, accounts.login("asel@mail.com", "wrong"))
        assertEquals(AuthError.WRONG_LOGIN, accounts.login("nobody@mail.com", "secret1"))
    }

    @Test
    fun `password is not stored as text`() = runTest {
        register()
        val saved = tables.accounts.value.values.single()
        assertFalse(saved.toString().contains("secret1"))

        val hasher = PasswordHasher(iterations = 10)
        val salt = hasher.newSalt()
        assertTrue(hasher.matches("secret1", salt, hasher.hash("secret1", salt)))
        assertNotEquals(hasher.hash("secret1", salt), hasher.hash("secret1", hasher.newSalt()))
    }

    @Test
    fun `accounts do not see each other's applications`() = runTest {
        register()
        applications.setStatus("a", ApplicationStatus.APPLIED)
        accounts.logout()
        register("second@mail.com")
        assertTrue(applications.byVacancy.first().isEmpty())

        accounts.login("asel@mail.com", "secret1")
        assertEquals(setOf("a"), applications.byVacancy.first().keys)
    }

    @Test
    fun `guest applications move into the new account`() = runTest {
        accounts.continueAsGuest()
        applications.setStatus("a", ApplicationStatus.SAVED)
        register()
        assertEquals(setOf("a"), applications.byVacancy.first().keys)
        assertTrue(tables.applications.value.keys.none { it.first == GUEST_ID })
    }

    @Test
    fun `deleting the account removes its data only`() = runTest {
        register()
        applications.setStatus("a", ApplicationStatus.SAVED)
        FakeApplicationDao(tables).upsert(ApplicationEntity(99, "b", "SAVED", "", 1))

        accounts.deleteCurrent()

        assertNull(settings.current.accountId)
        assertTrue(tables.accounts.value.isEmpty())
        assertEquals(setOf(99L to "b"), tables.applications.value.keys)
    }
}
