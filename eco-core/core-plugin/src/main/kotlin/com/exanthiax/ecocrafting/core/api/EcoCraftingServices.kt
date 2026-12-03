package com.exanthiax.ecocrafting.core.api

import com.exanthiax.ecocrafting.api.EcoCraftingApi
import com.exanthiax.ecocrafting.api.category.CategoriesManager
import com.exanthiax.ecocrafting.api.limit.LimitManager
import com.exanthiax.ecocrafting.api.recipe.RecipesManager
import com.exanthiax.ecocrafting.api.unlock.UnlockManager

/** The API, as registered with the services manager. */
class EcoCraftingServices(
    private val categoriesManager: CategoriesManager,
    private val recipesManager: RecipesManager,
    private val unlockManager: UnlockManager,
    private val limitManager: LimitManager
) : EcoCraftingApi {
    override fun categories(): CategoriesManager = categoriesManager
    override fun recipes(): RecipesManager = recipesManager
    override fun unlocks(): UnlockManager = unlockManager
    override fun limits(): LimitManager = limitManager
}
