package io.github.wetwicky.gardeno

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.xmlpull.v1.XmlPullParser

/** ADR 0004: Auto Backup and device transfer include only garden.json, and nothing else of the app's data. */
@RunWith(AndroidJUnit4::class)
class BackupRulesTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val gardenJson = listOf("file" to context.gardenFile().relativeTo(context.filesDir).invariantSeparatorsPath)

    /** Each `<include>` and `<exclude>` as (section, element, domain, path); the section is the parent element. */
    private fun rules(name: String): List<List<String>> {
        val id = context.resources.getIdentifier(name, "xml", context.packageName)
        assertNotEquals("res/xml/$name.xml is missing", 0, id)
        val parser = context.resources.getXml(id)
        val sections = ArrayDeque<String>()
        return buildList {
            while (parser.next() != XmlPullParser.END_DOCUMENT) {
                when (parser.eventType) {
                    XmlPullParser.START_TAG -> {
                        if (parser.name in setOf("include", "exclude")) {
                            add(listOf(sections.last(), parser.name, parser.getAttributeValue(null, "domain"), parser.getAttributeValue(null, "path")))
                        }
                        sections.addLast(parser.name)
                    }
                    XmlPullParser.END_TAG -> sections.removeLast()
                }
            }
        }
    }

    private fun included(section: String, file: String) = gardenJson.map { (domain, path) -> listOf(section, "include", domain, path) }
        .also { assertEquals("$file <$section>", it, rules(file).filter { rule -> rule[0] == section }) }

    @Test
    fun dataExtractionRulesIncludeOnlyGardenJsonForCloudBackupAndDeviceTransfer() {
        included("cloud-backup", "data_extraction_rules")
        included("device-transfer", "data_extraction_rules")
        assertEquals(setOf("cloud-backup", "device-transfer"), rules("data_extraction_rules").map { it[0] }.toSet())
    }

    @Test
    fun fullBackupContentIncludesOnlyGardenJson() {
        included("full-backup-content", "backup_rules")
        assertEquals(setOf("full-backup-content"), rules("backup_rules").map { it[0] }.toSet())
    }
}
