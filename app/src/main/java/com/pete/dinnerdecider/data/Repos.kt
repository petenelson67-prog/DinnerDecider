package com.pete.dinnerdecider.data

import com.pete.dinnerdecider.logic.IngredientMatcher
import com.pete.dinnerdecider.logic.KetoSuitability
import com.pete.dinnerdecider.logic.Recipe

class PantryRepo(private val dao: PantryDao) {
    fun all() = dao.all()
    suspend fun allSnapshot() = dao.allSnapshot()

    suspend fun upsert(name: String, qty: Int = 1) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val existing = dao.allSnapshot()
        val norm = IngredientMatcher.normalize(trimmed)
        val duplicate = existing.firstOrNull { IngredientMatcher.normalize(it.name) == norm }
        if (duplicate != null) {
            dao.upsert(duplicate.copy(name = trimmed, qty = qty.coerceAtLeast(1)))
        } else {
            dao.upsert(PantryItem(name = trimmed, qty = qty.coerceAtLeast(1)))
        }
    }

    suspend fun upsertMany(names: List<String>) {
        names.forEach { upsert(it, 1) }
    }

    suspend fun delete(item: PantryItem) = dao.delete(item)
    suspend fun clear() = dao.clear()
}

class FavoritesRepo(private val dao: FavoritesDao) {
    fun all() = dao.all()
    suspend fun allSnapshot() = dao.allSnapshot()

    suspend fun saveRecipe(recipe: Recipe) {
        val existing = dao.findByRecipeId(recipe.id) ?: dao.findByTitle(recipe.title)
        val ketoFlag = recipe.ketoSuitability != KetoSuitability.NOT_KETO
        if (existing != null) {
            dao.upsert(
                existing.copy(
                    title = recipe.title,
                    keto = ketoFlag,
                    cuisine = recipe.cuisine,
                    recipeId = recipe.id
                )
            )
        } else {
            dao.upsert(
                FavoriteMeal(
                    title = recipe.title,
                    keto = ketoFlag,
                    cuisine = recipe.cuisine,
                    recipeId = recipe.id
                )
            )
        }
    }

    suspend fun saveRaw(title: String, keto: Boolean, cuisine: String, recipeId: String? = null) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        val existing = (if (recipeId != null) dao.findByRecipeId(recipeId) else null) ?: dao.findByTitle(trimmed)
        if (existing != null) {
            dao.upsert(existing.copy(title = trimmed, keto = keto, cuisine = cuisine, recipeId = recipeId ?: existing.recipeId))
        } else {
            dao.upsert(FavoriteMeal(title = trimmed, keto = keto, cuisine = cuisine, recipeId = recipeId))
        }
    }

    suspend fun toggleRecipe(recipe: Recipe): Boolean {
        val existing = dao.findByRecipeId(recipe.id) ?: dao.findByTitle(recipe.title)
        return if (existing != null) {
            dao.delete(existing)
            false
        } else {
            saveRecipe(recipe)
            true
        }
    }

    suspend fun delete(item: FavoriteMeal) = dao.delete(item)
    suspend fun deleteByRecipeId(recipeId: String) = dao.deleteByRecipeId(recipeId)
    suspend fun clear() = dao.clear()
}

object ReposProvider {
    fun pantry(context: android.content.Context) = PantryRepo(AppDatabase.get(context).pantry())
    fun favorites(context: android.content.Context) = FavoritesRepo(AppDatabase.get(context).favorites())
}
