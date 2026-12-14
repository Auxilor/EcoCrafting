package com.exanthiax.ecocrafting.recipegui.integration

import com.exanthiax.ecocrafting.EcoCraftingPlugin
import com.exanthiax.ecocrafting.limit.model.UNLIMITED
import com.exanthiax.ecocrafting.limit.model.normaliseLimit
import com.exanthiax.ecocrafting.recipegui.service.PendingRecipe
import com.exanthiax.ecocrafting.recipegui.service.WizardDraft
import com.exanthiax.ecocrafting.recipegui.service.WizardState
import org.bukkit.Material
import org.bukkit.configuration.ConfigurationSection
import org.bukkit.configuration.file.YamlConfiguration
import org.bukkit.inventory.ItemStack
import wiki.ecohub.game.item.Items
import wiki.ecohub.game.item.isEmptyStack
import java.io.File

// Uses eco's own lookup serialization so items (not just their base Material) round-trip
// through RecipeLoader.parseIngredient/parseOutputItem. A registered custom item is written
// as its key alone: toLookupString would also append every arg parser's output
// (`texture:...`, `name:"..."`), and those become exact-match predicates at load time that
// the item stops satisfying as soon as its texture or display name is edited.
// SNBT from eco has to be quoted, or YAML reads it as a flow mapping.
internal fun craftLimitLines(playerCraftLimit: Int, globalCraftLimit: Int, indent: String): List<String> {
    if (playerCraftLimit < 0 && globalCraftLimit < 0) return emptyList()
    return listOfNotNull(
        "${indent}craft-limits:",
        playerCraftLimit.takeIf { it >= 0 }?.let { "$indent  player: $it" },
        globalCraftLimit.takeIf { it >= 0 }?.let { "$indent  global: $it" }
    )
}

internal fun readCraftLimits(section: ConfigurationSection?): Pair<Int, Int> =
    normaliseLimit(section?.takeIf { it.contains("craft-limits.player") }?.getInt("craft-limits.player")) to
        normaliseLimit(section?.takeIf { it.contains("craft-limits.global") }?.getInt("craft-limits.global"))

internal fun parseLimitInput(input: String): Int? {
    val trimmed = input.trim()
    if (trimmed.equals("none", ignoreCase = true) || trimmed.equals("unlimited", ignoreCase = true)) return UNLIMITED
    return trimmed.toIntOrNull()?.takeIf { it >= UNLIMITED }
}

internal fun itemLookupString(item: ItemStack?): String {
    if (item == null || item.isEmptyStack) return "air"
    return Items.toExactLookupString(item)
}

internal fun itemYamlValue(item: ItemStack?): String {
    val lookup = itemLookupString(item)
    return if (lookup.startsWith("{")) yamlQuote(lookup) else lookup
}

// YAML double-quoted scalar: only backslash and the closing quote need escaping,
// so free-form chat input (`:`, `#`, leading `*`, etc.) can't break the parse.
internal fun yamlQuote(value: String): String =
    "\"" + value.replace(oldValue = "\\", newValue = "\\\\").replace(oldValue = "\"", newValue = "\\\"") + "\""

// The config read/write half of the in-game recipe builder: finding/loading existing
// recipe files and serializing a finished wizard session back out to yaml. No GUI/menu
// code here - see recipegui/ui for the wizard screens themselves.
class RecipeCreatorConfigWriter(private val plugin: EcoCraftingPlugin) {

    fun existingRecipeIds(): List<String> {
        val dir = File(plugin.dataFolder, "recipes")
        if (!dir.exists()) return emptyList()
        return dir.walkTopDown()
            .filter { it.isFile && it.extension.equals("yml", ignoreCase = true) }
            .map { it.nameWithoutExtension }
            .toList()
    }

    fun findRecipeFile(id: String): File? {
        val dir = File(plugin.dataFolder, "recipes")
        if (!dir.exists()) return null
        return dir.walkTopDown()
            .firstOrNull { file ->
                file.isFile &&
                    file.extension.equals("yml", ignoreCase = true) &&
                    file.nameWithoutExtension.equals(id, ignoreCase = true)
            }
    }

    /**
     * Rebuilds the wizard's draft from a previously-saved recipe yaml, so /ecocrafting edit
     * can re-enter the wizard pre-filled instead of starting from a blank recipe. Null when
     * the file has no type.
     *
     * Stonecutters carry give-result-item per output, everything else at the top level.
     * Absent means true, matching RecipeLoader.parseMeta.
     */
    fun parseEditSeed(yaml: YamlConfiguration, id: String): WizardDraft? {
        val typeKey = yaml.getString("type")?.lowercase() ?: return null
        val parts = readParts(yaml, typeKey)
        val outputRaw = if (typeKey == "stonecutter") {
            yaml.getConfigurationSection("outputs.0")?.getString("item")
        } else {
            yaml.getString("output")
        }
        val output = lookupOrNull(outputRaw)
        val isCrafting = typeKey in CRAFTING_TYPES

        val draft = WizardDraft(
            typeKey = typeKey,
            parts = parts,
            output = output,
            shapeless = isCrafting && yaml.getBoolean("shapeless"),
            symmetry = isCrafting && yaml.getBoolean("symmetry"),
            supportCrafter = yaml.getBoolean("support-crafter"),
            editingId = id,
            editingPermission = yaml.getString("permission")
        )

        val state = WizardState(draft, output ?: ItemStack(Material.AIR))
        state.readOptions(yaml)

        return draft.copy(state = state)
    }

    fun saveRecipeYaml(pending: PendingRecipe) {
        val dir = File(plugin.dataFolder, "recipes")
        dir.mkdirs()
        val file = findRecipeFile(pending.id) ?: File(dir, "${pending.id}.yml")
        val existing = file.takeIf { it.exists() }?.let { YamlConfiguration.loadConfiguration(it) }
        val yaml = StringBuilder()
        yaml.appendLine("type: ${pending.typeKey}")

        if (pending.category.isNotBlank()) {
            yaml.appendLine("category: ${yamlQuote(pending.category)}")
        }

        yaml.appendParts(pending)
        yaml.appendTypeOptions(pending, existing)
        yaml.appendOutput(pending)

        if (pending.permission.isNotBlank()) {
            yaml.appendLine("permission: ${yamlQuote(pending.permission)}")
        }

        yaml.appendLine("locked-by-default: ${pending.lockedByDefault}")
        yaml.appendLine("show-when-locked: ${pending.showWhenLocked}")
        builderDefaultLines(existing, includeLore = pending.typeKey != "stonecutter").forEach { yaml.appendLine(it) }
        yaml.append(carriedOverYaml(existing))

        file.writeText(yaml.toString())
    }
}
