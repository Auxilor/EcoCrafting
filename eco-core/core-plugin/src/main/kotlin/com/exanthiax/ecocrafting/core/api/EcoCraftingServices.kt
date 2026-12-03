package com.exanthiax.ecocrafting.core.api

import com.exanthiax.ecocrafting.api.EcoCraftingApi
import com.exanthiax.ecocrafting.api.category.CategoriesManager
import com.exanthiax.ecocrafting.api.limit.CraftLimitsManager
import com.exanthiax.ecocrafting.api.recipe.RecipesManager
import com.exanthiax.ecocrafting.api.unlock.UnlocksManager

/** The API, as registered with the services manager. */
class EcoCraftingServices(
    override val categories: CategoriesManager,
    override val recipes: RecipesManager,
    override val unlocks: UnlocksManager,
    override val limits: CraftLimitsManager
) : EcoCraftingApi
