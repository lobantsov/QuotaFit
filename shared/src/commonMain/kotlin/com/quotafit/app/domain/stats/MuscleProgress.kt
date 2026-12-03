package com.quotafit.app.domain.stats

import com.quotafit.app.data.local.entity.WorkoutSetRecord
import com.quotafit.app.domain.model.ExerciseRole
import com.quotafit.app.domain.model.Muscle
import com.quotafit.app.domain.model.MuscleTarget
import com.quotafit.app.utils.DateUtils
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.min

/** How far back the muscle-group progress chart looks. */
enum class ProgressPeriod(val days: Int) {
    MONTH(31), QUARTER(92), HALF_YEAR(183), YEAR(366)
}

/** One completed set (or one side of a one-sided set) as the progress math needs it. */
data class StrengthSet(
    val exerciseId: Long,
    val name: String,
    val role: ExerciseRole,
    val isBodyweight: Boolean,
    val date: LocalDate,
    val weight: Double,
    val reps: Int,
    /** How much the exercise counts in the line it feeds: its role, times its involvement for a single muscle. */
    val share: Double = role.weight
)

/** Body weight logged on a day. */
data class BodyWeight(val date: LocalDate, val kg: Double)

/** The best set of an exercise on one day: its estimated one-rep max and the weight and reps logged. */
data class ExerciseDay(val date: LocalDate, val e1rm: Double, val weight: Double, val reps: Int)

/** A point of a progress line: change against the start of the period (0.223 = +22.3 %). */
data class ProgressPoint(val date: LocalDate, val value: Double, val gapBefore: Boolean)

/** One exercise in the index: its share, freshness, splice offset and own progress (log units). */
data class Contribution(val share: Double, val freshness: Double, val offset: Double, val progress: Double)

/** One exercise of a group: its line (spliced at the group level) and its own change in the period. */
data class ExerciseProgress(
    val exerciseId: Long,
    val name: String,
    val role: ExerciseRole,
    val isBodyweight: Boolean,
    val points: List<ProgressPoint>,
    val change: Double,
    val last: ExerciseDay
)

/** Strength index of a muscle group: one point per week, rebased to the start of the period. */
data class GroupProgress(val points: List<ProgressPoint>, val exercises: List<ExerciseProgress>) {
    val change: Double get() = points.lastOrNull()?.value ?: 0.0
}

/**
 * Strength progress of a muscle group from logged sets. Every exercise is measured against its own
 * start (logarithm of the estimated one-rep max, smoothed over time), and the group is the weighted
 * mean of its exercises: main ones count fully, accessory ones half, stale ones fade and drop out,
 * and a new exercise joins at the group's current level. Pure functions, no storage.
 */
object MuscleProgress {
    const val SMOOTHING_DAYS = 14.0
    const val FRESHNESS_DAYS = 21.0
    const val DROP_AFTER_DAYS = 42
    const val GAP_DAYS = 10
    const val MAX_REPS = 12
    const val BODY_SHARE = 0.95

    /** Epley estimate; reps above [MAX_REPS] count as [MAX_REPS]. Null for a set without weight or reps. */
    fun e1rm(weight: Double, reps: Int): Double? = when {
        reps <= 0 || !weight.isFinite() || weight <= 0 -> null
        reps == 1 -> weight
        else -> weight * (1 + min(reps, MAX_REPS) / 30.0)
    }

    /** For a bodyweight exercise most of the body is lifted too, plus the added weight. */
    fun effectiveWeight(weight: Double, isBodyweight: Boolean, bodyWeight: Double?): Double =
        if (isBodyweight) BODY_SHARE * (bodyWeight ?: 0.0) + weight else weight

    /** Latest body weight on or before [date]; before the first entry, the earliest one. */
    fun bodyWeightOn(date: LocalDate, weights: List<BodyWeight>): Double? =
        (weights.filter { it.date <= date }.maxByOrNull { it.date } ?: weights.minByOrNull { it.date })?.kg

    fun freshness(daysSince: Int): Double = exp(-daysSince / FRESHNESS_DAYS)

    /** Weighted mean of the exercises' levels, in log units. */
    fun groupIndex(contributions: List<Contribution>): Double {
        val total = contributions.sumOf { it.share * it.freshness }
        return if (total > 0) contributions.sumOf { it.share * it.freshness * (it.offset + it.progress) } / total else 0.0
    }

    /** The best set of every day of one exercise, oldest first; sets without weight are skipped. */
    fun dailyBest(sets: List<StrengthSet>, bodyWeights: List<BodyWeight>): List<ExerciseDay> =
        sets.groupBy { it.date }.mapNotNull { (date, daySets) ->
            daySets.mapNotNull { set ->
                val weight = effectiveWeight(set.weight, set.isBodyweight,
                    if (set.isBodyweight) bodyWeightOn(date, bodyWeights) else null)
                e1rm(weight, set.reps)?.let { ExerciseDay(date, it, set.weight, set.reps) }
            }.maxByOrNull { it.e1rm }
        }.sortedBy { it.date }

