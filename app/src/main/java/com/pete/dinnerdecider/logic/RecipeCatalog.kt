package com.pete.dinnerdecider.logic

object RecipeCatalog {
    val all: List<Recipe> = listOf(
        // --- STRICT KETO ---
        Recipe(
            id = "recipe_chicken_fajita_bowl",
            title = "Chicken Fajita Bowl",
            cuisine = "Mexican",
            cookTimeMinutes = 25,
            servings = 2,
            ketoSuitability = KetoSuitability.STRICT_KETO,
            ketoNote = "Strict keto (2 servings): 1 lb chicken, 1 bell pepper, 1/2 onion, 1 avocado, olive oil, and romaine — no tortillas, rice, or added sugars.",
            summary = "Seared spiced chicken with charred bell peppers and onions over greens.",
            ingredients = listOf(
                RecipeIngredient("Chicken breast", "1 lb, sliced", "chicken"),
                RecipeIngredient("Bell peppers", "2, sliced", "bell pepper"),
                RecipeIngredient("Onion", "1 medium, sliced", "onion"),
                RecipeIngredient("Olive oil", "2 tbsp", "olive oil"),
                RecipeIngredient("Lime", "1, wedged", "lime"),
                RecipeIngredient("Avocado", "1, sliced", "avocado"),
                RecipeIngredient("Lettuce", "3 cups, shredded", "lettuce"),
                RecipeIngredient("Cumin & chili powder", "2 tsp total", "chili powder", optional = true),
                RecipeIngredient("Salt & black pepper", "1 tsp", "salt", optional = false)
            ),
            prepSteps = listOf(
                "Toss sliced chicken with 1 tbsp olive oil, cumin, chili powder, salt, and pepper.",
                "Sear chicken in a hot skillet for 6–7 minutes until cooked through; transfer to a plate.",
                "In the same skillet, sauté bell peppers and onion in remaining olive oil until tender-crisp with charred edges (5–6 minutes).",
                "Divide shredded lettuce into bowls, top with chicken, peppers, onions, and sliced avocado.",
                "Squeeze fresh lime over each bowl and serve immediately."
            ),
            tags = setOf("mexican", "bowl", "skillet", "weeknight")
        ),
        Recipe(
            id = "recipe_steak_garlic_butter",
            title = "Garlic Butter Skillet Steak",
            cuisine = "American",
            cookTimeMinutes = 20,
            servings = 2,
            ketoSuitability = KetoSuitability.STRICT_KETO,
            ketoNote = "Strict keto (2 servings): 1.25 lb ribeye/sirloin seared in 3 tbsp butter and 1 tbsp olive oil with garlic — zero starches or sugars.",
            summary = "Pan-seared ribeye or sirloin basted with garlic herb butter and asparagus.",
            ingredients = listOf(
                RecipeIngredient("Steak (ribeye or sirloin)", "2 steaks (~1.25 lb)", "steak"),
                RecipeIngredient("Butter", "3 tbsp", "butter"),
                RecipeIngredient("Garlic", "3 cloves, smashed", "garlic"),
                RecipeIngredient("Olive oil", "1 tbsp", "olive oil"),
                RecipeIngredient("Asparagus", "1 bunch, trimmed", "asparagus"),
                RecipeIngredient("Fresh parsley", "2 tbsp, chopped", "parsley", optional = true),
                RecipeIngredient("Salt & black pepper", "1.5 tsp", "salt", optional = false)
            ),
            prepSteps = listOf(
                "Pat steaks dry and season generously on both sides with salt and black pepper.",
                "Heat olive oil in a cast-iron or heavy skillet over high heat until shimmering.",
                "Sear steaks 3–4 minutes per side for medium-rare, adjusting for thickness.",
                "Lower heat, add butter and smashed garlic, and spoon melted garlic butter over the steaks for 1 minute.",
                "Rest steaks 5 minutes on a board while sautéing asparagus in the pan drippings for 4 minutes."
            ),
            tags = setOf("american", "steakhouse", "skillet", "quick")
        ),
        Recipe(
            id = "recipe_taco_salad_no_chips",
            title = "Loaded Beef Taco Salad",
            cuisine = "Mexican",
            cookTimeMinutes = 20,
            servings = 2,
            ketoSuitability = KetoSuitability.STRICT_KETO,
            ketoNote = "Strict keto (3 servings): 1 lb ground beef, romaine, 1 cup cheddar, 1/2 cup sour cream, and 1 avocado — no tortilla chips or beans.",
            summary = "Seasoned ground beef over chopped lettuce with cheddar, tomato, avocado, and lime.",
            ingredients = listOf(
                RecipeIngredient("Ground beef", "1 lb", "ground beef"),
                RecipeIngredient("Lettuce", "4 cups, chopped", "lettuce"),
                RecipeIngredient("Cheddar cheese", "1 cup, shredded", "cheddar cheese"),
                RecipeIngredient("Tomato", "1 medium, diced", "tomato"),
                RecipeIngredient("Avocado", "1, diced", "avocado"),
                RecipeIngredient("Sour cream", "3 tbsp", "sour cream"),
                RecipeIngredient("Onion", "1/2 small, diced", "onion"),
                RecipeIngredient("Lime", "1", "lime"),
                RecipeIngredient("Chili powder, cumin & garlic powder", "2 tsp total", "cumin", optional = false),
                RecipeIngredient("Salt & black pepper", "1 tsp", "salt", optional = false)
            ),
            prepSteps = listOf(
                "Brown ground beef with diced onion in a skillet over medium-high heat for 7–8 minutes; drain excess fat.",
                "Season beef with chili powder, cumin, garlic powder, salt, and a splash of water; simmer 2 minutes.",
                "Pile chopped lettuce into two large bowls.",
                "Top with warm seasoned beef, shredded cheddar, diced tomato, avocado, and a dollop of sour cream.",
                "Finish with a squeeze of fresh lime."
            ),
            tags = setOf("mexican", "salad", "quick", "weeknight")
        ),
        Recipe(
            id = "recipe_bunless_bacon_cheeseburger",
            title = "Bunless Bacon Cheeseburgers",
            cuisine = "American",
            cookTimeMinutes = 20,
            servings = 2,
            ketoSuitability = KetoSuitability.STRICT_KETO,
            ketoNote = "Strict keto (2 servings): 1 lb ground beef, 4 slices bacon, 4 slices cheddar, and lettuce wraps — no buns or sweetened sauces.",
            summary = "Juicy seared beef patties topped with melted cheddar and crisp bacon.",
            ingredients = listOf(
                RecipeIngredient("Ground beef", "1 lb", "ground beef"),
                RecipeIngredient("Bacon", "4 slices", "bacon"),
                RecipeIngredient("Cheddar cheese", "2 slices", "cheddar cheese"),
                RecipeIngredient("Lettuce", "4 large leaves", "lettuce"),
                RecipeIngredient("Tomato", "4 slices", "tomato"),
                RecipeIngredient("Onion", "4 thin rings", "onion"),
                RecipeIngredient("Salt & black pepper", "1 tsp", "salt", optional = false)
            ),
            prepSteps = listOf(
                "Cook bacon in a skillet until crisp; transfer to paper towels and leave 1 tsp drippings in the pan.",
                "Form ground beef into two patties and season well with salt and pepper.",
                "Sear patties 3–4 minutes per side over medium-high heat.",
                "Place cheddar slices on each patty for the final minute, covering briefly to melt.",
                "Wrap each burger in crisp lettuce leaves with bacon, tomato, and onion."
            ),
            tags = setOf("american", "burger", "quick")
        ),
        Recipe(
            id = "recipe_shrimp_zoodles_alfredo",
            title = "Garlic Shrimp Zoodles Alfredo",
            cuisine = "Italian",
            cookTimeMinutes = 20,
            servings = 2,
            ketoSuitability = KetoSuitability.STRICT_KETO,
            ketoNote = "Strict keto (2 servings): 1 lb shrimp over 3 medium zucchini noodles with 1/2 cup heavy cream, 3 tbsp butter, and 1/2 cup parmesan — no wheat pasta.",
            summary = "Plump garlic shrimp tossed with zucchini noodles in a quick parmesan cream sauce.",
            ingredients = listOf(
                RecipeIngredient("Shrimp", "1 lb, peeled & deveined", "shrimp"),
                RecipeIngredient("Zucchini", "3 medium, spiralized", "zucchini"),
                RecipeIngredient("Heavy cream", "3/4 cup", "heavy cream"),
                RecipeIngredient("Parmesan cheese", "1/2 cup, grated", "parmesan cheese"),
                RecipeIngredient("Butter", "2 tbsp", "butter"),
                RecipeIngredient("Garlic", "3 cloves, minced", "garlic"),
                RecipeIngredient("Salt & black pepper", "1 tsp", "salt", optional = false)
            ),
            prepSteps = listOf(
                "Pat shrimp dry and season with salt and pepper.",
                "Melt butter in a large skillet over medium-high heat; sear shrimp 2 minutes per side until pink, then remove.",
                "Sauté minced garlic in the pan for 30 seconds, then pour in heavy cream and simmer 3 minutes until slightly thickened.",
                "Whisk in grated parmesan until smooth.",
                "Toss zucchini noodles in the sauce for 1–2 minutes until just tender, return shrimp, and serve immediately."
            ),
            tags = setOf("italian", "seafood", "quick")
        ),
        Recipe(
            id = "recipe_lemon_herb_salmon_broccoli",
            title = "Sheet-Pan Lemon Herb Salmon & Broccoli",
            cuisine = "Mediterranean",
            cookTimeMinutes = 25,
            servings = 2,
            ketoSuitability = KetoSuitability.STRICT_KETO,
            ketoNote = "Strict keto (2 servings): 1.25 lb salmon roasted with 4 cups broccoli, 2 tbsp olive oil, and lemon — high-protein, low-starch meal.",
            summary = "One-pan roasted salmon fillets and tender-crisp garlic broccoli.",
            ingredients = listOf(
                RecipeIngredient("Salmon fillets", "2 fillets (~12 oz)", "salmon"),
                RecipeIngredient("Broccoli", "3 cups florets", "broccoli"),
                RecipeIngredient("Olive oil", "2 tbsp", "olive oil"),
                RecipeIngredient("Garlic", "2 cloves, minced", "garlic"),
                RecipeIngredient("Lemon", "1, sliced & juiced", "lemon"),
                RecipeIngredient("Butter", "1 tbsp", "butter"),
                RecipeIngredient("Salt & black pepper", "1 tsp", "salt", optional = false)
            ),
            prepSteps = listOf(
                "Heat oven to 400°F (200°C) and line a sheet pan.",
                "Toss broccoli florets with 1.5 tbsp olive oil, half the garlic, salt, and pepper; spread on one side of the pan.",
                "Place salmon fillets on the other side, brush with remaining olive oil, garlic, butter bits, and lemon slices.",
                "Roast 14–16 minutes until salmon flakes easily with a fork and broccoli edges are lightly browned.",
                "Finish with fresh lemon juice before serving."
            ),
            tags = setOf("mediterranean", "seafood", "sheet-pan")
        ),
        Recipe(
            id = "recipe_greek_chicken_skillet",
            title = "Greek Chicken & Feta Skillet",
            cuisine = "Mediterranean",
            cookTimeMinutes = 30,
            servings = 2,
            ketoSuitability = KetoSuitability.STRICT_KETO,
            ketoNote = "Strict keto (3 servings): 1.25 lb chicken thighs, 3 cups spinach, olives, and 1/2 cup feta in olive oil — no pita or rice.",
            summary = "Juicy lemon-oregano chicken simmered with olives, cherry tomatoes, spinach, and feta.",
            ingredients = listOf(
                RecipeIngredient("Chicken thighs or breasts", "1 lb, bite-sized", "chicken"),
                RecipeIngredient("Spinach", "3 cups", "spinach"),
                RecipeIngredient("Tomato", "1 cup cherry tomatoes, halved", "tomato"),
                RecipeIngredient("Kalamata olives", "1/3 cup, pitted", "olive"),
                RecipeIngredient("Feta cheese", "1/2 cup, crumbled", "feta cheese"),
                RecipeIngredient("Olive oil", "2 tbsp", "olive oil"),
                RecipeIngredient("Garlic", "2 cloves, minced", "garlic"),
                RecipeIngredient("Lemon", "1", "lemon"),
                RecipeIngredient("Dried oregano", "1.5 tsp", "oregano", optional = false),
                RecipeIngredient("Salt & black pepper", "1 tsp", "salt", optional = false)
            ),
            prepSteps = listOf(
                "Season chicken with dried oregano, salt, and pepper.",
                "Brown chicken in olive oil over medium-high heat for 6–7 minutes.",
                "Add garlic and cherry tomatoes; cook 3 minutes until tomatoes soften.",
                "Stir in spinach and olives until spinach wilts (about 2 minutes).",
                "Remove from heat, squeeze fresh lemon juice over the skillet, and top with crumbled feta."
            ),
            tags = setOf("mediterranean", "skillet", "weeknight")
        ),
        Recipe(
            id = "recipe_cauliflower_fried_rice_shrimp",
            title = "Shrimp Cauliflower Fried Rice",
            cuisine = "Asian",
            cookTimeMinutes = 20,
            servings = 2,
            ketoSuitability = KetoSuitability.STRICT_KETO,
            ketoNote = "Strict keto (2 servings): 1 lb shrimp, 12 oz riced cauliflower, 2 eggs, soy sauce/tamari, and sesame oil — replaces white rice.",
            summary = "Fast wok-style shrimp, scrambled egg, and green onions tossed with cauliflower rice.",
            ingredients = listOf(
                RecipeIngredient("Cauliflower rice", "3 cups", "cauliflower rice"),
                RecipeIngredient("Shrimp", "3/4 lb, peeled", "shrimp"),
                RecipeIngredient("Eggs", "2, beaten", "egg"),
                RecipeIngredient("Soy sauce or tamari", "2 tbsp", "soy sauce"),
                RecipeIngredient("Sesame oil", "1 tbsp", "sesame oil"),
                RecipeIngredient("Green onions", "3, sliced", "green onion"),
                RecipeIngredient("Garlic", "2 cloves, minced", "garlic")
            ),
            prepSteps = listOf(
                "Heat half the sesame oil in a large skillet or wok over high heat; sear shrimp 2–3 minutes until pink, then set aside.",
                "Pour beaten eggs into the pan, scramble quickly until just set, and push to the side.",
                "Add remaining oil, garlic, and cauliflower rice; stir-fry 4–5 minutes until tender and lightly toasted.",
                "Return shrimp, drizzle soy sauce over everything, and toss well.",
                "Top with sliced green onions and serve hot."
            ),
            tags = setOf("asian", "seafood", "quick")
        ),
        Recipe(
            id = "recipe_tuscan_garlic_chicken",
            title = "Creamy Tuscan Garlic Chicken",
            cuisine = "Italian",
            cookTimeMinutes = 30,
            servings = 2,
            ketoSuitability = KetoSuitability.STRICT_KETO,
            ketoNote = "Strict keto (3 servings): 1.25 lb chicken breasts, 3/4 cup heavy cream, 1/2 cup parmesan, and 3 cups spinach — no pasta or flour thickener.",
            summary = "Golden pan-seared chicken breasts simmered in a garlic, tomato, spinach, and parmesan cream sauce.",
            ingredients = listOf(
                RecipeIngredient("Chicken breast", "1 lb", "chicken"),
                RecipeIngredient("Heavy cream", "3/4 cup", "heavy cream"),
                RecipeIngredient("Parmesan cheese", "1/2 cup, grated", "parmesan cheese"),
                RecipeIngredient("Spinach", "2 cups", "spinach"),
                RecipeIngredient("Tomato", "1 cup, diced or sun-dried", "tomato"),
                RecipeIngredient("Garlic", "3 cloves, minced", "garlic"),
                RecipeIngredient("Olive oil", "1 tbsp", "olive oil"),
                RecipeIngredient("Salt & black pepper", "1 tsp", "salt", optional = false)
            ),
            prepSteps = listOf(
                "Season chicken with salt, pepper, and Italian herbs; sear in olive oil 5–6 minutes per side until cooked through, then remove.",
                "Lower heat to medium, sauté minced garlic 30 seconds, and add tomatoes.",
                "Pour in heavy cream and simmer 3 minutes, stirring in parmesan until smooth.",
                "Fold in spinach until wilted, then nestle chicken back into the sauce for 2 minutes to warm through."
            ),
            tags = setOf("italian", "skillet", "comfort")
        ),
        Recipe(
            id = "recipe_egg_roll_in_a_bowl",
            title = "Sausage & Cabbage Egg Roll in a Bowl",
            cuisine = "Asian",
            cookTimeMinutes = 20,
            servings = 3,
            ketoSuitability = KetoSuitability.STRICT_KETO,
            ketoNote = "Strict keto (3 servings): 1 lb ground pork/turkey, 14 oz coleslaw mix, soy sauce/tamari, garlic, and ginger — zero wrapper carbs.",
            summary = "Savory browned pork or sausage stir-fried with shredded cabbage, ginger, garlic, and sesame oil.",
            ingredients = listOf(
                RecipeIngredient("Ground pork or sausage", "1 lb", "sausage"),
                RecipeIngredient("Cabbage", "4 cups, shredded", "cabbage"),
                RecipeIngredient("Garlic", "3 cloves, minced", "garlic"),
                RecipeIngredient("Ginger", "1 tbsp, grated", "ginger"),
                RecipeIngredient("Soy sauce or tamari", "3 tbsp", "soy sauce"),
                RecipeIngredient("Sesame oil", "1 tbsp", "sesame oil"),
                RecipeIngredient("Green onions", "3, sliced", "green onion")
            ),
            prepSteps = listOf(
                "Brown sausage or ground pork in a large skillet over medium-high heat until cooked through.",
                "Add minced garlic and grated ginger; cook 1 minute until fragrant.",
                "Pile in shredded cabbage and stir-fry 5–6 minutes until tender-crisp.",
                "Stir in soy sauce and sesame oil, cook 1 minute more, and garnish with sliced green onions."
            ),
            tags = setOf("asian", "skillet", "quick", "weeknight")
        ),
        Recipe(
            id = "recipe_spinach_mushroom_frittata",
            title = "Spinach, Mushroom & Cheddar Frittata",
            cuisine = "American",
            cookTimeMinutes = 18,
            servings = 2,
            ketoSuitability = KetoSuitability.STRICT_KETO,
            ketoNote = "Strict keto (2 servings): 6 eggs, 2 tbsp heavy cream, 8 oz mushrooms, 2 cups spinach, and 3/4 cup cheddar — no crust or flour.",
            summary = "Fluffy skillet frittata loaded with sautéed mushrooms, wilted spinach, and sharp cheddar.",
            ingredients = listOf(
                RecipeIngredient("Eggs", "6", "egg"),
                RecipeIngredient("Mushrooms", "1.5 cups, sliced", "mushroom"),
                RecipeIngredient("Spinach", "2 cups", "spinach"),
                RecipeIngredient("Cheddar cheese", "3/4 cup, shredded", "cheddar cheese"),
                RecipeIngredient("Butter", "1 tbsp", "butter"),
                RecipeIngredient("Onion", "1/4 cup, diced", "onion"),
                RecipeIngredient("Olive oil", "1 tbsp", "olive oil", optional = false),
                RecipeIngredient("Heavy cream", "2 tbsp", "heavy cream", optional = false),
                RecipeIngredient("Salt & black pepper", "1 tsp", "salt", optional = false)
            ),
            prepSteps = listOf(
                "Whisk eggs with a splash of water or cream, salt, and pepper.",
                "Melt butter in an oven-safe skillet over medium heat; sauté onion and mushrooms 5 minutes until browned.",
                "Toss in spinach until just wilted, then pour whisked eggs evenly over the vegetables.",
                "Top with shredded cheddar, cover on low heat (or broil 3 minutes) until the center is just set.",
                "Slice into wedges and serve warm."
            ),
            tags = setOf("american", "breakfast-for-dinner", "quick", "vegetarian")
        ),
        Recipe(
            id = "recipe_garlic_butter_cod_zucchini",
            title = "Pan-Seared Garlic Butter White Fish",
            cuisine = "Seafood",
            cookTimeMinutes = 18,
            servings = 2,
            ketoSuitability = KetoSuitability.STRICT_KETO,
            ketoNote = "Strict keto (2 servings): 1.25 lb white fish fillets in 3 tbsp butter with 2 medium zucchini and lemon — no breading or starch.",
            summary = "Tender cod or mahi-mahi seared with lemon-garlic butter and sautéed zucchini.",
            ingredients = listOf(
                RecipeIngredient("White fish fillets (cod, tilapia, or mahi-mahi)", "1 lb", "white fish"),
                RecipeIngredient("Butter", "2 tbsp", "butter"),
                RecipeIngredient("Olive oil", "1 tbsp", "olive oil"),
                RecipeIngredient("Garlic", "2 cloves, minced", "garlic"),
                RecipeIngredient("Lemon", "1", "lemon"),
                RecipeIngredient("Zucchini", "2 medium, sliced", "zucchini"),
                RecipeIngredient("Smoked paprika", "1 tsp", "paprika", optional = false),
                RecipeIngredient("Salt & black pepper", "1 tsp", "salt", optional = false)
            ),
            prepSteps = listOf(
                "Pat fish fillets dry and season with salt, pepper, and paprika.",
                "Sauté sliced zucchini in olive oil for 4 minutes until lightly golden; move to plates.",
                "Add butter to the skillet over medium-high heat and sear fish 3–4 minutes per side until opaque and flaky.",
                "Add garlic and lemon juice to the pan butter for 30 seconds, then spoon over the fish and zucchini."
            ),
            tags = setOf("seafood", "quick", "weeknight")
        ),
        Recipe(
            id = "recipe_jalapeno_popper_chicken",
            title = "Baked Jalapeño Cream Cheese Chicken",
            cuisine = "Mexican",
            cookTimeMinutes = 35,
            servings = 3,
            ketoSuitability = KetoSuitability.STRICT_KETO,
            ketoNote = "Strict keto (3 servings): 1.25 lb chicken breasts baked with 4 oz cream cheese, 1 cup cheddar, jalapeños, and 4 slices bacon — no breadcrumbs.",
            summary = "Comforting oven-baked chicken breasts topped with creamy cheddar, jalapeño slices, and bacon.",
            ingredients = listOf(
                RecipeIngredient("Chicken breast", "1.5 lb", "chicken"),
                RecipeIngredient("Cream cheese", "4 oz, softened", "cream cheese"),
                RecipeIngredient("Cheddar cheese", "3/4 cup, shredded", "cheddar cheese"),
                RecipeIngredient("Bacon", "4 slices, cooked & crumbled", "bacon"),
                RecipeIngredient("Jalapeño", "1–2, thinly sliced", "jalapeno"),
                RecipeIngredient("Olive oil", "1 tbsp", "olive oil"),
                RecipeIngredient("Garlic powder", "1 tsp", "garlic powder", optional = false),
                RecipeIngredient("Salt & black pepper", "1 tsp", "salt", optional = false)
            ),
            prepSteps = listOf(
                "Preheat oven to 400°F (200°C) and rub chicken breasts with olive oil, salt, pepper, and garlic powder.",
                "Place chicken in a baking dish and spread softened cream cheese over each breast.",
                "Top with sliced jalapeños, shredded cheddar, and crumbled bacon.",
                "Bake 22–26 minutes until chicken reaches 165°F internally and cheese is bubbling.",
                "Rest 5 minutes before serving."
            ),
            tags = setOf("mexican", "baked", "comfort")
        ),

        // --- ADAPTABLE FOR KETO ---
        Recipe(
            id = "recipe_beef_broccoli_stir_fry",
            title = "Beef & Broccoli Stir-Fry",
            cuisine = "Asian",
            cookTimeMinutes = 25,
            servings = 2,
            ketoSuitability = KetoSuitability.ADAPTABLE,
            ketoNote = "Adaptable (3 servings): 1 lb steak and 4 cups broccoli are keto-friendly; omit optional steamed rice and check soy sauce/sauce for zero added sugar.",
            summary = "Tender seared beef strips and crisp broccoli florets in a savory garlic-ginger soy glaze.",
            ingredients = listOf(
                RecipeIngredient("Steak (flank or sirloin)", "1 lb, thinly sliced", "steak"),
                RecipeIngredient("Broccoli", "3 cups florets", "broccoli"),
                RecipeIngredient("Soy sauce or tamari", "3 tbsp", "soy sauce"),
                RecipeIngredient("Garlic", "3 cloves, minced", "garlic"),
                RecipeIngredient("Ginger", "1 tbsp, grated", "ginger"),
                RecipeIngredient("Sesame oil", "1 tbsp", "sesame oil"),
                RecipeIngredient("Rice or cauliflower rice", "2 cups cooked", "rice", optional = true)
            ),
            prepSteps = listOf(
                "Whisk soy sauce, 2 tbsp water, minced garlic, and grated ginger in a small bowl.",
                "Sear sliced steak in sesame oil over high heat for 2–3 minutes until browned; remove to a plate.",
                "Stir-fry broccoli with a splash of water for 3–4 minutes until bright green and tender-crisp.",
                "Return beef and pour in sauce; toss 1–2 minutes until glossy.",
                "Serve as-is or over cauliflower rice (keto) or steamed rice."
            ),
            tags = setOf("asian", "stir-fry", "weeknight")
        ),
        Recipe(
            id = "recipe_carne_asada_street_bowls",
            title = "Carne Asada Lime Bowls",
            cuisine = "Mexican",
            cookTimeMinutes = 30,
            servings = 2,
            ketoSuitability = KetoSuitability.ADAPTABLE,
            ketoNote = "Adaptable (3 servings): 1.25 lb flank/skirt steak, avocado, and romaine are keto-friendly; omit the optional 1 cup black beans for strict keto.",
            summary = "Citrus-marinated seared steak sliced over greens with avocado, cilantro, and optional black beans.",
            ingredients = listOf(
                RecipeIngredient("Steak (flank or skirt)", "1 lb", "steak"),
                RecipeIngredient("Lime", "2", "lime"),
                RecipeIngredient("Cilantro", "1/4 cup, chopped", "cilantro"),
                RecipeIngredient("Avocado", "1, sliced", "avocado"),
                RecipeIngredient("Onion", "1/2, diced", "onion"),
                RecipeIngredient("Olive oil", "2 tbsp", "olive oil"),
                RecipeIngredient("Black beans (omit for keto)", "1/2 cup, warmed", "black beans", optional = true),
                RecipeIngredient("Cumin & garlic powder", "1.5 tsp", "cumin", optional = false),
                RecipeIngredient("Salt & black pepper", "1 tsp", "salt", optional = false)
            ),
            prepSteps = listOf(
                "Toss steak with juice of 1 lime, olive oil, cumin, garlic powder, salt, and pepper; rest 10 minutes.",
                "Sear steak in a hot skillet or grill pan 3–4 minutes per side; rest 5 minutes, then slice thinly against the grain.",
                "Build bowls with shredded greens (and optional warmed black beans if not strict keto).",
                "Top with sliced steak, diced onion, fresh cilantro, avocado, and remaining lime wedges."
            ),
            tags = setOf("mexican", "bowl", "grill")
        ),
        Recipe(
            id = "recipe_mediterranean_turkey_meatballs",
            title = "Mediterranean Herb Meatballs & Tzatziki",
            cuisine = "Mediterranean",
            cookTimeMinutes = 30,
            servings = 3,
            ketoSuitability = KetoSuitability.ADAPTABLE,
            ketoNote = "Adaptable (3 servings): 1 lb ground turkey, cucumber, tomatoes, and 3/4 cup plain Greek yogurt; skip pita bread and watch yogurt portion for strict keto.",
            summary = "Savory herb meatballs paired with cool cucumber-yogurt sauce and crisp vegetables.",
            ingredients = listOf(
                RecipeIngredient("Ground beef or turkey", "1 lb", "ground beef"),
                RecipeIngredient("Egg", "1", "egg"),
                RecipeIngredient("Garlic", "2 cloves, minced", "garlic"),
                RecipeIngredient("Cucumber", "1, diced", "cucumber"),
                RecipeIngredient("Greek yogurt", "1/2 cup", "yogurt"),
                RecipeIngredient("Lemon", "1", "lemon"),
                RecipeIngredient("Tomato", "1, diced", "tomato"),
                RecipeIngredient("Dried oregano", "1 tsp", "oregano", optional = false),
                RecipeIngredient("Salt & black pepper", "1 tsp", "salt", optional = false)
            ),
            prepSteps = listOf(
                "Mix ground meat, egg, half the garlic, dried oregano, salt, and pepper; roll into 12 meatballs.",
                "Bake at 400°F (200°C) for 16–18 minutes or pan-brown until cooked through.",
                "Stir Greek yogurt with remaining garlic, a squeeze of lemon, and diced cucumber for quick tzatziki.",
                "Serve meatballs with cucumber-tomato salad and tzatziki."
            ),
            tags = setOf("mediterranean", "baked", "weeknight")
        ),
        Recipe(
            id = "recipe_chicken_caprese_skillet",
            title = "Skillet Chicken Caprese",
            cuisine = "Italian",
            cookTimeMinutes = 25,
            servings = 2,
            ketoSuitability = KetoSuitability.ADAPTABLE,
            ketoNote = "Adaptable (2 servings): 1 lb chicken, 4 oz mozzarella, and 1 cup cherry tomatoes; skip sweetened balsamic glaze and watch tomato portion for strict keto.",
            summary = "Seared chicken topped with ripe tomatoes, melted mozzarella, and fresh basil.",
            ingredients = listOf(
                RecipeIngredient("Chicken breast", "1 lb", "chicken"),
                RecipeIngredient("Mozzarella cheese", "4 oz, sliced", "mozzarella cheese"),
                RecipeIngredient("Tomato", "2 medium, sliced", "tomato"),
                RecipeIngredient("Fresh basil", "1/4 cup leaves", "basil"),
                RecipeIngredient("Olive oil", "2 tbsp", "olive oil"),
                RecipeIngredient("Garlic", "2 cloves, minced", "garlic"),
                RecipeIngredient("Italian seasoning", "1.5 tsp", "italian seasoning", optional = false),
                RecipeIngredient("Salt & black pepper", "1 tsp", "salt", optional = false)
            ),
            prepSteps = listOf(
                "Season chicken breasts with salt, pepper, and Italian seasoning.",
                "Sear chicken in olive oil 5–6 minutes per side until cooked through.",
                "Add garlic briefly, then top each chicken breast with tomato slices and mozzarella.",
                "Cover skillet 2 minutes until cheese melts completely.",
                "Scatter fresh basil leaves over the top and serve."
            ),
            tags = setOf("italian", "skillet", "quick")
        ),
        Recipe(
            id = "recipe_garlic_shrimp_taco_cups",
            title = "Cilantro-Lime Shrimp Tacos / Lettuce Cups",
            cuisine = "Mexican",
            cookTimeMinutes = 18,
            servings = 2,
            ketoSuitability = KetoSuitability.ADAPTABLE,
            ketoNote = "Adaptable (2 servings): 1 lb shrimp, 2 cups cabbage slaw, and 1 avocado; serve in lettuce cups instead of tortillas for strict keto.",
            summary = "Fast chili-lime shrimp with crunchy cabbage slaw, avocado, and cilantro.",
            ingredients = listOf(
                RecipeIngredient("Shrimp", "1 lb, peeled", "shrimp"),
                RecipeIngredient("Cabbage", "2 cups, thinly shredded", "cabbage"),
                RecipeIngredient("Lime", "2", "lime"),
                RecipeIngredient("Avocado", "1, sliced", "avocado"),
                RecipeIngredient("Cilantro", "1/4 cup, chopped", "cilantro"),
                RecipeIngredient("Olive oil", "1 tbsp", "olive oil"),
                RecipeIngredient("Tortillas or lettuce cups", "4–6", "tortilla", optional = true),
                RecipeIngredient("Cumin & chili powder", "1.5 tsp", "cumin", optional = false),
                RecipeIngredient("Salt", "1/2 tsp", "salt", optional = false)
            ),
            prepSteps = listOf(
                "Toss shredded cabbage with juice of 1 lime, a pinch of salt, and chopped cilantro.",
                "Season shrimp with chili powder, cumin, and salt; sear in olive oil 2 minutes per side until pink.",
                "Fill warmed tortillas or crisp lettuce cups with slaw, shrimp, and avocado slices.",
                "Serve with remaining lime wedges."
            ),
            tags = setOf("mexican", "seafood", "quick")
        ),
        Recipe(
            id = "recipe_sausage_peppers_skillet",
            title = "Italian Sausage & Peppers Skillet",
            cuisine = "Italian",
            cookTimeMinutes = 25,
            servings = 3,
            ketoSuitability = KetoSuitability.ADAPTABLE,
            ketoNote = "Adaptable (3 servings): 14 oz smoked sausage, 2 bell peppers, and 1 onion; check sausage label for added sugar and skip hoagie rolls for strict keto.",
            summary = "Browned Italian sausage links simmered with sweet bell peppers, onions, and garlic.",
            ingredients = listOf(
                RecipeIngredient("Italian sausage", "1 lb, sliced", "sausage"),
                RecipeIngredient("Bell peppers", "2, sliced", "bell pepper"),
                RecipeIngredient("Onion", "1 large, sliced", "onion"),
                RecipeIngredient("Garlic", "3 cloves, minced", "garlic"),
                RecipeIngredient("Olive oil", "1 tbsp", "olive oil"),
                RecipeIngredient("Marinara sauce (optional)", "1/2 cup", "marinara sauce", optional = true)
            ),
            prepSteps = listOf(
                "Brown sliced Italian sausage in olive oil over medium-high heat for 6 minutes; set aside.",
                "Sauté sliced bell peppers and onions in the same skillet for 6–8 minutes until softened and caramelized.",
                "Add minced garlic and cook 1 minute.",
                "Return sausage (plus optional low-sugar marinara) and simmer 4 minutes until heated through."
            ),
            tags = setOf("italian", "skillet", "weeknight")
        ),

        // --- NOT KETO ---
        Recipe(
            id = "recipe_chicken_tacos",
            title = "Classic Chicken Tacos",
            cuisine = "Mexican",
            cookTimeMinutes = 25,
            servings = 3,
            ketoSuitability = KetoSuitability.NOT_KETO,
            ketoNote = "Not keto (3 servings): built around 8 corn/flour tortillas (high starch).",
            summary = "Juicy spiced skillet chicken tucked into warm tortillas with salsa, cheese, and cilantro.",
            ingredients = listOf(
                RecipeIngredient("Chicken breast", "1 lb, diced", "chicken"),
                RecipeIngredient("Tortillas", "6–8", "tortilla"),
                RecipeIngredient("Cheddar cheese", "3/4 cup, shredded", "cheddar cheese"),
                RecipeIngredient("Onion", "1/2, diced", "onion"),
                RecipeIngredient("Cilantro", "1/4 cup", "cilantro"),
                RecipeIngredient("Lime", "1", "lime"),
                RecipeIngredient("Salsa", "1/2 cup", "salsa", optional = true),
                RecipeIngredient("Olive oil", "1 tbsp", "olive oil", optional = false),
                RecipeIngredient("Chili powder, cumin & garlic powder", "2 tsp total", "cumin", optional = false),
                RecipeIngredient("Salt", "1 tsp", "salt", optional = false)
            ),
            prepSteps = listOf(
                "Season diced chicken with cumin, chili powder, garlic powder, and salt.",
                "Cook chicken in a lightly oiled skillet 6–7 minutes until browned and cooked through.",
                "Warm tortillas briefly in a dry skillet or microwave.",
                "Assemble tacos with chicken, cheese, diced onion, cilantro, salsa, and a squeeze of lime."
            ),
            tags = setOf("mexican", "tacos", "weeknight")
        ),
        Recipe(
            id = "recipe_beef_burritos",
            title = "Loaded Beef & Bean Burritos",
            cuisine = "Mexican",
            cookTimeMinutes = 30,
            servings = 3,
            ketoSuitability = KetoSuitability.NOT_KETO,
            ketoNote = "Not keto (3 servings): includes flour tortillas, rice, and black beans (high starch).",
            summary = "Hearty burritos stuffed with seasoned ground beef, black beans, rice, and melted cheddar.",
            ingredients = listOf(
                RecipeIngredient("Ground beef", "1 lb", "ground beef"),
                RecipeIngredient("Tortillas", "4 large flour", "tortilla"),
                RecipeIngredient("Black beans", "1 can, drained & rinsed", "black beans"),
                RecipeIngredient("Cooked rice", "1.5 cups", "rice"),
                RecipeIngredient("Cheddar cheese", "1 cup, shredded", "cheddar cheese"),
                RecipeIngredient("Sour cream", "1/4 cup", "sour cream"),
                RecipeIngredient("Onion", "1/2, diced", "onion")
            ),
            prepSteps = listOf(
                "Brown ground beef and diced onion in a skillet; drain excess fat and season with taco spices.",
                "Stir in black beans and warm for 2–3 minutes.",
                "Spoon rice, beef-bean mixture, cheddar, and sour cream onto warm tortillas.",
                "Fold sides in, roll tightly, and optionally toast seam-side down in a dry skillet for 1–2 minutes."
            ),
            tags = setOf("mexican", "comfort")
        ),
        Recipe(
            id = "recipe_spaghetti_bolognese",
            title = "Weeknight Spaghetti Bolognese",
            cuisine = "Italian",
            cookTimeMinutes = 35,
            servings = 4,
            ketoSuitability = KetoSuitability.NOT_KETO,
            ketoNote = "Not keto (4 servings): includes 12 oz wheat spaghetti pasta and marinara sauce.",
            summary = "Rich ground beef marinara simmered with garlic and onion over al dente spaghetti.",
            ingredients = listOf(
                RecipeIngredient("Spaghetti pasta", "12 oz", "pasta"),
                RecipeIngredient("Ground beef", "1 lb", "ground beef"),
                RecipeIngredient("Marinara sauce", "24 oz jar", "marinara sauce"),
                RecipeIngredient("Onion", "1 medium, diced", "onion"),
                RecipeIngredient("Garlic", "3 cloves, minced", "garlic"),
                RecipeIngredient("Parmesan cheese", "1/2 cup, grated", "parmesan cheese"),
                RecipeIngredient("Olive oil", "1 tbsp", "olive oil", optional = false),
                RecipeIngredient("Salt & black pepper", "1 tsp", "salt", optional = false)
            ),
            prepSteps = listOf(
                "Boil salted water and cook spaghetti according to package directions; reserve 1/4 cup pasta water.",
                "Meanwhile, brown ground beef with diced onion in a large skillet; drain fat.",
                "Add minced garlic for 30 seconds, then pour in marinara sauce and simmer 10 minutes.",
                "Toss drained spaghetti with the meat sauce and a splash of pasta water.",
                "Serve topped with grated parmesan."
            ),
            tags = setOf("italian", "pasta", "comfort")
        ),
        Recipe(
            id = "recipe_teriyaki_salmon_rice_bowl",
            title = "Glazed Salmon & Avocado Rice Bowl",
            cuisine = "Asian",
            cookTimeMinutes = 25,
            servings = 2,
            ketoSuitability = KetoSuitability.NOT_KETO,
            ketoNote = "Not keto (2 servings): includes steamed rice and sweetened teriyaki glaze.",
            summary = "Flaky soy-glazed salmon over warm rice with crisp cucumber, avocado, and green onions.",
            ingredients = listOf(
                RecipeIngredient("Salmon fillets", "2 fillets (~12 oz)", "salmon"),
                RecipeIngredient("Rice", "2 cups cooked", "rice"),
                RecipeIngredient("Cucumber", "1/2, sliced", "cucumber"),
                RecipeIngredient("Avocado", "1, sliced", "avocado"),
                RecipeIngredient("Soy sauce", "3 tbsp", "soy sauce"),
                RecipeIngredient("Honey", "1 tbsp", "honey"),
                RecipeIngredient("Green onions", "2, sliced", "green onion")
            ),
            prepSteps = listOf(
                "Whisk soy sauce, honey, and a splash of water for a quick glaze.",
                "Pan-sear salmon fillets 3–4 minutes per side, brushing with glaze during the final 2 minutes.",
                "Divide warm cooked rice into two bowls.",
                "Top with glazed salmon, cucumber slices, avocado, and sliced green onions."
            ),
            tags = setOf("asian", "seafood", "bowl")
        ),
        Recipe(
            id = "recipe_chicken_quesadillas",
            title = "Crispy Cheesy Chicken Quesadillas",
            cuisine = "Mexican",
            cookTimeMinutes = 18,
            servings = 2,
            ketoSuitability = KetoSuitability.NOT_KETO,
            ketoNote = "Not keto (2 servings): built around large flour tortillas.",
            summary = "Golden griddled tortillas stuffed with seasoned chicken, melted cheddar, and bell peppers.",
            ingredients = listOf(
                RecipeIngredient("Chicken breast", "1/2 lb, cooked & shredded or diced", "chicken"),
                RecipeIngredient("Tortillas", "4 medium flour", "tortilla"),
                RecipeIngredient("Cheddar cheese", "1.5 cups, shredded", "cheddar cheese"),
                RecipeIngredient("Bell pepper", "1/2, finely diced", "bell pepper"),
                RecipeIngredient("Butter", "1 tbsp", "butter"),
                RecipeIngredient("Sour cream", "2 tbsp", "sour cream", optional = true)
            ),
            prepSteps = listOf(
                "Cook diced chicken briefly with taco seasoning if starting from raw.",
                "Spread cheese, chicken, and diced bell pepper over half of each tortilla and fold.",
                "Melt a little butter in a skillet over medium heat and griddle quesadillas 2–3 minutes per side until crisp and melted.",
                "Slice into wedges and serve with sour cream or salsa."
            ),
            tags = setOf("mexican", "quick", "comfort")
        ),
        Recipe(
            id = "recipe_baked_potato_chili_bowl",
            title = "Quick Skillet Chili & Baked Potatoes",
            cuisine = "American",
            cookTimeMinutes = 40,
            servings = 3,
            ketoSuitability = KetoSuitability.NOT_KETO,
            ketoNote = "Not keto (3 servings): includes russet potatoes and beans (high starch).",
            summary = "Hearty spiced beef-and-bean chili ladled over fluffy baked potatoes with cheddar.",
            ingredients = listOf(
                RecipeIngredient("Ground beef", "1 lb", "ground beef"),
                RecipeIngredient("Potatoes", "3 russet", "potato"),
                RecipeIngredient("Black beans", "1 can", "black beans"),
                RecipeIngredient("Tomato", "1 can diced tomatoes", "tomato"),
                RecipeIngredient("Onion", "1 medium, diced", "onion"),
                RecipeIngredient("Cheddar cheese", "3/4 cup, shredded", "cheddar cheese"),
                RecipeIngredient("Chili powder & cumin", "2 tbsp total", "cumin", optional = false),
                RecipeIngredient("Salt", "1 tsp", "salt", optional = false)
            ),
            prepSteps = listOf(
                "Pierce potatoes and bake at 425°F (or microwave 8–10 minutes) until fork-tender.",
                "Brown ground beef and onion in a pot; drain fat and add chili powder, cumin, and salt.",
                "Stir in diced tomatoes and beans; simmer 15 minutes until thickened.",
                "Split potatoes open, ladle chili on top, and finish with shredded cheddar."
            ),
            tags = setOf("american", "comfort")
        ),
        Recipe(
            id = "recipe_sushi_salmon_rice_bowl",
            title = "Deconstructed Sushi Bowl",
            cuisine = "Asian",
            cookTimeMinutes = 20,
            servings = 2,
            ketoSuitability = KetoSuitability.NOT_KETO,
            ketoNote = "Not keto (2 servings): built around seasoned sushi rice.",
            summary = "No-roll sushi bowl with seared salmon or shrimp, avocado, cucumber, and soy-sesame drizzle.",
            ingredients = listOf(
                RecipeIngredient("Rice", "2 cups cooked", "rice"),
                RecipeIngredient("Salmon or shrimp", "10 oz", "salmon"),
                RecipeIngredient("Avocado", "1, diced", "avocado"),
                RecipeIngredient("Cucumber", "1/2, diced", "cucumber"),
                RecipeIngredient("Soy sauce", "2 tbsp", "soy sauce"),
                RecipeIngredient("Sesame oil", "1 tsp", "sesame oil")
            ),
            prepSteps = listOf(
                "Cook or sear salmon (or shrimp) until just cooked through; flake or slice.",
                "Divide warm rice into bowls and drizzle with sesame oil.",
                "Arrange fish, diced avocado, and cucumber over the rice.",
                "Serve with soy sauce on the side."
            ),
            tags = setOf("asian", "seafood", "quick")
        )
    )

