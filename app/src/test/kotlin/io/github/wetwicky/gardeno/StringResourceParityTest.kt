package io.github.wetwicky.gardeno

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/** Verifies English (default) and French string resources share the same keys, plurals, and format specifiers. */
class StringResourceParityTest {

    private val formatArg = Regex("%(?:(\\d+)\\$)?[-#+ 0,(]*\\d*(?:\\.\\d+)?[a-zA-Z]")

    @Test
    fun valuesAndValuesFrDefineExactSameTranslatableStringsPluralsAndFormatArguments() {
        val enFile = resolveResource("src/main/res/values/strings.xml")
        val frFile = resolveResource("src/main/res/values-fr/strings.xml")

        val en = parseStringsXml(enFile)
        val fr = parseStringsXml(frFile)

        assertTrue("Empty values in values/strings.xml: ${en.emptyKeys}", en.emptyKeys.isEmpty())
        assertTrue("Empty values in values-fr/strings.xml: ${fr.emptyKeys}", fr.emptyKeys.isEmpty())

        assertEquals(setOf("app_name"), en.nonTranslatableKeys)

        assertEquals(en.strings.keys, fr.strings.keys)
        assertEquals(en.strings.mapValues { args(it.value) }, fr.strings.mapValues { args(it.value) })

        assertEquals(en.plurals.keys, fr.plurals.keys)
        en.plurals.forEach { (name, enQuantities) ->
            val frQuantities = fr.plurals.getValue(name)
            val enArgSets = enQuantities.values.map(::args).toSet()
            val frArgSets = frQuantities.values.map(::args).toSet()
            assertEquals("Plural $name in values/strings.xml has inconsistent args", 1, enArgSets.size)
            assertEquals("Plural $name format args differ between values and values-fr", enArgSets, frArgSets)
        }
    }

    private fun args(text: String): List<String> =
        formatArg.findAll(text)
            .filter { it.value != "%%" }
            .map { it.groupValues[1].ifEmpty { "next" } + it.value.last() }
            .sorted()
            .toList()

    private data class ParsedResources(
        val strings: Map<String, String>,
        val plurals: Map<String, Map<String, String>>,
        val nonTranslatableKeys: Set<String>,
        val emptyKeys: List<String>,
    )

    private fun parseStringsXml(file: File): ParsedResources {
        assertTrue("Missing resource file: ${file.absolutePath}", file.exists())
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val strings = linkedMapOf<String, String>()
        val plurals = linkedMapOf<String, Map<String, String>>()
        val nonTranslatable = linkedSetOf<String>()
        val empty = mutableListOf<String>()

        val stringNodes = doc.getElementsByTagName("string")
        for (i in 0 until stringNodes.length) {
            val el = stringNodes.item(i) as Element
            val name = el.getAttribute("name")
            val text = el.textContent.trim()
            if (text.isEmpty()) empty += name
            if (el.getAttribute("translatable") == "false") {
                nonTranslatable += name
            } else {
                strings[name] = text
            }
        }

        val pluralNodes = doc.getElementsByTagName("plurals")
        for (i in 0 until pluralNodes.length) {
            val el = pluralNodes.item(i) as Element
            val name = el.getAttribute("name")
            val items = el.getElementsByTagName("item")
            val quantities = linkedMapOf<String, String>()
            for (j in 0 until items.length) {
                val item = items.item(j) as Element
                val qty = item.getAttribute("quantity")
                val text = item.textContent.trim()
                if (text.isEmpty()) empty += "$name[$qty]"
                quantities[qty] = text
            }
            plurals[name] = quantities
        }

        return ParsedResources(strings, plurals, nonTranslatable, empty)
    }

    private fun resolveResource(relative: String): File {
        val direct = File(relative)
        if (direct.exists()) return direct
        return File("app", relative)
    }
}
