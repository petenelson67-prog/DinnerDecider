package com.pete.dinnerdecider

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.pete.dinnerdecider.data.AppDatabase
import com.pete.dinnerdecider.data.BackupCodec
import com.pete.dinnerdecider.data.BackupParseResult
import com.pete.dinnerdecider.data.FavoritesRepo
import com.pete.dinnerdecider.data.PantryRepo
import com.pete.dinnerdecider.data.PreferencesStore
import com.pete.dinnerdecider.logic.DiningMode
import com.pete.dinnerdecider.logic.KetoSuitability
import com.pete.dinnerdecider.logic.RecipeCatalog
import com.pete.dinnerdecider.logic.SuggestionEngine
import com.pete.dinnerdecider.logic.SuggestionQuery
import com.pete.dinnerdecider.logic.UserPreferences
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class StabilizationAndBackupOperationTest {

    @Test
    fun backupExportFileReadPreviewMergeReplaceAndInvalidRejectionLeaveExistingDataIntact() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val tempFile = File.createTempFile("dd_backup_test_", ".json", context.cacheDir)
        try {
            val pantryRepo = PantryRepo(db.pantry())
            val favRepo = FavoritesRepo(db.favorites())
            val prefsStore = PreferencesStore(context)

            // Seed initial confirmed user data
            pantryRepo.upsert("Chicken breast", 2)
            pantryRepo.upsert("Avocado", 3)
            val fajita = RecipeCatalog.findById("recipe_chicken_fajita_bowl")!!
            favRepo.toggleRecipe(fajita)
            val origPrefs = UserPreferences(
                mode = DiningMode.COOKING,
                ketoStrict = true,
                includeAdaptableKeto = false,
                cuisine = "Mexican",
                maxCookMinutes = 30,
                travelLimitMiles = 6,
                locationArea = "Parrish, FL",
                hasConfigured = true,
                preferredStoreChain = "PUBLIX",
                preferredStoreNumber = "1848"
            )
            prefsStore.save(origPrefs)

            // 1. Export to file via real output stream
            val exportedJson = BackupCodec.encode(
                pantry = pantryRepo.allSnapshot(),
                favorites = favRepo.allSnapshot(),
                preferences = prefsStore.load()
            )
            tempFile.outputStream().use { it.write(exportedJson.toByteArray(Charsets.UTF_8)) }

            // 2. Mutate current DB (simulate user adding new item before restore)
            pantryRepo.clear()
            favRepo.clear()
            pantryRepo.upsert("Salmon fillets", 1)
            val steak = RecipeCatalog.findById("recipe_steak_garlic_butter")!!
            favRepo.toggleRecipe(steak)

            // 3. Invalid / corrupt backups MUST fail validation and leave existing DB 100% untouched
            for (bad in listOf("", "   ", "{corrupt json", """{"schemaVersion":99,"pantry":[]}""")) {
                val res = BackupCodec.decode(bad)
                assertTrue("Expected Error for invalid input: $bad", res is BackupParseResult.Error)
            }
            assertEquals(listOf("Salmon fillets"), pantryRepo.allSnapshot().map { it.name })
            assertEquals(listOf("recipe_steak_garlic_butter"), favRepo.allSnapshot().mapNotNull { it.recipeId })

            // 4. Read back from file via real input stream & validate preview
            val readRaw = tempFile.inputStream().use { it.bufferedReader(Charsets.UTF_8).readText() }
            val preview = BackupCodec.decode(readRaw)
            assertTrue(preview is BackupParseResult.Success)
            val data = (preview as BackupParseResult.Success).data
            assertEquals(2, data.pantry.size)
            assertEquals(1, data.favorites.size)
            assertEquals("1848", data.preferences?.preferredStoreNumber)

            // 5. MERGE restore: preserves existing Salmon + Steak AND adds Chicken, Avocado, Fajita
            data.pantry.forEach { pantryRepo.upsert(it.name, it.qty) }
            data.favorites.forEach { favRepo.saveRaw(it.title, it.keto, it.cuisine, it.recipeId) }
            val mergedPantryNames = pantryRepo.allSnapshot().map { it.name }.toSet()
            assertEquals(setOf("Salmon fillets", "Chicken breast", "Avocado"), mergedPantryNames)
            val mergedFavIds = favRepo.allSnapshot().mapNotNull { it.recipeId }.toSet()
            assertEquals(setOf("recipe_steak_garlic_butter", "recipe_chicken_fajita_bowl"), mergedFavIds)

            // 6. REPLACE restore: clears existing data and restores only backup contents
            pantryRepo.clear()
            favRepo.clear()
            data.pantry.forEach { pantryRepo.upsert(it.name, it.qty) }
            data.favorites.forEach { favRepo.saveRaw(it.title, it.keto, it.cuisine, it.recipeId) }
            data.preferences?.let { prefsStore.save(it) }

            assertEquals(setOf("Chicken breast", "Avocado"), pantryRepo.allSnapshot().map { it.name }.toSet())
            assertEquals(listOf("recipe_chicken_fajita_bowl"), favRepo.allSnapshot().mapNotNull { it.recipeId })
            assertEquals("1848", prefsStore.load().preferredStoreNumber)
        } finally {
            tempFile.delete()
            db.close()
        }
    }

    @Test
    fun strictKetoRemainsStrictlyDistinctFromAdaptableKeto() {
        val strictOnly = SuggestionEngine.suggest(
            SuggestionQuery(
                ketoStrict = true,
                includeAdaptableKeto = false,
                maxCookMinutes = 90,
                limit = 50
            )
        )
        assertTrue(strictOnly.picks.isNotEmpty())
        assertTrue(
            "Strict keto must NEVER include adaptable or non-keto recipes unless opted in",
            strictOnly.picks.all { it.recipe.ketoSuitability == KetoSuitability.STRICT_KETO }
        )

        val withAdaptable = SuggestionEngine.suggest(
            SuggestionQuery(
                ketoStrict = true,
                includeAdaptableKeto = true,
                maxCookMinutes = 90,
                limit = 50
            )
        )
        assertTrue(withAdaptable.picks.size > strictOnly.picks.size)
        assertTrue(withAdaptable.picks.any { it.recipe.ketoSuitability == KetoSuitability.ADAPTABLE })
        assertTrue(withAdaptable.picks.none { it.recipe.ketoSuitability == KetoSuitability.NOT_KETO })
    }
}
