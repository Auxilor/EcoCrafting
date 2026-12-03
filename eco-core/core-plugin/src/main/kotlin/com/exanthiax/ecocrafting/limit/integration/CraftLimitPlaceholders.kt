package com.exanthiax.ecocrafting.limit.integration

import com.exanthiax.ecocrafting.core.placeholders.PlaceholderSource
import com.exanthiax.ecocrafting.limit.model.remainingUnder
import com.exanthiax.ecocrafting.limit.service.CraftLimitService
import com.exanthiax.ecocrafting.recipe.model.EcoCraftingMeta
import com.exanthiax.ecocrafting.recipe.service.RecipeService
import org.bukkit.NamespacedKey
import org.bukkit.entity.Player
import wiki.ecohub.core.plugin.EcoPlugin
import wiki.ecohub.ui.placeholder.Placeholder
import wiki.ecohub.ui.placeholder.type.PlayerDynamicPlaceholder
import java.util.regex.Pattern

enum class LimitStat(val suffix: String) {
    GLOBAL_USED("global_used"),
    GLOBAL_REMAINING("global_remaining"),
    GLOBAL_MAX("global_max"),
    USED("used"),
    REMAINING("remaining"),
    MAX("max")
}

fun parseLimitPlaceholder(args: String, recipeExists: (String) -> Boolean = { true }): Pair<String, LimitStat>? {
    if (!args.startsWith("limit_")) return null
    val body = args.removePrefix("limit_")
    val candidates = LimitStat.entries
        .filter { body.endsWith("_${it.suffix}") && body.length > it.suffix.length + 1 }
        .map { body.removeSuffix("_${it.suffix}") to it }
    return candidates.firstOrNull { recipeExists(it.first) } ?: candidates.firstOrNull()
}

/** `%ecocrafting_limit_<recipe>_<stat>%` for every recipe with craft limits. */
class CraftLimitPlaceholders(
    private val recipeService: RecipeService,
    private val limitService: CraftLimitService
) : PlaceholderSource {
    override fun externalPlaceholders(plugin: EcoPlugin): List<Placeholder> = listOf(
        PlayerDynamicPlaceholder(plugin, LIMIT_PATTERN) { args, player -> resolve(plugin, args, player) }
    )

    private fun resolve(plugin: EcoPlugin, args: String, player: Player): String? {
        val (recipeId, stat) = parseLimitPlaceholder(args) { candidate ->
            recipeService.keyOrWarn(candidate)?.let { recipeService.getMeta(it) } != null
        } ?: return null
        val key = recipeService.keyOrWarn(recipeId)
        val meta = key?.let { recipeService.getMeta(it) }
        return if (key == null || meta == null) {
            ""
        } else {
            value(stat, player, key, meta, plugin.langYml.getFormattedString("messages.limit-unlimited"))
        }
    }

    private fun value(stat: LimitStat, player: Player, key: NamespacedKey, meta: EcoCraftingMeta, unlimited: String) =
        when (stat) {
            LimitStat.USED -> limitService.getPlayerCrafts(player, key).toString()
            LimitStat.GLOBAL_USED -> limitService.getGlobalCrafts(key).toString()
            LimitStat.MAX -> shown(meta.playerCraftLimit, unlimited) { it }
            LimitStat.GLOBAL_MAX -> shown(meta.globalCraftLimit, unlimited) { it }
            LimitStat.REMAINING -> shown(meta.playerCraftLimit, unlimited) {
                remainingUnder(limit = it, used = limitService.getPlayerCrafts(player, key))
            }
            LimitStat.GLOBAL_REMAINING -> shown(meta.globalCraftLimit, unlimited) {
                remainingUnder(limit = it, used = limitService.getGlobalCrafts(key))
            }
        }

    private fun shown(limit: Int, unlimited: String, value: (Int) -> Int): String =
        if (limit >= 0) value(limit).toString() else unlimited

    private companion object {
        val LIMIT_PATTERN: Pattern = Pattern.compile("limit_.+")
    }
}
