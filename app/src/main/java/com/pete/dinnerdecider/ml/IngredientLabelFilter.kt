package com.pete.dinnerdecider.ml

import com.pete.dinnerdecider.logic.IngredientMatcher

/**
 * Filters raw ML Kit Image Labeling output so broad/generic labels ("Food", "Shelf", "Tableware", etc.)
 * are NEVER offered as pantry ingredients. Only specific, recognizable food/ingredient labels pass.
 */
object IngredientLabelFilter {
    private val blockedBroadLabels: Set<String> = setOf(
        "food", "shelf", "shelving", "tableware", "dishware", "ingredient", "kitchen",
        "cuisine", "recipe", "meal", "produce", "supermarket", "grocery", "grocery store",
        "bottle", "box", "container", "packaging", "packaged goods", "furniture", "wood",
        "plastic", "room", "countertop", "cabinet", "cabinetry", "appliance", "refrigerator",
        "plant", "natural foods", "whole food", "local food", "staple food", "dish",
        "plate", "bowl", "cup", "glass", "jar", "can", "bag", "tin", "label", "text",
        "font", "product", "drink", "beverage", "vegetable", "fruit", "meat", "dairy",
        "snack", "fast food", "junk food", "comfort food", "finger food", "baked goods",
        "seafood", "breakfast", "lunch", "dinner", "brunch", "dessert", "side dish",
        "main course", "appetizer", "condiment", "spice", "herb", "seasoning", "oil",
        "sauce", "soup", "salad", "sandwich", "stew", "roast", "grill", "kitchenware",
        "cookware", "utensil", "cutlery", "table", "chair", "floor", "wall", "metal",
        "paper", "cardboard", "bookcase", "storage", "pantry", "drawer", "basket", "tray"
    )

    private val allowedSpecificIngredients: Set<String> = setOf(
        "tomato", "onion", "garlic", "lemon", "lime", "avocado", "bell pepper",
        "broccoli", "carrot", "potato", "sweet potato", "spinach", "lettuce", "cucumber",
        "mushroom", "corn", "cheese", "cheddar cheese", "mozzarella cheese", "parmesan cheese",
        "feta cheese", "cream cheese", "egg", "milk", "butter", "yogurt", "sour cream",
        "heavy cream", "chicken", "beef", "ground beef", "steak", "pork", "bacon", "sausage",
        "shrimp", "salmon", "tuna", "white fish", "bread", "pasta", "rice", "cauliflower rice",
        "cauliflower", "cabbage", "zucchini", "eggplant", "asparagus", "green bean", "celery",
        "pea", "olive", "jalapeno", "cilantro", "basil", "parsley", "ginger", "tofu",
        "black beans", "beans", "chickpeas", "tortilla", "salsa", "olive oil", "sesame oil",
        "soy sauce", "honey", "mustard", "ketchup", "hot sauce", "marinara sauce",
        "green onion", "apple", "banana", "orange", "strawberry", "blueberry", "grape",
        "pineapple", "mango", "peach", "pear", "watermelon", "almond", "walnut", "peanut"
    )

    fun filterToSpecificIngredients(rawLabels: List<String>): List<String> {
        val result = linkedSetOf<String>()
        for (raw in rawLabels) {
            val cleaned = raw.trim().lowercase()
            if (cleaned.isEmpty() || cleaned in blockedBroadLabels) continue
            val normalized = IngredientMatcher.normalize(cleaned)
            if (normalized.isEmpty() || normalized in blockedBroadLabels) continue
            if (normalized in allowedSpecificIngredients) {
                result.add(normalized)
            }
        }
        return result.toList()
    }
}
