package com.example.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.Movement
import kotlinx.coroutines.flow.Flow

@Dao
interface MovementDao {
    @Query("SELECT * FROM movements ORDER BY timestamp DESC")
    fun getAllMovements(): Flow<List<Movement>>

    @Query("SELECT * FROM movements WHERE productId = :productId ORDER BY timestamp DESC")
    fun getMovementsByProduct(productId: Long): Flow<List<Movement>>

    @Query("SELECT * FROM movements WHERE type = :type ORDER BY timestamp DESC")
    fun getMovementsByType(type: String): Flow<List<Movement>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMovement(movement: Movement): Long

    @Delete
    suspend fun deleteMovement(movement: Movement)

    @Query("DELETE FROM movements WHERE id = :id")
    suspend fun deleteMovementById(id: Long)

    @Query("UPDATE movements SET orderStatus = :status WHERE id = :id")
    suspend fun updateOrderStatus(id: Long, status: String)
}
