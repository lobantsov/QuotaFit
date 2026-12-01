package com.quotafit.app.data.local.entity

import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "body_measurements",
    foreignKeys = [ForeignKey(entity = WeightLogEntity::class, parentColumns = ["id"],
        childColumns = ["weightLogId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["weightLogId", "measurementType"], unique = true)])
data class BodyMeasurementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val measurementType: String,
    val valueCm: Double,
    val timestamp: Long,
    val weightLogId: Long? = null
)