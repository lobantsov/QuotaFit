package com.quotafit.app.data.repository

import com.quotafit.app.data.local.dao.ProductDao
import com.quotafit.app.data.local.entity.ProductEntity
import com.quotafit.app.domain.repository.ProductRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ProductRepositoryImpl @Inject constructor(
    private val productDao: ProductDao
) : ProductRepository {

    override fun getAllProducts(): Flow<List<ProductEntity>> {
        return productDao.getAllProducts()
    }

    override fun searchProducts(query: String): Flow<List<ProductEntity>> {
        return productDao.searchProducts(query)
    }

    override suspend fun getProductById(id: Long): ProductEntity? {
        return productDao.getProductById(id)
    }

    override suspend fun insertProduct(product: ProductEntity): Long {
        return productDao.insert(product)
    }

    override suspend fun updateProduct(product: ProductEntity) {
        productDao.update(product)
    }

    override suspend fun deleteProduct(product: ProductEntity) {
        productDao.delete(product)
    }

    override suspend fun isProductInUse(id: Long): Boolean = productDao.isProductInUse(id)

    override suspend fun existsProductByName(name: String): Boolean {
        return productDao.existsProductByName(name)
    }
}
