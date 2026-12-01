package com.quotafit.app.domain.samsungimport

import com.quotafit.app.data.local.entity.ProductEntity
import com.quotafit.app.domain.repository.ProductRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/** What a Samsung Health file would add: new products and how many rows are left out. */
data class SamsungImportPreview(val toAdd: List<ImportedProduct>, val skipped: Int)

/** One-time import of products from a Samsung Health CSV; products whose name already exists are skipped. */
class ImportSamsungProductsUseCase @Inject constructor(
    private val repository: ProductRepository
) {
    suspend fun preview(csv: String): SamsungImportPreview? {
        val parsed = SamsungProductsCsvParser.parse(csv) ?: return null
        val existing = repository.getAllProducts().first().map { it.name.trim().lowercase() }.toSet()
        val toAdd = parsed.products.filter { it.name.lowercase() !in existing }
        val skipped = parsed.invalidRows + parsed.duplicateRows + (parsed.products.size - toAdd.size)
        return SamsungImportPreview(toAdd, skipped)
    }

    suspend fun import(products: List<ImportedProduct>): Int {
        products.forEach {
            repository.insertProduct(ProductEntity(name = it.name, calories = it.calories, proteins = it.proteins,
                fats = it.fats, carbohydrates = it.carbohydrates))
        }
        return products.size
    }
}
