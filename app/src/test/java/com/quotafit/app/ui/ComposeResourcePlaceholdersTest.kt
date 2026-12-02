package com.quotafit.app.ui

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Compose Multiplatform resources replace only numbered placeholders such as %1$d;
 * a bare %d or %s stays in the text as is.
 */
class ComposeResourcePlaceholdersTest {
    private val resources = listOf("../shared/src/commonMain/composeResources", "shared/src/commonMain/composeResources")
        .map(::File).first { it.isDirectory }

    @Test
    fun every_placeholder_is_numbered() {
        val bare = Regex("""%[sdf]""")
        val problems = resources.walkTopDown().filter { it.extension == "xml" }.flatMap { file ->
            file.readLines().mapIndexedNotNull { index, line ->
                if (bare.containsMatchIn(line)) "${file.parentFile.name}/${file.name}:${index + 1}: ${line.trim()}" else null
            }
        }.toList()
        assertTrue("Use %1\$d / %1\$s instead of bare placeholders:\n" + problems.joinToString("\n"), problems.isEmpty())
    }
}
