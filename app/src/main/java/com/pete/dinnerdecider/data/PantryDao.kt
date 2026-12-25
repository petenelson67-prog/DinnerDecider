package com.pete.dinnerdecider.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface PantryDao {
    @Query("SELECT * FROM pantry_items ORDER BY LOWER(name)")
    fun all(): Flow<List<PantryItem>>

    @Query("SELECT * FROM pantry_items ORDER BY LOWER(name)")
    suspend fun allSnapshot(): List<PantryItem>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: PantryItem)

    @Delete
    suspend fun delete(item: PantryItem)

    @Query("DELETE FROM pantry_items")
    suspend fun clear()
}
