package com.example.jobradar.data.repository

import com.example.jobradar.data.db.RateDao
import com.example.jobradar.data.db.RateEntity
import com.example.jobradar.data.network.ExchangeApi
import com.example.jobradar.model.Salary
import com.example.jobradar.model.TENGE
import com.example.jobradar.model.Vacancy
import java.time.Clock
import java.time.Duration
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException

/** Сколько тенге стоит единица каждой валюты. */
fun interface TengeRates {
    suspend fun get(): Map<String, Double>
}

/**
 * Берёт курс из Room, если ему меньше суток, иначе скачивает новый.
 * Не скачался: подойдёт старый, а если его нет, то примерный курс из приложения.
 */
class RatesRepository(
    private val api: ExchangeApi,
    private val dao: RateDao,
    private val clock: Clock = Clock.systemUTC(),
) : TengeRates {

    override suspend fun get(): Map<String, Double> {
        val saved = dao.getAll()
        val oldest = saved.minOfOrNull { it.updatedAt } ?: 0
        if (clock.millis() - oldest < MAX_AGE) return saved.toMap()

        return try {
            val fresh = api.latest().rates.orEmpty().mapNotNull { (currency, perTenge) ->
                if (perTenge == null || perTenge <= 0) return@mapNotNull null
                RateEntity(currency, 1 / perTenge, clock.millis())
            }
            dao.upsertAll(fresh)
            fresh.toMap().ifEmpty { saved.toMap().ifEmpty { APPROXIMATE } }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Без курса вакансии всё равно нужно показать, поэтому ошибку не бросаем дальше.
            saved.toMap().ifEmpty { APPROXIMATE }
        }
    }

    private fun List<RateEntity>.toMap() = associate { it.currency to it.tengePerUnit }

    private companion object {
        val MAX_AGE = Duration.ofDays(1).toMillis()

        /** Курс на декабрь 2026 года. */
        val APPROXIMATE = mapOf("USD" to 460.0, "EUR" to 491.0, "GBP" to 588.0, "RUB" to 5.6)
    }
}

/** Пересчитывает зарплату в тенге и округляет до тысяч. Неизвестную валюту не трогает. */
fun Vacancy.withSalaryInTenge(rates: Map<String, Double>): Vacancy {
    val salary = salary ?: return this
    if (salary.currency == TENGE) return this
    // hh.ru называет рубль старым кодом RUR.
    val rate = rates[if (salary.currency == "RUR") "RUB" else salary.currency] ?: return this
    fun convert(amount: Int?) = amount?.let { (it * rate / 1000).roundToInt() * 1000 }
    return copy(salary = Salary(convert(salary.from), convert(salary.to), TENGE))
}
