package com.exanthiax.ecocrafting.recipegui.integration

import com.exanthiax.ecocrafting.recipegui.service.PendingRecipe
import com.exanthiax.ecocrafting.recipegui.service.WizardState
import org.bukkit.configuration.file.YamlConfiguration
import org.bukkit.inventory.ItemStack
import wiki.ecohub.game.item.Items
import wiki.ecohub.game.item.lookup.EmptyTestableItem

internal const val GRID_SIZE = 9

internal val COOKING_TYPES = setOf("furnace", "blast_furnace", "smoker", "campfire")

internal val CRAFTING_TYPES = setOf("crafting_table", "crafter")

/** The yaml keys holding each workstation's inputs, in ingredient slot order. */
internal val PART_KEYS = mapOf(
    "furnace" to listOf("input"),
    "blast_furnace" to listOf("input"),
    "smoker" to listOf("input"),
    "campfire" to listOf("input"),
    "stonecutter" to listOf("input"),
    "smithing_table" to listOf("template", "base", "addition"),
    "brewing_stand" to listOf("base", "ingredient"),
    "grindstone" to listOf("item1", "item2"),
    "villager" to listOf("input1", "input2"),
    "anvil" to listOf("base", "material")
)

/** Workstations whose second input is left out of the file when it is empty. */
internal val OPTIONAL_SECOND_PART = setOf("grindstone", "villager", "anvil")

internal fun lookupOrNull(raw: String?): ItemStack? {
    val testable = if (raw.isNullOrBlank() || raw == "air" || raw == "\"\"") null else Items.lookup(raw)

    return testable?.takeIf { it !is EmptyTestableItem }?.run { getItem().clone() }
}

internal fun readParts(yaml: YamlConfiguration, typeKey: String): Map<Int, ItemStack> {
    val raw = if (typeKey in CRAFTING_TYPES) {
        yaml.getStringList("recipe")
    } else {
        PART_KEYS[typeKey].orEmpty().map { yaml.getString(it) }
    }

    return raw.mapIndexedNotNull { index, value -> lookupOrNull(value)?.let { index to it } }.toMap()
}

internal fun WizardState.readOptions(yaml: YamlConfiguration) {
    category = yaml.getString("category").orEmpty()
    lockedByDefault = yaml.getBoolean("locked-by-default")
    showWhenLocked = yaml.getBoolean("show-when-locked")

    when (typeKey) {
        "anvil" -> {
            repairCost = yaml.getInt("repair-cost", 1)
        }

        "brewing_stand" -> {
            brewTime = yaml.takeIf { it.contains("brew-time") }?.getInt("brew-time")
            fuelCost = yaml.takeIf { it.contains("fuel-cost") }?.getInt("fuel-cost")
            requiredFuel = yaml.getString("required-fuel").orEmpty()
        }

        in COOKING_TYPES -> {
            cookTime = yaml.takeIf { it.contains("cook-time") }?.getInt("cook-time")
            experience = yaml.getDouble("experience")
            requiredFuel = yaml.getString("required-fuel").orEmpty()
        }

        "villager" -> {
            readVillagerOptions(yaml)
        }
    }

    val resultSection = if (typeKey == "stonecutter") yaml.getConfigurationSection("outputs.0") else yaml
    giveResultItem = resultSection?.takeIf { it.contains("give-result-item") }?.getBoolean("give-result-item") != false

    val (playerLimit, globalLimit) = readCraftLimits(resultSection)
    playerCraftLimit = playerLimit
    globalCraftLimit = globalLimit
}

internal fun WizardState.readVillagerOptions(yaml: YamlConfiguration) {
    profession = yaml.getString("profession")?.lowercase().orEmpty()
    minLevel = yaml.getInt("min-level")
    chance = if (yaml.contains("chance")) yaml.getDouble("chance") else chance
    wanderingTrader = yaml.getBoolean("wandering-trader")
    villagerXp = yaml.getInt("villager-xp")
}

internal fun StringBuilder.appendParts(pending: PendingRecipe) {
    if (pending.typeKey in CRAFTING_TYPES) {
        appendLine("shapeless: ${pending.shapeless}")
        appendLine("symmetry: ${pending.symmetry}")
        appendLine("support-crafter: ${pending.supportCrafter}")
        appendLine("recipe:")

        for (slot in 0 until GRID_SIZE) {
            val item = pending.parts[slot]
            val lookup = if (item == null || item.type.isAir) "\"\"" else itemYamlValue(item)
            appendLine("  - $lookup")
        }
    }

    PART_KEYS[pending.typeKey].orEmpty().forEachIndexed { index, key ->
        val item = pending.parts[index]
        val isOptional = index > 0 && pending.typeKey in OPTIONAL_SECOND_PART

        if (item != null || !isOptional) {
            appendLine("$key: ${itemYamlValue(item)}")
        }
    }
}

internal fun StringBuilder.appendTypeOptions(pending: PendingRecipe, existing: YamlConfiguration?) {
    when (pending.typeKey) {
        in COOKING_TYPES -> {
            pending.cookTime?.let { appendLine("cook-time: $it") }
            appendLine("experience: ${pending.experience}")
            fuelLines(pending).forEach { appendLine(it) }
        }

        "stonecutter" -> {
            craftLimitLines(
                playerCraftLimit = pending.playerCraftLimit,
                globalCraftLimit = pending.globalCraftLimit,
                indent = "    "
            ).forEach { appendLine(it) }
            append(stonecutterOutputsYaml(existing, itemLookupString(pending.output), pending.giveResultItem))
        }

        "brewing_stand" -> {
            pending.brewTime?.let { appendLine("brew-time: $it") }
            fuelLines(pending).forEach { appendLine(it) }
        }

        "villager" -> {
            appendVillagerOptions(pending)
        }

        "anvil" -> {
            appendLine("repair-cost: ${pending.repairCost}")
        }
    }
}

internal fun StringBuilder.appendVillagerOptions(pending: PendingRecipe) {
    if (pending.profession.isNotBlank()) {
        appendLine("profession: ${pending.profession}")
    }

    appendLine("min-level: ${pending.minLevel}")
    appendLine("chance: ${pending.chance}")
    appendLine("wandering-trader: ${pending.wanderingTrader}")
    appendLine("villager-xp: ${pending.villagerXp}")
}

internal fun StringBuilder.appendOutput(pending: PendingRecipe) {
    if (pending.typeKey != "stonecutter") {
        appendLine("output: ${itemYamlValue(pending.output)}")
        appendLine("give-result-item: ${pending.giveResultItem}")

        if (pending.typeKey != "brewing_stand") {
            craftLimitLines(
                playerCraftLimit = pending.playerCraftLimit,
                globalCraftLimit = pending.globalCraftLimit,
                indent = ""
            ).forEach { appendLine(it) }
        }
    }
}

/**
 * The `fuel-cost` and `required-fuel` lines for [pending]: the fuel cost only for a
 * brewing stand, and a required fuel for anything but a campfire, which burns no fuel.
 */
private fun fuelLines(pending: PendingRecipe): List<String> = listOfNotNull(
    pending.fuelCost?.takeIf { pending.typeKey == "brewing_stand" }?.let { "fuel-cost: $it" },
    pending.requiredFuel.takeIf { it.isNotBlank() && pending.typeKey != "campfire" }
        ?.let { "required-fuel: ${yamlQuote(it)}" }
)