    /** Sets of finished workouts, a set per side for one-sided ones, dated in [zone]. */
    fun fromRecords(records: List<WorkoutSetRecord>, zone: TimeZone = TimeZone.currentSystemDefault()): List<StrengthSet> =
        records.flatMap { record ->
            val date = DateUtils.toLocalDate(record.startTime, zone)
            record.parts().map {
                StrengthSet(record.exerciseId, record.exerciseName, ExerciseRole.from(record.role), record.isBodyweight,
                    date, it.weight, it.reps)
            }
        }

    /** Sets of the exercises that work [muscle], each counted by its role and how much it works the muscle. */
    fun forMuscle(sets: List<StrengthSet>, muscles: Map<Long, List<MuscleTarget>>, muscle: Muscle): List<StrengthSet> {
        val involvement = muscles.mapNotNull { (id, targets) -> targets.firstOrNull { it.muscle == muscle }?.let { id to it.involvement } }
            .toMap()
        return sets.mapNotNull { set -> involvement[set.exerciseId]?.let { set.copy(share = set.role.weight * it.weight) } }
    }

    /** Progress of one muscle group from its [sets] for the [period] that ends [today]. */
    fun group(sets: List<StrengthSet>, bodyWeights: List<BodyWeight>, today: LocalDate, period: ProgressPeriod): GroupProgress {
        val tracks = sets.groupBy { it.exerciseId }.mapNotNull { (_, exerciseSets) ->
            val days = dailyBest(exerciseSets, bodyWeights)
            if (days.isEmpty()) null else Track(exerciseSets.maxBy { it.date }, days)
        }
        val groupLine = groupLine(tracks)
        val from = today.minus(period.days, DateTimeUnit.DAY)
        val weeks = weekly(groupLine).filter { it.first >= from }
        if (weeks.isEmpty()) return GroupProgress(emptyList(), emptyList())
        val base = weeks.first().second
        val exercises = tracks.mapNotNull { track ->
            val first = track.days.indexOfFirst { it.date >= from }
            if (first < 0) return@mapNotNull null
            ExerciseProgress(track.info.exerciseId, track.info.name, track.info.role, track.info.isBodyweight,
                points = rebased(weekly(track.line).filter { it.first >= from }, base),
                change = exp(track.progress.last() - track.progress[first]) - 1,
                last = track.days.last())
        }.sortedWith(compareBy<ExerciseProgress> { it.role.ordinal }.thenBy { it.name.lowercase() })
        return GroupProgress(rebased(weeks, base), exercises)
    }

    /** Group index (log units) on every day any of its exercises was done. */
    private fun groupLine(tracks: List<Track>): List<Pair<LocalDate, Double>> {
        val line = mutableListOf<Pair<LocalDate, Double>>()
        for (date in tracks.flatMap { track -> track.days.map { it.date } }.distinct().sorted()) {
            val counted = mutableListOf<Contribution>()
            val entering = mutableListOf<Pair<Track, Double>>()
            for (track in tracks) {
                val index = track.days.indexOfLast { it.date <= date }
                if (index < 0) continue
                val since = track.days[index].date.daysUntil(date)
                if (since > DROP_AFTER_DAYS) { track.included = false; continue }
                val progress = track.progress[index]
                if (track.included) counted += Contribution(track.info.share, freshness(since), track.offset, progress)
                else entering += track to progress
            }
            // A new (or returning) exercise starts at the level the group has without it.
            val level = if (counted.isNotEmpty()) groupIndex(counted) else line.lastOrNull()?.second ?: 0.0
            for ((track, progress) in entering) {
                track.offset = level - progress
                track.included = true
                counted += Contribution(track.info.share, 1.0, track.offset, progress)
            }
            line += date to groupIndex(counted)
            for (track in tracks) {
                val index = track.days.indexOfFirst { it.date == date }
                if (index >= 0) track.line += date to track.offset + track.progress[index]
            }
        }
        return line
    }

    /** The last value of every ISO week. */
    private fun weekly(line: List<Pair<LocalDate, Double>>): List<Pair<LocalDate, Double>> =
        line.groupBy { DateUtils.startOfWeek(it.first) }.values.map { it.last() }

    private fun rebased(line: List<Pair<LocalDate, Double>>, base: Double): List<ProgressPoint> =
        line.mapIndexed { i, (date, value) ->
            ProgressPoint(date, exp(value - base) - 1, i > 0 && line[i - 1].first.daysUntil(date) > GAP_DAYS)
        }

    /** One exercise while the group line is built: own progress per day and how it is spliced in. */
    private class Track(val info: StrengthSet, val days: List<ExerciseDay>) {
        /** Smoothed log e1RM against the first day: time-aware exponential average. */
        val progress: List<Double> = run {
            var smoothed = 0.0
            days.mapIndexed { i, day ->
                val x = ln(day.e1rm)
                smoothed = if (i == 0) x
                else smoothed + (1 - exp(-days[i - 1].date.daysUntil(day.date) / SMOOTHING_DAYS)) * (x - smoothed)
                smoothed
            }.let { s -> s.map { it - s.first() } }
        }
        var offset = 0.0
        var included = false
        val line = mutableListOf<Pair<LocalDate, Double>>()
    }
}
