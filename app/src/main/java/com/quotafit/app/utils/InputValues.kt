package com.quotafit.app.utils

import java.time.*
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle

object InputValues {
    val dateFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.uuuu").withResolverStyle(ResolverStyle.STRICT)
    val timeFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm").withResolverStyle(ResolverStyle.STRICT)
    fun date(value: String): LocalDate? = runCatching { LocalDate.parse(value.trim(), dateFormat) }.getOrNull()
    fun birthDate(value: String, today: LocalDate = LocalDate.now()): LocalDate? =
        date(value)?.takeIf { it < today && it >= today.minusYears(130) }
    fun timestamp(date: String, time: String, zone: ZoneId = ZoneId.systemDefault()): Long? =
        runCatching {
            val local = LocalDateTime.of(LocalDate.parse(date.trim(), dateFormat), LocalTime.parse(time.trim(), timeFormat))
            require(zone.rules.getValidOffsets(local).isNotEmpty())
            local.atZone(zone).toInstant().toEpochMilli()
        }.getOrNull()
    fun local(timestamp: Long): LocalDateTime = Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).toLocalDateTime()
    fun positiveNumber(value: String): Double? = value.replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() && it > 0 }
}
