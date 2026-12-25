package com.pete.dinnerdecider.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.pete.dinnerdecider.logic.RecipeCatalog

@Database(
    entities = [PantryItem::class, FavoriteMeal::class, CachedStoreOfferEntity::class],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun pantry(): PantryDao
    abstract fun favorites(): FavoritesDao
    abstract fun storeOffers(): StoreOffersDao

    companion object {
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE favorites ADD COLUMN recipeId TEXT")
                for ((legacyTitleLower, stableId) in RecipeCatalog.legacyTitleToId) {
                    db.execSQL(
                        "UPDATE favorites SET recipeId = ? WHERE recipeId IS NULL AND LOWER(TRIM(title)) = ?",
                        arrayOf<Any>(stableId, legacyTitleLower)
                    )
                }
            }
        }

        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `store_offers_cache` (
                        `cacheKey` TEXT NOT NULL,
                        `offerId` TEXT NOT NULL,
                        `storeNumber` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `priceLine` TEXT NOT NULL,
                        `additionalSavings` TEXT,
                        `additionalDealInfo` TEXT,
                        `finalPrice` REAL,
                        `priceQualifier` TEXT,
                        `validFromIso` TEXT,
                        `validToIso` TEXT,
                        `minimumPurchase` INTEGER NOT NULL,
                        `multiBuyRequirement` TEXT NOT NULL,
                        `multiBuyNote` TEXT NOT NULL,
                        `isBogo` INTEGER NOT NULL,
                        `isDigitalCoupon` INTEGER NOT NULL,
                        `isSneakPeek` INTEGER NOT NULL,
                        `savingType` TEXT NOT NULL,
                        `categoriesCsv` TEXT NOT NULL,
                        `terms` TEXT,
                        `sourceUrl` TEXT NOT NULL,
                        `fetchedAtEpochMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`cacheKey`)
                    )
                    """.trimIndent()
                )
            }
        }

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "dinner.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
