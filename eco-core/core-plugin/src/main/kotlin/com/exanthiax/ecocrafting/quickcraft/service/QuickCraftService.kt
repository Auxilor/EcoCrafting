package com.exanthiax.ecocrafting.quickcraft.service

import com.exanthiax.ecocrafting.crafting.service.CraftingChecks
import com.exanthiax.ecocrafting.crafting.service.fireCraftEffects
import com.exanthiax.ecocrafting.limit.service.CraftLimitService
import com.exanthiax.ecocrafting.recipe.model.EcoCraftingMeta
import com.exanthiax.ecocrafting.recipe.model.RecipeIngredient
import com.exanthiax.ecocrafting.recipe.model.RecipeSource
import com.exanthiax.ecocrafting.recipe.model.ResolvedRecipe
import com.exanthiax.ecocrafting.recipe.service.RecipeResolverService
import com.exanthiax.ecocrafting.recipe.service.RecipeService
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import wiki.ecohub.game.entity.player.giveOrDrop
import wiki.ecohub.modules.recipe.workstation.WorkstationRecipe
import wiki.ecohub.modules.recipe.workstation.WorkstationRecipes

class QuickCraftService(
    private val checks: CraftingChecks,
    private val recipeService: RecipeService,
    private val resolverService: RecipeResolverService,
    private val limitService: CraftLimitService,
    private val player: Player,
    private val recipe: ResolvedRecipe
) {
    fun getMaterialCounts(): List<MaterialCount> {
        return recipe.ingredients
            .filter { !it.empty && !it.displayItem.type.isAir }
            .groupBy { it.displayItem.displayKey() }
            .map { (_, ingredients) ->
                val sample = ingredients.first().displayItem.clone().apply { amount = 1 }
                val needed = ingredients.sumOf { it.displayItem.amount.coerceAtLeast(1) }
                val has = countMatching(ingredients.first())
                MaterialCount(sample, has, needed)
            }
    }

    fun getMissingMaterials(): List<Pair<ItemStack, Int>> {
        return getMaterialCounts()
            .filter { it.has < it.needs }
            .map { it.item.clone().apply { amount = 1 } to it.needs - it.has }
    }

    /**
     * meta-gated recipes reuse the real crafting path's lock/condition/price check
     * (and its player-facing messages) so quick-craft can't bypass them.
     */
    fun craft(): CraftAttempt {
        val meta = if (recipe.source == RecipeSource.CUSTOM && recipe.key != null) {
            recipeService.getMeta(recipe.key)
        } else {
            null
        }
        val workstationRecipe = recipe.key?.takeIf { meta != null }?.let(WorkstationRecipes::getByKey)
        val failure = when {
            !resolverService.canCraft(player, recipe) -> {
                CraftFailure.NoPermission
            }

            meta != null && workstationRecipe != null && !checks.allows(player, workstationRecipe, meta) -> {
                if (meta.price.canAfford(player)) CraftFailure.None else CraftFailure.CannotAfford
            }

            else -> {
                null
            }
        }

        return if (failure != null) CraftAttempt(false, failure) else craftFromInventory(meta, workstationRecipe)
    }

    private fun craftFromInventory(meta: EcoCraftingMeta?, workstationRecipe: WorkstationRecipe?): CraftAttempt {
        val plan = buildConsumptionPlan()
        val output = recipe.output.clone()
        val giveResultItem = meta?.giveResultItem != false
        val failure = when {
            plan == null -> CraftFailure.MissingMaterials
            giveResultItem && !canFitAfterPlan(plan, output) -> CraftFailure.NoSpace
            else -> null
        }

        if (plan != null && failure == null) {
            consumePlan(plan)
            meta?.run { price.pay(player, 1.0) }

            if (giveResultItem) {
                player.giveOrDrop(output)
            }

            if (meta != null && workstationRecipe != null) {
                limitService.record(player, workstationRecipe.key, meta, 1)
                meta.fireCraftEffects(player, workstationRecipe, output, 1)
            }
        }

        return CraftAttempt(failure == null, failure ?: CraftFailure.None)
    }

    private fun consumePlan(plan: Map<Int, Int>) {
        for ((slot, amount) in plan) {
            val current = player.inventory.getItem(slot)

            if (current != null) {
                val remaining = current.amount - amount

                if (remaining <= 0) {
                    player.inventory.setItem(slot, null)
                } else {
                    current.amount = remaining
                    player.inventory.setItem(slot, current)
                }
            }
        }
    }

    private fun countMatching(ingredient: RecipeIngredient): Int {
        return player.inventory.storageContents
            .filterNotNull()
            .filter { ingredient.matches(it) }
            .sumOf { it.amount }
    }

    private fun buildConsumptionPlan(): Map<Int, Int>? {
        val remaining = recipe.ingredients
            .filter { !it.empty && !it.displayItem.type.isAir }
            .flatMap { ingredient ->
                List(ingredient.displayItem.amount.coerceAtLeast(1)) { ingredient }
            }
            .toMutableList()

        val consumption = mutableMapOf<Int, Int>()
        val contents = player.inventory.storageContents

        for (slot in contents.indices) {
            val stack = contents[slot]
            var available = stack?.amount ?: 0
            val iterator = remaining.listIterator()

            while (stack != null && iterator.hasNext() && available > 0) {
                val ingredient = iterator.next()

                if (ingredient.matches(stack)) {
                    consumption[slot] = (consumption[slot] ?: 0) + 1
                    available--
                    iterator.remove()
                }
            }
        }

        return if (remaining.isEmpty()) consumption else null
    }

    private fun canFitAfterPlan(plan: Map<Int, Int>, output: ItemStack): Boolean {
        val clone = player.inventory.storageContents.map { it?.clone() }.toTypedArray()

        for ((slot, amount) in plan) {
            val stack = clone.getOrNull(slot)

            if (stack != null) {
                val remaining = stack.amount - amount
                clone[slot] = if (remaining <= 0) null else stack.apply { this.amount = remaining }
            }
        }

        val fake = output.clone()
        var remaining = fake.amount
        var slot = 0

        while (remaining > 0 && slot < clone.size) {
            val stack = clone[slot++]

            if (stack == null || stack.type.isAir) {
                remaining = 0
            } else if (stack.isSimilar(fake) && stack.amount < stack.maxStackSize) {
                val add = minOf(a = stack.maxStackSize - stack.amount, b = remaining)
                stack.amount += add
                remaining -= add
            }
        }

        return remaining <= 0
    }

    private fun ItemStack.displayKey(): String {
        return if (hasItemMeta()) {
            "${type.name}:${itemMeta.persistentDataContainer.hashCode()}:${itemMeta.displayName}"
        } else {
            type.name
        }
    }
}

data class MaterialCount(
    val item: ItemStack,
    val has: Int,
    val needs: Int
)

data class CraftAttempt(
    val success: Boolean,
    val failure: CraftFailure = CraftFailure.None
)

sealed interface CraftFailure {
    data object None : CraftFailure
    data object NoPermission : CraftFailure
    data object MissingMaterials : CraftFailure
    data object NoSpace : CraftFailure
    data object CannotAfford : CraftFailure
    data class Custom(val text: String) : CraftFailure
}
