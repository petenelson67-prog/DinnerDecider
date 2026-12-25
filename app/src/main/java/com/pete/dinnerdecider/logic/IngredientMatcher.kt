package com.pete.dinnerdecider.logic

object IngredientMatcher {
    private val nonWordRegex = Regex("""[^a-z0-9\s]""")
    private val multiSpaceRegex = Regex("""\s+""")
    private val parentheticalRegex = Regex("""\([^)]*\)""")

    /**
     * Canonical synonym map: normalized input -> canonical match key.
     * Kept conservative to avoid culinary false positives.
     */
    private val synonyms: Map<String, String> = mapOf(
        "scallion" to "green onion",
        "spring onion" to "green onion",
        "cilantro" to "cilantro",
        "fresh cilantro" to "cilantro",
        "coriander leaf" to "cilantro",
        "coriander leaves" to "cilantro",
        "sweet pepper" to "bell pepper",
        "red bell pepper" to "bell pepper",
        "green bell pepper" to "bell pepper",
        "yellow bell pepper" to "bell pepper",
        "capsicum" to "bell pepper",
        "minced beef" to "ground beef",
        "hamburger meat" to "ground beef",
        "lean ground beef" to "ground beef",
        "ground chuck" to "ground beef",
        "chicken breast" to "chicken",
        "chicken thigh" to "chicken",
        "chicken tender" to "chicken",
        "boneless chicken" to "chicken",
        "rotisserie chicken" to "chicken",
        "prawn" to "shrimp",
        "king prawn" to "shrimp",
        "courgette" to "zucchini",
        "zoodle" to "zucchini",
        "zucchini noodle" to "zucchini",
        "aubergine" to "eggplant",
        "roma tomato" to "tomato",
        "cherry tomato" to "tomato",
        "grape tomato" to "tomato",
        "diced tomato" to "tomato",
        "yellow onion" to "onion",
        "white onion" to "onion",
        "red onion" to "onion",
        "sweet onion" to "onion",
        "garlic clove" to "garlic",
        "minced garlic" to "garlic",
        "fresh garlic" to "garlic",
        "extra virgin olive oil" to "olive oil",
        "evoo" to "olive oil",
        "heavy whipping cream" to "heavy cream",
        "whipping cream" to "heavy cream",
        "shredded cheddar" to "cheddar cheese",
        "cheddar" to "cheddar cheese",
        "mozzarella" to "mozzarella cheese",
        "shredded mozzarella" to "mozzarella cheese",
        "parmesan" to "parmesan cheese",
        "parmigiano" to "parmesan cheese",
        "feta" to "feta cheese",
        "feta crumble" to "feta cheese",
        "mexican blend cheese" to "cheddar cheese",
        "monterey jack" to "cheddar cheese",
        "baby spinach" to "spinach",
        "fresh spinach" to "spinach",
        "romaine lettuce" to "lettuce",
        "iceberg lettuce" to "lettuce",
        "mixed green" to "lettuce",
        "salad green" to "lettuce",
        "cremini mushroom" to "mushroom",
        "button mushroom" to "mushroom",
        "white mushroom" to "mushroom",
        "beef steak" to "steak",
        "ribeye" to "steak",
        "ribeye steak" to "steak",
        "sirloin" to "steak",
        "sirloin steak" to "steak",
        "ny strip" to "steak",
        "new york strip" to "steak",
        "flank steak" to "steak",
        "salmon fillet" to "salmon",
        "atlantic salmon" to "salmon",
        "cod fillet" to "white fish",
        "tilapia" to "white fish",
        "mahi mahi" to "white fish",
        "pork chop" to "pork",
        "pork tenderloin" to "pork",
        "italian sausage" to "sausage",
        "smoked sausage" to "sausage",
        "kielbasa" to "sausage",
        "unsalted butter" to "butter",
        "salted butter" to "butter",
        "black olive" to "olive",
        "kalamata olive" to "olive",
        "lime juice" to "lime",
        "lemon juice" to "lemon",
        "fresh basil" to "basil",
        "fresh parsley" to "parsley",
        "jasmine rice" to "rice",
        "white rice" to "rice",
        "brown rice" to "rice",
        "basmati rice" to "rice",
        "riced cauliflower" to "cauliflower rice",
        "cauliflower floret" to "cauliflower",
        "broccoli floret" to "broccoli",
        "black bean" to "black beans",
        "canned black bean" to "black beans",
        "kidney bean" to "beans",
        "pinto bean" to "beans",
        "chickpea" to "chickpeas",
        "garbanzo bean" to "chickpeas",
        "flour tortilla" to "tortilla",
        "corn tortilla" to "tortilla",
        "spaghetti" to "pasta",
        "penne" to "pasta",
        "fettuccine" to "pasta",
        "marinara" to "marinara sauce",
        "pasta sauce" to "marinara sauce",
        "tomato sauce" to "marinara sauce",
        "tamari" to "soy sauce",
        "coconut amino" to "soy sauce",
        "burger bun" to "bread",
        "hamburger bun" to "bread",
        "greek yogurt" to "yogurt",
        "plain yogurt" to "yogurt"
    )

