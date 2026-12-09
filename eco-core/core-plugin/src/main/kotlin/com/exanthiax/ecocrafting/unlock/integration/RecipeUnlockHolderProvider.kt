package com.exanthiax.ecocrafting.unlock.integration

import com.exanthiax.ecocrafting.EcoCraftingPlugin
import com.exanthiax.ecocrafting.recipe.service.RecipeService
import com.exanthiax.ecocrafting.unlock.service.RecipeUnlockService
import org.bukkit.NamespacedKey
import org.bukkit.entity.Player
import wiki.ecohub.rules.effect.EffectList
import wiki.ecohub.rules.holder.Dispatcher
import wiki.ecohub.rules.holder.HolderProvider
import wiki.ecohub.rules.holder.ProvidedHolder
import wiki.ecohub.rules.holder.SimpleProvidedHolder
import wiki.ecohub.rules.holder.get
import java.util.concurrent.ConcurrentHashMap

class RecipeUnlockHolderProvider(
    private val plugin: EcoCraftingPlugin,
    private val recipeService: RecipeService,
    private val unlockService: RecipeUnlockService,
    private val unlockEffects: () -> EffectList
) : HolderProvider {
    private val holders = ConcurrentHashMap<NamespacedKey, RecipeUnlockHolder>()

    val isLive: Boolean
        get() = plugin.configYml.getBoolOrNull("unlock-conditions.live") != false

    fun warnIfHeavy() {
        val liveUnlockRecipes = recipeService.autoUnlockKeys().size
        if (isLive && liveUnlockRecipes > HEAVY_LIVE_RECIPES) {
            plugin.logger.warning(
                "$liveUnlockRecipes recipes use live unlock checks. " +
                    "If you see lag, set unlock-conditions.live: false in config.yml."
            )
        }
    }

    override fun provide(dispatcher: Dispatcher<*>): Collection<ProvidedHolder> {
        val player = dispatcher.get<Player>()?.takeIf { isLive }

        return if (player == null) {
            emptyList()
        } else {
            recipeService.autoUnlockKeys().mapNotNull { key -> holderFor(player, key) }
        }
    }

    private fun holderFor(player: Player, key: NamespacedKey): ProvidedHolder? {
        val meta = recipeService.getMeta(key)
            ?.takeIf { !unlockService.isManuallyLocked(player, key) && unlockService.isLocked(player, key, it) }

        val cached = holders[key]?.takeIf { it.meta === meta }
        val holder = when {
            meta == null -> null
            cached != null -> cached
            else -> RecipeUnlockHolder(key, meta, unlockEffects()).also { holders[key] = it }
        }

        return holder?.let { SimpleProvidedHolder(it) }
    }

    private companion object {
        const val HEAVY_LIVE_RECIPES = 50
    }
}
