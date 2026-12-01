package com.quotafit.app.domain.model

import com.quotafit.app.data.local.entity.WeightLogEntity
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlin.time.Instant

enum class BodyMeasure { WAIST, HIPS, CHEST, BICEPS, SHOULDERS, GLUTES }
data class WeightEntry(val log: WeightLogEntity, val measurements: Map<String, Double> = emptyMap())

fun weeklyWeightChange(entries: List<WeightEntry>, zone: TimeZone = TimeZone.currentSystemDefault()): Double? {
    val sorted = entries.sortedWith(compareByDescending<WeightEntry> { it.log.timestamp }.thenByDescending { it.log.id })
    val latest = sorted.firstOrNull()?.log ?: return null
    val weekAgo = Instant.fromEpochMilliseconds(latest.timestamp).minus(7, DateTimeUnit.DAY, zone).toEpochMilliseconds()
    val previous = sorted.firstOrNull { it.log.timestamp <= weekAgo }?.log ?: return null
    return latest.weightKg - previous.weightKg
}
