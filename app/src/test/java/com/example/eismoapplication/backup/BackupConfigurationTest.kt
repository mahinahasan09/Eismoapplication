package com.example.eismoapplication.backup

import org.junit.Assert.assertEquals
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class BackupConfigurationTest {

    @Test
    fun `manifest disables backup and references both rule files`() {
        val application = parse("AndroidManifest.xml").child("application")

        assertEquals("false", application.getAttribute("android:allowBackup"))
        assertEquals("@xml/backup_rules", application.getAttribute("android:fullBackupContent"))
        assertEquals("@xml/data_extraction_rules", application.getAttribute("android:dataExtractionRules"))
    }

    @Test
    fun `legacy backup rules exclude all app data`() {
        assertExcludesAllAppData(parse("res/xml/backup_rules.xml"))
    }

    @Test
    fun `cloud backup rules exclude all app data`() {
        assertExcludesAllAppData(parse("res/xml/data_extraction_rules.xml").child("cloud-backup"))
    }

    @Test
    fun `device transfer rules exclude all app data`() {
        assertExcludesAllAppData(parse("res/xml/data_extraction_rules.xml").child("device-transfer"))
    }

    private fun assertExcludesAllAppData(section: Element) {
        val excludes = section.getElementsByTagName("exclude")
        val excludedDomains = (0 until excludes.length)
            .map { excludes.item(it) as Element }
            .filter { it.getAttribute("path") == "." }
            .map { it.getAttribute("domain") }
            .toSet()

        assertEquals(setOf("root", "file", "database", "sharedpref", "external"), excludedDomains)
        assertEquals(0, section.getElementsByTagName("include").length)
    }

    private fun Element.child(tag: String): Element {
        val matches = getElementsByTagName(tag)
        assertEquals("Expected exactly one <$tag>", 1, matches.length)
        return matches.item(0) as Element
    }

    private fun parse(relativePath: String): Element {
        // Gradle runs unit tests from the module folder; some IDE setups use the project root.
        val file = listOf("src/main", "app/src/main")
            .map { File(it, relativePath) }
            .firstOrNull { it.isFile }
            ?: error("Cannot find $relativePath from ${File("").absolutePath}")
        return DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).documentElement
    }
}
