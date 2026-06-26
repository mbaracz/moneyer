package pl.mbaracz.moneyer.generator

import java.nio.file.Path
import java.util.Currency
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.io.path.Path
import org.w3c.dom.Element
import org.w3c.dom.NodeList

/** The library has every currency withdrawn in this month or later. */
private const val FIRST_WITHDRAWAL = "2017-01"

/** An ISO currency to generate. [withdrawal] is `null` for an active one. */
data class IsoCurrency(
    val code: String,
    val name: String,
    val fractionDigits: Int,
    val withdrawal: Withdrawal? = null,
)

/** The [month] as `yyyy-MM`, and the source that gave the currency its fraction digits. */
data class Withdrawal(val month: String, val fractionDigitsSource: String)

/** An entry of the current list that has no fraction digits. Some entries have no [code] either. */
data class LeftOut(val code: String?, val name: String, val entity: String)

class IsoData(
    val active: List<IsoCurrency>,
    val withdrawn: List<IsoCurrency>,
    val leftOut: List<LeftOut>,
)

/** Reads the checked-in lists. Paths are relative to the module, where Gradle runs its code. */
fun readIsoData(): IsoData {
    val current = readEntries(Path("data/list-one.xml"), "CcyNtry")
    val active =
        current
            .mapNotNull { entry ->
                entry.fractionDigits?.let {
                    IsoCurrency(entry.getValue("Ccy"), entry.getValue("CcyNm"), it)
                }
            }
            .distinct()
            .sortedBy { it.code }

    val currentCodes = current.mapNotNull { it["Ccy"] }.toSet()
    val archivedDigits =
        readEntries(Path("data/list-one-2022-10-07.xml"), "CcyNtry").associate {
            it["Ccy"] to it.fractionDigits
        }
    val withdrawn =
        readEntries(Path("data/list-three.xml"), "HstrcCcyNtry")
            // Older entries also have dates such as "1989 to 1990", which sort before 2017 as well
            .filter { it.getValue("WthdrwlDt") >= FIRST_WITHDRAWAL }
            .filter { it["Ccy"] !in currentCodes }
            .sortedBy { it.getValue("WthdrwlDt") }
            // A code can be listed more than once, and the last withdrawal counts
            .associateBy { it.getValue("Ccy") }
            .map { (code, entry) -> withdrawnCurrency(code, entry, archivedDigits[code]) }
            .sortedBy { it.code }

    val leftOut =
        current
            .filter { it.fractionDigits == null }
            .map {
                LeftOut(it["Ccy"], it.getValue("CcyNm"), it.getValue("CtryNm"))
            }

    return IsoData(active, withdrawn, leftOut)
}

private fun withdrawnCurrency(
    code: String,
    entry: Map<String, String>,
    archivedDigits: Int?,
): IsoCurrency {
    val month = entry.getValue("WthdrwlDt")
    val name = entry.getValue("CcyNm")

    if (archivedDigits != null) {
        return IsoCurrency(
            code,
            name,
            archivedDigits,
            Withdrawal(month, "`list-one.xml` of 2022-10-07"),
        )
    }

    val jdkDigits = Currency.getInstance(code).defaultFractionDigits
    check(jdkDigits >= 0) { "No source gives the fraction digits of $code" }

    return IsoCurrency(code, name, jdkDigits, Withdrawal(month, "`java.util.Currency`"))
}

private val Map<String, String>.fractionDigits: Int?
    get() = this["CcyMnrUnts"]?.toIntOrNull()

/** Returns each [entryTag] element of [file] as a map from the tag of a child to its text. */
private fun readEntries(file: Path, entryTag: String): List<Map<String, String>> {
    val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file.toFile())

    return document.getElementsByTagName(entryTag).elements().map { entry ->
        entry.getElementsByTagName("*").elements().associate { it.tagName to it.normalizedText() }
    }
}

private fun NodeList.elements(): List<Element> = List(length) { item(it) as Element }

/** Some names end in a space or contain a no-break space. */
private fun Element.normalizedText(): String = textContent.replace('\u00a0', ' ').trim()
