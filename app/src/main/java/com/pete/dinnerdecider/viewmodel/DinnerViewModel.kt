package com.pete.dinnerdecider.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pete.dinnerdecider.BuildConfig
import com.pete.dinnerdecider.data.AppDatabase
import com.pete.dinnerdecider.data.BackupCodec
import com.pete.dinnerdecider.data.BackupData
import com.pete.dinnerdecider.data.BackupParseResult
import com.pete.dinnerdecider.data.FavoriteMeal
import com.pete.dinnerdecider.data.PantryItem
import com.pete.dinnerdecider.data.PreferencesStore
import com.pete.dinnerdecider.data.ReposProvider
import com.pete.dinnerdecider.grocery.ConsolidatedShoppingList
import com.pete.dinnerdecider.grocery.KnownStores
import com.pete.dinnerdecider.grocery.PreferredStore
import com.pete.dinnerdecider.grocery.ShopDate
import com.pete.dinnerdecider.grocery.ShoppingListBuilder
import com.pete.dinnerdecider.grocery.StoreOffer
import com.pete.dinnerdecider.grocery.StoreOffersLoadResult
import com.pete.dinnerdecider.grocery.StoreOffersRepository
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.atomic.AtomicLong

data class BackupSummary(
    val importedPantryCount: Int,
    val importedFavoritesCount: Int,
    val restoredPreferences: Boolean
)

class DinnerViewModel(app: Application) : AndroidViewModel(app) {
    private val prefsStore = PreferencesStore(app)
    private val pantryRepo = ReposProvider.pantry(app)
    private val favoritesRepo = ReposProvider.favorites(app)
    private val storeOffersRepo = StoreOffersRepository(AppDatabase.get(app).storeOffers())

    private val _preferences = MutableStateFlow(prefsStore.load())
    val preferences: StateFlow<UserPreferences> = _preferences.asStateFlow()

