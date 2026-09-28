package com.quotafit.app.data.local.entity

import org.junit.Test
import org.junit.Assert.assertEquals

class UserEntityTest {

    @Test
    fun testUserEntity() {
        val userEntity = UserEntity(
            id = 1,
            name = "John Doe",
            gender = "Male",
            birthDateTimestamp = 1000000L,
            heightCm = 180f,
            currentWeightKg = 80f,
            activityLevel = "Medium",
            goal = "Maintain"
        )

        assertEquals(1, userEntity.id)
        assertEquals("John Doe", userEntity.name)
        assertEquals("Male", userEntity.gender)
    }
}
