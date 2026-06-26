package pl.mbaracz.moneyer.generator

import kotlin.io.path.readText
import kotlin.test.Test
import kotlin.test.assertEquals

class GeneratorTest {
    private val data = readIsoData()

    @Test
    fun committedFilesMatchTheData() {
        for ((path, content) in generatedFiles(data)) {
            assertEquals(
                content,
                path.readText(),
                "$path is out of date, run ./gradlew :iso-currency-generator:run",
            )
        }
    }

    @Test
    fun codeOnTheCurrentListIsActiveWhateverTheWithdrawnListSays() {
        assertEquals(listOf("SZL"), data.active.map { it.code }.filter { it == "SZL" })
        assertEquals(
            listOf("ANG", "BGN", "BYR", "CUC", "HRK", "MRO", "SLL", "STD", "VEF", "ZWL"),
            data.withdrawn.map { it.code },
        )
    }

    @Test
    fun codeWithdrawnTwiceHasItsLastWithdrawal() {
        assertEquals("2018-08", data.withdrawn.single { it.code == "VEF" }.withdrawal?.month)
    }
}
