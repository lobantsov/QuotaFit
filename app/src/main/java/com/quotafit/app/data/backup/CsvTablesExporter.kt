package com.quotafit.app.data.backup

import android.database.Cursor
import com.quotafit.app.utils.DateUtils
import kotlinx.datetime.TimeZone
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Writes one readable CSV per database table for people to open in a spreadsheet.
 * Internal ids and foreign keys are replaced by names; dates are local date-times.
 * These files are only a copy for reading: restoring a backup never looks at them.
 */
object CsvTablesExporter {
    const val FOLDER = "csv/"

    private enum class Kind { TEXT, NUMBER, DATE_TIME, DATE, YES_NO }

    private class Column(val header: String, val expression: String, val kind: Kind = Kind.TEXT)

    private class Table(val name: String, val from: String, val columns: List<Column>, val orderBy: String)

    private fun text(header: String, expression: String) = Column(header, expression)
    private fun number(header: String, expression: String) = Column(header, expression, Kind.NUMBER)
    private fun dateTime(header: String, expression: String) = Column(header, expression, Kind.DATE_TIME)

    private val tables = listOf(
        Table("users", "users u", listOf(text("name", "u.name"), text("gender", "u.gender"),
            Column("birth_date", "u.birthDateTimestamp", Kind.DATE), number("height_cm", "u.heightCm"),
            number("weight_kg", "u.currentWeightKg"), text("activity_level", "u.activityLevel"),
            text("goal", "u.goal")), "u.id"),
        Table("products", "products p", listOf(text("name", "p.name"),
            number("calories_kcal_100g", "p.calories"), number("protein_g_100g", "p.proteins"),
            number("fat_g_100g", "p.fats"), number("carbs_g_100g", "p.carbohydrates"),
            text("barcode", "p.barcode")), "p.name, p.id"),
        Table("recipes", "recipes r", listOf(text("name", "r.name"),
            number("cooked_weight_g", "r.totalCookedWeight")), "r.name, r.id"),
        Table("recipe_ingredients", "recipe_ingredients ri JOIN recipes r ON r.id = ri.recipeId " +
            "JOIN products p ON p.id = ri.productId", listOf(text("recipe", "r.name"), text("product", "p.name"),
            number("weight_g", "ri.weightGrams")), "r.name, r.id, p.name"),
        Table("dishes", "dishes d LEFT JOIN recipes r ON r.id = d.recipeId", listOf(dateTime("cooked_at", "d.timestamp"),
            text("name", "d.name"), text("recipe", "r.name"), number("initial_weight_g", "d.initialWeight"),
            number("remaining_weight_g", "d.remainingWeight"), number("calories_kcal", "d.totalCalories"),
            number("protein_g", "d.totalProteins"), number("fat_g", "d.totalFats"),
            number("carbs_g", "d.totalCarbohydrates")), "d.timestamp, d.id"),
        Table("dish_ingredients", "dish_ingredients di JOIN dishes d ON d.id = di.dishId " +
            "JOIN products p ON p.id = di.productId", listOf(text("dish", "d.name"),
            dateTime("dish_cooked_at", "d.timestamp"), text("product", "p.name"),
            number("weight_g", "di.weightGrams")), "d.timestamp, d.id, p.name"),
        Table("meal_logs", "meal_logs m LEFT JOIN products p ON p.id = m.productId " +
            "LEFT JOIN recipes r ON r.id = m.recipeId LEFT JOIN dishes d ON d.id = m.sourceDishId", listOf(
            dateTime("date_time", "m.timestamp"),
            text("food", "COALESCE(p.name, m.productNameSnapshot, r.name, d.name)"),
            text("source", "CASE WHEN m.productId IS NOT NULL OR m.productNameSnapshot IS NOT NULL THEN 'product' " +
                "WHEN m.recipeId IS NOT NULL THEN 'recipe' WHEN m.sourceDishId IS NOT NULL THEN 'dish' ELSE 'quick' END"),
            number("weight_g", "m.weightGrams"), number("calories_kcal", "m.customCalories"),
            number("protein_g", "m.customProteins"), number("fat_g", "m.customFats"),
            number("carbs_g", "m.customCarbohydrates"), text("from_dish", "d.name"),
            number("from_dish_g", "m.sourceDishGrams")), "m.timestamp, m.id"),
        Table("water_logs", "water_logs w", listOf(dateTime("date_time", "w.timestamp"),
            number("amount_ml", "w.amountMl")), "w.timestamp, w.id"),
        Table("weight_logs", "weight_logs w", listOf(dateTime("date_time", "w.timestamp"),
            number("weight_kg", "w.weightKg")), "w.timestamp, w.id"),
        Table("body_measurements", "body_measurements b", listOf(dateTime("date_time", "b.timestamp"),
            text("measurement", "b.measurementType"), number("value_cm", "b.valueCm")), "b.timestamp, b.id"),
        Table("exercises", "exercises e", listOf(text("name", "e.name"), text("category", "e.category"),
            text("equipment", "e.equipment"), number("working_weight_kg", "e.workingWeight"),
            number("rest_seconds", "e.restSeconds")), "e.name, e.id"),
        Table("exercise_muscles", "exercise_muscles m JOIN exercises e ON e.id = m.exerciseId", listOf(
            text("exercise", "e.name"), text("muscle", "m.muscle"), text("involvement", "m.involvement")),
            "e.name, e.id, m.muscle"),
        Table("workout_sessions", "workout_sessions s", listOf(text("name", "s.name"),
            dateTime("start", "s.startTime"), dateTime("end", "s.endTime"),
            Column("template", "s.isTemplate", Kind.YES_NO), text("note", "s.note")), "s.startTime, s.id"),
        Table("exercise_logs", "exercise_logs l JOIN workout_sessions s ON s.id = l.sessionId " +
            "JOIN exercises e ON e.id = l.exerciseId", listOf(text("workout", "s.name"),
            dateTime("workout_start", "s.startTime"), text("exercise", "e.name"),
            number("planned_sets", "l.plannedSets")), "s.startTime, s.id, l.id"),
        Table("set_logs", "set_logs x JOIN exercise_logs l ON l.id = x.exerciseLogId " +
            "JOIN workout_sessions s ON s.id = l.sessionId JOIN exercises e ON e.id = l.exerciseId", listOf(
            text("workout", "s.name"), dateTime("workout_start", "s.startTime"), text("exercise", "e.name"),
            number("set_number", "x.setNumber"), number("weight_kg", "x.weight"), number("reps", "x.reps"),
            Column("completed", "x.isCompleted", Kind.YES_NO)), "s.startTime, s.id, l.id, x.setNumber"),
        Table("planned_sets", "planned_sets p JOIN exercise_logs l ON l.id = p.exerciseLogId " +
            "JOIN workout_sessions s ON s.id = l.sessionId JOIN exercises e ON e.id = l.exerciseId", listOf(
            text("workout", "s.name"), text("exercise", "e.name"), number("set_number", "p.setNumber"),
            number("weight_kg", "p.weight"), number("reps", "p.reps"), number("weight_right_kg", "p.weightRight"),
            number("reps_right", "p.repsRight"), Column("warmup", "p.isWarmup", Kind.YES_NO)), "s.id, l.position, l.id, p.setNumber")
    )

