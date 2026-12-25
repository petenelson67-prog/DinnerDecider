package com.pete.dinnerdecider.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoritesDao {
    @Query("SELECT * FROM favorites ORDER BY LOWER(title)")
    fun all(): Flow<List<FavoriteMeal>>

    @Query("SELECT * FROM favorites ORDER BY LOWER(title)")
    suspend fun allSnapshot(): List<FavoriteMeal>

    @Query("SELECT * FROM favorites WHERE recipeId = :recipeId LIMIT 1")
    suspend fun findByRecipeId(recipeId: String): FavoriteMeal?

    @Query("SELECT * FROM favorites WHERE LOWER(TRIM(title)) = LOWER(TRIM(:title)) LIMIT 1")
    suspend fun findByTitle(title: String): FavoriteMeal?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: FavoriteMeal)

    @Delete
    suspend fun delete(item: FavoriteMeal)

    @Query("DELETE FROM favorites WHERE recipeId = :recipeId")
    suspend fun deleteByRecipeId(recipeId: String)

    @Query("DELETE FROM favorites")
    suspend fun clear()
}
