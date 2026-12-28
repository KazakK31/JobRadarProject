package com.example.jobradar.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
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
        SourceId.HEADHUNTER -> R.string.source_hh
        SourceId.EXAMPLES -> R.string.source_examples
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

private val DAY = DateTimeFormatter.ofPattern("d MMM", Locale.forLanguageTag("ru"))
private val DAY_TIME = DateTimeFormatter.ofPattern("d MMM, HH:mm", Locale.forLanguageTag("ru"))

fun Instant.toDay(): String = DAY.format(atZone(ZoneId.systemDefault()))
fun Instant.toDayTime(): String = DAY_TIME.format(atZone(ZoneId.systemDefault()))

@get:StringRes
val AuthError.message: Int
    get() = when (this) {
        AuthError.EMPTY_NAME -> R.string.auth_empty_name
        AuthError.BAD_EMAIL -> R.string.auth_bad_email
        AuthError.SHORT_PASSWORD -> R.string.auth_short_password
        AuthError.EMAIL_TAKEN -> R.string.auth_email_taken
        AuthError.WRONG_LOGIN -> R.string.auth_wrong_login
    }

/** Translate country names only; preserve cities and unrecognised locations. */
private val countryCodesByEnglishName: Map<String, String> by lazy {
    Locale.getISOCountries().associateBy { code ->
        Locale("", code).getDisplayCountry(Locale.ENGLISH).lowercase(Locale.ROOT)
    }
}

fun translateCountry(name: String, locale: Locale): String {
    val code = countryCodesByEnglishName[name.trim().lowercase(Locale.ROOT)] ?: return name
    return Locale("", code).getDisplayCountry(locale).ifBlank { name }
}
