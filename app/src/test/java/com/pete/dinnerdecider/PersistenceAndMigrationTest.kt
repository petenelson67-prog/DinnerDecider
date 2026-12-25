package com.pete.dinnerdecider

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.pete.dinnerdecider.data.AppDatabase
import com.pete.dinnerdecider.data.BackupCodec
import com.pete.dinnerdecider.data.BackupParseResult
import com.pete.dinnerdecider.data.FavoriteMeal
import com.pete.dinnerdecider.data.FavoritesRepo
import com.pete.dinnerdecider.data.PantryItem
import com.pete.dinnerdecider.data.PantryRepo
import com.pete.dinnerdecider.data.PreferencesStore
import com.pete.dinnerdecider.logic.DiningMode
import com.pete.dinnerdecider.logic.RecipeCatalog
import com.pete.dinnerdecider.logic.UserPreferences
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PersistenceAndMigrationTest {
    @Test
    fun migration1To2PreservesPantryAndFavoritesAndMapsLegacyTitles() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_test_${System.nanoTime()}.db"
        val dbFile = context.getDatabasePath(dbName)
        dbFile.parentFile?.mkdirs()

        // Create an authentic v1 database with the exact v1 Room DDL and identity hash
        val v1 = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        try {
            v1.execSQL("CREATE TABLE IF NOT EXISTS `pantry_items` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `qty` INTEGER NOT NULL)")
            v1.execSQL("CREATE TABLE IF NOT EXISTS `favorites` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `keto` INTEGER NOT NULL, `cuisine` TEXT NOT NULL)")
            v1.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY, identity_hash TEXT)")
            v1.execSQL("INSERT OR REPLACE INTO room_master_table (id, identity_hash) VALUES(42, '6502ee52832177f5087e2c4a02662730')")
            v1.execSQL("INSERT INTO pantry_items (name, qty) VALUES ('Chicken breast', 2), ('Avocado', 3)")
            v1.execSQL("INSERT INTO favorites (title, keto, cuisine) VALUES ('Chicken fajita bowl (no tortilla)', 1, 'Mexican'), ('Grandma custom chili', 0, 'American')")
            v1.version = 1
        } finally {
            v1.close()
        }

        val upgraded = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(AppDatabase.MIGRATION_1_2, AppDatabase.MIGRATION_2_3)
            .allowMainThreadQueries()
            .build()
        try {
            val pantry = upgraded.pantry().allSnapshot()
            assertEquals(2, pantry.size)
            assertTrue(pantry.any { it.name == "Chicken breast" && it.qty == 2 })
            assertTrue(pantry.any { it.name == "Avocado" && it.qty == 3 })

            val favorites = upgraded.favorites().allSnapshot()
            assertEquals(2, favorites.size)
            val mapped = favorites.first { it.title == "Chicken fajita bowl (no tortilla)" }
            assertEquals("recipe_chicken_fajita_bowl", mapped.recipeId)

            val unmatched = favorites.first { it.title == "Grandma custom chili" }
            assertNull(unmatched.recipeId)
        } finally {
            upgraded.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun favoritesToggleAndRemoveByStableRecipeId() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val favRepo = FavoritesRepo(db.favorites())
            val pantryRepo = PantryRepo(db.pantry())
            val recipe = RecipeCatalog.findById("recipe_steak_garlic_butter")!!

            assertTrue(favRepo.toggleRecipe(recipe))
            val saved = favRepo.allSnapshot()
            assertEquals(1, saved.size)
            assertEquals("recipe_steak_garlic_butter", saved.first().recipeId)

            assertFalse(favRepo.toggleRecipe(recipe))
            assertTrue(favRepo.allSnapshot().isEmpty())

            // Pantry deduplicates normalized entries
            pantryRepo.upsert("Tomatoes")
            pantryRepo.upsert("tomato")
            assertEquals(1, pantryRepo.allSnapshot().size)
        } finally {
            db.close()
        }
    }

    @Test
    fun preferencesPersistAcrossInstances() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store1 = PreferencesStore(context)
        val updated = UserPreferences(
            mode = DiningMode.DINING_OUT,
            ketoStrict = true,
            includeAdaptableKeto = true,
            cuisine = "Mediterranean",
            maxCookMinutes = 40,
            travelLimitMiles = 12,
            locationArea = "St. Pete Beach, FL",
            hasConfigured = true
        )
        store1.save(updated)

        val store2 = PreferencesStore(context)
        assertEquals(updated, store2.load())
    }

    @Test
    fun backupCodecRoundTripsAndRejectsInvalidJson() {
        val pantry = listOf(PantryItem(id = 1, name = "Chicken", qty = 2))
        val favorites = listOf(
            FavoriteMeal(id = 1, title = "Chicken Fajita Bowl", keto = true, cuisine = "Mexican", recipeId = "recipe_chicken_fajita_bowl")
        )
        val prefs = UserPreferences(mode = DiningMode.TAKEOUT, ketoStrict = true, cuisine = "Mexican", travelLimitMiles = 8, hasConfigured = true)

        val json = BackupCodec.encode(pantry, favorites, prefs)
        val decoded = BackupCodec.decode(json)
        assertTrue(decoded is BackupParseResult.Success)
        val data = (decoded as BackupParseResult.Success).data
        assertEquals(1, data.pantry.size)
        assertEquals("Chicken", data.pantry.first().name)
        assertEquals(1, data.favorites.size)
        assertEquals("recipe_chicken_fajita_bowl", data.favorites.first().recipeId)
        assertEquals(DiningMode.TAKEOUT, data.preferences?.mode)
        assertEquals(8, data.preferences?.travelLimitMiles)

        assertTrue(BackupCodec.decode("{invalid").let { it is BackupParseResult.Error })
        assertTrue(BackupCodec.decode("   ").let { it is BackupParseResult.Error })
    }
}
