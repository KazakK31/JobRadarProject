package com.example.jobradar

import com.example.jobradar.data.network.HhResponse
import com.example.jobradar.data.network.HimalayasResponse
import com.example.jobradar.data.network.htmlToText
import com.example.jobradar.data.network.httpError
import com.example.jobradar.data.network.monthlySalary
import com.example.jobradar.data.network.toLoadError
import com.example.jobradar.data.network.toVacancy
import com.example.jobradar.model.Level
import com.example.jobradar.model.LoadError
import com.example.jobradar.model.Salary
import com.example.jobradar.ui.translateCountry
import com.google.gson.Gson
import com.google.gson.stream.MalformedJsonException
import java.net.UnknownHostException
import java.time.Instant
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MappersTest {

    @Test
    fun `himalayas job becomes a vacancy with a monthly salary`() {
        val json = """{"jobs":[{"guid":"https://h.app/1","title":" Senior Android ",
            "companyName":"Acme","companyLogo":"https://h.app/logo","description":"<p>Hi</p>","minSalary":120000,"maxSalary":180000,
            "salaryPeriod":"annual","currency":"USD","seniority":["Senior"],
            "locationRestrictions":["Kazakhstan","Georgia"],
            "applicationLink":"https://h.app/apply/1","pubDate":1792430116,"expiryDate":1797614115}]}"""

        val vacancy = Gson().fromJson(json, HimalayasResponse::class.java).jobs!!.first()!!.toVacancy()!!

        assertEquals("Senior Android", vacancy.title)
        assertEquals(Salary(10_000, 15_000, "USD"), vacancy.salary)
        assertEquals(Level.SENIOR, vacancy.level)
        assertEquals(listOf("Kazakhstan", "Georgia"), vacancy.locations)
        assertTrue(vacancy.forKazakhstan)
        assertEquals("https://h.app/logo", vacancy.logoUrl)
        assertEquals("https://h.app/apply/1", vacancy.url)
        assertEquals(Instant.ofEpochSecond(1797614115), vacancy.expiresAt)
    }

    @Test
    fun `hh vacancy is mapped with date and experience`() {
        val json = """{"pages":3,"items":[{"id":"77","name":"Android-разработчик",
            "employer":{"id":"1","name":"Acme","logo_urls":{"90":"https://hh/90","240":"https://hh/240"}},"area":{"id":"160","name":"Алматы"},
            "experience":{"id":"between1And3"},"salary":{"from":600000,"to":null,"currency":"KZT"},
            "snippet":{"requirement":"Знание <highlighttext>Kotlin</highlighttext>","responsibility":null},
            "published_at":"2026-12-20T10:15:00+0300","alternate_url":"https://hh.kz/vacancy/77"}]}"""

        val vacancy = Gson().fromJson(json, HhResponse::class.java).items!!.first()!!.toVacancy()!!

        assertEquals("hh:77", vacancy.id)
        assertEquals(Salary(600_000, null, "KZT"), vacancy.salary)
        assertEquals(Level.MIDDLE, vacancy.level)
        assertEquals("Знание Kotlin", vacancy.description)
        assertEquals("https://hh/240", vacancy.logoUrl)
        assertEquals(Instant.parse("2026-12-20T07:15:00Z"), vacancy.publishedAt)
    }

    @Test
    fun `country names are translated, cities stay the same`() {
        assertEquals("Германия", translateCountry("Germany", Locale.forLanguageTag("ru")))
        assertEquals("Germany", translateCountry("Germany", Locale.ENGLISH))
        assertEquals("Алматы", translateCountry("Алматы", Locale.ENGLISH))
    }

    @Test
    fun `job without a title or id is skipped`() {
        val json = """{"jobs":[{"guid":"1"},{"title":"No id"},{}]}"""
        val jobs = Gson().fromJson(json, HimalayasResponse::class.java).jobs!!
        assertEquals(emptyList<Any>(), jobs.mapNotNull { it?.toVacancy() })
    }

    @Test
    fun `broken json is not confused with lost internet`() {
        assertEquals(LoadError.BAD_DATA, MalformedJsonException("<html>").toLoadError())
        assertEquals(LoadError.NO_INTERNET, UnknownHostException().toLoadError())
        assertEquals(LoadError.NO_ACCESS, httpError(403))
        assertEquals(LoadError.TOO_MANY_REQUESTS, httpError(429))
    }

    @Test
    fun `salary is converted to a month`() {
        assertEquals(Salary(8_000, null, "USD"), monthlySalary(50.0, null, "usd", "hourly"))
        assertNull(monthlySalary(50.0, null, null, "hourly"))
        assertNull(monthlySalary(null, 0.0, "USD", "annual"))
        assertNull(monthlySalary(10.0, 20.0, "USD", "per project"))
    }

    @Test
    fun `html becomes readable text`() {
        val html = "<h2>О нас</h2><p>Пишем\n на <b>Kotlin</b> &amp; Java</p><ul><li>Room</li><li> Flow</li></ul>"
        assertEquals("О нас\n\nПишем на Kotlin & Java\n\n• Room\n• Flow", htmlToText(html))
    }
}
