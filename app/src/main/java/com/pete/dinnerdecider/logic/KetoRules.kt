package com.pete.dinnerdecider.logic

object KetoRules {
    fun isEligible(
        suitability: KetoSuitability,
        ketoStrict: Boolean,
        includeAdaptable: Boolean
    ): Boolean {
        if (!ketoStrict) return true
        return when (suitability) {
            KetoSuitability.STRICT_KETO -> true
            KetoSuitability.ADAPTABLE -> includeAdaptable
            KetoSuitability.NOT_KETO -> false
        }
    }
}
