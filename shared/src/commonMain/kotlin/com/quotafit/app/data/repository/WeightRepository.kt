package com.quotafit.app.data.repository

import androidx.room.immediateTransaction
import androidx.room.useWriterConnection
import com.quotafit.app.data.local.AppDatabase
import com.quotafit.app.data.local.entity.WeightLogEntity
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import com.quotafit.app.domain.model.WeightEntry
import com.quotafit.app.data.local.entity.BodyMeasurementEntity
import kotlin.time.Clock

class WeightRepository(
    private val database: AppDatabase,
    private val clock: Clock = Clock.System
) {
    private val dao get() = database.weightLogDao()
    fun history() = dao.getAll()

    fun entries() = combine(dao.getAll(), dao.measurements()) { weights, measurements ->
        val grouped = measurements.groupBy { it.weightLogId }
        weights.map { WeightEntry(it, grouped[it.id].orEmpty().associate { m -> m.measurementType to m.valueCm }) }
    }
    fun profileWeight() = database.userDao().getUser().map { it?.currentWeightKg?.toDouble() }

    suspend fun getEntry(id: Long): WeightEntry? = transaction {
        dao.getById(id)?.let { WeightEntry(it, dao.measurementsFor(id).associate { m -> m.measurementType to m.valueCm }) }
    }

    suspend fun save(weight: Double, timestamp: Long, id: Long = 0, measurements: Map<String, Double> = emptyMap()) {
        require(weight.isFinite() && weight > 0 && weight <= 1000)
        require(measurements.all { (type, value) ->
            type in com.quotafit.app.domain.model.BodyMeasure.entries.map { it.name } && value.isFinite() && value > 0 && value <= 500
        })
        require(timestamp >= 0 && timestamp <= clock.now().toEpochMilliseconds())
        transaction {
            if (id == 0L && dao.latest() == null) {
                database.userDao().getUserOnce()?.let { user ->
                    dao.insert(WeightLogEntity(weightKg = user.currentWeightKg.toDouble(),
                        timestamp = clock.now().toEpochMilliseconds() / 60000 * 60000))
                }
            }
            val savedId = if (id == 0L) dao.insert(WeightLogEntity(weightKg = weight, timestamp = timestamp))
            else {
                requireNotNull(dao.getById(id)) { "Weight entry no longer exists" }
                dao.update(WeightLogEntity(id, weight, timestamp))
                id
            }
            dao.deleteMeasurements(savedId)
            dao.insertMeasurements(measurements.map { (type, value) ->
                BodyMeasurementEntity(measurementType = type, valueCm = value, timestamp = timestamp, weightLogId = savedId)
            })
            syncProfile()
        }
    }

    suspend fun delete(id: Long) = transaction {
        dao.deleteById(id)
        syncProfile()
    }

    private suspend fun syncProfile() {
        // With no entries left, retain the last known profile weight.
        dao.latest()?.let { dao.updateProfileWeight(it.weightKg.toFloat()) }
    }

    /** Runs [block] in one write transaction; DAO calls inside it share the transaction's connection. */
    private suspend fun <R> transaction(block: suspend () -> R): R =
        database.useWriterConnection { it.immediateTransaction { block() } }
}
