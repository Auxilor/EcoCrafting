package com.exanthiax.ecocrafting.recipegui.service

import com.exanthiax.ecocrafting.limit.model.UNLIMITED
import com.exanthiax.ecocrafting.recipe.model.IngredientMatcher
import com.exanthiax.ecocrafting.recipe.model.RecipeDisplayType
import com.exanthiax.ecocrafting.recipe.model.RecipeIngredient
import com.exanthiax.ecocrafting.recipe.model.RecipeSource
import com.exanthiax.ecocrafting.recipe.model.ResolvedRecipe
import org.bukkit.Material
import org.bukkit.inventory.ItemStack

class WizardState(
    val typeKey: String,
    val parts: Map<Int, ItemStack>,
    val output: ItemStack,
    initialShapeless: Boolean,
    initialSymmetry: Boolean,
    initialSupportCrafter: Boolean,
    val editingId: String?,
    val editingPermission: String?
) {
    var shapeless: Boolean = initialShapeless
    var symmetry: Boolean = initialSymmetry
    var supportCrafter: Boolean = initialSupportCrafter
    var cookTime: Int? = null
    var experience: Double = 0.0
    var profession: String = ""
    var minLevel: Int = 0
    var chance: Double = 100.0
    var wanderingTrader: Boolean = false
    var villagerXp: Int = 0
    var permission: String = editingPermission ?: ""
    var category: String = ""
    var lockedByDefault: Boolean = false
    var showWhenLocked: Boolean = false
    var repairCost: Int = 1
    var brewTime: Int? = null
    var fuelCost: Int? = null
    var requiredFuel: String = ""
    var giveResultItem: Boolean = true
    var playerCraftLimit: Int = UNLIMITED
    var globalCraftLimit: Int = UNLIMITED

    /**
     * Copies the options screen values from [other], for a state rebuilt after the output changes.
     */
    fun copyOptionsFrom(other: WizardState) {
        cookTime = other.cookTime
        experience = other.experience
        profession = other.profession
        minLevel = other.minLevel
        chance = other.chance
        wanderingTrader = other.wanderingTrader
        villagerXp = other.villagerXp
        permission = other.permission
        category = other.category
        lockedByDefault = other.lockedByDefault
        showWhenLocked = other.showWhenLocked
        repairCost = other.repairCost
        brewTime = other.brewTime
        fuelCost = other.fuelCost
        requiredFuel = other.requiredFuel
    }

    fun toPendingRecipe(id: String) = PendingRecipe(
        typeKey = typeKey,
        parts = parts,
        output = output,
        shapeless = shapeless,
        symmetry = symmetry,
        supportCrafter = supportCrafter,
        cookTime = cookTime,
        experience = experience,
        profession = profession,
        minLevel = minLevel,
        chance = chance,
        wanderingTrader = wanderingTrader,
        villagerXp = villagerXp,
        id = id,
        permission = permission,
        category = category,
        lockedByDefault = lockedByDefault,
        showWhenLocked = showWhenLocked,
        repairCost = repairCost,
        brewTime = brewTime,
        fuelCost = fuelCost,
        requiredFuel = requiredFuel,
        giveResultItem = giveResultItem,
        playerCraftLimit = playerCraftLimit,
        globalCraftLimit = globalCraftLimit
    )
}

data class PendingRecipe(
    val typeKey: String,
    val parts: Map<Int, ItemStack>,
    val output: ItemStack,
    val shapeless: Boolean,
    val symmetry: Boolean,
    val supportCrafter: Boolean,
    val cookTime: Int?,
    val experience: Double,
    val profession: String,
    val minLevel: Int,
    val chance: Double,
    val wanderingTrader: Boolean,
    val villagerXp: Int,
    val id: String,
    val permission: String,
    val category: String,
    val lockedByDefault: Boolean,
    val showWhenLocked: Boolean,
    val repairCost: Int,
    val brewTime: Int?,
    val fuelCost: Int? = null,
    val requiredFuel: String = "",
    val giveResultItem: Boolean = true,
    val playerCraftLimit: Int = UNLIMITED,
    val globalCraftLimit: Int = UNLIMITED
)

internal fun PendingRecipe.toPreviewResolvedRecipe(): ResolvedRecipe {
    fun ingredient(item: ItemStack?): RecipeIngredient =
        if (item == null || item.type.isAir) RecipeIngredient.empty(ItemStack(Material.AIR))
        else RecipeIngredient(item.clone(), IngredientMatcher.SimilarItem(item.clone()))

    val ingredients: List<RecipeIngredient> = if (typeKey == "crafting_table" || typeKey == "crafter") {
        (0..8).map { ingredient(parts[it]) }
    } else {
        val ordered = parts.entries.sortedBy { it.key }.map { ingredient(it.value) }
        (ordered + List(9) { ingredient(null) }).take(9)
    }

    val displayType = when (typeKey) {
        "crafting_table"  -> RecipeDisplayType.CRAFTING
        "crafter"         -> RecipeDisplayType.CRAFTER
        "furnace"         -> RecipeDisplayType.SMELTING
        "blast_furnace"   -> RecipeDisplayType.BLAST_FURNACE
        "smoker"          -> RecipeDisplayType.SMOKER
        "campfire"        -> RecipeDisplayType.CAMPFIRE
        "smithing_table"  -> RecipeDisplayType.SMITHING
        "stonecutter"     -> RecipeDisplayType.STONECUTTER
        "brewing_stand"   -> RecipeDisplayType.BREWING
        "grindstone"      -> RecipeDisplayType.GRINDSTONE
        "anvil"           -> RecipeDisplayType.ANVIL
        "villager"        -> RecipeDisplayType.VILLAGER
        else              -> RecipeDisplayType.CRAFTING
    }

    return ResolvedRecipe(
        key = null,
        output = output.clone(),
        ingredients = ingredients,
        permission = permission.takeIf { it.isNotBlank() },
        source = RecipeSource.CUSTOM,
        shapeless = shapeless,
        displayType = displayType,
        cookTime = cookTime,
        villagerXp = villagerXp.takeIf { it > 0 }
    )
}
