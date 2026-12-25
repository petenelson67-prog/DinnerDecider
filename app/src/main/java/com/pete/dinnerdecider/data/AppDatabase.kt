package com.pete.dinnerdecider.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [PantryItem::class, FavoriteMeal::class], version = 1)
abstract class AppDatabase : RoomDatabase() {
    abstract fun pantry(): PantryDao
    abstract fun favorites(): FavoritesDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null
        fun get(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "dinner.db"
                ).fallbackToDestructiveMigration()
                .build().also { INSTANCE = it }
            }
    }
}
