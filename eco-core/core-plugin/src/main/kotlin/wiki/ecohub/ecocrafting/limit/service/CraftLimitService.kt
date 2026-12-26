package wiki.ecohub.ecocrafting.limit.service

import wiki.ecohub.ecocrafting.api.limit.CraftLimitsManager
import wiki.ecohub.ecocrafting.limit.model.remainingUnder
import wiki.ecohub.ecocrafting.recipe.model.EcoCraftingMeta
import wiki.ecohub.ecocrafting.recipe.service.RecipeService
import org.bukkit.NamespacedKey
import org.bukkit.OfflinePlayer
import org.bukkit.entity.Player

const val LIMIT_BYPASS_PERMISSION = "ecocrafting.limit.bypass"

class CraftLimitService(
    private val store: CraftCountStore,
    private val recipeService: RecipeService
) : CraftLimitsManager {
    private fun remaining(player: OfflinePlayer, key: NamespacedKey, meta: EcoCraftingMeta): Int =
        if (!meta.hasCraftLimit) {
            Int.MAX_VALUE
        } else {
            minOf(
                a = remainingUnder(limit = meta.playerCraftLimit, used = getPlayerCrafts(player, key)),
                b = remainingUnder(limit = meta.globalCraftLimit, used = getGlobalCrafts(key))
            )
        }

    fun craftsAllowed(player: Player, key: NamespacedKey, meta: EcoCraftingMeta): Int =
        if (!meta.hasCraftLimit || player.hasPermission(LIMIT_BYPASS_PERMISSION)) {
            Int.MAX_VALUE
        } else {
            remaining(player, key, meta)
        }

    fun limitReachedMessage(player: Player, key: NamespacedKey, meta: EcoCraftingMeta, crafts: Int = 1): String? {
        if (!meta.hasCraftLimit || player.hasPermission(LIMIT_BYPASS_PERMISSION)) return null
        return when {
            remainingUnder(limit = meta.playerCraftLimit, used = getPlayerCrafts(player, key)) < crafts ->
                "messages.failed-reason.player-limit-reached"
            remainingUnder(limit = meta.globalCraftLimit, used = getGlobalCrafts(key)) < crafts ->
                "messages.failed-reason.global-limit-reached"
            else -> null
        }
    }

    fun record(player: Player, key: NamespacedKey, meta: EcoCraftingMeta, crafts: Int) {
        if (crafts <= 0 || !meta.hasCraftLimit || player.hasPermission(LIMIT_BYPASS_PERMISSION)) return
        store.record(player, key, meta, crafts)
    }

    override fun getPlayerCrafts(player: OfflinePlayer, recipeKey: NamespacedKey): Int =
        store.playerCrafts(player, recipeKey)

    override fun getGlobalCrafts(recipeKey: NamespacedKey): Int = store.globalCrafts(recipeKey)

    override fun getRemaining(player: OfflinePlayer, recipeKey: NamespacedKey): Int? {
        val meta = recipeService.getMeta(recipeKey) ?: return null
        return remaining(player, recipeKey, meta).takeIf { it != Int.MAX_VALUE }
    }

    override fun resetPlayer(player: OfflinePlayer, recipeKey: NamespacedKey?) {
        store.resetPlayer(player, recipeKey)
    }

    override fun resetGlobal(recipeKey: NamespacedKey?) {
        store.resetGlobal(recipeKey)
    }

    override fun resetAllPlayers(recipeKey: NamespacedKey?) {
        store.resetAllPlayers(recipeKey)
    }
}
