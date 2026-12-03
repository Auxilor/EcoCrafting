package com.exanthiax.ecocrafting.category.integration

import com.exanthiax.ecocrafting.category.model.CategoryStack
import com.exanthiax.ecocrafting.category.model.RecipeCategory
import com.exanthiax.ecocrafting.recipe.integration.VanillaRecipeScanner
import com.exanthiax.ecocrafting.recipe.service.RecipeResolverService
import wiki.ecohub.core.plugin.EcoPlugin
import wiki.ecohub.core.scheduler.EcoTask
import wiki.ecohub.game.item.Items

/**
 * Prepares freshly loaded categories: vanilla items straight away, then item checks and
 * the recipe cache on the next tick, once every recipe is registered.
 */
class CategoryRefresh(
    private val plugin: EcoPlugin,
    private val resolverService: RecipeResolverService,
    private val vanillaRecipeScanner: VanillaRecipeScanner
) {
    @Volatile
    private var pendingCheck: EcoTask? = null

    fun refresh(categories: List<RecipeCategory>) {
        vanillaRecipeScanner.populate(categories)
        pendingCheck?.cancel()
        pendingCheck = plugin.scheduler.global().run {
            pendingCheck = null
            validate(categories)
            resolverService.warmCache(categories.flatMap { it.allItemStacks() })
        }
    }

    private fun validate(categories: List<RecipeCategory>) {
        val ids = categories.map { it.id }.toSet()
        for (category in categories) {
            for (stack in category.items) {
                if (resolverService.resolve(stack.item.getItem()) == null && stack.isListedDirectly()) {
                    plugin.logger.warning(
                        "Invalid item '${stack.item.getItem().type.name}' in category '${category.id}': " +
                            "no supported recipe"
                    )
                }
            }
            for (subId in category.subcategories) {
                if (subId !in ids) {
                    plugin.logger.warning("Unknown sub-category '$subId' referenced by category '${category.id}'")
                }
            }
        }
    }

    private fun CategoryStack.isListedDirectly(): Boolean =
        parent.config.getSubsections("items")
            .map { it.getString("item") }
            .any { !it.startsWith("#") && Items.lookup(it).matches(item.getItem()) }
}
