package com.example.jobradar

import android.content.Context
import com.example.jobradar.background.SearchScheduler
import com.example.jobradar.data.account.AccountRepository
import com.example.jobradar.data.account.SearchHistoryRepository
import com.example.jobradar.data.db.JobDatabase
import com.example.jobradar.data.network.ExampleSource
import com.example.jobradar.data.network.HeadHunterSource
import com.example.jobradar.data.network.HimalayasSource
import com.example.jobradar.data.network.NetworkModule
import com.example.jobradar.data.network.NetworkMonitor
import com.example.jobradar.data.repository.ApplicationRepository
import com.example.jobradar.data.repository.RatesRepository
import com.example.jobradar.data.repository.VacancyRepository
import com.example.jobradar.data.settings.DataStoreSettings
import com.example.jobradar.data.settings.SettingsStore

/** Ручное внедрение зависимостей: все общие объекты создаются здесь один раз. */
class AppContainer(context: Context) {
    private val database = JobDatabase.create(context)
    private val network = NetworkModule(BuildConfig.HH_TOKEN, BuildConfig.HH_CONTACT)

    val hasHhToken: Boolean = BuildConfig.HH_TOKEN.isNotBlank()

    val vacancyRepository = VacancyRepository(
        sources = listOf(
            HimalayasSource(network.himalayasApi()),
            ExampleSource {
                context.assets.open("example_vacancies.json").bufferedReader().use { it.readText() }
            },
            HeadHunterSource(network.headHunterApi()),
        ),
        dao = database.vacancyDao(),
        rates = RatesRepository(network.exchangeApi(), database.rateDao()),
    )
    val settingsStore: SettingsStore = DataStoreSettings(context)
    val accountRepository = AccountRepository(database.accountDao(), settingsStore)
    val applicationRepository =
        ApplicationRepository(database.applicationDao(), accountRepository.currentId)
    val searchHistory =
        SearchHistoryRepository(database.searchHistoryDao(), accountRepository.currentId)
    val networkMonitor = NetworkMonitor(context)
    val searchScheduler = SearchScheduler(context)
}
