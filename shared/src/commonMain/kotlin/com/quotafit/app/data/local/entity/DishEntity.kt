package com.quotafit.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "dishes",
    foreignKeys = [
        ForeignKey(
            entity = RecipeEntity::class,
            parentColumns = ["id"],
            childColumns = ["recipeId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("recipeId")]
)
data class DishEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val initialWeight: Double,
    val remainingWeight: Double,
    val recipeId: Long? = null,
    val timestamp: Long,
    // Total KBZH stored to avoid re-calculating from ingredients every time
    val totalCalories: Double,
    val totalProteins: Double,
    val totalFats: Double,
    val totalCarbohydrates: Double
)
