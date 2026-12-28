package com.example.jobradar.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import com.example.jobradar.R
import com.example.jobradar.model.ApplicationStatus
import com.example.jobradar.model.AuthError
import com.example.jobradar.model.Level
import com.example.jobradar.model.LoadError
import com.example.jobradar.model.Salary
import com.example.jobradar.model.SourceId
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@get:StringRes
val ApplicationStatus.label: Int
    get() = when (this) {
        ApplicationStatus.SAVED -> R.string.status_saved
        ApplicationStatus.APPLIED -> R.string.status_applied
        ApplicationStatus.INTERVIEW -> R.string.status_interview
        ApplicationStatus.OFFER -> R.string.status_offer
        ApplicationStatus.REJECTED -> R.string.status_rejected
    }

@get:StringRes
val Level.label: Int
    get() = when (this) {
        Level.JUNIOR -> R.string.level_junior
        Level.MIDDLE -> R.string.level_middle
        Level.SENIOR -> R.string.level_senior
        Level.LEAD -> R.string.level_lead
    }

@get:StringRes
val SourceId.label: Int
    get() = when (this) {
        SourceId.HIMALAYAS -> R.string.source_himalayas
        SourceId.EXAMPLES -> R.string.source_examples
        SourceId.HEADHUNTER -> R.string.source_hh
    }

@get:StringRes
val SourceId.shortLabel: Int
    get() = when (this) {
        SourceId.HIMALAYAS -> R.string.source_world
        SourceId.EXAMPLES -> R.string.source_kazakhstan
        SourceId.HEADHUNTER -> R.string.source_hh
    }

@get:StringRes
val AuthError.message: Int
    get() = when (this) {
        AuthError.EMPTY_NAME -> R.string.auth_empty_name
        AuthError.BAD_EMAIL -> R.string.auth_bad_email
        AuthError.SHORT_PASSWORD -> R.string.auth_short_password
        AuthError.EMAIL_TAKEN -> R.string.auth_email_taken
        AuthError.WRONG_LOGIN -> R.string.auth_wrong_login
    }

@get:StringRes
val LoadError.message: Int
    get() = when (this) {
        LoadError.NO_INTERNET -> R.string.error_no_internet
        LoadError.TIMEOUT -> R.string.error_timeout
        LoadError.SERVER -> R.string.error_server
        LoadError.TOO_MANY_REQUESTS -> R.string.error_too_many
        LoadError.NO_ACCESS -> R.string.error_no_access
        LoadError.BAD_DATA -> R.string.error_bad_data
    }

@Composable
fun salaryText(salary: Salary?): String {
    if (salary == null) return stringResource(R.string.salary_unknown)
    val sign = currencySign(salary.currency)
    val from = salary.from?.let(::formatAmount)
    val to = salary.to?.let(::formatAmount)
    return when {
        from != null && to != null && from != to ->
            stringResource(R.string.salary_range, from, to, sign)
        from != null && to == null -> stringResource(R.string.salary_from, from, sign)
        from == null && to != null -> stringResource(R.string.salary_to, to, sign)
        else -> stringResource(R.string.salary_exact, from.orEmpty(), sign)
    }
}

/** 1250000 → «1 250 000». Пробел неразрывный, чтобы сумма не переносилась на две строки. */
fun formatAmount(amount: Int): String =
    amount.toString().reversed().chunked(3).joinToString("\u00A0").reversed()

fun currencySign(code: String): String = when (code) {
    "USD" -> "$"
    "EUR" -> "€"
    "GBP" -> "£"
    "KZT" -> "₸"
    "RUR", "RUB" -> "₽"
    else -> code
}

/** Язык, который выбран в приложении. */
@Composable
private fun currentLocale(): Locale = LocalConfiguration.current.locales[0]

@Composable
fun dayText(date: Instant?): String? = date?.let { format(it, "d MMM") }

@Composable
fun dayTimeText(date: Instant?): String = date?.let { format(it, "d MMM, HH:mm") }.orEmpty()

@Composable
private fun format(date: Instant, pattern: String): String =
    DateTimeFormatter.ofPattern(pattern, currentLocale()).format(date.atZone(ZoneId.systemDefault()))

/** Стран бывает больше ста, поэтому показываем две и количество остальных. */
@Composable
fun locationText(locations: List<String>): String {
    if (locations.isEmpty()) return stringResource(R.string.location_anywhere)
    val locale = currentLocale()
    val shown = if (locations.size <= 3) locations else locations.take(2)
    val names = shown.joinToString(", ") { translateCountry(it, locale) }
    val hidden = locations.size - shown.size
    return if (hidden == 0) names else stringResource(R.string.location_more, names, hidden)
}

/** Английское название страны → двухбуквенный код. Список стран уже есть в самой Java. */
private val COUNTRY_CODES: Map<String, String> by lazy {
    Locale.getISOCountries().associateBy { Locale("", it).getDisplayCountry(Locale.ENGLISH) }
}

/** Города и незнакомые названия возвращаются без изменений. */
internal fun translateCountry(name: String, locale: Locale): String =
    COUNTRY_CODES[name]?.let { Locale("", it).getDisplayCountry(locale) } ?: name
