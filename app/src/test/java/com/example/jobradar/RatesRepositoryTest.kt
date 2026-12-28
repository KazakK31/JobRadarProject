package com.example.jobradar

import com.example.jobradar.data.db.RateDao
import com.example.jobradar.data.db.RateEntity
import com.example.jobradar.data.network.ExchangeApi
import com.example.jobradar.data.network.RatesResponse
import com.example.jobradar.data.repository.RatesRepository
import java.io.IOException
import java.time.Clock
import java.time.Duration
import java.time.ZoneOffset
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class RatesRepositoryTest {
    private var saved = emptyList<RateEntity>()
    private var requests = 0
    private var answer: () -> RatesResponse = { RatesResponse(mapOf("USD" to 0.002, "XXX" to null)) }

    private val dao = object : RateDao {
        override suspend fun getAll() = saved
        override suspend fun upsertAll(rates: List<RateEntity>) {
            saved = rates
        }
    }
    private val api = object : ExchangeApi {
        override suspend fun latest(): RatesResponse {
            requests++
            return answer()
        }
    }

    private fun repository(daysLater: Long = 0) = RatesRepository(
        api, dao, Clock.fixed(NOW.plus(Duration.ofDays(daysLater)), ZoneOffset.UTC),
    )

    @Test
    fun `rate is downloaded once a day`() = runTest {
        assertEquals(mapOf("USD" to 500.0), repository().get())
        repository().get()
        assertEquals(1, requests)
        repository(daysLater = 2).get()
        assertEquals(2, requests)
    }

    @Test
    fun `without internet the old rate is used`() = runTest {
        repository().get()
        answer = { throw IOException() }
        assertEquals(500.0, repository(daysLater = 5).get()["USD"])
    }

    @Test
    fun `without internet and saved rate an approximate one is used`() = runTest {
        answer = { throw IOException() }
        assertEquals(460.0, repository().get()["USD"])
    }
}
