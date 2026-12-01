package com.quotafit.app.domain.samsungimport

import java.math.BigDecimal
import java.math.RoundingMode

/** Product read from a Samsung Health food export, with values per 100 g. */
data class ImportedProduct(
    val name: String,
    val calories: Double,
    val proteins: Double,
    val fats: Double,
    val carbohydrates: Double
)

data class SamsungCsvParseResult(
    val products: List<ImportedProduct>,
    val invalidRows: Int,
    val duplicateRows: Int
)

/**
 * Reads Samsung Health food CSV files: the raw `com.samsung.health.food_info` export (values per serving)
 * and the short table "Назва,Ккал/100,...". Gram and millilitre servings are scaled to 100 g; any other
 * serving unit is treated as 100 g. Returns null when the file is neither format.
 */
object SamsungProductsCsvParser {

    private const val RAW_MARKER = "com.samsung.health"
    private val massUnits = setOf("g", "ml")
    private val rawColumns = listOf(
        "name", "calorie", "protein", "total_fat", "carbohydrate", "metric_serving_amount", "metric_serving_unit"
    )

    fun parse(text: String): SamsungCsvParseResult? {
        val records = readRecords(text.removePrefix("﻿"))
        val first = records.firstOrNull() ?: return null
        val firstCell = first.first().trim()
        val rows = when {
            firstCell.startsWith(RAW_MARKER) -> parseRaw(records.drop(1)) ?: return null
            firstCell == "Назва" && first.size >= 6 -> records.drop(1).map(::shortRow)
            else -> return null
        }
        val seen = HashSet<String>()
        val products = mutableListOf<ImportedProduct>()
        var invalid = 0
        var duplicates = 0
        for (row in rows) {
            when {
                row == null -> invalid++
                seen.add(row.name.lowercase()) -> products += row
                else -> duplicates++
            }
        }
        return SamsungCsvParseResult(products, invalid, duplicates)
    }

    private fun parseRaw(records: List<List<String>>): List<ImportedProduct?>? {
        val header = records.firstOrNull()?.map { it.trim().substringAfterLast('.') } ?: return null
        val index = rawColumns.map { column -> header.indexOf(column).takeIf { it >= 0 } ?: return null }
        return records.drop(1).map { cells ->
            val amount = cells.getOrNull(index[5])?.trim()?.toDoubleOrNull()
            if (amount == null || amount <= 0) return@map null
            val unit = cells.getOrNull(index[6]).orEmpty().trim().lowercase()
            val factor = if (unit in massUnits) 100.0 / amount else 1.0 / amount
            product(cells.getOrNull(index[0]), (1..4).map { cells.getOrNull(index[it]) }, factor)
        }
    }

    private fun shortRow(cells: List<String>): ImportedProduct? {
        val unit = cells.getOrNull(5).orEmpty().trim().lowercase()
        return product(cells.getOrNull(0), cells.subList(1, minOf(5, cells.size)), if (unit in massUnits) 1.0 else 0.01)
    }

    private fun product(rawName: String?, rawValues: List<String?>, factor: Double): ImportedProduct? {
        val name = rawName.orEmpty().trim().replace(Regex("\\s+"), " ")
        if (name.isEmpty() || rawValues.size < 4) return null
        val values = rawValues.map { raw ->
            val value = raw?.trim()?.toDoubleOrNull()?.times(factor)
            if (value == null || !value.isFinite() || value < 0) return null
            BigDecimal.valueOf(value).setScale(1, RoundingMode.HALF_UP).toDouble()
        }
        return ImportedProduct(name, values[0], values[1], values[2], values[3])
    }

    /** Splits CSV text into records, honouring quotes that may hold commas, doubled quotes and line breaks. */
    private fun readRecords(text: String): List<List<String>> {
        val records = mutableListOf<List<String>>()
        var cells = mutableListOf<String>()
        val cell = StringBuilder()
        var quoted = false
        var i = 0
        fun endRecord() {
            cells.add(cell.toString())
            cell.clear()
            if (cells.any { it.isNotBlank() }) records.add(cells)
            cells = mutableListOf()
        }
        while (i < text.length) {
            val c = text[i]
            when {
                quoted && c == '"' && text.getOrNull(i + 1) == '"' -> { cell.append('"'); i++ }
                c == '"' -> quoted = !quoted
                quoted -> cell.append(c)
                c == ',' -> { cells.add(cell.toString()); cell.clear() }
                c == '\n' -> endRecord()
                c == '\r' -> Unit
                else -> cell.append(c)
            }
            i++
        }
        endRecord()
        return records
    }
}
