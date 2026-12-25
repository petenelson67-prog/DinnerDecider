package com.pete.dinnerdecider.grocery

import com.pete.dinnerdecider.logic.IngredientMatcher
import com.pete.dinnerdecider.logic.RecipeIngredient
import java.util.Locale
import kotlin.math.ceil

/**
 * Carefully matches grocery store offers to plain recipe ingredients by ingredient,
 * preparation state, package, and unit — rejecting materially different/processed substitutions.
 */
object OfferIngredientMatcher {
    private val nonFoodCategories = setOf(
        "pet", "household", "health", "beauty", "baby", "floral", "pharmacy", "beverages", "beer", "wine", "liquor"
    )

    /**
     * Terms indicating processed, prepared, breaded, flavored, or materially different products
     * that must NOT silently substitute for a plain raw ingredient.
     */
    private val disallowedPreparedTerms = setOf(
        "breaded", "fried", "battered", "nugget", "nuggets", "tender", "tenders",
        "marinated", "teriyaki", "buffalo", "barbecue", "bbq", "glazed",
        "soup", "broth", "stock", "bouillon", "dip", "hummus", "spread", "dressing",
        "chips", "crackers", "crisps", "rings", "fries", "tots", "hash brown",
        "frozen meal", "entree", "burrito", "pizza", "ravioli", "lasagna", "mac and cheese",
        "coleslaw", "salad kit", "juice", "soda", "smoothie", "candy", "cookie", "cake", "pie",
        "ice cream", "jam", "jelly", "syrup", "powder", "dried", "dehydrated", "extract",
        "flavored", "infused", "jerky", "meatball", "meatballs", "pot pie", "skillet meal",
        "queso", "guacamole", "crouton", "stuffing", "gravy", "vinaigrette", "dog", "cat", "pet",
        "baby food", "cereal", "granola", "bar", "bars", "seasoning", "mix", "rub", "paste"
    )

