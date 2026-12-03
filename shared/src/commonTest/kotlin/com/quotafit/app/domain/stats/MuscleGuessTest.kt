package com.quotafit.app.domain.stats

import com.quotafit.app.domain.model.ExerciseCategory
import com.quotafit.app.domain.model.ExerciseCategory as G
import com.quotafit.app.domain.model.Involvement.PRIMARY
import com.quotafit.app.domain.model.Involvement.SECONDARY
import com.quotafit.app.domain.model.Muscle
import com.quotafit.app.domain.model.Muscle.*
import com.quotafit.app.domain.model.MuscleTarget
import com.quotafit.app.domain.model.MuscleTargets
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MuscleGuessTest {
    private fun primary(name: String, category: ExerciseCategory): Set<Muscle> =
        MuscleGuess.guess(name, category).filter { it.involvement == PRIMARY }.map { it.muscle }.toSet()

    private fun secondary(name: String, category: ExerciseCategory): Set<Muscle> =
        MuscleGuess.guess(name, category).filter { it.involvement == SECONDARY }.map { it.muscle }.toSet()

    @Test
    fun arm_exercises_split_into_biceps_and_triceps() {
        assertEquals(setOf(BICEPS), primary("Згинання з EZ-грифом на лаві Скотта", G.ARMS))
        assertEquals(setOf(BICEPS), primary("Згинання з гантелями (DB Curls)", G.ARMS))
        assertEquals(setOf(BICEPS), primary("Молоткові згинання стоячи (Hammer Curls)", G.ARMS))
        assertEquals(setOf(FOREARMS), secondary("Молоткові згинання стоячи (Hammer Curls)", G.ARMS))
        assertEquals(setOf(BICEPS), primary("Згинання однією рукою на блоці спиною до тренажера (Face-Away One-Arm Cable Curl)", G.ARMS))
        assertEquals(setOf(TRICEPS), primary("Розгинання з канатом донизу (Triceps Rope Pushdown)", G.ARMS))
        assertEquals(setOf(TRICEPS), primary("Французький жим гантелі 1 рукою (1-arm DB French Press)", G.ARMS))
        assertEquals(setOf(TRICEPS), primary("Розгинання каната з нижнього блоку з-за голови (Low Cable Rope Overhead Extension)", G.ARMS))
        assertEquals(setOf(TRICEPS), primary("Розгинання прямої палиці донизу на верхньому блоці (Straight-Bar Pushdown)", G.ARMS))
        assertEquals(setOf(TRICEPS), primary("Розгинання каната з-за голови на блоці (Overhead Cable Extensions)", G.ARMS))
    }

    @Test
    fun leg_exercises_split_into_quads_hamstrings_and_hips() {
        assertEquals(setOf(QUADS), primary("Жим ногами в тренажері (Leg Press)", G.LEGS))
        assertEquals(setOf(QUADS), primary("Розгинання ніг сидячи (Seated Leg Extension)", G.LEGS))
        assertEquals(setOf(HAMSTRINGS), primary("Згинання ніг лежачи (Lying Leg Curl)", G.LEGS))
        assertEquals(setOf(HAMSTRINGS), primary("Згинання ніг сидячи (Seated Leg Curl)", G.LEGS))
        assertEquals(setOf(ADDUCTORS), primary("Зведення ніг у тренажері (Hip Adduction)", G.LEGS))
        assertEquals(setOf(GLUTES), primary("Розведення ніг у тренажері (Hip Abduction)", G.LEGS))
        assertEquals(setOf(HAMSTRINGS, GLUTES), primary("Румунська тяга", G.LEGS))
        assertEquals(setOf(CALVES), primary("Підйом на носки стоячи", G.LEGS))
    }

    @Test
    fun back_rows_and_pulldowns() {
        assertEquals(setOf(LATS, UPPER_BACK), primary("Ричажна тяга з упором у груди (Chest-supported Lever Row)", G.BACK))
        assertEquals(setOf(LATS, UPPER_BACK), primary("Тяга Т-грифа (T-bar Row)", G.BACK))
        assertEquals(setOf(LATS), primary("Вертикальна тяга блоку до грудей (Lat Pulldown)", G.BACK))
        assertEquals(setOf(BICEPS), secondary("Вертикальна тяга блоку до грудей (Lat Pulldown)", G.BACK))
        assertEquals(setOf(LATS), primary("Важільна вертикальна тяга (Leverage Iso-Lateral Front Pulldown)", G.BACK))
        assertEquals(setOf(LATS), primary("Пуловер на верхньому блоці прямими руками (Straight-Arm Lat Pulldown)", G.BACK))
        assertEquals(emptySet(), secondary("Пуловер на верхньому блоці прямими руками (Straight-Arm Lat Pulldown)", G.BACK))
        assertEquals(setOf(LATS), primary("Підтягування", G.BACK))
    }

    @Test
    fun chest_presses_and_flies() {
        assertEquals(setOf(CHEST), primary("Жим штанги лежачи (Flat Barbell Bench Press)", G.CHEST))
        assertEquals(setOf(TRICEPS, FRONT_DELTS), secondary("Жим штанги лежачи (Flat Barbell Bench Press)", G.CHEST))
        assertEquals(setOf(CHEST), primary("Жим у тренажері Хамер (Hammer Chest Press)", G.CHEST))
        assertEquals(setOf(CHEST), primary("Жим гантелей під кутом 30° (Incline DB Press)", G.CHEST))
        assertEquals(setOf(CHEST), primary("Зведення рук у тренажері (Pec-Deck)", G.CHEST))
        assertEquals(setOf(CHEST), primary("Зведення рук у кросовері (Cable Crossovers)", G.CHEST))
        assertEquals(emptySet(), secondary("Зведення рук у кросовері (Cable Crossovers)", G.CHEST) - FRONT_DELTS)
    }

    @Test
    fun shoulder_heads_and_traps() {
        assertEquals(setOf(FRONT_DELTS), primary("Жим гантелей сидячи (Seated DB Press)", G.SHOULDERS))
        assertEquals(setOf(FRONT_DELTS), primary("Жим у тренажері сидячи для плечей (SHUA Shoulder Press)", G.SHOULDERS))
        assertEquals(setOf(SIDE_DELTS), primary("Махи гантелями через сторони (DB Lateral Raises)", G.SHOULDERS))
        assertEquals(setOf(SIDE_DELTS), primary("Дельта-машина (Machine Lateral Raise)", G.SHOULDERS))
        assertEquals(setOf(SIDE_DELTS), primary("Махи гантеллю лежачи боком на похилій лаві (Side-Lying DB Lateral Raise)", G.SHOULDERS))
        assertEquals(setOf(REAR_DELTS), primary("Зворотний метелик однією рукою по черзі (Reverse Pec-Deck, one-arm alternating)", G.SHOULDERS))
        assertEquals(setOf(REAR_DELTS), primary("Перехресне розведення в кросовері на задні дельти (Reverse Cable Crossover)", G.SHOULDERS))
        assertEquals(setOf(REAR_DELTS), primary("Тяга каната до обличчя (Face Pull)", G.SHOULDERS))
        assertEquals(setOf(TRAPS), primary("Шраги з гантелями (Dumbbell Shrugs)", G.SHOULDERS))
    }

    @Test
    fun unknown_names_fall_back_to_the_group() {
        assertEquals(setOf(CHEST), primary("Щось нове", G.CHEST))
        assertEquals(setOf(BICEPS, TRICEPS), primary("Щось нове", G.ARMS))
        assertEquals(setOf(ABS), primary("Щось нове", G.CORE))
        assertTrue(MuscleGuess.guess("Біг", G.CARDIO).isEmpty())
        assertTrue(MuscleGuess.guess("Щось", G.OTHER).isEmpty())
    }

    @Test
    fun the_main_muscle_always_comes_from_the_group() {
        // Dips filed under chest work the chest first; triceps only help.
        assertEquals(setOf(CHEST), primary("Віджимання на брусах", G.CHEST))
        assertTrue(TRICEPS in secondary("Віджимання на брусах", G.CHEST))
        assertEquals(setOf(TRICEPS), primary("Віджимання на брусах", G.ARMS))
        // Nothing of the group in the rule: the group's own muscles lead.
        assertEquals(setOf(LATS, UPPER_BACK), primary("Шраги", G.BACK))
        assertEquals(setOf(LOWER_BACK), primary("Румунська тяга", G.BACK))
        for (group in G.entries) for (name in listOf("Жим", "Тяга", "Згинання", "Махи", "Присідання", "Скручування")) {
            val targets = MuscleGuess.guess(name, group)
            assertTrue(MuscleTargets.hasMainMuscle(targets, group), "$name in $group")
        }
    }

    @Test
    fun words_match_only_from_their_start() {
        // "narrow" must not read as a row, and "розведення" must not read as "зведення".
        assertEquals(setOf(CHEST), primary("Narrow grip press", G.CHEST))
        assertEquals(setOf(GLUTES), primary("Розведення ніг", G.LEGS))
    }

    @Test
    fun chips_toggle_per_row_and_follow_the_group() {
        var chips = MuscleTargets.toggle(emptyList(), TRICEPS, PRIMARY)
        assertEquals(listOf(MuscleTarget(TRICEPS, PRIMARY)), chips)
        chips = MuscleTargets.toggle(chips, CHEST, SECONDARY)
        // Choosing a helper as the main muscle moves it; tapping it again clears it.
        assertEquals(listOf(MuscleTarget(CHEST, SECONDARY), MuscleTarget(TRICEPS, PRIMARY)), chips)
        assertEquals(listOf(MuscleTarget(TRICEPS, SECONDARY)), MuscleTargets.toggle(chips, TRICEPS, SECONDARY) - MuscleTarget(CHEST, SECONDARY))
        assertEquals(listOf(MuscleTarget(CHEST, SECONDARY)), MuscleTargets.toggle(chips, TRICEPS, PRIMARY))
        assertEquals(listOf(MuscleTarget(CHEST, SECONDARY)), MuscleTargets.forGroup(chips, G.LEGS))
        assertEquals(chips, MuscleTargets.forGroup(chips, G.ARMS))
    }
}
