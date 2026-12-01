package com.quotafit.app.utils

import kotlin.time.Clock
import kotlin.time.Instant

/** Test clock that always returns [instant]. */
class FixedClock(var instant: Instant) : Clock {
    constructor(epochMillis: Long) : this(Instant.fromEpochMilliseconds(epochMillis))

    override fun now(): Instant = instant
}