    /**
     * Specific search phrases per canonical ingredient key.
     * Kept conservative to avoid false matches.
     */
    private val matchPhrasesByKey: Map<String, List<String>> = mapOf(
        "chicken" to listOf("chicken breast", "chicken thigh", "chicken thighs", "chicken breasts", "chicken tenderloins", "whole chicken"),
        "steak" to listOf("ribeye", "sirloin", "strip steak", "flank steak", "skirt steak", "t-bone", "porterhouse", "filet mignon", "beef steak"),
        "ground beef" to listOf("ground beef", "ground chuck", "ground sirloin", "ground round"),
        "shrimp" to listOf("shrimp", "large shrimp", "medium shrimp", "jumbo shrimp"),
        "salmon" to listOf("salmon fillet", "salmon fillets", "atlantic salmon", "sockeye salmon", "coho salmon"),
        "white fish" to listOf("cod fillet", "tilapia fillet", "mahi mahi", "mahi-mahi", "haddock fillet", "snapper fillet"),
        "bacon" to listOf("bacon"),
        "sausage" to listOf("italian sausage", "pork sausage", "smoked sausage", "kielbasa"),
        "egg" to listOf("eggs", "large eggs", "brown eggs"),
        "butter" to listOf("butter", "unsalted butter", "salted butter"),
        "heavy cream" to listOf("heavy whipping cream", "heavy cream", "whipping cream"),
        "sour cream" to listOf("sour cream"),
        "cream cheese" to listOf("cream cheese"),
        "cheddar cheese" to listOf("cheddar", "shredded cheese", "mexican blend", "monterey jack"),
        "mozzarella cheese" to listOf("mozzarella"),
        "parmesan cheese" to listOf("parmesan"),
        "feta cheese" to listOf("feta"),
        "yogurt" to listOf("greek yogurt", "plain yogurt"),
        "bell pepper" to listOf("bell pepper", "bell peppers", "sweet peppers"),
        "onion" to listOf("yellow onion", "yellow onions", "sweet onion", "sweet onions", "white onion", "red onion", "onions"),
        "green onion" to listOf("green onions", "scallions"),
        "garlic" to listOf("fresh garlic", "garlic bulbs", "garlic heads", "peeled garlic"),
        "tomato" to listOf("tomatoes", "roma tomatoes", "cherry tomatoes", "grape tomatoes", "vine tomatoes", "plum tomatoes"),
        "avocado" to listOf("avocado", "avocados", "hass avocado", "hass avocados"),
        "lettuce" to listOf("romaine", "iceberg lettuce", "lettuce", "butter lettuce", "spring mix"),
        "spinach" to listOf("baby spinach", "fresh spinach", "spinach"),
        "broccoli" to listOf("broccoli", "broccoli florets", "broccoli crowns"),
        "asparagus" to listOf("asparagus"),
        "zucchini" to listOf("zucchini", "green squash"),
        "cucumber" to listOf("cucumber", "cucumbers", "seedless cucumbers"),
        "mushroom" to listOf("mushrooms", "cremini mushrooms", "baby bella", "button mushrooms", "white mushrooms"),
        "cabbage" to listOf("green cabbage", "cabbage"),
        "cauliflower rice" to listOf("riced cauliflower", "cauliflower rice"),
        "potato" to listOf("russet potatoes", "yukon gold potatoes", "red potatoes", "potatoes"),
        "lime" to listOf("limes", "key limes"),
        "lemon" to listOf("lemons"),
        "cilantro" to listOf("fresh cilantro", "cilantro"),
        "basil" to listOf("fresh basil", "basil"),
        "parsley" to listOf("fresh parsley", "parsley"),
        "olive" to listOf("kalamata olives", "black olives", "olives"),
        "jalapeno" to listOf("jalapeno", "jalapenos", "jalapeño"),
        "olive oil" to listOf("olive oil", "extra virgin olive oil"),
        "sesame oil" to listOf("sesame oil"),
        "soy sauce" to listOf("soy sauce", "tamari"),
        "marinara sauce" to listOf("marinara", "pasta sauce"),
        "salsa" to listOf("salsa"),
        "black beans" to listOf("black beans"),
        "rice" to listOf("jasmine rice", "basmati rice", "white rice", "brown rice", "long grain rice"),
        "pasta" to listOf("spaghetti", "pasta", "penne", "fettuccine"),
        "tortilla" to listOf("tortillas", "flour tortillas", "corn tortillas"),
        "honey" to listOf("honey")
    )

    fun findBestOfferForIngredient(
        ingredient: RecipeIngredient,
        validOffers: List<StoreOffer>
    ): MatchedOffer? {
        if (validOffers.isEmpty()) return null
        val key = IngredientMatcher.normalize(ingredient.matchKey)
        if (key.isEmpty()) return null

        val index = indexFor(validOffers)
        val matchingOffers = index.prepared
            .filter { preparedMatchesIngredient(it, key) }
            .map { it.offer }
        if (matchingOffers.isEmpty()) return null

        val priced = matchingOffers.map { offer ->
            MatchedOffer(offer = offer, pricing = computePricing(ingredient, offer))
        }

        // Prefer offers with a known numeric checkout cost (lowest first), then standard deals over BOGO/unknown
        return priced.sortedWith(
            compareBy<MatchedOffer> { it.pricing.checkoutCostDollars == null }
                .thenBy { it.pricing.checkoutCostDollars ?: Double.MAX_VALUE }
                .thenBy { it.offer.isDigitalCoupon }
        ).first()
    }

    internal fun offerMatchesIngredient(offer: StoreOffer, canonicalKey: String): Boolean =
        preparedMatchesIngredient(prepare(offer), canonicalKey)

