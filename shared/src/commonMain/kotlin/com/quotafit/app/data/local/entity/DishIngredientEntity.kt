package com.quotafit.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "dish_ingredients",
    primaryKeys = ["dishId", "productId"],
    foreignKeys = [
        ForeignKey(entity = DishEntity::class, parentColumns = ["id"], childColumns = ["dishId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = ProductEntity::class, parentColumns = ["id"], childColumns = ["productId"], onDelete = ForeignKey.RESTRICT)
    ],
    indices = [Index("productId")]
)
data class DishIngredientEntity(
    val dishId: Long,
    val productId: Long,
    val weightGrams: Double
)
