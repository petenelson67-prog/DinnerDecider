package com.pete.dinnerdecider

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.pete.dinnerdecider.logic.DiningMode
import com.pete.dinnerdecider.logic.DiningOutAdvisor
import com.pete.dinnerdecider.logic.RestaurantLookupResult
import com.pete.dinnerdecider.logic.RestaurantSource
import com.pete.dinnerdecider.logic.UserPreferences
import com.pete.dinnerdecider.ml.IngredientLabelFilter
import com.pete.dinnerdecider.ml.PhotoCaptureHelper
import com.pete.dinnerdecider.ml.PhotoDecodeResult
import com.pete.dinnerdecider.net.PlacesClient
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.IOException
import kotlin.io.path.createTempDirectory

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PhotoAndOnlineTest {
    @Test
    fun genericMlLabelsAreFilteredOutAndSpecificIngredientsPass() {
        val raw = listOf(
            "Food", "Shelf", "Tableware", "Dishware", "Kitchen", "Packaging",
            "Bottle", "Box", "Natural foods", "Vegetable", "Produce",
            "Tomatoes", "Chicken breast", "Avocados", "Bell pepper"
        )
        val filtered = IngredientLabelFilter.filterToSpecificIngredients(raw)
        assertEquals(listOf("tomato", "chicken", "avocado", "bell pepper"), filtered)
        assertFalse(filtered.any { it in setOf("food", "shelf", "tableware", "box", "bottle", "vegetable") })
    }

    @Test
    fun photoDecodeReportsMissingAndCorruptFilesAndCleansUpTempFile() {
        val tmpDir = createTempDirectory(prefix = "dd_photo_test").toFile()
        try {
            val missing = File(tmpDir, "missing.jpg")
            assertTrue(PhotoCaptureHelper.decodeFromFile(missing) is PhotoDecodeResult.Error)

            val empty = File(tmpDir, "empty.jpg")
            empty.writeBytes(byteArrayOf())
            assertTrue(PhotoCaptureHelper.decodeFromFile(empty) is PhotoDecodeResult.Error)

            PhotoCaptureHelper.cleanupTempFile(empty)
            assertFalse(empty.exists())

            assertEquals(1, PhotoCaptureHelper.computeSampleSize(800, 600, 1600))
            assertEquals(4, PhotoCaptureHelper.computeSampleSize(4000, 3000, 1600))
        } finally {
            tmpDir.deleteRecursively()
        }
    }

    @Test
    fun fileProviderCreatesValidContentUriAndCleansUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val target = PhotoCaptureHelper.createCameraCaptureTarget(context)
        try {
            assertEquals("content", target.uri.scheme)
            assertTrue(target.uri.authority!!.endsWith(".fileprovider"))
            assertTrue(target.file.parentFile!!.name == "camera")
        } finally {
            PhotoCaptureHelper.cleanupTempFile(target.file)
            assertFalse(target.file.exists())
        }
    }

    @Test
    fun diningOutAdvisorRespectsModeLocationAndCuisine() {
        val tiMexicanTakeout = UserPreferences(
            mode = DiningMode.TAKEOUT,
            ketoStrict = true,
            cuisine = "Mexican",
            locationArea = "Treasure Island, FL",
            travelLimitMiles = 5
        )
        val ideas = DiningOutAdvisor.savedLocalIdeas(tiMexicanTakeout)
        assertEquals(1, ideas.size)
        assertEquals(RestaurantSource.SAVED_LOCAL_IDEA, ideas.first().source)
        assertTrue(ideas.first().mapsUrl.startsWith("https://www.google.com/maps/search/?api=1&query="))

        // Cooking mode should not surface restaurant saved ideas
        assertTrue(DiningOutAdvisor.savedLocalIdeas(tiMexicanTakeout.copy(mode = DiningMode.COOKING)).isEmpty())

        // Unrelated city should not force Treasure Island ideas
        assertTrue(DiningOutAdvisor.savedLocalIdeas(tiMexicanTakeout.copy(locationArea = "Seattle, WA")).isEmpty())

        // Unrelated cuisine should not force Mexican VIP idea
        assertTrue(DiningOutAdvisor.savedLocalIdeas(tiMexicanTakeout.copy(cuisine = "Italian")).isEmpty())
    }

    @Test
    fun placesClientHandlesMissingKeyNetworkErrorsAndValidJsonCleanly() {
        val noKey = PlacesClient("")
        assertTrue(noKey.searchRestaurants("Treasure Island, FL", "Mexican", true, true) is RestaurantLookupResult.Unavailable)

        val failingHttp = OkHttpClient.Builder()
            .addInterceptor { throw IOException("No network") }
            .build()
        val offlineClient = PlacesClient("dummy-key", failingHttp)
        val err = offlineClient.searchRestaurants("Treasure Island, FL", "Mexican", true, false)
        assertTrue(err is RestaurantLookupResult.Error)

        val malformedJsonClient = PlacesClient("dummy-key")
        assertTrue(malformedJsonClient.parsePlacesJson("{not valid json") is RestaurantLookupResult.Error)

        val okHttp = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val json = """{"status":"OK","results":[{"name":"Baja Grill","formatted_address":"123 Gulf Blvd, Treasure Island, FL"}]}"""
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(json.toResponseBody())
                    .build()
            }
            .build()
        val liveClient = PlacesClient("dummy-key", okHttp)
        val ok = liveClient.searchRestaurants("Treasure Island, FL", "Mexican", true, true)
        assertTrue(ok is RestaurantLookupResult.LiveVerified)
        val places = (ok as RestaurantLookupResult.LiveVerified).places
        assertEquals(1, places.size)
        assertEquals("Baja Grill", places.first().name)
        assertEquals(RestaurantSource.LIVE_VERIFIED, places.first().source)
        assertTrue(places.first().mapsUrl.startsWith("https://www.google.com/maps/search/?api=1&query="))
    }
}
