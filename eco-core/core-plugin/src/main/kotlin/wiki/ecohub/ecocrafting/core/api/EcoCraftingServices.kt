package wiki.ecohub.ecocrafting.core.api

import wiki.ecohub.ecocrafting.api.EcoCraftingApi
import wiki.ecohub.ecocrafting.api.category.CategoriesManager
import wiki.ecohub.ecocrafting.api.limit.CraftLimitsManager
import wiki.ecohub.ecocrafting.api.recipe.RecipesManager
import wiki.ecohub.ecocrafting.api.unlock.UnlocksManager

/** The API, as registered with the services manager. */
class EcoCraftingServices(
    override val categories: CategoriesManager,
    override val recipes: RecipesManager,
    override val unlocks: UnlocksManager,
    override val limits: CraftLimitsManager
) : EcoCraftingApi
