package com.example.jobradar.background

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

/** Ставит фоновую проверку в расписание WorkManager. */
class SearchScheduler(private val context: Context) {

    private val onlyWithInternet = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

    /** Дважды в день. Точное время выбирает Android, чтобы экономить батарею. */
    fun start() {
        val request = PeriodicWorkRequestBuilder<NewVacanciesWorker>(12, TimeUnit.HOURS)
            .setConstraints(onlyWithInternet)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.MINUTES)
            .setInitialDelay(12, TimeUnit.HOURS)
            .build()
        // Уникальное имя: сколько раз ни вызывай, задача будет одна.
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(PERIODIC, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    fun stop() {
        WorkManager.getInstance(context).cancelUniqueWork(PERIODIC)
    }

    /** Тот же Worker, но сразу. Удобно показать на защите. */
    fun checkNow() {
        val request = OneTimeWorkRequestBuilder<NewVacanciesWorker>()
            .setConstraints(onlyWithInternet)
            .build()
        WorkManager.getInstance(context)
            .enqueueUniqueWork(ONCE, ExistingWorkPolicy.REPLACE, request)
    }

    private companion object {
        const val PERIODIC = "new-vacancies"
        const val ONCE = "new-vacancies-now"
    }
}
