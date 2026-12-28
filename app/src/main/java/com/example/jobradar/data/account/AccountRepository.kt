package com.example.jobradar.data.account

import com.example.jobradar.data.db.AccountDao
import com.example.jobradar.data.db.AccountEntity
import com.example.jobradar.data.settings.SettingsStore
import com.example.jobradar.model.Account
import com.example.jobradar.model.AuthError
import com.example.jobradar.model.GUEST_ID
import java.time.Clock
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * Регистрация и вход. Аккаунты лежат в Room на этом телефоне, своего сервера у проекта нет.
 * Кто сейчас вошёл, записано в настройках: null = никто, [GUEST_ID] = гость.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AccountRepository(
    private val dao: AccountDao,
    private val settings: SettingsStore,
    private val hasher: PasswordHasher = PasswordHasher(),
    private val clock: Clock = Clock.systemUTC(),
    private val io: CoroutineDispatcher = Dispatchers.IO,
) {
    /** Чьи отклики и поиски показывать. */
    val currentId: Flow<Long> =
        settings.settings.map { it.accountId ?: GUEST_ID }.distinctUntilChanged()

    /** Текущий аккаунт. Для гостя null. */
    val current: Flow<Account?> = currentId.flatMapLatest { id ->
        if (id == GUEST_ID) flowOf(null) else dao.observe(id).map { it?.toModel() }
    }

    /** Возвращает ошибку или null, если всё получилось. */
    suspend fun register(
        name: String,
        email: String,
        password: String,
        desiredJob: String,
    ): AuthError? = withContext(io) {
        val login = email.normalized()
        when {
            name.isBlank() -> AuthError.EMPTY_NAME
            !EMAIL.matches(login) -> AuthError.BAD_EMAIL
            password.length < MIN_PASSWORD -> AuthError.SHORT_PASSWORD
            dao.findByEmail(login) != null -> AuthError.EMAIL_TAKEN
            else -> {
                val salt = hasher.newSalt()
                val id = dao.insert(
                    AccountEntity(
                        name = name.trim(),
                        email = login,
                        salt = salt,
                        passwordHash = hasher.hash(password, salt),
                        desiredJob = desiredJob.trim(),
                        createdAt = clock.millis(),
                    ),
                )
                enter(id, desiredJob.trim())
                null
            }
        }
    }

    suspend fun login(email: String, password: String): AuthError? = withContext(io) {
        val account = dao.findByEmail(email.normalized())
        // Не говорим, что именно неверно: так нельзя узнать, чья почта зарегистрирована.
        if (account == null || !hasher.matches(password, account.salt, account.passwordHash)) {
            AuthError.WRONG_LOGIN
        } else {
            enter(account.id, dao.lastSearch(account.id) ?: account.desiredJob)
            null
        }
    }

    suspend fun continueAsGuest() = settings.setAccount(GUEST_ID, startSearch = null)

    /** Данные аккаунта остаются в базе, после входа они снова появятся. */
    suspend fun logout() = settings.setAccount(null, startSearch = null)

    suspend fun update(name: String, desiredJob: String): AuthError? {
        if (name.isBlank()) return AuthError.EMPTY_NAME
        dao.update(currentId.first(), name.trim(), desiredJob.trim())
        return null
    }

    /** Удаляет аккаунт вместе с его откликами и историей поиска. */
    suspend fun deleteCurrent() {
        val id = currentId.first()
        if (id == GUEST_ID) return
        logout()
        dao.deleteWithData(id)
    }

    /** Всё, что человек сохранил как гость, переходит в его аккаунт. */
    private suspend fun enter(id: Long, startSearch: String) {
        dao.moveGuestData(id)
        settings.setAccount(id, startSearch.ifBlank { null })
    }

    private fun String.normalized() = trim().lowercase()

    private fun AccountEntity.toModel() = Account(id, name, email, desiredJob)

    companion object {
        const val MIN_PASSWORD = 6
        private val EMAIL = Regex("[^\\s@]+@[^\\s@]+\\.[^\\s@.]{2,}")
    }
}
