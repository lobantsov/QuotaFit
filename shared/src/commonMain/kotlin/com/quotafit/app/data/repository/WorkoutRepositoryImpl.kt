package com.quotafit.app.data.repository

import com.quotafit.app.data.local.dao.ExerciseDao
import com.quotafit.app.data.local.dao.ExerciseLogDao
import com.quotafit.app.data.local.dao.SetLogDao
import com.quotafit.app.data.local.dao.ImportRows
import com.quotafit.app.data.local.dao.WorkoutImportDao
import com.quotafit.app.data.local.entity.ExerciseMuscleEntity
import com.quotafit.app.data.local.entity.PlannedSetEntity
import com.quotafit.app.domain.workoutimport.ImportPlan
import com.quotafit.app.data.local.dao.WorkoutSessionDao
import com.quotafit.app.data.local.entity.ExerciseEntity
import com.quotafit.app.data.local.entity.ExerciseLogEntity
import com.quotafit.app.data.local.entity.ExerciseLogWithSets
import com.quotafit.app.data.local.entity.SetLogEntity
import com.quotafit.app.data.local.entity.WorkoutSessionEntity
import com.quotafit.app.data.local.entity.WorkoutSetRecord
import com.quotafit.app.data.local.entity.toEntity
import com.quotafit.app.data.local.entity.toTargets
import com.quotafit.app.domain.model.MuscleTarget
import com.quotafit.app.domain.model.PlannedExercise
import com.quotafit.app.domain.model.SavedWorkout
import com.quotafit.app.domain.repository.WorkoutRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class WorkoutRepositoryImpl(
    private val exerciseDao: ExerciseDao,
    private val sessionDao: WorkoutSessionDao,
    private val exerciseLogDao: ExerciseLogDao,
    private val setLogDao: SetLogDao,
    private val importDao: WorkoutImportDao
) : WorkoutRepository {

    override fun getExercises(): Flow<List<ExerciseEntity>> = exerciseDao.getAllExercises()

    override suspend fun getExerciseById(id: Long): ExerciseEntity? = exerciseDao.getExerciseById(id)

    override suspend fun findExerciseByName(name: String): ExerciseEntity? = exerciseDao.findByName(name)

    override suspend fun addExercise(exercise: ExerciseEntity): Long = exerciseDao.insert(exercise)

    override fun getArchivedExercises(): Flow<List<ExerciseEntity>> = exerciseDao.getArchivedExercises()

    override fun getExerciseUsage(): Flow<Map<Long, Int>> =
        exerciseDao.getUsage().map { list -> list.associate { it.exerciseId to it.workouts } }

    override suspend fun restoreExercise(id: Long) = exerciseDao.setArchived(id, false)

    override suspend fun updateExercise(exercise: ExerciseEntity) = exerciseDao.update(exercise)

    override fun getExerciseMuscles(): Flow<Map<Long, List<MuscleTarget>>> =
        exerciseDao.getAllMuscles().map { rows -> rows.groupBy { it.exerciseId }.mapValues { it.value.toTargets() } }

    override suspend fun setExerciseMuscles(exerciseId: Long, muscles: List<MuscleTarget>) =
        exerciseDao.replaceMuscles(exerciseId, muscles.distinctBy { it.muscle }.map { it.toEntity(exerciseId) })

    override suspend fun deleteExercise(exercise: ExerciseEntity): Boolean {
        if (exerciseDao.isExerciseInUse(exercise.id)) { exerciseDao.setArchived(exercise.id, true); return false }
        exerciseDao.delete(exercise)
        return true
    }

    override fun getActiveSession(): Flow<WorkoutSessionEntity?> = sessionDao.getActiveSession()

    override fun getFinishedSessions(): Flow<List<WorkoutSessionEntity>> = sessionDao.getFinishedSessions()

    override fun getTemplates(): Flow<List<WorkoutSessionEntity>> = sessionDao.getTemplates()

    override fun getSavedWorkouts(): Flow<List<SavedWorkout>> = sessionDao.getSavedWorkouts()

    override suspend fun getSessionById(id: Long): WorkoutSessionEntity? = sessionDao.getSessionById(id)

    override suspend fun insertSession(session: WorkoutSessionEntity): Long = sessionDao.insert(session)

    override suspend fun createWorkout(session: WorkoutSessionEntity, plan: List<PlannedExercise>): Long =
        sessionDao.createWithExercises(session, plan.map {
            ExerciseLogEntity(sessionId = 0, exerciseId = it.exerciseId, plannedSets = it.plannedSets)
        })

    override suspend fun updateSession(session: WorkoutSessionEntity) = sessionDao.update(session)

    override suspend fun deleteSession(session: WorkoutSessionEntity) = sessionDao.delete(session)

    override fun getSessionExercises(sessionId: Long): Flow<List<ExerciseLogWithSets>> =
        exerciseLogDao.getSessionExercises(sessionId)

    override fun observeSessionExercise(exerciseLogId: Long): Flow<ExerciseLogWithSets?> =
        exerciseLogDao.observeExerciseLog(exerciseLogId)

    override suspend fun getExerciseLogById(id: Long): ExerciseLogEntity? = exerciseLogDao.getExerciseLogById(id)

    override suspend fun addExerciseToSession(sessionId: Long, exerciseId: Long, plannedSets: Int): Long =
        exerciseLogDao.insertLast(ExerciseLogEntity(sessionId = sessionId, exerciseId = exerciseId, plannedSets = plannedSets))

    override suspend fun updateExerciseRest(exerciseLogId: Long, restSeconds: Int?) =
        exerciseLogDao.updateRest(exerciseLogId, restSeconds)

    override suspend fun updatePlannedSet(set: PlannedSetEntity) = exerciseLogDao.updatePlannedSet(set)

    override suspend fun addPlannedSet(exerciseLogId: Long) { exerciseLogDao.appendPlannedSet(exerciseLogId) }

    override suspend fun deletePlannedSet(set: PlannedSetEntity) = exerciseLogDao.deletePlannedSet(set)

    override suspend fun reorderSessionExercises(exerciseLogIds: List<Long>) = exerciseLogDao.reorder(exerciseLogIds)

    override suspend fun updatePlannedSets(exerciseLogId: Long, plannedSets: Int) =
        exerciseLogDao.updatePlannedSets(exerciseLogId, plannedSets)

    override suspend fun getLastFinishedSet(exerciseId: Long): SetLogEntity? = setLogDao.getLastFinishedSet(exerciseId)

    override suspend fun removeExerciseFromSession(exerciseLogId: Long) = exerciseLogDao.deleteById(exerciseLogId)

    override suspend fun addSet(exerciseLogId: Long, weight: Double, reps: Int, weightRight: Double?, repsRight: Int?): Long =
        setLogDao.insertNextSet(exerciseLogId, weight, reps, weightRight, repsRight)

    override suspend fun updateSet(set: SetLogEntity) = setLogDao.update(set)

    override suspend fun deleteSet(set: SetLogEntity) = setLogDao.deleteAndRenumber(set)

    override suspend fun importWorkout(plan: ImportPlan): Long =
        importDao.importWorkout(WorkoutSessionEntity(name = plan.name), plan.exercises.map { exercise ->
            val new = exercise.newExercise
            ImportRows(
                existingId = exercise.existingId,
                newExercise = new?.let {
                    ExerciseEntity(name = it.name, category = it.category.name, equipment = it.equipment.name,
                        isUnilateral = it.oneSided, role = it.role.name, isBodyweight = it.bodyweight,
                        restSeconds = it.restSeconds ?: exercise.restSeconds)
                },
                muscles = new?.muscles.orEmpty().distinctBy { it.muscle }.map { it.toEntity(0) },
                plan = exercise.sets.map {
                    PlannedSetEntity(exerciseLogId = 0, setNumber = 0, weight = it.weight, reps = it.reps,
                        weightRight = it.weightRight, repsRight = it.repsRight, isWarmup = it.warmup, restSeconds = it.restSeconds)
                },
                restSeconds = exercise.restSeconds
            )
        })

    override fun getFinishedSetRecords(): Flow<List<WorkoutSetRecord>> = setLogDao.getFinishedSetRecords()
}
