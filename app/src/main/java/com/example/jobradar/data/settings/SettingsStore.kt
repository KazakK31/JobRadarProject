package com.example.jobradar.data.settings

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.jobradar.model.SourceId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class AppSettings(
    /** null: никто не вошёл, 0: гость, иначе номер аккаунта. */
    val accountId: Long? = null,
    val source: SourceId = SourceId.HIMALAYAS,
    val lastText: String = "Kotlin",
    val notificationsOn: Boolean = false,
)

/** Интерфейс нужен, чтобы в тестах подставить настройки без Android. */
interface SettingsStore {
    val settings: Flow<AppSettings>

    /** [startSearch]: с чего начать поиск. null оставляет прежний текст. */
    suspend fun setAccount(accountId: Long?, startSearch: String?)
    suspend fun setSource(source: SourceId)
    suspend fun setLastText(text: String)
    suspend fun setNotificationsOn(isOn: Boolean)
}

private val Context.dataStore by preferencesDataStore(name = "settings")

class DataStoreSettings(private val context: Context) : SettingsStore {

    override val settings: Flow<AppSettings> = context.dataStore.data.map { saved ->
        val defaults = AppSettings()
        AppSettings(
            accountId = saved[ACCOUNT],
            source = SourceId.entries.find { it.name == saved[SOURCE] } ?: defaults.source,
            lastText = saved[LAST_TEXT] ?: defaults.lastText,
            notificationsOn = saved[NOTIFICATIONS] ?: defaults.notificationsOn,
        )
    }

    /** Одна запись вместо двух: экран не увидит новый аккаунт со старым запросом. */
    override suspend fun setAccount(accountId: Long?, startSearch: String?) {
        context.dataStore.edit {
            if (accountId == null) it.remove(ACCOUNT) else it[ACCOUNT] = accountId
            if (startSearch != null) it[LAST_TEXT] = startSearch
        }
    }

    override suspend fun setSource(source: SourceId) {
        context.dataStore.edit { it[SOURCE] = source.name }
    }

    override suspend fun setLastText(text: String) {
        context.dataStore.edit { it[LAST_TEXT] = text }
    }

    override suspend fun setNotificationsOn(isOn: Boolean) {
        context.dataStore.edit { it[NOTIFICATIONS] = isOn }
    }

    private companion object {
        val ACCOUNT = longPreferencesKey("account")
        val SOURCE = stringPreferencesKey("source")
        val LAST_TEXT = stringPreferencesKey("last_text")
        val NOTIFICATIONS = booleanPreferencesKey("notifications")
    }
}
