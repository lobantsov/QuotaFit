package com.quotafit.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "meal_logs",
    foreignKeys = [
        ForeignKey(entity = ProductEntity::class, parentColumns = ["id"], childColumns = ["productId"], onDelete = ForeignKey.SET_NULL),
        ForeignKey(entity = RecipeEntity::class, parentColumns = ["id"], childColumns = ["recipeId"], onDelete = ForeignKey.SET_NULL)
    ],
    indices = [Index("productId"), Index("recipeId")]
)
data class MealLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mealType: String,
    val timestamp: Long,
    val weightGrams: Double,

    val productId: Long? = null,
    val recipeId: Long? = null,

    val customCalories: Double? = null,
    val customProteins: Double? = null,
    val customFats: Double? = null,
    val customCarbohydrates: Double? = null
)