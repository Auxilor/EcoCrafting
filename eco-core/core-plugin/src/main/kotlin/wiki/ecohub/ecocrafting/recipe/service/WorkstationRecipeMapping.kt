package wiki.ecohub.ecocrafting.recipe.service

import wiki.ecohub.ecocrafting.recipe.model.EcoCraftingMeta
import wiki.ecohub.ecocrafting.recipe.model.IngredientMatcher
import wiki.ecohub.ecocrafting.api.recipe.RecipeDisplayType
import wiki.ecohub.ecocrafting.recipe.model.RecipeIngredient
import wiki.ecohub.ecocrafting.recipe.model.RecipeSource
import wiki.ecohub.ecocrafting.recipe.model.ResolvedRecipe
import wiki.ecohub.ecocrafting.recipe.model.asDisplayAlternatives
import org.bukkit.inventory.ItemStack
import wiki.ecohub.game.item.lookup.TestableItem
import wiki.ecohub.modules.recipe.workstation.AnvilRecipe
import wiki.ecohub.modules.recipe.workstation.BrewingRecipe
import wiki.ecohub.modules.recipe.workstation.CrafterRecipe
import wiki.ecohub.modules.recipe.workstation.GrindstoneRecipe
import wiki.ecohub.modules.recipe.workstation.SmeltingRecipe
import wiki.ecohub.modules.recipe.workstation.SmithingRecipe
import wiki.ecohub.modules.recipe.workstation.StonecuttingRecipe
import wiki.ecohub.modules.recipe.workstation.VillagerRecipe
import wiki.ecohub.modules.recipe.workstation.WorkstationRecipe

private fun ecoPart(testable: TestableItem, display: ItemStack): RecipeIngredient = RecipeIngredient(
    displayItem = display.clone(),
    matcher = IngredientMatcher.EcoPart(testable),
    displayAlternatives = testable.allDisplayItems().asDisplayAlternatives()
)

private fun ecoPartOrAir(testable: TestableItem, display: ItemStack?, air: ItemStack): RecipeIngredient =
    ecoPart(testable, display ?: air)

private fun ecoPartOrItem(testable: TestableItem, display: ItemStack?): RecipeIngredient =
    ecoPart(testable, display ?: testable.getItem())

private fun WorkstationRecipe.ingredientsOf(air: ItemStack): List<RecipeIngredient> = when (this) {
    is CrafterRecipe -> parts.mapIndexed { index, testable ->
        testable?.let { ecoPartOrAir(it, partDisplays.getOrNull(index), air) } ?: RecipeIngredient.empty(air)
    }

    is SmeltingRecipe -> listOf(ecoPartOrAir(input, inputDisplay, air))
    is StonecuttingRecipe -> listOf(ecoPartOrAir(input, inputDisplay, air))

    is SmithingRecipe -> listOf(
        ecoPartOrAir(template, templateDisplay, air),
        ecoPartOrAir(base, baseDisplay, air),
        ecoPartOrAir(addition, additionDisplay, air)
    )

    else -> repairIngredientsOf(air)
}

private fun WorkstationRecipe.repairIngredientsOf(air: ItemStack): List<RecipeIngredient> = when (this) {
    is BrewingRecipe -> listOf(ecoPartOrItem(base, null), ecoPartOrItem(ingredient, null))

    is GrindstoneRecipe -> listOfNotNull(
        ecoPartOrItem(item1, item1Display),
        item2?.let { ecoPartOrItem(it, item2Display) }
    )

    is AnvilRecipe -> listOfNotNull(
        ecoPartOrItem(base, baseDisplay),
        material?.let { ecoPartOrItem(it, materialDisplay) }
    )

    is VillagerRecipe -> listOfNotNull(
        ecoPartOrAir(input1, input1Display, air),
        input2?.let { ecoPartOrAir(it, input2Display, air) }
    )

    else -> emptyList()
}

/**
 * Maps every EcoCrafting-registered WorkstationRecipe subtype into the normalized
 * 3x3-grid ResolvedRecipe shape the GUIs render.
 */
internal fun WorkstationRecipe.toResolvedRecipe(air: ItemStack, meta: EcoCraftingMeta?): ResolvedRecipe =
    ResolvedRecipe(
        key = key,
        output = (output ?: air).clone(),
        ingredients = ingredientsOf(air).normalizeToNine(air),
        permission = permission,
        source = RecipeSource.CUSTOM,
        shapeless = (this as? CrafterRecipe)?.isShapeless == true,
        supportsCrafter = meta?.supportCrafter == true,
        displayType = meta?.displayType ?: RecipeDisplayType.CRAFTING,
        cookTime = (this as? SmeltingRecipe)?.run { cookTime.takeIf { it > 0 } },
        brewTime = (this as? BrewingRecipe)?.run { brewTime.takeIf { it > 0 } },
        villagerXp = (this as? VillagerRecipe)?.run { villagerXp.takeIf { it > 0 } }
    )
