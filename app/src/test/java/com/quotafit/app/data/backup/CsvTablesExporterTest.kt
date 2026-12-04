package com.quotafit.app.data.backup

import com.quotafit.app.data.local.RoomTest
import com.quotafit.app.data.local.entity.MealLogEntity
import com.quotafit.app.data.local.entity.ProductEntity
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.TimeZone
import org.junit.Assert.*
import org.junit.Test

class CsvTablesExporterTest : RoomTest() {
    private fun export(): Map<String, List<String>> {
        val files = mutableMapOf<String, List<String>>()
        CsvTablesExporter.export({ database.openHelper.writableDatabase.query(it) }, TimeZone.UTC) { name, bytes ->
            files[name] = String(bytes, Charsets.UTF_8).removePrefix("﻿").trimEnd('\n').split("\n")
        }
        return files
    }

    @Test
    fun `every table has a csv`() {
        val tables = database.openHelper.writableDatabase
            .query("SELECT name FROM sqlite_master WHERE type = 'table'").use { c ->
                buildSet { while (c.moveToNext()) add(c.getString(0)) }
            } - setOf("room_master_table", "sqlite_sequence", "android_metadata")
        assertEquals(tables.map { "$it.csv" }.toSet(), export().keys)
    }

    @Test
    fun `products have no ids`() = runBlocking {
        database.productDao().insert(ProductEntity(7, "Rice, white \"long\"", 130.0, 2.7, 0.3, 28.0))
        val rows = export().getValue("products.csv")
        assertFalse(rows[0].split(",").any { it == "id" || it.endsWith("_id") })
        assertEquals("\"Rice, white \"\"long\"\"\",130,2.7,0.3,28,", rows[1])
    }

    @Test
    fun `meal shows product name and time`() = runBlocking {
        database.productDao().insert(ProductEntity(7, "Rice", 130.0, 2.7, 0.3, 28.0))
        database.mealLogDao().insert(MealLogEntity(timestamp = 1_764_590_400_000, weightGrams = 50.0, productId = 7,
            customCalories = 65.0, customProteins = 1.35, customFats = 0.15, customCarbohydrates = 14.0,
            productNameSnapshot = "Rice"))
        val rows = export().getValue("meal_logs.csv")
        assertEquals("date_time,food,source,weight_g,calories_kcal,protein_g,fat_g,carbs_g,from_dish,from_dish_g", rows[0])
        assertEquals("2025-12-01 12:00,Rice,product,50,65,1.35,0.15,14,,", rows[1])
    }

    @Test
    fun `planned sets show workout and exercise`() {
        val db = database.openHelper.writableDatabase
        db.execSQL("INSERT INTO exercises (id, name, category, equipment) VALUES (3, 'Lunge', 'LEGS', 'DUMBBELL')")
        db.execSQL("INSERT INTO workout_sessions (id, name, isTemplate) VALUES (5, 'Legs', 0)")
        db.execSQL("INSERT INTO exercise_logs (id, sessionId, exerciseId, plannedSets) VALUES (9, 5, 3, 2)")
        db.execSQL("INSERT INTO planned_sets (exerciseLogId, setNumber, weight, reps, isWarmup) VALUES (9, 1, 10, 12, 1)")
        db.execSQL("INSERT INTO planned_sets (exerciseLogId, setNumber, weight, reps, weightRight, repsRight) VALUES (9, 2, 12.5, 10, 15, 9)")
        val rows = export().getValue("planned_sets.csv")
        assertEquals("workout,exercise,set_number,weight_kg,reps,weight_right_kg,reps_right,warmup", rows[0])
        assertEquals("Legs,Lunge,1,10,12,,,yes", rows[1])
        assertEquals("Legs,Lunge,2,12.5,10,15,9,no", rows[2])
    }

    @Test
    fun `text that a spreadsheet would run as a formula is kept as text`() {
        val db = database.openHelper.writableDatabase
        listOf("=1+2", "+SUM(A1)", "-2+3", "@cmd").forEach { name ->
            db.execSQL("INSERT INTO exercises (name, category, equipment) VALUES (?, 'OTHER', 'OTHER')", arrayOf(name))
        }
        val names = export().getValue("exercises.csv").drop(1).map { it.substringBefore(",OTHER") }
        assertEquals(listOf("'+SUM(A1)", "'-2+3", "'=1+2", "'@cmd"), names)
    }

    @Test
    fun `sets show workout and exercise`() {
        val db = database.openHelper.writableDatabase
        db.execSQL("INSERT INTO exercises (id, name, category, equipment) VALUES (3, 'Squat', 'LEGS', 'BARBELL')")
        db.execSQL("INSERT INTO workout_sessions (id, name, startTime, isTemplate) VALUES (5, 'Legs', 1764590400000, 0)")
        db.execSQL("INSERT INTO exercise_logs (id, sessionId, exerciseId, plannedSets) VALUES (9, 5, 3, 4)")
        db.execSQL("INSERT INTO set_logs (id, exerciseLogId, setNumber, weight, reps, isCompleted) VALUES (1, 9, 1, 62.5, 8, 1)")
        val rows = export().getValue("set_logs.csv")
        assertEquals("workout,workout_start,exercise,set_number,weight_kg,reps,completed", rows[0])
        assertEquals("Legs,2025-12-01 12:00,Squat,1,62.5,8,yes", rows[1])
    }

    @Test
    fun `exercises show rest between sets in seconds`() {
        val db = database.openHelper.writableDatabase
        db.execSQL("INSERT INTO exercises (id, name, category, equipment, restSeconds) VALUES (3, 'Squat', 'LEGS', 'BARBELL', 150)")
        val rows = export().getValue("exercises.csv")
        assertEquals("name,category,equipment,working_weight_kg,rest_seconds", rows[0])
        assertEquals("Squat,LEGS,BARBELL,,150", rows[1])
    }

    @Test
    fun `exercise muscles show exercise names`() {
        val db = database.openHelper.writableDatabase
        db.execSQL("INSERT INTO exercises (id, name, category, equipment) VALUES (3, 'Squat', 'LEGS', 'BARBELL')")
        db.execSQL("INSERT INTO exercise_muscles (exerciseId, muscle, involvement) VALUES (3, 'QUADS', 'PRIMARY')")
        val rows = export().getValue("exercise_muscles.csv")
        assertEquals("exercise,muscle,involvement", rows[0])
        assertEquals("Squat,QUADS,PRIMARY", rows[1])
    }
}
