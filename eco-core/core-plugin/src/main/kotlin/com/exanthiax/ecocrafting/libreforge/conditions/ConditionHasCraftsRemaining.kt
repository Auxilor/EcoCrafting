package com.exanthiax.ecocrafting.libreforge.conditions

import com.exanthiax.ecocrafting.limit.service.CraftLimitService
import com.exanthiax.ecocrafting.recipe.service.RecipeService
import org.bukkit.entity.Player
import wiki.ecohub.config.ArgType
import wiki.ecohub.config.Config
import wiki.ecohub.config.arguments
import wiki.ecohub.core.registry.NoCompileData
import wiki.ecohub.rules.condition.Condition
import wiki.ecohub.rules.holder.Dispatcher
import wiki.ecohub.rules.holder.ProvidedHolder
import wiki.ecohub.rules.holder.get

class ConditionHasCraftsRemaining(
    private val recipeService: RecipeService,
    private val limitService: CraftLimitService
) : Condition<NoCompileData>("has_crafts_remaining") {
    override val description = "Passes when the player can still craft the given custom recipe under its craft limits."

    override val categories = setOf("crafting")

    override val arguments = arguments {
        require(
            name = "recipe",
            message = "You must specify the recipe!",
            description = "The ID of the custom recipe to check.",
            type = ArgType.STRING,
            example = "epic_sword"
        )
        optional(
            "amount",
            description = "The minimum number of crafts that must remain.",
            type = ArgType.INT,
            default = "1",
            example = 1
        )
    }

    override fun isMet(
        dispatcher: Dispatcher<*>,
        config: Config,
        holder: ProvidedHolder,
        compileData: NoCompileData
    ): Boolean {
        val player = dispatcher.get<Player>()
        val key = player?.let { recipeService.keyOrWarn(config.getString("recipe")) }
        val meta = key?.let { recipeService.getMeta(it) }
        val required = config.getIntOrNull("amount") ?: 1

        return player != null &&
            key != null &&
            meta != null &&
            limitService.craftsAllowed(player, key, meta) >= required
    }
}
