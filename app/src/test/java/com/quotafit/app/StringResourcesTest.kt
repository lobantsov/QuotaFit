package com.quotafit.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** UI strings live in :shared composeResources; Ukrainian (default) and English must offer the same keys. */
class StringResourcesTest {
    private val shared = File("../shared/src/commonMain/composeResources")

    private fun keys(folder: File): Set<String> = folder.listFiles { f -> f.extension == "xml" }.orEmpty()
        .flatMap { Regex("""<(?:string|plurals) name="([^"]+)"""").findAll(it.readText()).map { m -> m.groupValues[1] } }
        .toSet()

    @Test
    fun ukrainianAndEnglishHaveTheSameKeys() {
        val uk = keys(File(shared, "values"))
        assertTrue("no shared strings found", uk.size > 300)
        assertEquals(uk, keys(File(shared, "values-en")))
    }

    @Test
    fun onlyIndexedTextAndNumberPlaceholders() {
        // Compose resources replace %1$s / %1$d only; precision like %1$.1f must be formatted in code.
        val bad = File(shared, "values").walk().filter { it.isFile }
            .flatMap { Regex("""%\d+\$[^sd]""").findAll(it.readText()).map { m -> "${it.name}: ${m.value}" } }.toList()
        assertEquals(emptyList<String>(), bad)
    }
}