    private fun preparedMatchesIngredient(prepared: PreparedOffer, canonicalKey: String): Boolean {
        if (prepared.nonFood) return false
        val combined = prepared.combined
        val titleLower = prepared.titleLower

        // Reject processed/prepared variants unless the target ingredient itself IS that term
        for (bad in prepared.disallowedHits) {
            if (canonicalKey.contains(bad)) continue
            return false
        }

        // Special compound guards
        if (canonicalKey == "butter" && (combined.contains("peanut butter") || combined.contains("almond butter") || combined.contains("body butter"))) return false
        if (canonicalKey == "rice" && combined.contains("cauliflower")) return false
        if (canonicalKey == "olive" && combined.contains("olive oil")) return false
        if (canonicalKey == "garlic" && (combined.contains("garlic bread") || combined.contains("garlic knot") || combined.contains("garlic butter"))) return false
        if (canonicalKey == "onion" && (combined.contains("green onion") || combined.contains("french onion"))) return false
        if (canonicalKey == "chicken" && (combined.contains("chicken salad") || combined.contains("chicken wing") || combined.contains("chicken sausage"))) return false
        if (canonicalKey == "cheese" && combined.contains("cheesecake")) return false

        val phrases = matchPhrasesByKey[canonicalKey] ?: listOf(canonicalKey)
        return phrases.any { phrase -> containsWord(titleLower, phrase) }
    }

    private class PreparedOffer(
        val offer: StoreOffer,
        val titleLower: String,
        val combined: String,
        val nonFood: Boolean,
        val disallowedHits: List<String>
    )

    private class OfferIndex(
        val source: List<StoreOffer>,
        val prepared: List<PreparedOffer>
    )

    private val indexLock = Any()
    private var lastIndex: OfferIndex? = null

    /**
     * Normalize each offer once per refresh (lowercase + precomputed processed-term hits)
     * and reuse that index for every ingredient lookup against the same offer list.
     */
    private fun indexFor(offers: List<StoreOffer>): OfferIndex {
        synchronized(indexLock) {
            val existing = lastIndex
            if (existing != null && existing.source === offers) return existing
            val built = OfferIndex(offers, offers.map(::prepare))
            lastIndex = built
            return built
        }
    }

    private fun prepare(offer: StoreOffer): PreparedOffer {
        val titleLower = offer.title.lowercase()
        val descLower = offer.description.lowercase()
        val combined = "$titleLower $descLower"
        val nonFood = offer.categories.any { it.lowercase() in nonFoodCategories }
        val hits = if (nonFood) {
            emptyList()
        } else {
            disallowedPreparedTerms.filter { containsWord(combined, it) }
        }
        return PreparedOffer(offer, titleLower, combined, nonFood, hits)
    }

    private val wordRegexCache = java.util.concurrent.ConcurrentHashMap<String, Regex>()

    private fun containsWord(haystack: String, needle: String): Boolean {
        val pattern = wordRegexCache.getOrPut(needle) {
            Regex("\\b" + Regex.escape(needle) + "\\b", RegexOption.IGNORE_CASE)
        }
        return pattern.containsMatchIn(haystack)
    }

    private data class WeightMeasure(val ounces: Double, val display: String)