    /** Calls [write] with a file name and UTF-8 CSV bytes (with BOM so spreadsheets read Cyrillic) per table. */
    fun export(query: (String) -> Cursor, zone: TimeZone, write: (String, ByteArray) -> Unit) {
        tables.forEach { table ->
            val sql = "SELECT ${table.columns.joinToString { it.expression }} FROM ${table.from} ORDER BY ${table.orderBy}"
            val csv = StringBuilder("﻿")
            csv.append(table.columns.joinToString(",") { it.header }).append('\n')
            query(sql).use { cursor ->
                while (cursor.moveToNext()) {
                    table.columns.mapIndexed { i, column -> escape(format(cursor, i, column.kind, zone)) }
                        .joinTo(csv, ",")
                    csv.append('\n')
                }
            }
            write("${table.name}.csv", csv.toString().toByteArray(Charsets.UTF_8))
        }
    }

    private fun format(cursor: Cursor, index: Int, kind: Kind, zone: TimeZone): String {
        if (cursor.isNull(index)) return ""
        return when (kind) {
            // A spreadsheet runs text starting with these as a formula; a leading quote keeps it text.
            Kind.TEXT -> cursor.getString(index).let { if (it.firstOrNull() in FORMULA_STARTS) "'$it" else it }
            Kind.NUMBER -> BigDecimal.valueOf(cursor.getDouble(index)).setScale(2, RoundingMode.HALF_UP)
                .stripTrailingZeros().toPlainString()
            Kind.DATE_TIME -> DateUtils.local(cursor.getLong(index), zone).let {
                "${it.date} ${it.hour.toString().padStart(2, '0')}:${it.minute.toString().padStart(2, '0')}"
            }
            Kind.DATE -> DateUtils.toLocalDate(cursor.getLong(index), zone).toString()
            Kind.YES_NO -> if (cursor.getInt(index) != 0) "yes" else "no"
        }
    }

    private val FORMULA_STARTS = setOf('=', '+', '-', '@', '\t', '\r')

    private fun escape(value: String): String =
        if (value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) "\"" + value.replace("\"", "\"\"") + "\""
        else value
}
