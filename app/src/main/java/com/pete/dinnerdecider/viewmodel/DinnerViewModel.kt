package com.pete.dinnerdecider.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pete.dinnerdecider.BuildConfig
import com.pete.dinnerdecider.data.BackupCodec
import com.pete.dinnerdecider.data.BackupParseResult
import com.pete.dinnerdecider.data.FavoriteMeal
import com.pete.dinnerdecider.data.PantryItem
import com.pete.dinnerdecider.data.PreferencesStore
import com.pete.dinnerdecider.data.ReposProvider
import com.pete.dinnerdecider.logic.ConstraintAdjustment
import com.pete.dinnerdecider.logic.ConstraintAdjustmentKind
import com.pete.dinnerdecider.logic.DiningMode
import com.pete.dinnerdecider.logic.DiningOutAdvisor
import com.pete.dinnerdecider.logic.Recipe
import com.pete.dinnerdecider.logic.RecipeCatalog
import com.pete.dinnerdecider.logic.RestaurantLookupResult
import com.pete.dinnerdecider.logic.RestaurantOption
import com.pete.dinnerdecider.logic.SuggestionEngine
import com.pete.dinnerdecider.logic.SuggestionQuery
import com.pete.dinnerdecider.logic.SuggestionResult
import com.pete.dinnerdecider.logic.UserPreferences
import com.pete.dinnerdecider.ml.ImageAnalysisResult
import com.pete.dinnerdecider.ml.ImageLabeler
import com.pete.dinnerdecider.ml.PhotoCaptureHelper
import com.pete.dinnerdecider.ml.PhotoDecodeResult
import com.pete.dinnerdecider.net.PlacesClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class BackupSummary(
    val importedPantryCount: Int,
    val importedFavoritesCount: Int,
    val restoredPreferences: Boolean
)

class DinnerViewModel(app: Application) : AndroidViewModel(app) {
    private val prefsStore = PreferencesStore(app)
    private val pantryRepo = ReposProvider.pantry(app)
    private val favoritesRepo = ReposProvider.favorites(app)

    private val _preferences = MutableStateFlow(prefsStore.load())
    val preferences: StateFlow<UserPreferences> = _preferences.asStateFlow()

    val pantry: StateFlow<List<PantryItem>> = pantryRepo.all()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val favorites: StateFlow<List<FavoriteMeal>> = favoritesRepo.all()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _excludedRecipeIds = MutableStateFlow<Set<String>>(emptySet())
    val excludedRecipeIds: StateFlow<Set<String>> = _excludedRecipeIds.asStateFlow()

