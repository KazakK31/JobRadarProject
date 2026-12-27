package com.example.jobradar.background

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.jobradar.JobRadarApp
import com.example.jobradar.model.LoadError
import com.example.jobradar.model.LoadResult
import com.example.jobradar.model.SearchQuery
import com.example.jobradar.withSavedLanguage
import kotlinx.coroutines.flow.first

/** Повторяет последний поиск в фоне и сообщает, если появились новые вакансии. */
class NewVacanciesWorker(
    context: Context,
    parameters: WorkerParameters,
) : CoroutineWorker(context, parameters) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as JobRadarApp).container
        val settings = container.settingsStore.settings.first()
        val query = SearchQuery(settings.source, settings.lastText)
        if (query.isBlank) return Result.success()

        // Если этот запрос ещё ни разу не загружали, «новым» будет всё. Тогда молчим.
        val isFirstLoad = container.vacancyRepository.observeInfo(query).first() == null

        return when (val result = container.vacancyRepository.refresh(query)) {
            is LoadResult.Success -> {
                if (!isFirstLoad && result.newIds.isNotEmpty()) {
                    showNewVacancies(applicationContext.withSavedLanguage(), query.text, result.newIds.size)
                }
                Result.success()
            }
            is LoadResult.Failure ->
                if (shouldRetry(result.error, runAttemptCount)) Result.retry() else Result.failure()
        }
    }
}

/** Повторять есть смысл, только если ошибка временная. Не больше трёх раз. */
internal fun shouldRetry(error: LoadError, attempt: Int): Boolean = attempt < 3 && when (error) {
    LoadError.NO_INTERNET, LoadError.TIMEOUT, LoadError.SERVER, LoadError.TOO_MANY_REQUESTS -> true
    LoadError.NO_ACCESS, LoadError.BAD_DATA -> false
}
