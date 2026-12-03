package com.exanthiax.ecocrafting.unlock.service

import com.exanthiax.ecocrafting.core.persistence.PlayerDataKeys
import com.exanthiax.ecocrafting.recipe.model.EcoCraftingMeta
import org.bukkit.NamespacedKey
import org.bukkit.OfflinePlayer
import org.bukkit.entity.Player
import wiki.ecohub.game.entity.player.profile

/** The recipes each player has unlocked or had locked, as saved on their profile. */
class RecipeUnlockStore(private val dataKeys: PlayerDataKeys) {
    // Full "namespace:key" string, so two plugins registering the same local id under
    // different namespaces don't collide; `key.key in set` also matches bare-local-id
    // data from older writes.
    private fun matches(stored: List<String>, key: NamespacedKey): Boolean =
        key.toString() in stored || key.key in stored

    private fun storedForms(keys: List<NamespacedKey>): List<String> =
        keys.flatMap { listOf(it.key, it.toString()) }

    fun isManuallyLocked(player: OfflinePlayer, key: NamespacedKey, groupKey: NamespacedKey?): Boolean {
        val locked = player.profile.read(dataKeys.lockedRecipeOverrides)
        if (matches(locked, key)) return true
        return groupKey != null &&
            matches(locked, groupKey) &&
            !matches(player.profile.read(dataKeys.unlockedRecipes), key)
    }

    // Per-output entries win over the stonecutter group's entry, so legacy `<id>_N` data keeps working.
    fun isUnlocked(player: OfflinePlayer, key: NamespacedKey, meta: EcoCraftingMeta): Boolean {
        val locked = player.profile.read(dataKeys.lockedRecipeOverrides)
        val unlocked = player.profile.read(dataKeys.unlockedRecipes)
        val groupKey = meta.groupKey
        return when {
            matches(locked, key) -> false
            matches(unlocked, key) -> true
            groupKey != null && matches(locked, groupKey) -> false
            groupKey != null && matches(unlocked, groupKey) -> true
            else -> !meta.lockedByDefault
        }
    }

    fun unlock(player: Player, key: NamespacedKey) {
        val profile = player.profile
        val locked = profile.read(dataKeys.lockedRecipeOverrides)
        if (matches(locked, key)) profile.write(dataKeys.lockedRecipeOverrides, locked - key.key - key.toString())
        val unlocked = profile.read(dataKeys.unlockedRecipes)
        if (!matches(unlocked, key)) profile.write(dataKeys.unlockedRecipes, unlocked + key.toString())
    }

    fun lock(player: Player, key: NamespacedKey) {
        val unlocked = player.profile.read(dataKeys.unlockedRecipes)
        if (matches(unlocked, key)) player.profile.write(dataKeys.unlockedRecipes, unlocked - key.key - key.toString())
        val locked = player.profile.read(dataKeys.lockedRecipeOverrides)
        if (!matches(locked, key)) player.profile.write(dataKeys.lockedRecipeOverrides, locked + key.toString())
    }

    fun unlockGroup(player: Player, groupKey: NamespacedKey, outputKeys: List<NamespacedKey>) {
        val profile = player.profile
        profile.write(
            dataKeys.lockedRecipeOverrides,
            profile.read(dataKeys.lockedRecipeOverrides) - storedForms(outputKeys + groupKey).toSet()
        )
        val unlocked = profile.read(dataKeys.unlockedRecipes)
        if (!matches(unlocked, groupKey)) profile.write(dataKeys.unlockedRecipes, unlocked + groupKey.toString())
    }

    fun lockGroup(player: Player, groupKey: NamespacedKey, outputKeys: List<NamespacedKey>) {
        val profile = player.profile
        profile.write(
            dataKeys.unlockedRecipes,
            profile.read(dataKeys.unlockedRecipes) - storedForms(outputKeys + groupKey).toSet()
        )
        val locked = profile.read(dataKeys.lockedRecipeOverrides)
        if (!matches(locked, groupKey)) profile.write(dataKeys.lockedRecipeOverrides, locked + groupKey.toString())
    }
}