    val suggestionResult: StateFlow<SuggestionResult> = combine(
        _preferences,
        pantry,
        _excludedRecipeIds
    ) { prefs, pantryItems, excluded ->
        SuggestionEngine.suggest(
            SuggestionQuery(
                mode = prefs.mode,
                ketoStrict = prefs.ketoStrict,
                includeAdaptableKeto = prefs.includeAdaptableKeto,
                cuisine = prefs.cuisine,
                pantry = pantryItems.map { it.name },
                maxCookMinutes = prefs.maxCookMinutes,
                travelLimitMiles = prefs.travelLimitMiles,
                locationArea = prefs.locationArea,
                excludeRecipeIds = excluded
            )
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        SuggestionEngine.suggest(SuggestionQuery())
    )

    private val _liveRestaurantResult = MutableStateFlow<RestaurantLookupResult?>(null)
    val liveRestaurantResult: StateFlow<RestaurantLookupResult?> = _liveRestaurantResult.asStateFlow()

    private val _isSearchingRestaurants = MutableStateFlow(false)
    val isSearchingRestaurants: StateFlow<Boolean> = _isSearchingRestaurants.asStateFlow()

    private val labeler by lazy { ImageLabeler() }
    private val places by lazy { PlacesClient(BuildConfig.PLACES_API_KEY) }
    val hasLiveRestaurantLookup: Boolean get() = BuildConfig.PLACES_API_KEY.isNotBlank()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            PhotoCaptureHelper.cleanupStaleCameraFiles(app.cacheDir)
        }
    }

    private fun updatePrefs(resetExclusions: Boolean = true, transform: (UserPreferences) -> UserPreferences) {
        val updated = transform(_preferences.value).copy(hasConfigured = true)
        _preferences.value = updated
        prefsStore.save(updated)
        if (resetExclusions) {
            _excludedRecipeIds.value = emptySet()
        }
    }

    fun setMode(mode: DiningMode) = updatePrefs { it.copy(mode = mode) }
    fun setKetoStrict(strict: Boolean) = updatePrefs { it.copy(ketoStrict = strict) }
    fun setIncludeAdaptableKeto(include: Boolean) = updatePrefs { it.copy(includeAdaptableKeto = include) }
    fun setCuisine(cuisine: String) = updatePrefs { it.copy(cuisine = cuisine) }
    fun setMaxCookMinutes(minutes: Int) = updatePrefs { it.copy(maxCookMinutes = minutes.coerceIn(10, 90)) }
    fun setTravelLimitMiles(miles: Int) = updatePrefs(resetExclusions = false) {
        it.copy(travelLimitMiles = miles.coerceIn(1, 25))
    }
    fun setLocationArea(area: String) = updatePrefs(resetExclusions = false) {
        it.copy(locationArea = area)
    }

    fun markConfigured() {
        if (!_preferences.value.hasConfigured) {
            updatePrefs(resetExclusions = false) { it }
        }
    }

    /**
     * Rerolls eligible recommendations without mutating travel limit or any other constraint.
     */
    fun reroll() {
        val currentPicks = suggestionResult.value.picks
        if (currentPicks.isNotEmpty()) {
            _excludedRecipeIds.value = _excludedRecipeIds.value + currentPicks.map { it.recipe.id }
        }
    }

    fun resetShownPicks() {
        _excludedRecipeIds.value = emptySet()
    }

    fun applyAdjustment(adjustment: ConstraintAdjustment) {
        when (adjustment.kind) {
            ConstraintAdjustmentKind.INCREASE_COOK_TIME -> {
                val target = adjustment.newMaxCookMinutes ?: (_preferences.value.maxCookMinutes + 15)
                setMaxCookMinutes(target)
            }
            ConstraintAdjustmentKind.INCLUDE_ADAPTABLE_KETO -> setIncludeAdaptableKeto(true)
            ConstraintAdjustmentKind.RELAX_STRICT_KETO -> setKetoStrict(false)
            ConstraintAdjustmentKind.ANY_CUISINE -> setCuisine("Any")
            ConstraintAdjustmentKind.RESET_SHOWN_PICKS -> resetShownPicks()
        }
    }

    fun savedLocalRestaurantIdeas(): List<RestaurantOption> =
        DiningOutAdvisor.savedLocalIdeas(_preferences.value)

    fun mapsSearchUrl(): String =
        DiningOutAdvisor.buildMapsSearchUrl(DiningOutAdvisor.buildMapsSearchQuery(_preferences.value))

    fun searchLiveRestaurants() {
        val prefs = _preferences.value
        viewModelScope.launch {
            _isSearchingRestaurants.value = true
            val result = withContext(Dispatchers.IO) {
                places.searchRestaurants(
                    area = prefs.locationArea,
                    cuisine = prefs.cuisine,
                    ketoStrict = prefs.ketoStrict,
                    isTakeout = prefs.mode == DiningMode.TAKEOUT
                )
            }
            _liveRestaurantResult.value = result
            _isSearchingRestaurants.value = false
        }
    }

    suspend fun addPantry(name: String) = pantryRepo.upsert(name)
    suspend fun addPantryMany(names: List<String>) = pantryRepo.upsertMany(names)
    suspend fun removePantry(item: PantryItem) = pantryRepo.delete(item)
    suspend fun clearPantry() = pantryRepo.clear()

    suspend fun toggleFavorite(recipe: Recipe): Boolean = favoritesRepo.toggleRecipe(recipe)
    suspend fun removeFavorite(item: FavoriteMeal) = favoritesRepo.delete(item)

    fun findRecipeById(recipeId: String?): Recipe? = RecipeCatalog.findById(recipeId)

    suspend fun decodeCameraFile(file: File): PhotoDecodeResult = withContext(Dispatchers.IO) {
        PhotoCaptureHelper.decodeFromFile(file)
    }

    suspend fun decodePickedUri(uri: Uri): PhotoDecodeResult = withContext(Dispatchers.IO) {
        PhotoCaptureHelper.decodeFromUri(getApplication(), uri)
    }

    suspend fun analyzePhoto(bitmap: android.graphics.Bitmap): ImageAnalysisResult = withContext(Dispatchers.Default) {
        labeler.analyze(bitmap)
    }

    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        val pantryItems = pantryRepo.allSnapshot()
        val favItems = favoritesRepo.allSnapshot()
        BackupCodec.encode(pantryItems, favItems, _preferences.value)
    }

    suspend fun importBackupJson(rawJson: String, replaceExisting: Boolean): Result<BackupSummary> =
        withContext(Dispatchers.IO) {
            when (val parsed = BackupCodec.decode(rawJson)) {
                is BackupParseResult.Error -> Result.failure(IllegalArgumentException(parsed.message))
                is BackupParseResult.Success -> {
                    val data = parsed.data
                    if (replaceExisting) {
                        pantryRepo.clear()
                        favoritesRepo.clear()
                    }
                    data.pantry.forEach { entry ->
                        pantryRepo.upsert(entry.name, entry.qty)
                    }
                    data.favorites.forEach { fav ->
                        favoritesRepo.saveRaw(fav.title, fav.keto, fav.cuisine, fav.recipeId)
                    }
                    if (data.preferences != null) {
                        _preferences.value = data.preferences
                        prefsStore.save(data.preferences)
                        _excludedRecipeIds.value = emptySet()
                    }
                    Result.success(
                        BackupSummary(
                            importedPantryCount = data.pantry.size,
                            importedFavoritesCount = data.favorites.size,
                            restoredPreferences = data.preferences != null
                        )
                    )
                }
            }
        }
}