    private val byIdMap: Map<String, Recipe> = all.associateBy { it.id }

    fun findById(id: String?): Recipe? = if (id == null) null else byIdMap[id]

    val availableCuisines: List<String> = listOf("Any") + all.map { it.cuisine }.distinct().sorted()

    /**
     * Maps legacy v1 hardcoded meal titles to stable v2 recipe IDs for Room MIGRATION_1_2.
     */
    val legacyTitleToId: Map<String, String> = mapOf(
        "steak with garlic butter" to "recipe_steak_garlic_butter",
        "chicken fajita bowl (no tortilla)" to "recipe_chicken_fajita_bowl",
        "bunless bacon cheeseburgers" to "recipe_bunless_bacon_cheeseburger",
        "shrimp zoodles alfredo" to "recipe_shrimp_zoodles_alfredo",
        "taco salad (no chips)" to "recipe_taco_salad_no_chips",
        "chicken tacos" to "recipe_chicken_tacos",
        "beef burritos" to "recipe_beef_burritos",
        "spaghetti bolognese" to "recipe_spaghetti_bolognese",
        "sushi rolls" to "recipe_sushi_salmon_rice_bowl"
    )

    fun mapLegacyTitleToId(title: String): String? =
        legacyTitleToId[title.trim().lowercase()]
}
