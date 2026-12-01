package com.quotafit.app.utils

import java.text.DecimalFormatSymbols
import java.util.Locale

actual fun decimalSeparator(): Char = DecimalFormatSymbols.getInstance(Locale.getDefault()).decimalSeparator
