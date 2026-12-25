package com.pete.dinnerdecider.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction

@Dao
interface StoreOffersDao {
    @Query("SELECT * FROM store_offers_cache WHERE storeNumber = :storeNumber")
    suspend fun getForStore(storeNumber: String): List<CachedStoreOfferEntity>

    @Query("DELETE FROM store_offers_cache WHERE storeNumber = :storeNumber")
    suspend fun deleteForStore(storeNumber: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<CachedStoreOfferEntity>)

    @Transaction
    suspend fun replaceForStore(storeNumber: String, items: List<CachedStoreOfferEntity>) {
        deleteForStore(storeNumber)
        if (items.isNotEmpty()) {
            insertAll(items)
        }
    }
}