    internal fun computePricing(ingredient: RecipeIngredient, offer: StoreOffer): OfferPriceBreakdown {
        val qualifier = offer.priceQualifier?.takeIf { it.isNotBlank() }?.let { " $it" } ?: ""
        val pkgSummary = offer.description.takeIf { it.isNotBlank() && it.length <= 40 }?.let { " ($it)" } ?: ""
        val advertisedText = "${offer.priceLine}$qualifier$pkgSummary".trim()

        val combinedPriceContext = "${offer.priceLine} ${offer.priceQualifier.orEmpty()} ${offer.description} ${offer.title}"
        val isPerLb = PER_LB_REGEX.containsMatchIn(combinedPriceContext)
        val singlePrice = extractSinglePrice(offer)
        val pkgWeight = parseWeightOunces("${offer.description} ${offer.title}")
        val recipeWeight = parseWeightOunces(ingredient.quantity)

        // Case 1: BOGO
        if (offer.isBogo) {
            return OfferPriceBreakdown(
                advertisedPriceText = advertisedText,
                checkoutCostDollars = null,
                checkoutNote = "BOGO — base shelf price not listed in ad feed; verify register price in store.",
                recipeUseCostDollars = null,
                recipeUseNote = null,
                surplusNote = "BOGO yields 2 packages when buying 2."
            )
        }

        // Case 2: Multi-buy with unstated minimum (e.g. "2 for $6.00" and minimumPurchase == 0)
        if (offer.multiBuyRequirement == MultiBuyRequirement.NOT_STATED) {
            return OfferPriceBreakdown(
                advertisedPriceText = advertisedText,
                checkoutCostDollars = null,
                checkoutNote = "Minimum purchase requirement not stated for ${offer.priceLine}; single-item checkout price unverified.",
                recipeUseCostDollars = null,
                recipeUseNote = null,
                surplusNote = null
            )
        }

        // Case 3: Multi-buy with explicit minimum purchase required
        if (offer.multiBuyRequirement == MultiBuyRequirement.EXPLICIT_MINIMUM) {
            val bundlePrice = offer.finalPrice ?: extractBundleTotal(offer.priceLine)
            return OfferPriceBreakdown(
                advertisedPriceText = advertisedText,
                checkoutCostDollars = bundlePrice,
                checkoutNote = if (bundlePrice != null) {
                    "Checkout: ${fmt(bundlePrice)} (${offer.multiBuyNote})."
                } else {
                    offer.multiBuyNote
                },
                recipeUseCostDollars = null,
                recipeUseNote = "Recipe-use cost omitted for multi-buy bundle.",
                surplusNote = if (offer.minimumPurchase > 1) "Requires ${offer.minimumPurchase} units; extra units will be surplus." else null
            )
        }

        // Case 4: Standard per-lb pricing
        if (isPerLb && singlePrice != null) {
            if (recipeWeight != null) {
                val lbsNeeded = recipeWeight.ounces / 16.0
                val estCost = singlePrice * lbsNeeded
                return OfferPriceBreakdown(
                    advertisedPriceText = advertisedText,
                    checkoutCostDollars = estCost,
                    checkoutNote = "Est. checkout: ~${fmt(estCost)} for ${ingredient.quantity} at ${fmt(singlePrice)}/lb.",
                    recipeUseCostDollars = estCost,
                    recipeUseNote = "Est. recipe-use: ~${fmt(estCost)} (${ingredient.quantity}).",
                    surplusNote = null
                )
            }
            return OfferPriceBreakdown(
                advertisedPriceText = advertisedText,
                checkoutCostDollars = null,
                checkoutNote = "Advertised at ${fmt(singlePrice)}/lb; exact checkout depends on weight bought.",
                recipeUseCostDollars = null,
                recipeUseNote = null,
                surplusNote = null
            )
        }

        // Case 5: Standard fixed package price
        if (singlePrice != null) {
            if (pkgWeight != null && recipeWeight != null) {
                val pkgsNeeded = ceil(recipeWeight.ounces / pkgWeight.ounces).toInt().coerceAtLeast(1)
                val checkout = pkgsNeeded * singlePrice
                val totalBoughtOz = pkgsNeeded * pkgWeight.ounces
                val surplusOz = totalBoughtOz - recipeWeight.ounces
                val recipeUse = singlePrice * (recipeWeight.ounces / pkgWeight.ounces)
                val surplusNote = if (surplusOz >= 1.0) {
                    "Surplus: ~${formatOunces(surplusOz)} left over from ${if (pkgsNeeded > 1) "$pkgsNeeded × " else ""}${pkgWeight.display}."
                } else null
                return OfferPriceBreakdown(
                    advertisedPriceText = advertisedText,
                    checkoutCostDollars = checkout,
                    checkoutNote = "Checkout: ${fmt(checkout)} (${if (pkgsNeeded > 1) "$pkgsNeeded pkgs" else pkgWeight.display}).",
                    recipeUseCostDollars = recipeUse,
                    recipeUseNote = "Est. recipe-use: ~${fmt(recipeUse)} for ${ingredient.quantity}.",
                    surplusNote = surplusNote
                )
            }
            // Package price is known, but recipe quantity is piece/cup/tbsp rather than weight
            val surplusHint = if (pkgWeight != null) {
                "Package size: ${pkgWeight.display} (likely surplus left over for ${ingredient.quantity})."
            } else null
            return OfferPriceBreakdown(
                advertisedPriceText = advertisedText,
                checkoutCostDollars = singlePrice,
                checkoutNote = "Checkout: ${fmt(singlePrice)} per advertised package.",
                recipeUseCostDollars = null,
                recipeUseNote = "Recipe-use cost omitted (package vs recipe unit not directly comparable).",
                surplusNote = surplusHint
            )
        }

        return OfferPriceBreakdown(
            advertisedPriceText = advertisedText.ifBlank { "Special offer" },
            checkoutCostDollars = null,
            checkoutNote = "Price details not structured in ad feed; verify in store.",
            recipeUseCostDollars = null,
            recipeUseNote = null,
            surplusNote = null
        )
    }

