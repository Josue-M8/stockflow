package com.example.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.Product
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductDao {
    @Query("SELECT * FROM products ORDER BY updatedAt DESC")
    fun getAllProducts(): Flow<List<Product>>

    @Query("SELECT * FROM products WHERE id = :id")
    suspend fun getProductById(id: Long): Product?

    @Query("SELECT * FROM products WHERE sku = :sku LIMIT 1")
    suspend fun getProductBySku(sku: String): Product?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: Product): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProducts(products: List<Product>)

    @Update
    suspend fun updateProduct(product: Product)

    @Delete
    suspend fun deleteProduct(product: Product)

    @Query("DELETE FROM products WHERE id = :id")
    suspend fun deleteProductById(id: Long)

    @Query("UPDATE products SET stockAvailable = :newStock, updatedAt = :timestamp WHERE id = :productId")
    suspend fun updateStockAvailable(productId: Long, newStock: Int, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE products SET defectiveUnits = :defects, updatedAt = :timestamp WHERE id = :productId")
    suspend fun updateDefectiveUnits(productId: Long, defects: Int, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE products SET safetyStock = :sSafety, leadTimeDays = :leadTime, baseSalesRate = :vBase, peakSalesAmplitude = :amplitude, cycleDays = :cycleDays, defectRateMu = :defectRateMu, updatedAt = :timestamp WHERE id = :productId")
    suspend fun updatePredictionConfig(
        productId: Long,
        sSafety: Double,
        leadTime: Double,
        vBase: Double,
        amplitude: Double,
        cycleDays: Double,
        defectRateMu: Double = 0.0,
        timestamp: Long = System.currentTimeMillis()
    )
}
