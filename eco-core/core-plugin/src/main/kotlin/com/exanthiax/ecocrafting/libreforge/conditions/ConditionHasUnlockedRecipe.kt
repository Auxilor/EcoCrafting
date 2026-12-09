package com.exanthiax.ecocrafting.libreforge.conditions

import com.exanthiax.ecocrafting.recipe.service.RecipeService
import com.exanthiax.ecocrafting.unlock.service.RecipeUnlockService
import org.bukkit.entity.Player
import wiki.ecohub.config.ArgType
import wiki.ecohub.config.Config
import wiki.ecohub.config.arguments
import wiki.ecohub.core.registry.NoCompileData
import wiki.ecohub.modules.recipe.workstation.WorkstationRecipes
import wiki.ecohub.rules.condition.Condition
import wiki.ecohub.rules.holder.Dispatcher
import wiki.ecohub.rules.holder.ProvidedHolder
import wiki.ecohub.rules.holder.get

class ConditionHasUnlockedRecipe(
    private val recipeService: RecipeService,
    private val unlockService: RecipeUnlockService
) : Condition<NoCompileData>("has_unlocked_recipe") {
    override val description = "Passes when the player has unlocked the given custom recipe."

    override val categories = setOf("crafting")

    override val arguments = arguments {
        require(
            name = "recipe",
            message = "You must specify the recipe!",
            description = "The ID of the custom recipe to check.",
            type = ArgType.STRING,
            example = "epic_sword"
        )
    }

    override fun isMet(
        dispatcher: Dispatcher<*>,
        config: Config,
        holder: ProvidedHolder,
        compileData: NoCompileData
    ): Boolean {
        val player = dispatcher.get<Player>() ?: return false
        val key = recipeService.keyOrWarn(config.getString("recipe"))
        val meta = key?.takeIf { WorkstationRecipes.getByKey(it) != null }?.let { recipeService.getMeta(it) }

        return when {
            key == null -> false
            recipeService.groupOutputs(key) != null -> unlockService.isUnlocked(player, key)
            else -> meta != null && unlockService.isUnlocked(player, key, meta)
        }
    }
}
