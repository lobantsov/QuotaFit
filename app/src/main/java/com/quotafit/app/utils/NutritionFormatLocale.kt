package com.quotafit.app.utils

import java.text.DecimalFormatSymbols
import java.util.Locale

/** Decimal separator of [this] locale, for Android callers that hold a specific locale (widgets). */
val Locale.decimalSeparator: Char get() = DecimalFormatSymbols.getInstance(this).decimalSeparator
