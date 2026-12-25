package com.pete.dinnerdecider.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "pantry_items")
data class PantryItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val qty: Int = 1
)

@Entity(tableName = "favorites")
data class FavoriteMeal(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val keto: Boolean,
    val cuisine: String,
    val recipeId: String? = null
)

@Entity(tableName = "store_offers_cache")
data class CachedStoreOfferEntity(
    @PrimaryKey val cacheKey: String, // storeNumber + ":" + offerId
    val offerId: String,
    val storeNumber: String,
    val title: String,
    val description: String,
    val priceLine: String,
    val additionalSavings: String?,
    val additionalDealInfo: String?,
    val finalPrice: Double?,
    val priceQualifier: String?,
    val validFromIso: String?,
    val validToIso: String?,
    val minimumPurchase: Int,
    val multiBuyRequirement: String,
    val multiBuyNote: String,
    val isBogo: Boolean,
    val isDigitalCoupon: Boolean,
    val isSneakPeek: Boolean,
    val savingType: String,
    val categoriesCsv: String,
    val terms: String?,
    val sourceUrl: String,
    val fetchedAtEpochMillis: Long
)
