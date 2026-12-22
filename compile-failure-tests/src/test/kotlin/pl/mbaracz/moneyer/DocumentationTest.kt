package pl.mbaracz.moneyer

import java.io.File
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.text.RegexOption.DOT_MATCHES_ALL

class DocumentationTest {
    @Test
    fun examplesDoWhatTheirCommentsSay() {
        val pages = File("../docs").walk().filter { it.extension == "md" } + File("../README.md")
        val examples =
            pages
                .flatMap { Regex("```kotlin\n(.*?)```", DOT_MATCHES_ALL).findAll(it.readText()) }
                .map { it.groupValues[1] }
                .toList()

        assertTrue(examples.isNotEmpty())
        for (example in examples) {
            val error = Regex("""// +\^+ (.*)""").find(example)

            when {
                example.startsWith("dependencies") ->
                    assertContains(example, "\"${System.getProperty("moneyer.dependency")}\"")

                error != null -> assertDoesNotCompile(example, error.groupValues[1])

                else -> {
                    val printed = Regex("""println\(.*\) // (.*)""").findAll(example)

                    assertEquals(
                        printed.map { it.groupValues[1] }.toList(),
                        linesPrintedBy(example),
                        example,
                    )
                }
            }
        }
    }
}
