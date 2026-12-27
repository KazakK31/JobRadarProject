package com.example.jobradar.data.network

import com.example.jobradar.model.Level
import com.example.jobradar.model.Salary
import com.example.jobradar.model.SourceId
import com.example.jobradar.model.Vacancy
import java.time.Instant
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import kotlin.math.roundToInt

/** Без id, названия или ссылки вакансия бесполезна, поэтому такую пропускаем (null). */
fun HimalayasJob.toVacancy(): Vacancy? {
    val countries = locationRestrictions.orEmpty().filterNotNull()
    val link = applicationLink ?: guid
    if (guid.isNullOrBlank() || title.isNullOrBlank() || link.isNullOrBlank()) return null
    return Vacancy(
        id = guid,
        source = SourceId.HIMALAYAS,
        title = title.trim(),
        company = companyName.orEmpty(),
        logoUrl = companyLogo?.ifBlank { null },
        locations = countries,
        description = htmlToText(description ?: excerpt.orEmpty()),
        salary = monthlySalary(minSalary, maxSalary, currency, salaryPeriod),
        level = himalayasLevel(seniority.orEmpty().filterNotNull()),
        isRemote = true, // на Himalayas только удалённая работа
        forKazakhstan = countries.isEmpty() || "Kazakhstan" in countries,
        url = link,
        publishedAt = pubDate?.let(Instant::ofEpochSecond),
        expiresAt = expiryDate?.let(Instant::ofEpochSecond),
    )
}

/** Учебные примеры записаны в том же формате, что и ответ hh.ru, поэтому маппер общий. */
fun HhVacancy.toVacancy(source: SourceId = SourceId.HEADHUNTER): Vacancy? {
    if (id.isNullOrBlank() || name.isNullOrBlank()) return null
    if (source == SourceId.HEADHUNTER && url.isNullOrBlank()) return null
    return Vacancy(
        id = if (source == SourceId.HEADHUNTER) "hh:$id" else "example:$id",
        source = source,
        title = name.trim(),
        company = employer?.name.orEmpty(),
        logoUrl = employer?.logos?.let { it["240"] ?: it["90"] },
        locations = listOfNotNull(area?.name),
        description = htmlToText(
            listOfNotNull(snippet?.responsibility, snippet?.requirement).joinToString("<br><br>"),
        ),
        salary = monthlySalary(
            salary?.from?.toDouble(), salary?.to?.toDouble(), salary?.currency, "monthly",
        ),
        level = when (experience?.id) {
            "noExperience" -> Level.JUNIOR
            "between1And3" -> Level.MIDDLE
            "between3And6" -> Level.SENIOR
            "moreThan6" -> Level.LEAD
            else -> null
        },
        isRemote = schedule?.id == "remote",
        forKazakhstan = true, // ищем только по Казахстану (area = 40)
        url = url.orEmpty(),
        publishedAt = publishedAt?.let(::parseHhDate),
        expiresAt = null,
    )
}

private fun himalayasLevel(values: List<String>): Level? = when (values.firstOrNull()) {
    "Entry-level" -> Level.JUNIOR
    "Mid-level" -> Level.MIDDLE
    "Senior" -> Level.SENIOR
    "Manager", "Director", "Executive" -> Level.LEAD
    else -> null
}

internal fun monthlySalary(from: Double?, to: Double?, currency: String?, period: String?): Salary? {
    val perMonth = when (period?.lowercase()) {
        "annual" -> 1.0 / 12
        "monthly" -> 1.0
        "fortnightly" -> 26.0 / 12
        "weekly" -> 52.0 / 12
        "hourly" -> 160.0 // примерно столько рабочих часов в месяце
        else -> return null
    }
    val min = from?.takeIf { it > 0 }?.let { (it * perMonth).roundToInt() }
    val max = to?.takeIf { it > 0 }?.let { (it * perMonth).roundToInt() }
    if (currency.isNullOrBlank() || (min == null && max == null)) return null
    return Salary(min, max, currency.uppercase())
}

private val HH_DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssZ")

/** hh присылает дату в виде 2026-12-20T10:15:00+0300. */
private fun parseHhDate(text: String): Instant? = try {
    OffsetDateTime.parse(text, HH_DATE).toInstant()
} catch (e: DateTimeParseException) {
    null
}

/** Описание приходит в HTML. Превращаем его в обычный текст с абзацами и пунктами. */
internal fun htmlToText(html: String): String = html
    .replace(Regex("\\s+"), " ")
    .replace(Regex("(?i)<li[^>]*>"), "\n• ")
    .replace(Regex("(?i)<br\\s*/?>"), "\n")
    .replace(Regex("(?i)</(p|div|h[1-6]|ul|ol)>"), "\n\n")
    .replace(Regex("<[^>]+>"), "")
    .replace("&nbsp;", " ")
    .replace("&lt;", "<")
    .replace("&gt;", ">")
    .replace("&quot;", "\"")
    .replace("&#39;", "'")
    .replace("&amp;", "&")
    .replace(Regex(" *\n *"), "\n")
    .replace(Regex("\n{3,}"), "\n\n")
    .replace(Regex("•\\s+"), "• ")
    .trim()
