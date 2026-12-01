package com.quotafit.app

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

/**
 * :shared has only an Android target for now, so the compiler would accept JVM or Android APIs in
 * commonMain. This keeps commonMain free of them so an iOS target can be added later.
 */
class SharedCommonCodeTest {
    @Test
    fun commonMainUsesNoJvmOrAndroidApis() {
        val forbidden = Regex("""^import (java|javax|android|androidx\.(appcompat|core|activity))\.|LocalConfiguration|\bString\.format\(|\bjava\.util\.""", RegexOption.MULTILINE)
        val offenders = File("../shared/src/commonMain/kotlin").walk().filter { it.extension == "kt" }
            .filter { forbidden.containsMatchIn(it.readText()) }.map { it.name }.toList()
        assertEquals(emptyList<String>(), offenders)
    }
}
