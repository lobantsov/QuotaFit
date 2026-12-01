package com.quotafit.shared

import kotlin.test.Test
import kotlin.test.assertEquals

class SharedInfoTest {
    @Test
    fun moduleNameIsShared() {
        assertEquals("shared", SharedInfo.MODULE_NAME)
    }
}
