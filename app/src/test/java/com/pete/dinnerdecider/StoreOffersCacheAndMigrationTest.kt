package com.pete.dinnerdecider

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.pete.dinnerdecider.data.AppDatabase
import com.pete.dinnerdecider.grocery.KnownStores
import com.pete.dinnerdecider.grocery.MultiBuyRequirement
import com.pete.dinnerdecider.grocery.PublixSavingsClient
import com.pete.dinnerdecider.grocery.ShopDate
import com.pete.dinnerdecider.grocery.StoreOffer
import com.pete.dinnerdecider.grocery.StoreOffersLoadResult
import com.pete.dinnerdecider.grocery.StoreOffersRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class StoreOffersCacheAndMigrationTest {

    private class FakePublixClient(
        private val responses: Map<String, Result<List<StoreOffer>>>
    ) : PublixSavingsClient() {
        override fun fetchStoreOffers(storeNumber: String, nowEpochMillis: Long): Result<List<StoreOffer>> =
            responses[storeNumber] ?: Result.failure(IllegalStateException("Network offline"))
    }

    private fun offer(id: String, store: String, title: String, from: ShopDate, to: ShopDate) = StoreOffer(
        id = id,
        storeNumber = store,
        title = title,
        description = "",
        priceLine = "$4.99",
        additionalSavings = null,
        additionalDealInfo = null,
        finalPrice = 4.99,
        priceQualifier = null,
        validFrom = from,
        validTo = to,
        minimumPurchase = 0,
        multiBuyRequirement = MultiBuyRequirement.NONE,
        multiBuyNote = "Single-item price",
        isBogo = false,
        isDigitalCoupon = false,
        isSneakPeek = false,
        savingType = "WeeklyAd",
        categories = emptyList(),
        terms = null,
        sourceUrl = KnownStores.PUBLIX_WEEKLY_AD_URL,
        fetchedAtEpochMillis = System.currentTimeMillis()
    )

    @Test
    fun freshDatabaseStartsWithEmptyConfirmedPantry() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            assertTrue("Confirmed pantry must start empty with zero sample items", db.pantry().allSnapshot().isEmpty())
            assertTrue(db.favorites().allSnapshot().isEmpty())
        } finally {
            db.close()
        }
    }

    @Test
    fun perStoreCacheSeparates1305And1848AndExcludesExpiredOfflineOffers() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val today = ShopDate(2026, 12, 25)
            val store1305 = KnownStores.PUBLIX_PRESETS.first { it.storeNumber == "1305" }
            val store1848 = KnownStores.PUBLIX_PRESETS.first { it.storeNumber == "1848" }

            val onlineClient = FakePublixClient(
                mapOf(
                    "1305" to Result.success(
                        listOf(
                            offer("o1305_cur", "1305", "Chicken Breast #1305", ShopDate(2026, 12, 17), ShopDate(2026, 12, 25)),
                            offer("o1305_exp", "1305", "Expired Ribeye #1305", ShopDate(2026, 12, 10), ShopDate(2026, 12, 16)),
                            offer("o1305_fut", "1305", "Future Salmon #1305", ShopDate(2026, 12, 26), ShopDate(2027, 1, 1))
                        )
                    ),
                    "1848" to Result.success(
                        listOf(
                            offer("o1848_cur", "1848", "Ground Beef #1848", ShopDate(2026, 12, 17), ShopDate(2026, 12, 25))
                        )
                    )
                )
            )

            val onlineRepo = StoreOffersRepository(db.storeOffers(), onlineClient)
            val res1305 = onlineRepo.loadOffers(store1305, today, forceRefresh = true)
            assertTrue(res1305 is StoreOffersLoadResult.Fresh)
            assertEquals(listOf("o1305_cur"), (res1305 as StoreOffersLoadResult.Fresh).validOffers.map { it.id })
            assertEquals(1, res1305.upcomingOfferCount)

            val res1848 = onlineRepo.loadOffers(store1848, today, forceRefresh = true)
            assertTrue(res1848 is StoreOffersLoadResult.Fresh)
            assertEquals(listOf("o1848_cur"), (res1848 as StoreOffersLoadResult.Fresh).validOffers.map { it.id })

            // Now simulate offline failure: #1305 cache must stay intact & still exclude expired/future offers
            val offlineRepo = StoreOffersRepository(db.storeOffers(), FakePublixClient(emptyMap()))
            val offline1305 = offlineRepo.loadOffers(store1305, today, forceRefresh = true)
            assertTrue(offline1305 is StoreOffersLoadResult.CachedOffline)
            val cached = offline1305 as StoreOffersLoadResult.CachedOffline
            assertEquals(listOf("o1305_cur"), cached.validOffers.map { it.id })
            assertEquals(1, cached.upcomingOfferCount)

            // Detwiler's returns honest provisional Unavailable with official link
            val detwilersRes = offlineRepo.loadOffers(KnownStores.DETWILERS_PALMETTO, today)
            assertTrue(detwilersRes is StoreOffersLoadResult.Unavailable)
            assertEquals(KnownStores.DETWILERS_OFFICIAL_URL, (detwilersRes as StoreOffersLoadResult.Unavailable).officialUrl)
        } finally {
            db.close()
        }
    }

    @Test
    fun migration2To3PreservesExistingPantryAndFavoritesAndCreatesOfferCacheTable() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_2_3_test_${System.nanoTime()}.db"
        val dbFile = context.getDatabasePath(dbName)
        dbFile.parentFile?.mkdirs()

        // Create an authentic v2 database
        val v2 = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        try {
            v2.execSQL("CREATE TABLE IF NOT EXISTS `pantry_items` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `qty` INTEGER NOT NULL)")
            v2.execSQL("CREATE TABLE IF NOT EXISTS `favorites` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `keto` INTEGER NOT NULL, `cuisine` TEXT NOT NULL, `recipeId` TEXT)")
            v2.execSQL("INSERT INTO pantry_items (name, qty) VALUES ('Ribeye steak', 2), ('Butter', 1)")
            v2.execSQL("INSERT INTO favorites (title, keto, cuisine, recipeId) VALUES ('Garlic Butter Skillet Steak', 1, 'American', 'recipe_steak_garlic_butter')")
            v2.version = 2
        } finally {
            v2.close()
        }

        val upgraded = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(AppDatabase.MIGRATION_1_2, AppDatabase.MIGRATION_2_3)
            .allowMainThreadQueries()
            .build()
        try {
            val pantry = upgraded.pantry().allSnapshot()
            assertEquals(2, pantry.size)
            assertTrue(pantry.any { it.name == "Ribeye steak" && it.qty == 2 })

            val favs = upgraded.favorites().allSnapshot()
            assertEquals(1, favs.size)
            assertEquals("recipe_steak_garlic_butter", favs.first().recipeId)

            // Verify new store_offers_cache table works
            assertTrue(upgraded.storeOffers().getForStore("1305").isEmpty())
        } finally {
            upgraded.close()
            context.deleteDatabase(dbName)
        }
    }
}
