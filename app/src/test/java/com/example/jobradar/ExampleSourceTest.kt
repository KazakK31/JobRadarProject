package com.example.jobradar

import com.example.jobradar.data.network.ExampleSource
import com.example.jobradar.model.TENGE
import com.example.jobradar.model.VacancyFilter
import java.io.File
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleSourceTest {
    private val source = ExampleSource { File("src/main/assets/example_vacancies.json").readText() }

    @Test
    fun `every stack tile has examples with a normal salary`() = runTest {
        val stacks = listOf(
            "Kotlin", "Android", "Jetpack Compose", "Flutter", "iOS", "Java", "Python", "QA Engineer",
        )
        stacks.forEach { stack ->
            val found = source.search(stack, page = 1).vacancies
            assertTrue(stack, found.size >= 2)
            found.forEach { vacancy ->
                assertEquals(TENGE, vacancy.salary?.currency)
                assertTrue(vacancy.title, VacancyFilter().accepts(vacancy))
            }
        }
    }

    @Test
    fun `examples have no website and their own ids`() = runTest {
        val vacancy = source.search("kotlin", page = 1).vacancies.first()
        assertTrue(vacancy.url.isEmpty())
        assertTrue(vacancy.id.startsWith("example:"))
    }
}
