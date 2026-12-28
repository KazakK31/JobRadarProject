package com.example.jobradar

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

enum class Language(val code: String, val short: String, val title: String) {
    KAZAKH("kk", "ҚАЗ", "Қазақша"),
    RUSSIAN("ru", "РУС", "Русский"),
    ENGLISH("en", "ENG", "English"),
}

private const val PREFS = "language"
private const val KEY = "code"

/**
 * Язык хранится в SharedPreferences, а не в DataStore: он нужен сразу,
 * ещё до создания экрана, а DataStore читается только из корутины.
 */
fun Context.saveLanguage(language: Language) {
    getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, language.code).apply()
}

/** Возвращает Context, который берёт строки на выбранном языке (values-kk, values, values-en). */
fun Context.withSavedLanguage(): Context {
    // Пока язык не выбран, Android сам подбирает его по языку телефона.
    val code = getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null) ?: return this
    val configuration = Configuration(resources.configuration)
    configuration.setLocale(Locale.forLanguageTag(code))
    return createConfigurationContext(configuration)
}