    /**
     * Compound ingredients that MUST remain distinct from their base noun.
     * Prevents false positives like "chicken broth" matching "chicken" or "peanut butter" matching "butter".
     */
    private val protectedCompounds: Set<String> = setOf(
        "chicken broth",
        "beef broth",
        "vegetable broth",
        "peanut butter",
        "almond butter",
        "almond milk",
        "coconut milk",
        "oat milk",
        "soy milk",
        "cauliflower rice",
        "garlic powder",
        "onion powder",
        "chili powder",
        "soy sauce",
        "hot sauce",
        "fish sauce",
        "marinara sauce",
        "bbq sauce",
        "worcestershire sauce",
        "olive oil",
        "sesame oil",
        "coconut oil",
        "avocado oil",
        "vegetable oil",
        "cream cheese",
        "sour cream",
        "heavy cream",
        "green onion",
        "bell pepper",
        "black pepper",
        "cayenne pepper",
        "red pepper flake",
        "ground beef",
        "ground turkey",
        "ground pork",
        "black beans",
        "green bean"
    )

    private val irregularSingulars: Map<String, String> = mapOf(
        "tomatoes" to "tomato",
        "potatoes" to "potato",
        "berries" to "berry",
        "strawberries" to "strawberry",
        "blueberries" to "blueberry",
        "cherries" to "cherry",
        "leaves" to "leaf",
        "halves" to "half",
        "loaves" to "loaf",
        "anchovies" to "anchovy",
        "chilies" to "chili",
        "chillies" to "chili",
        "radishes" to "radish",
        "peaches" to "peach",
        "squashes" to "squash",
        "olives" to "olive",
        "cloves" to "clove",
        "chives" to "chive"
    )

    fun normalize(raw: String): String {
        val stripped = parentheticalRegex.replace(raw.lowercase(), " ")
        val cleaned = nonWordRegex.replace(stripped, " ")
            .replace(multiSpaceRegex, " ")
            .trim()
        if (cleaned.isEmpty()) return ""

        val singularWords = cleaned.split(" ").map { singularizeWord(it) }
        val singularPhrase = singularWords.joinToString(" ")

        // Keep protected compounds intact before synonym lookup
        if (singularPhrase in protectedCompounds) {
            return synonyms[singularPhrase] ?: singularPhrase
        }

        return synonyms[singularPhrase] ?: singularPhrase
    }

    private fun singularizeWord(word: String): String {
        irregularSingulars[word]?.let { return it }
        if (word.length <= 3) return word
        if (word.endsWith("ss") || word.endsWith("us") || word.endsWith("is")) return word
        if (word.endsWith("ies") && word.length > 4) {
            return word.dropLast(3) + "y"
        }
        if (word.endsWith("oes") && word.length > 4) {
            return word.dropLast(2)
        }
        if (word.endsWith("ches") || word.endsWith("shes") || word.endsWith("xes") || word.endsWith("zes")) {
            return word.dropLast(2)
        }
        if (word.endsWith("s")) {
            return word.dropLast(1)
        }
        return word
    }

    /**
     * Returns true if a normalized pantry item satisfies a recipe ingredient's matchKey.
     */
    fun matches(pantryRaw: String, recipeMatchKey: String): Boolean {
        val pantryNorm = normalize(pantryRaw)
        val recipeNorm = normalize(recipeMatchKey)
        if (pantryNorm.isEmpty() || recipeNorm.isEmpty()) return false
        return pantryNorm == recipeNorm
    }

    fun matchRecipeIngredients(
        pantryItems: List<String>,
        ingredients: List<RecipeIngredient>
    ): Pair<List<RecipeIngredient>, List<RecipeIngredient>> {
        val normalizedPantry = pantryItems.map { normalize(it) }.filter { it.isNotEmpty() }.toSet()
        val matched = mutableListOf<RecipeIngredient>()
        val missing = mutableListOf<RecipeIngredient>()
        for (ing in ingredients) {
            val key = normalize(ing.matchKey)
            if (key.isNotEmpty() && key in normalizedPantry) {
                matched.add(ing)
            } else {
                missing.add(ing)
            }
        }
        return matched to missing
    }
}
