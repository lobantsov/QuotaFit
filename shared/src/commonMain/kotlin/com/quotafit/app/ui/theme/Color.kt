package com.quotafit.app.ui.theme

import androidx.compose.ui.graphics.Color

val NeonGreen = Color(0xFF00E676)
val DarkBackground = Color(0xFF121212)
val CardBackground = Color(0xFF1E1E1E)
val TextWhite = Color(0xFFFFFFFF)
val TextGray = Color(0xFFAAAAAA)
val ErrorRed = Color(0xFFFF5252)

val LightBackground = Color(0xFFF5F5F5)
val LightCardBackground = Color(0xFFFFFFFF)
val TextBlack = Color(0xFF121212)
val LightPrimary = Color(0xFF00C853)

// Muscle groups on progress charts: one hue per group, readable on dark and light surfaces.
val MuscleChest = Color(0xFF338CED)
val MuscleBack = Color(0xFFE76624)
val MuscleLegs = Color(0xFF00A888)
val MuscleShoulders = Color(0xFFD28E05)
val MuscleArms = Color(0xFFE24D8B)

// Body chart lines: weight keeps its purple, measurements reuse the calm chart hues.
val BodyWeight = Color(0xFF7950FF)
val MeasureWaist = Color(0xFF6F8F3A)
val MuscleSlate = Color(0xFF5E7CA0)

/** Line colors for single muscles, given out in the order they are chosen. */
val MusclePalette = listOf(MuscleChest, MuscleBack, MuscleLegs, MuscleShoulders, MuscleArms, BodyWeight, MeasureWaist, MuscleSlate)
