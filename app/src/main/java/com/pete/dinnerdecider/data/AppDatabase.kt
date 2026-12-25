package com.pete.dinnerdecider.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.pete.dinnerdecider.logic.RecipeCatalog

@Database(entities = [PantryItem::class, FavoriteMeal::class], version = 2, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun pantry(): PantryDao
    abstract fun favorites(): FavoritesDao

    companion object {
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE favorites ADD COLUMN recipeId TEXT")
                // Map legacy v1 title-only favorites to stable v2 recipe IDs where possible;
                // unmatched legacy titles stay intact with recipeId = NULL so no user data is lost.
                for ((legacyTitleLower, stableId) in RecipeCatalog.legacyTitleToId) {
                    db.execSQL(
                        "UPDATE favorites SET recipeId = ? WHERE recipeId IS NULL AND LOWER(TRIM(title)) = ?",
                        arrayOf<Any>(stableId, legacyTitleLower)
                    )
                }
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
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
