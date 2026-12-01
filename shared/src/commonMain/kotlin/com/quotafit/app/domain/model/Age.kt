package com.quotafit.app.domain.model

import kotlinx.datetime.LocalDate
import kotlinx.datetime.yearsUntil

/** Full years from [birth] to [today]; the count goes up on the birthday itself. */
fun ageInYears(birth: LocalDate, today: LocalDate): Int = birth.yearsUntil(today)
