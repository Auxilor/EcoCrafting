package wiki.ecohub.ecocrafting.limit.service

import wiki.ecohub.ecocrafting.core.persistence.PlayerDataKeys
import wiki.ecohub.ecocrafting.limit.model.ALL_RECIPES
import wiki.ecohub.ecocrafting.limit.model.currentPlayerCrafts
import wiki.ecohub.ecocrafting.limit.model.nextResetStamp
import wiki.ecohub.ecocrafting.limit.model.parsePlayerCraftCounts
import wiki.ecohub.ecocrafting.limit.model.parseRecipeValues
import wiki.ecohub.ecocrafting.limit.model.recordPlayerCrafts
import wiki.ecohub.ecocrafting.limit.model.serialiseRecipeValues
import wiki.ecohub.ecocrafting.recipe.model.EcoCraftingMeta
import org.bukkit.Bukkit
import org.bukkit.NamespacedKey
import org.bukkit.OfflinePlayer
import wiki.ecohub.core.platform.profile
import wiki.ecohub.game.entity.player.profile

/** Craft counts against limits, saved on player profiles and the server profile. */
class CraftCountStore(private val dataKeys: PlayerDataKeys) {
    private val writeLock = Any()

    private fun resets(): Map<String, Long> =
        parseRecipeValues(Bukkit.getServer().profile.read(dataKeys.craftLimitResets))

    private fun globalCounts(): Map<String, Long> =
        parseRecipeValues(Bukkit.getServer().profile.read(dataKeys.craftLimitGlobalCounts))

    private fun playerCounts(player: OfflinePlayer) =
        parsePlayerCraftCounts(player.profile.read(dataKeys.craftLimitCounts))

    fun playerCrafts(player: OfflinePlayer, key: NamespacedKey): Int =
        currentPlayerCrafts(playerCounts(player), key.toString(), resets())

    fun globalCrafts(key: NamespacedKey): Int = globalCounts()[key.toString()]?.toInt() ?: 0

    fun record(player: OfflinePlayer, key: NamespacedKey, meta: EcoCraftingMeta, crafts: Int) {
        synchronized(writeLock) {
            if (meta.playerCraftLimit >= 0) {
                player.profile.write(
                    dataKeys.craftLimitCounts,
                    recordPlayerCrafts(
                        playerCounts(player),
                        key.toString(),
                        crafts,
                        System.currentTimeMillis(),
                        resets()
                    ).map { it.serialise() }
                )
            }
            if (meta.globalCraftLimit >= 0) {
                val counts = globalCounts()
                Bukkit.getServer().profile.write(
                    dataKeys.craftLimitGlobalCounts,
                    (counts + (key.toString() to (counts[key.toString()] ?: 0L) + crafts)).serialiseRecipeValues()
                )
            }
        }
    }

    fun resetPlayer(player: OfflinePlayer, key: NamespacedKey?) {
        synchronized(writeLock) {
            player.profile.write(
                dataKeys.craftLimitCounts,
                if (key == null) {
                    emptyList()
                } else {
                    playerCounts(player).filter { it.recipe != key.toString() }.map { it.serialise() }
                }
            )
        }
    }

    fun resetGlobal(key: NamespacedKey?) {
        synchronized(writeLock) {
            Bukkit.getServer().profile.write(
                dataKeys.craftLimitGlobalCounts,
                if (key == null) emptyList() else (globalCounts() - key.toString()).serialiseRecipeValues()
            )
        }
    }

    fun resetAllPlayers(key: NamespacedKey?) {
        synchronized(writeLock) {
            val resets = resets()
            val target = key?.toString() ?: ALL_RECIPES
            Bukkit.getServer().profile.write(
                dataKeys.craftLimitResets,
                (resets + (target to nextResetStamp(System.currentTimeMillis(), resets, target)))
                    .serialiseRecipeValues()
            )
        }
    }
}
