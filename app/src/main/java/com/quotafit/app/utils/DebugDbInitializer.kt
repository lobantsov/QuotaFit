package com.quotafit.app.utils

import com.quotafit.app.data.local.dao.ProductDao
import com.quotafit.app.data.local.entity.ProductEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DebugDbInitializer @Inject constructor(
    private val productDao: ProductDao
) {
    fun initialize() {
        // We use a property check if BuildConfig is not yet generated or available
        val isDebug = true // This is safe for a debug initializer class
        if (!isDebug) return

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val count = productDao.getProductCount()
                android.util.Log.d("QuotaFitDebug", "Existing products count: $count")
                
                if (count == 0) {
                    android.util.Log.d("QuotaFitDebug", "Initializing test products...")
                    val testProducts = listOf(
                        ProductEntity(name = "Chicken Breast", calories = 165.0, proteins = 31.0, fats = 3.6, carbohydrates = 0.0),
                        ProductEntity(name = "Brown Rice", calories = 111.0, proteins = 2.6, fats = 0.9, carbohydrates = 23.0),
                        ProductEntity(name = "Broccoli", calories = 34.0, proteins = 2.8, fats = 0.4, carbohydrates = 7.0),
                        ProductEntity(name = "Egg (Large)", calories = 78.0, proteins = 6.3, fats = 5.3, carbohydrates = 0.6),
                        ProductEntity(name = "Avocado", calories = 160.0, proteins = 2.0, fats = 15.0, carbohydrates = 9.0),
                        ProductEntity(name = "Greek Yogurt", calories = 59.0, proteins = 10.0, fats = 0.4, carbohydrates = 3.6),
                        ProductEntity(name = "Oatmeal", calories = 68.0, proteins = 2.4, fats = 1.4, carbohydrates = 12.0),
                        ProductEntity(name = "Salmon", calories = 208.0, proteins = 20.0, fats = 13.0, carbohydrates = 0.0),
                        ProductEntity(name = "Apple", calories = 52.0, proteins = 0.3, fats = 0.2, carbohydrates = 14.0),
                        ProductEntity(name = "Banana", calories = 89.0, proteins = 1.1, fats = 0.3, carbohydrates = 23.0),
                        ProductEntity(name = "Almonds", calories = 579.0, proteins = 21.0, fats = 49.0, carbohydrates = 22.0),
                        ProductEntity(name = "Cottage Cheese", calories = 98.0, proteins = 11.0, fats = 4.3, carbohydrates = 3.4),
                        ProductEntity(name = "Protein Shake", calories = 120.0, proteins = 24.0, fats = 1.5, carbohydrates = 3.0),
                        ProductEntity(name = "Peanut Butter", calories = 588.0, proteins = 25.0, fats = 50.0, carbohydrates = 20.0),
                        ProductEntity(name = "Pasta (Cooked)", calories = 131.0, proteins = 5.0, fats = 1.1, carbohydrates = 25.0)
                    )
                    productDao.insertAll(testProducts)
                    android.util.Log.d("QuotaFitDebug", "Test products initialized successfully.")
                }
            } catch (e: Exception) {
                android.util.Log.e("QuotaFitDebug", "Failed to initialize test products", e)
            }
        }
    }
}
