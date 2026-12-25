package com.pete.dinnerdecider.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.pete.dinnerdecider.data.ReposProvider
import com.pete.dinnerdecider.data.PantryItem
import com.pete.dinnerdecider.logic.MealSuggestion
import com.pete.dinnerdecider.ml.ImageLabeler
import com.pete.dinnerdecider.net.PlacesClient
import com.pete.dinnerdecider.net.StoresClient
import com.pete.dinnerdecider.BuildConfig

class DinnerViewModel(app: Application) : AndroidViewModel(app) {
    private val _ketoStrict = MutableStateFlow(true)
    val ketoStrictFlow: StateFlow<Boolean> = _ketoStrict.asStateFlow()
    var ketoStrict: Boolean
        get() = _ketoStrict.value
        private set(value) { _ketoStrict.value = value }

    private val _cuisine = MutableStateFlow("Mexican")
    val cuisineFlow: StateFlow<String> = _cuisine.asStateFlow()
    var cuisine: String
        get() = _cuisine.value
        private set(value) { _cuisine.value = value }

    private val _maxCookMinutes = MutableStateFlow(30)
    val maxCookMinutesFlow: StateFlow<Int> = _maxCookMinutes.asStateFlow()
    var maxCookMinutes: Int
        get() = _maxCookMinutes.value
        private set(value) { _maxCookMinutes.value = value }

    private val _travelWillingness = MutableStateFlow(5)
    val travelWillingnessFlow: StateFlow<Int> = _travelWillingness.asStateFlow()
    var travelWillingness: Int
        get() = _travelWillingness.value
        private set(value) { _travelWillingness.value = value }

    fun setKetoStrict(value: Boolean) { _ketoStrict.value = value }
    fun setCuisine(value: String) { _cuisine.value = value }
    fun setMaxCookMinutes(value: Int) { _maxCookMinutes.value = value }
    fun setTravelWillingness(value: Int) { _travelWillingness.value = value }

    fun updateWizard(ketoStrict: Boolean, cuisine: String, maxMins: Int, travel: Int) {
        _ketoStrict.value = ketoStrict
        _cuisine.value = cuisine
        _maxCookMinutes.value = maxMins
        _travelWillingness.value = travel
    }

    private val pantryRepo = ReposProvider.pantry(app)
    private val favoritesRepo = ReposProvider.favorites(app)

    val pantry = pantryRepo.all().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val favorites = favoritesRepo.all().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    suspend fun addPantry(name: String) = pantryRepo.upsert(name)
    suspend fun addPantryMany(names: List<String>) = pantryRepo.upsertMany(names)
    suspend fun removePantry(item: PantryItem) = pantryRepo.delete(item)
    suspend fun clearPantry() = pantryRepo.clear()

    suspend fun saveFavorite(s: MealSuggestion) {
        favoritesRepo.save(s.title, s.keto, cuisine)
    }

    private val labeler = ImageLabeler()

    suspend fun loadBitmap(uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        val ctx = getApplication<Application>()
        val src = ctx.contentResolver.openInputStream(uri) ?: return@withContext null
        val bmp = android.graphics.BitmapFactory.decodeStream(src)
        src.close()
        bmp
    }

    suspend fun labelBitmap(bmp: Bitmap): List<String> = withContext(Dispatchers.Default) {
        labeler.labels(bmp)
            .map { it.lowercase() }
            .map { it.replace("food", "").trim() }
            .filter { it.isNotBlank() }
            .distinct()
    }

    val hasPlacesKey: Boolean get() = BuildConfig.PLACES_API_KEY.isNotBlank()
    private val places by lazy { PlacesClient(BuildConfig.PLACES_API_KEY) }
    private val stores by lazy { StoresClient() }

    suspend fun searchRestaurants(area: String): List<String> = withContext(Dispatchers.IO) {
        places.restaurantsInArea(area, cuisine.ifBlank { "mexican" })
    }

    suspend fun fetchDeals(url: String): List<String> = withContext(Dispatchers.IO) {
        stores.weeklyDeals(url)
    }
}
