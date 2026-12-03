package com.quotafit.app.ui.screens.workout

import com.quotafit.shared.resources.*

import androidx.compose.ui.graphics.Color
import com.quotafit.app.domain.model.Muscle
import com.quotafit.app.ui.components.MarkerShape
import com.quotafit.app.ui.theme.MusclePalette
import org.jetbrains.compose.resources.StringResource

fun Muscle.labelRes(): StringResource = when (this) {
    Muscle.CHEST -> Res.string.muscle_chest
    Muscle.LATS -> Res.string.muscle_lats
    Muscle.UPPER_BACK -> Res.string.muscle_upper_back
    Muscle.LOWER_BACK -> Res.string.muscle_lower_back
    Muscle.FRONT_DELTS -> Res.string.muscle_front_delts
    Muscle.SIDE_DELTS -> Res.string.muscle_side_delts
    Muscle.REAR_DELTS -> Res.string.muscle_rear_delts
    Muscle.TRAPS -> Res.string.muscle_traps
    Muscle.BICEPS -> Res.string.muscle_biceps
    Muscle.TRICEPS -> Res.string.muscle_triceps
    Muscle.FOREARMS -> Res.string.muscle_forearms
    Muscle.QUADS -> Res.string.muscle_quads
    Muscle.HAMSTRINGS -> Res.string.muscle_hamstrings
    Muscle.GLUTES -> Res.string.muscle_glutes
    Muscle.ADDUCTORS -> Res.string.muscle_adductors
    Muscle.CALVES -> Res.string.muscle_calves
    Muscle.ABS -> Res.string.muscle_abs
    Muscle.OBLIQUES -> Res.string.muscle_obliques
}

/**
 * Color and point shape of the n-th chosen muscle on a progress chart. Taken by place in the selection,
 * so the muscles drawn together always differ (up to eight of them).
 */
fun muscleLineColor(slot: Int): Color = MusclePalette[slot % MusclePalette.size]

fun muscleLineMarker(slot: Int): MarkerShape = MarkerShape.entries[slot % MarkerShape.entries.size]
