package com.pete.dinnerdecider.grocery

import com.pete.dinnerdecider.data.CachedStoreOfferEntity
import com.pete.dinnerdecider.data.StoreOffersDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class StoreOffersRepository(
    private val dao: StoreOffersDao,
    private val publixClient: PublixSavingsClient = PublixSavingsClient()
) {
    suspend fun loadOffers(
        store: PreferredStore,
        shoppingDate: ShopDate,
        forceRefresh: Boolean = false
    ): StoreOffersLoadResult = withContext(Dispatchers.IO) {
        loadOffersBlocking(store, shoppingDate, forceRefresh)
    }

    private suspend fun loadOffersBlocking(
        store: PreferredStore,
        shoppingDate: ShopDate,
        forceRefresh: Boolean
    ): StoreOffersLoadResult {
        if (store.chain == StoreChain.DETWILERS) {
            return StoreOffersLoadResult.Unavailable(
                store = store,
                message = "No current machine-readable weekly ad feed, PDF, or flyer image was verified for Detwiler's at last check (provisional). Check Detwiler's official site for current specials.",
                officialUrl = store.officialUrl
            )
        }

        val storeNum = store.storeNumber.trim().trimStart('#')
        val cachedEntities = dao.getForStore(storeNum)
        val cachedOffers = cachedEntities.map(::entityToModel)

        if (!forceRefresh && cachedOffers.isNotEmpty()) {
            val fetchedAt = cachedOffers.maxOf { it.fetchedAtEpochMillis }
            val ageMillis = System.currentTimeMillis() - fetchedAt
            if (ageMillis in 0..CACHE_FRESH_WINDOW_MILLIS) {
                val valid = cachedOffers.filter { it.isValidOn(shoppingDate) }
                val upcoming = cachedOffers.count { it.isFutureFor(shoppingDate) }
                return StoreOffersLoadResult.Fresh(
                    store = store,
                    validOffers = valid,
                    upcomingOfferCount = upcoming,
                    fetchedAtMillis = fetchedAt,
                    sourceUrl = KnownStores.PUBLIX_WEEKLY_AD_URL
                )
            }
        }

        val live = publixClient.fetchStoreOffers(storeNum)
        return live.fold(
            onSuccess = { fetched ->
                dao.replaceForStore(storeNum, fetched.map(::modelToEntity))
                val fetchedAt = fetched.maxOfOrNull { it.fetchedAtEpochMillis } ?: System.currentTimeMillis()
                val valid = fetched.filter { it.isValidOn(shoppingDate) }
                val upcoming = fetched.count { it.isFutureFor(shoppingDate) }
                StoreOffersLoadResult.Fresh(
                    store = store,
                    validOffers = valid,
                    upcomingOfferCount = upcoming,
                    fetchedAtMillis = fetchedAt,
                    sourceUrl = KnownStores.PUBLIX_WEEKLY_AD_URL
                )
            },
            onFailure = { err ->
                if (cachedOffers.isNotEmpty()) {
                    val fetchedAt = cachedOffers.maxOf { it.fetchedAtEpochMillis }
                    // Strictly filter cached offers by shoppingDate — NEVER return expired offers as current!
                    val valid = cachedOffers.filter { it.isValidOn(shoppingDate) }
                    val upcoming = cachedOffers.count { it.isFutureFor(shoppingDate) }
                    StoreOffersLoadResult.CachedOffline(
                        store = store,
                        validOffers = valid,
                        upcomingOfferCount = upcoming,
                        fetchedAtMillis = fetchedAt,
                        sourceUrl = KnownStores.PUBLIX_WEEKLY_AD_URL,
                        reason = err.message ?: "Offline — showing cached offers."
                    )
                } else {
                    StoreOffersLoadResult.Error(
                        store = store,
                        message = err.message ?: "Could not load Publix offers right now. Offline dinner suggestions remain available.",
                        officialUrl = store.officialUrl
                    )
                }
            }
        )
    }

    suspend fun getCachedValidOffers(storeNumber: String, shoppingDate: ShopDate): List<StoreOffer> {
        val clean = storeNumber.trim().trimStart('#')
        return dao.getForStore(clean)
            .map(::entityToModel)
            .filter { it.isValidOn(shoppingDate) }
    }

    private fun modelToEntity(o: StoreOffer): CachedStoreOfferEntity =
        CachedStoreOfferEntity(
            cacheKey = "${o.storeNumber}:${o.id}",
            offerId = o.id,
            storeNumber = o.storeNumber,
            title = o.title,
            description = o.description,
            priceLine = o.priceLine,
            additionalSavings = o.additionalSavings,
            additionalDealInfo = o.additionalDealInfo,
            finalPrice = o.finalPrice,
            priceQualifier = o.priceQualifier,
            validFromIso = o.validFrom?.toIso(),
            validToIso = o.validTo?.toIso(),
            minimumPurchase = o.minimumPurchase,
            multiBuyRequirement = o.multiBuyRequirement.name,
            multiBuyNote = o.multiBuyNote,
            isBogo = o.isBogo,
            isDigitalCoupon = o.isDigitalCoupon,
            isSneakPeek = o.isSneakPeek,
            savingType = o.savingType,
            categoriesCsv = o.categories.joinToString(","),
            terms = o.terms,
            sourceUrl = o.sourceUrl,
            fetchedAtEpochMillis = o.fetchedAtEpochMillis
        )

    private fun entityToModel(e: CachedStoreOfferEntity): StoreOffer {
        val req = try {
            MultiBuyRequirement.valueOf(e.multiBuyRequirement)
        } catch (_: IllegalArgumentException) {
            MultiBuyRequirement.NOT_STATED
        }
        return StoreOffer(
            id = e.offerId,
            storeNumber = e.storeNumber,
            title = e.title,
            description = e.description,
            priceLine = e.priceLine,
            additionalSavings = e.additionalSavings,
            additionalDealInfo = e.additionalDealInfo,
            finalPrice = e.finalPrice,
            priceQualifier = e.priceQualifier,
            validFrom = ShopDate.parseIso(e.validFromIso),
            validTo = ShopDate.parseIso(e.validToIso),
            minimumPurchase = e.minimumPurchase,
            multiBuyRequirement = req,
            multiBuyNote = e.multiBuyNote,
            isBogo = e.isBogo,
            isDigitalCoupon = e.isDigitalCoupon,
            isSneakPeek = e.isSneakPeek,
            savingType = e.savingType,
            categories = e.categoriesCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() },
            terms = e.terms,
            sourceUrl = e.sourceUrl,
            fetchedAtEpochMillis = e.fetchedAtEpochMillis
        )
    }

    companion object {
        private const val CACHE_FRESH_WINDOW_MILLIS = 30 * 60 * 1000L // 30 minutes
    }
}
