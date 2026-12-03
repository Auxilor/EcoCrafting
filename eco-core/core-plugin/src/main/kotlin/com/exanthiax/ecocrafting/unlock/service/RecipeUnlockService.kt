package com.exanthiax.ecocrafting.unlock.service

import com.exanthiax.ecocrafting.api.event.PlayerRecipeLockEvent
import com.exanthiax.ecocrafting.api.event.PlayerRecipeUnlockEvent
import com.exanthiax.ecocrafting.api.unlock.UnlocksManager
import com.exanthiax.ecocrafting.core.event.EventDispatcher
import com.exanthiax.ecocrafting.libreforge.triggers.TriggerRecipeUnlocked
import com.exanthiax.ecocrafting.recipe.model.EcoCraftingMeta
import com.exanthiax.ecocrafting.recipe.service.RecipeService
import org.bukkit.NamespacedKey
import org.bukkit.OfflinePlayer
import org.bukkit.entity.Player
import wiki.ecohub.game.entity.toDispatcher
import wiki.ecohub.rules.holder.EmptyProvidedHolder
import wiki.ecohub.rules.trigger.TriggerData

class RecipeUnlockService(
    private val store: RecipeUnlockStore,
    private val recipeService: RecipeService,
    private val events: EventDispatcher
) : UnlocksManager {
    fun isManuallyLocked(player: OfflinePlayer, key: NamespacedKey): Boolean =
        store.isManuallyLocked(player, key, recipeService.getMeta(key)?.groupKey)

    fun isUnlocked(player: OfflinePlayer, key: NamespacedKey, meta: EcoCraftingMeta): Boolean =
        store.isUnlocked(player, key, meta)

    fun isLocked(player: OfflinePlayer, key: NamespacedKey, meta: EcoCraftingMeta): Boolean =
        !isUnlocked(player, key, meta)

    override fun unlock(player: Player, recipeKey: NamespacedKey): Boolean {
        val outputKeys = recipeService.groupOutputs(recipeKey)
        if (outputKeys == null && recipeService.getMeta(recipeKey) == null ||
            !events.dispatch(PlayerRecipeUnlockEvent(player, recipeKey))
        ) {
            return false
        }
        if (outputKeys != null) store.unlockGroup(player, recipeKey, outputKeys) else store.unlock(player, recipeKey)
        return true
    }

    override fun lock(player: Player, recipeKey: NamespacedKey): Boolean {
        val outputKeys = recipeService.groupOutputs(recipeKey)
        if (outputKeys == null && recipeService.getMeta(recipeKey) == null ||
            !events.dispatch(PlayerRecipeLockEvent(player, recipeKey))
        ) {
            return false
        }
        if (outputKeys != null) store.lockGroup(player, recipeKey, outputKeys) else store.lock(player, recipeKey)
        return true
    }

    fun checkAutoUnlock(player: Player, key: NamespacedKey, meta: EcoCraftingMeta): Boolean {
        if (!meta.lockedByDefault || meta.unlockConditions.isEmpty()) return false
        if (isManuallyLocked(player, key) || !isLocked(player, key, meta)) return false
        if (!meta.unlockConditions.areMet(player.toDispatcher(), EmptyProvidedHolder)) return false
        if (!events.dispatch(PlayerRecipeUnlockEvent(player, key))) return false
        store.unlock(player, key)
        TriggerRecipeUnlocked.dispatch(player.toDispatcher(), TriggerData(player = player, text = key.toString()))
        return true
    }

    fun checkAutoUnlocks(player: Player) {
        for (key in recipeService.autoUnlockKeys()) {
            checkAutoUnlock(player, key, recipeService.getMeta(key) ?: continue)
        }
    }

    // Public-API variants: unlike the internal overloads above, these look up recipe
    // metadata themselves so external consumers don't need an EcoCraftingMeta reference.
    override fun isUnlocked(player: OfflinePlayer, recipeKey: NamespacedKey): Boolean {
        recipeService.groupOutputs(recipeKey)?.let { outputKeys ->
            return outputKeys.all { isUnlocked(player, it) }
        }
        val meta = recipeService.getMeta(recipeKey) ?: return true
        return isUnlocked(player, recipeKey, meta)
    }

    override fun isLocked(player: OfflinePlayer, recipeKey: NamespacedKey): Boolean =
        !isUnlocked(player, recipeKey)
}