    val preferredStore: StateFlow<PreferredStore> = _preferences
        .map { KnownStores.resolve(it.preferredStoreChain, it.preferredStoreNumber) }
        .stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            KnownStores.resolve(_preferences.value.preferredStoreChain, _preferences.value.preferredStoreNumber)
        )

    private val _selectedShopDate = MutableStateFlow(ShopDate.today())
    val selectedShopDate: StateFlow<ShopDate> = _selectedShopDate.asStateFlow()

    private val _storeOffersState = MutableStateFlow<StoreOffersLoadResult?>(null)
    val storeOffersState: StateFlow<StoreOffersLoadResult?> = _storeOffersState.asStateFlow()

    private val _isLoadingOffers = MutableStateFlow(false)
    private val offersRequestCounter = AtomicLong(0L)
    private var offersFetchJob: Job? = null
    val isLoadingOffers: StateFlow<Boolean> = _isLoadingOffers.asStateFlow()

    private val _shoppingPlanRecipeIds = MutableStateFlow<List<String>>(emptyList())
    val shoppingPlanRecipeIds: StateFlow<List<String>> = _shoppingPlanRecipeIds.asStateFlow()

    val pantry: StateFlow<List<PantryItem>> = pantryRepo.all()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val favorites: StateFlow<List<FavoriteMeal>> = favoritesRepo.all()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _excludedRecipeIds = MutableStateFlow<Set<String>>(emptySet())
    val excludedRecipeIds: StateFlow<Set<String>> = _excludedRecipeIds.asStateFlow()

    private fun extractValidOffers(state: StoreOffersLoadResult?): List<StoreOffer> = when (state) {
        is StoreOffersLoadResult.Fresh -> state.validOffers
        is StoreOffersLoadResult.CachedOffline -> state.validOffers
        else -> emptyList()
    }

    val suggestionResult: StateFlow<SuggestionResult> = combine(
        _preferences,
        pantry,
        _excludedRecipeIds,
        _storeOffersState
    ) { prefs, pantryItems, excluded, offersState ->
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
                excludeRecipeIds = excluded,
                validStoreOffers = extractValidOffers(offersState)
            )
        )
    }.flowOn(Dispatchers.Default).stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        SuggestionEngine.suggest(SuggestionQuery())
    )

    val consolidatedShoppingList: StateFlow<ConsolidatedShoppingList> = combine(
        _shoppingPlanRecipeIds,
        pantry,
        _storeOffersState,
        _selectedShopDate,
        preferredStore
    ) { planIds, pantryItems, offersState, shopDate, store ->
        val recipes = planIds.mapNotNull { RecipeCatalog.findById(it) }
        ShoppingListBuilder.build(
            recipes = recipes,
            confirmedPantryNames = pantryItems.map { it.name },
            validOffersForDate = extractValidOffers(offersState),
            shoppingDate = shopDate,
            store = store
        )
    }.flowOn(Dispatchers.Default).stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        ShoppingListBuilder.build(
            recipes = emptyList(),
            confirmedPantryNames = emptyList(),
            validOffersForDate = emptyList(),
            shoppingDate = _selectedShopDate.value,
            store = preferredStore.value
        )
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

    fun selectPreferredStore(store: PreferredStore) {
        updatePrefs(resetExclusions = false) {
            it.copy(
                preferredStoreChain = store.chain.name,
                preferredStoreNumber = store.storeNumber
            )
        }
        refreshStoreOffers(forceRefresh = false)
    }

    fun selectCustomPublixStore(rawNumber: String): Boolean {
        val digits = rawNumber.trim().trimStart('#').filter { it.isDigit() }
        if (digits.isEmpty() || digits.length > 5) return false
        val store = KnownStores.customPublix(digits)
        selectPreferredStore(store)
        return true
    }

    fun selectShopDate(date: ShopDate) {
        _selectedShopDate.value = date
        refreshStoreOffers(forceRefresh = false)
    }

    fun refreshStoreOffers(forceRefresh: Boolean = true) {
        val store = KnownStores.resolve(
            _preferences.value.preferredStoreChain,
            _preferences.value.preferredStoreNumber
        )
        val date = _selectedShopDate.value
        val targetStoreKey = "${store.chain.name}:${store.storeNumber}"
        val requestId = offersRequestCounter.incrementAndGet()

        // Cancel any previous in-flight request so rapid store/date changes cannot race.
        offersFetchJob?.cancel()
        _isLoadingOffers.value = true

        offersFetchJob = viewModelScope.launch {
            try {
                val result = storeOffersRepo.loadOffers(store, date, forceRefresh = forceRefresh)
                val currentStore = KnownStores.resolve(
                    _preferences.value.preferredStoreChain,
                    _preferences.value.preferredStoreNumber
                )
                val currentStoreKey = "${currentStore.chain.name}:${currentStore.storeNumber}"
                // Drop stale responses if user changed store or date while this fetch was in flight.
                if (requestId == offersRequestCounter.get() &&
                    targetStoreKey == currentStoreKey &&
                    date == _selectedShopDate.value
                ) {
                    _storeOffersState.value = result
                    _isLoadingOffers.value = false
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                val currentStore = KnownStores.resolve(
                    _preferences.value.preferredStoreChain,
                    _preferences.value.preferredStoreNumber
                )
                val currentStoreKey = "${currentStore.chain.name}:${currentStore.storeNumber}"
                if (requestId == offersRequestCounter.get() &&
                    targetStoreKey == currentStoreKey &&
                    date == _selectedShopDate.value
                ) {
                    _storeOffersState.value = StoreOffersLoadResult.Error(
                        store = store,
                        message = t.message ?: "Could not load store offers right now.",
                        officialUrl = store.officialUrl
                    )
                    _isLoadingOffers.value = false
                }
            }
        }
    }

    fun toggleRecipeInShoppingPlan(recipeId: String) {
        val current = _shoppingPlanRecipeIds.value
        _shoppingPlanRecipeIds.value = if (recipeId in current) {
            current.filterNot { it == recipeId }
        } else {
            current + recipeId
        }
    }

    fun clearShoppingPlan() {
        _shoppingPlanRecipeIds.value = emptyList()
    }

    fun markConfigured() {
        if (!_preferences.value.hasConfigured) {
            updatePrefs(resetExclusions = false) { it }
        }
    }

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

    fun validateBackupJson(rawJson: String): BackupParseResult = BackupCodec.decode(rawJson)

    suspend fun applyValidatedBackup(data: BackupData, replaceExisting: Boolean): BackupSummary =
        withContext(Dispatchers.IO) {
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
            BackupSummary(
                importedPantryCount = data.pantry.size,
                importedFavoritesCount = data.favorites.size,
                restoredPreferences = data.preferences != null
            )
        }

    suspend fun importBackupJson(rawJson: String, replaceExisting: Boolean): Result<BackupSummary> =
        withContext(Dispatchers.IO) {
            when (val parsed = BackupCodec.decode(rawJson)) {
                is BackupParseResult.Error -> Result.failure(IllegalArgumentException(parsed.message))
                is BackupParseResult.Success -> Result.success(applyValidatedBackup(parsed.data, replaceExisting))
            }
        }
}
