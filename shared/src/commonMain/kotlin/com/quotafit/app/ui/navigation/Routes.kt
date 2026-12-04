package com.quotafit.app.ui.navigation

import kotlinx.serialization.Serializable

// Type-safe navigation routes. Argument names are read by view models through SavedStateHandle,
// so keep them stable (productId, recipeId, weight, sessionId, exerciseLogId, exerciseId).

@Serializable data object Onboarding
@Serializable data object Dashboard
@Serializable data object Settings
@Serializable data object WeightHistory
@Serializable data object WorkoutNew
@Serializable data object WorkoutImport
@Serializable data class WorkoutPlan(val sessionId: Long)
@Serializable data class WorkoutPreview(val sessionId: Long)
@Serializable data class WorkoutExercise(val exerciseLogId: Long)
@Serializable data class WorkoutHistorySession(val sessionId: Long)
@Serializable data class WorkoutExerciseProgress(val exerciseId: Long)
@Serializable data class QuickAddMacro(val logId: Long? = null, val date: Long = -1L)
@Serializable data class AddFood(val date: Long = -1L, val time: String? = null, val logIds: String? = null)
@Serializable data class DishManagement(val tab: Int = 0)
@Serializable data class EditRecipe(val recipeId: Long)
@Serializable data class SelectRecipeIngredient(val recipeId: Long)
@Serializable data class SelectIngredient(val selectedWeights: String? = null)
@Serializable data class SetIngredientPortion(val productId: Long, val weight: String = "0")
@Serializable data class LogMeal(val date: Long = -1L, val time: String? = null)
@Serializable data class CreateFood(val productId: Long = -1L)
@Serializable data class SetPortion(val productId: Long, val weight: String = "0")
@Serializable data object EditTarget
@Serializable data object Water
@Serializable data class AddWater(val date: Long, val logId: Long = -1L)