    private fun extractSinglePrice(offer: StoreOffer): Double? {
        if (offer.finalPrice != null && offer.finalPrice > 0.0) return offer.finalPrice
        val m = SINGLE_PRICE_REGEX.find(offer.priceLine) ?: return null
        return m.groupValues[1].toDoubleOrNull()
    }

    private fun extractBundleTotal(priceLine: String): Double? {
        val m = MULTI_TOTAL_REGEX.find(priceLine) ?: return null
        return m.groupValues[2].toDoubleOrNull()
    }

    private fun parseWeightOunces(text: String): WeightMeasure? {
        val lbMatch = LB_REGEX.find(text)
        if (lbMatch != null) {
            val lbs = parseFractionOrDecimal(lbMatch.groupValues[1]) ?: return null
            if (lbs > 0.0) return WeightMeasure(lbs * 16.0, "${formatNumber(lbs)} lb")
        }
        val ozMatch = OZ_REGEX.find(text)
        if (ozMatch != null) {
            val oz = parseFractionOrDecimal(ozMatch.groupValues[1]) ?: return null
            if (oz > 0.0) return WeightMeasure(oz, "${formatNumber(oz)} oz")
        }
        return null
    }

    private fun parseFractionOrDecimal(raw: String): Double? {
        val s = raw.trim()
        if (s.contains("/")) {
            val parts = s.split("/")
            if (parts.size == 2) {
                val n = parts[0].trim().toDoubleOrNull() ?: return null
                val d = parts[1].trim().toDoubleOrNull() ?: return null
                return if (d != 0.0) n / d else null
            }
        }
        return s.toDoubleOrNull()
    }

    private fun formatOunces(oz: Double): String =
        if (oz >= 16.0) "${formatNumber(oz / 16.0)} lb" else "${formatNumber(oz)} oz"

    private fun formatNumber(v: Double): String =
        if (v % 1.0 == 0.0) v.toInt().toString() else String.format(Locale.US, "%.1f", v)

    private fun fmt(dollars: Double): String = String.format(Locale.US, "$%.2f", dollars)

    private val PER_LB_REGEX = Regex("""(?:/\s*lb\b|per\s+lb\b|per\s+pound\b)""", RegexOption.IGNORE_CASE)
    private val SINGLE_PRICE_REGEX = Regex("""\$(\d+(?:\.\d{1,2})?)""")
    private val MULTI_TOTAL_REGEX = Regex("""(\d+)\s+for\s+\$(\d+(?:\.\d{1,2})?)""", RegexOption.IGNORE_CASE)
    private val LB_REGEX = Regex("""(\d+(?:\.\d+)?|\d+/\d+)\s*-?\s*(?:lb|lbs|pound|pounds)\b""", RegexOption.IGNORE_CASE)
    private val OZ_REGEX = Regex("""(\d+(?:\.\d+)?|\d+/\d+)\s*-?\s*(?:oz|ounce|ounces)\b""", RegexOption.IGNORE_CASE)
}
