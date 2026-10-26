package com.quotafit.app.domain.model

import com.quotafit.app.data.local.entity.WeightLogEntity
import java.time.ZoneId
import java.time.Instant

enum class BodyMeasure { WAIST, HIPS, CHEST, BICEPS, SHOULDERS, GLUTES }
data class WeightEntry(val log: WeightLogEntity, val measurements: Map<String, Double> = emptyMap())

fun weeklyWeightChange(entries: List<WeightEntry>): Double? {
    val sorted = entries.sortedWith(compareByDescending<WeightEntry> { it.log.timestamp }.thenByDescending { it.log.id })
    val latest = sorted.firstOrNull()?.log ?: return null
    val weekAgo = Instant.ofEpochMilli(latest.timestamp).atZone(ZoneId.systemDefault()).minusDays(7).toInstant().toEpochMilli()
    val previous = sorted.firstOrNull { it.log.timestamp <= weekAgo }?.log ?: return null
    return latest.weightKg - previous.weightKg
}
