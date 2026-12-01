package com.quotafit.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class SecurityConfigTest {
    private val androidNs = "http://schemas.android.com/apk/res/android"
    private val privateDomains = setOf("root", "file", "database", "sharedpref")

    private fun moduleFile(path: String): File =
        listOf(File(path), File("app/$path")).firstOrNull { it.exists() }
            ?: error("File not found: $path")

    private fun parse(path: String) = DocumentBuilderFactory.newInstance()
        .apply { isNamespaceAware = true }
        .newDocumentBuilder()
        .parse(moduleFile(path))

    private fun excludedDomains(section: Element): Set<String> {
        val nodes = section.getElementsByTagName("exclude")
        return (0 until nodes.length).map { (nodes.item(it) as Element).getAttribute("domain") }.toSet()
    }

    @Test
    fun `application id is not a placeholder example package`() {
        assertEquals("com.quotafit.app", BuildConfig.APPLICATION_ID)
    }

    @Test
    fun `auto backup is disabled in the manifest`() {
        val app = parse("src/main/AndroidManifest.xml").getElementsByTagName("application").item(0) as Element
        assertEquals("false", app.getAttributeNS(androidNs, "allowBackup"))
    }

    @Test
    fun `legacy full backup rules exclude all private app data`() {
        val root = parse("src/main/res/xml/backup_rules.xml").documentElement
        assertTrue(excludedDomains(root).containsAll(privateDomains))
    }

    @Test
    fun `cloud backup and device transfer exclude all private app data`() {
        val root = parse("src/main/res/xml/data_extraction_rules.xml").documentElement
        for (tag in listOf("cloud-backup", "device-transfer")) {
            val section = root.getElementsByTagName(tag).item(0) as? Element
                ?: error("Missing <$tag> section")
            assertTrue("$tag must exclude $privateDomains", excludedDomains(section).containsAll(privateDomains))
        }
    }

    @Test
    fun `release build is minified and shrinks resources`() {
        val script = moduleFile("build.gradle.kts").readText()
        val release = Regex("""release\s*\{([^}]*)""").find(script)?.groupValues?.get(1)
            ?: error("Missing release build type")
        assertTrue(Regex("""isMinifyEnabled\s*=\s*true""").containsMatchIn(release))
        assertTrue(Regex("""isShrinkResources\s*=\s*true""").containsMatchIn(release))
    }
}
