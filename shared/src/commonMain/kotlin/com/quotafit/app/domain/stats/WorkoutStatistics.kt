package com.quotafit.app.domain.stats

import com.quotafit.app.data.local.entity.WorkoutSessionEntity
import com.quotafit.app.data.local.entity.WorkoutSetRecord
import com.quotafit.app.domain.model.ExerciseCategory
import com.quotafit.app.domain.model.Side

/** A finished workout as a line of the history. Volume is the sum of weight × reps. */
data class WorkoutHistoryItem(
    val sessionId: Long,
    val name: String,
    val startTime: Long,
    val durationMinutes: Int,
    val exerciseCount: Int,
    val setCount: Int,
    val volume: Double,
    val categories: List<ExerciseCategory>
)

/** The sets of one exercise in one workout. */
data class SessionExercise(
    val exerciseLogId: Long,
    val exerciseId: Long,
    val exerciseName: String,
    val category: ExerciseCategory,
    val sets: List<WorkoutSetRecord>
)

/** How one exercise went in one workout. */
data class ExerciseProgressPoint(
    val sessionId: Long,
    val date: Long,
    val maxWeight: Double,
    val volume: Double,
    val reps: Int,
    val sets: List<WorkoutSetRecord>
)

/** Progress of one exercise over time; [points] go from the oldest workout to the newest. */
data class ExerciseStats(
    val exerciseId: Long,
    val name: String,
    val category: ExerciseCategory,
    val points: List<ExerciseProgressPoint>
) {
    val sessionCount: Int get() = points.size
    val bestWeight: Double get() = points.maxOf { it.maxWeight }
    val lastWeight: Double get() = points.last().maxWeight
    val lastDate: Long get() = points.last().date
    /** Heaviest set of the last workout against the first one; null with a single workout. */
    val weightChange: Double? get() = if (points.size < 2) null else points.last().maxWeight - points.first().maxWeight
}

/** Load of one muscle group, from the exercise category. */
data class MuscleGroupStats(
    val category: ExerciseCategory,
    val sessionCount: Int,
    val setCount: Int,
    val reps: Int,
    val volume: Double,
    val lastDate: Long
)

/** One side of a set (null for a normal two-sided set) with its weight and reps. */
data class SidePart(val side: Side?, val weight: Double, val reps: Int)

/** A normal set is one part; a one-sided set is its left part and then its right part. */
fun WorkoutSetRecord.parts(): List<SidePart> =
    if (isOneSided) listOf(SidePart(Side.LEFT, weight, reps), SidePart(Side.RIGHT, weightRight!!, repsRight!!))
    else listOf(SidePart(null, weight, reps))

/** How far back statistics look. */
enum class StatsPeriod(private val days: Int?) {
    MONTH(30), QUARTER(90), ALL(null);

    fun startFrom(now: Long): Long? = days?.let { now - it * DAY_MILLIS }

    private companion object {
        const val DAY_MILLIS = 24L * 60 * 60 * 1000
    }
}

/** Builds workout history and statistics from logged sets. Pure functions, no storage. */
object WorkoutStatistics {

    fun since(records: List<WorkoutSetRecord>, start: Long?): List<WorkoutSetRecord> =
        if (start == null) records else records.filter { it.startTime >= start }

    fun history(sessions: List<WorkoutSessionEntity>, records: List<WorkoutSetRecord>): List<WorkoutHistoryItem> {
        val bySession = records.groupBy { it.sessionId }
        return sessions.filter { it.startTime != null && it.endTime != null }
            .sortedByDescending { it.startTime }
            .map { session ->
                val sets = bySession[session.id].orEmpty()
                WorkoutHistoryItem(
                    sessionId = session.id,
                    name = session.name,
                    startTime = session.startTime!!,
                    durationMinutes = ((session.endTime!! - session.startTime!!) / 60_000L).toInt().coerceAtLeast(0),
                    exerciseCount = sets.map { it.exerciseLogId }.distinct().size,
                    setCount = sets.size,
                    volume = sets.sumOf { it.volume },
                    categories = sets.sortedBy { it.exerciseLogId }.map { ExerciseCategory.from(it.category) }.distinct()
                )
            }
    }

    fun sessionExercises(sessionId: Long, records: List<WorkoutSetRecord>): List<SessionExercise> =
        records.filter { it.sessionId == sessionId }
            .groupBy { it.exerciseLogId } // records already come in the workout's exercise order
            .entries
            .map { (logId, sets) ->
                val first = sets.first()
                SessionExercise(logId, first.exerciseId, first.exerciseName, ExerciseCategory.from(first.category),
                    sets.sortedBy { it.setNumber })
            }

    /** Exercises done most recently come first. */
    fun exercises(records: List<WorkoutSetRecord>): List<ExerciseStats> =
        records.groupBy { it.exerciseId }.map { (exerciseId, sets) ->
            val points = sets.groupBy { it.sessionId }.map { (sessionId, sessionSets) ->
                ExerciseProgressPoint(
                    sessionId = sessionId,
                    date = sessionSets.first().startTime,
                    maxWeight = sessionSets.maxOf { it.maxWeight },
                    volume = sessionSets.sumOf { it.volume },
                    reps = sessionSets.sumOf { it.totalReps },
                    sets = sessionSets.sortedBy { it.setNumber }
                )
            }.sortedBy { it.date }
            val latest = sets.maxBy { it.startTime }
            ExerciseStats(exerciseId, latest.exerciseName, ExerciseCategory.from(latest.category), points)
        }.sortedWith(compareByDescending<ExerciseStats> { it.lastDate }.thenBy { it.name.lowercase() })

    /** Groups with the most sets come first. */
    fun muscleGroups(records: List<WorkoutSetRecord>): List<MuscleGroupStats> =
        records.groupBy { ExerciseCategory.from(it.category) }.map { (category, sets) ->
            MuscleGroupStats(
                category = category,
                sessionCount = sets.map { it.sessionId }.distinct().size,
                setCount = sets.size,
                reps = sets.sumOf { it.totalReps },
                volume = sets.sumOf { it.volume },
                lastDate = sets.maxOf { it.startTime }
            )
        }.sortedWith(compareByDescending<MuscleGroupStats> { it.setCount }.thenBy { it.category.ordinal })
}
