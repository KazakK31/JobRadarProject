package com.example.jobradar.data.account

import com.example.jobradar.data.db.SearchHistoryDao
import com.example.jobradar.data.db.SearchHistoryEntity
import java.time.Clock
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest

/** Недавние поиски. У каждого аккаунта свои. */
@OptIn(ExperimentalCoroutinesApi::class)
class SearchHistoryRepository(
    private val dao: SearchHistoryDao,
    private val accountId: Flow<Long>,
    private val clock: Clock = Clock.systemUTC(),
) {
    val recent: Flow<List<String>> = accountId.flatMapLatest { dao.observeRecent(it, LIMIT) }

    suspend fun add(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        dao.upsert(SearchHistoryEntity(accountId.first(), clean, clock.millis()))
    }

    suspend fun clear() = dao.clear(accountId.first())

    private companion object {
        const val LIMIT = 6
    }
}
