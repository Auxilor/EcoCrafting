package com.exanthiax.ecocrafting.recipe.integration

import com.exanthiax.ecocrafting.api.recipe.RecipeDisplayType
import com.exanthiax.ecocrafting.recipe.model.RecipeIngredient
import com.exanthiax.ecocrafting.recipe.model.toTestableItem
import org.bukkit.NamespacedKey
import org.bukkit.Registry
import wiki.ecohub.config.Config
import wiki.ecohub.game.item.Items
import wiki.ecohub.game.item.lookup.TestableItem
import wiki.ecohub.modules.recipe.workstation.AnvilRecipe
import wiki.ecohub.modules.recipe.workstation.BrewingRecipe
import wiki.ecohub.modules.recipe.workstation.CrafterRecipe
import wiki.ecohub.modules.recipe.workstation.GrindstoneRecipe
import wiki.ecohub.modules.recipe.workstation.SmeltingRecipe
import wiki.ecohub.modules.recipe.workstation.SmithingRecipe
import wiki.ecohub.modules.recipe.workstation.StonecuttingRecipe
import wiki.ecohub.modules.recipe.workstation.VillagerRecipe
import wiki.ecohub.modules.recipe.workstation.WorkstationRecipes
import wiki.ecohub.modules.recipe.workstation.SmeltingType as WSmeltingType

// Per-workstation-type config parsing, split out of RecipeLoader itself (which owns the
// shared parse*/register* helpers these call into) purely to keep each file under the
// project's file-size convention - there is no independent state here.

/**
 * Eco handles the <key>_crafter Bukkit registration when setSupportCrafter(true)
 * is set on the builder.
 *
 * CrafterRecipe entry in WorkstationRecipes is for listener key lookup
 * (matrix-fallback when vanilla wins at Bukkit, or _crafter suffix lookup).
 */
internal fun RecipeLoader.loadCraftingTable(id: String, config: Config) {
    val rawParts = config.getStrings("recipe")
    require(rawParts.size == GRID_SLOTS) { "crafting_table recipe must have exactly 9 entries, got ${rawParts.size}" }
    val ingredients = rawParts.map { parseIngredient(it) }
    val output = parseOutputItem(config)
    val shapeless = config.getBool("shapeless")
    val symmetry = config.getBool("symmetry")
    val meta = parseMeta(id, config, RecipeDisplayType.CRAFTING)
    val baseKey = key(id)

    fun registerEcoVariant(variantKey: NamespacedKey, recipeParts: List<RecipeIngredient>) {
        if (shapeless) {
            registerShapeless(variantKey, output, meta.supportCrafter, recipeParts)
        } else {
            registerShaped(variantKey, output, meta.supportCrafter, recipeParts)
        }
        WorkstationRecipes.trackBukkitKey(variantKey)
        if (meta.supportCrafter) {
            WorkstationRecipes.trackBukkitKey(NamespacedKey(variantKey.namespace, "${variantKey.key}_crafter"))
        }
    }

    registerEcoVariant(baseKey, ingredients)
    if (symmetry && !shapeless) {
        generateSymmetryVariants(ingredients).forEach { (suffix, variantParts) ->
            val variantKey = NamespacedKey("ecocrafting", "${baseKey.key}$suffix")
            registerEcoVariant(variantKey, variantParts)
            recipeService.registerVariant(variantKey, baseKey)
        }
    }

    val crafterStub = CrafterRecipe.builder(baseKey, output)
        .parts(crafterParts(ingredients), crafterDisplays(ingredients))
        .shapeless(shapeless)
        .also { builder -> config.withPermission { builder.permission(it) } }
        .build()
    WorkstationRecipes.register(crafterStub)
    recipeService.register(baseKey, meta)
}

internal fun RecipeLoader.loadSmelting(id: String, config: Config, type: WSmeltingType) {
    val ingredient = parseIngredient(config.getString("input"))
    val requiredFuel = config.requiredFuelOrNull()
    val recipe = SmeltingRecipe.builder(key(id), parseOutputItem(config), ingredient.matcher.toTestableItem(), type)
        .inputDisplay(ingredient.displayItem)
        .cookTime(if (config.has("cook-time")) config.getInt("cook-time") else -1)
        .experience(config.getStringOrNull("experience")?.toFloatOrNull() ?: 0f)
        .also { builder -> if (requiredFuel != null) builder.requiredFuel(requiredFuel) }
        .also { builder -> config.withPermission { builder.permission(it) } }
        .build()
    val displayType = when (type) {
        WSmeltingType.FURNACE       -> RecipeDisplayType.SMELTING
        WSmeltingType.BLAST_FURNACE -> RecipeDisplayType.BLAST_FURNACE
        WSmeltingType.SMOKER        -> RecipeDisplayType.SMOKER
        WSmeltingType.CAMPFIRE      -> RecipeDisplayType.CAMPFIRE
    }
    registerWithMeta(recipe, parseMeta(id, config, displayType))
}

internal fun RecipeLoader.loadSmithing(id: String, config: Config) {
    val template = parseIngredient(config.getString("template"))
    val base = parseIngredient(config.getString("base"))
    val addition = parseIngredient(config.getString("addition"))
    val recipe = SmithingRecipe.builder(key(id), parseOutputItem(config))
        .template(template.matcher.toTestableItem(), template.displayItem)
        .base(base.matcher.toTestableItem(), base.displayItem)
        .addition(addition.matcher.toTestableItem(), addition.displayItem)
        .also { builder -> config.withPermission { builder.permission(it) } }
        .build()
    registerWithMeta(recipe, parseMeta(id, config, RecipeDisplayType.SMITHING))
}

internal fun RecipeLoader.loadStonecutter(id: String, config: Config) {
    val input = parseIngredient(config.getString("input"))
    if (config.has("outputs") && config.has("output")) {
        plugin.logger.warning("Stonecutter recipe '$id' sets both outputs and output, output is ignored.")
    }
    val rawOutputs = config.getSubsections("outputs").ifEmpty {
        if (config.has("output")) listOf(config) else emptyList()
    }
    require(rawOutputs.isNotEmpty()) { "stonecutter '$id' must have at least one output" }

    val groupKey = key(id)
    val outputKeys = linkedSetOf<NamespacedKey>()

    rawOutputs.forEachIndexed { index, outputConfig ->
        val outputId = outputConfig.getStringOrNull("id")?.lowercase() ?: index
        val outKey = NamespacedKey("ecocrafting", "${id.lowercase()}_$outputId")

        if (outKey in outputKeys) {
            plugin.logger.warning(
                "Stonecutter recipe '$id' has two outputs with key '${outKey.key}', skipping output $index"
            )
        } else {
            val outItem = withLore(
                Items.lookup(outputConfig.getStringOrNull("item") ?: config.getString("output")).getItem(),
                (if (outputConfig.has("lore")) outputConfig else config).getFormattedStrings("lore")
            )
            val recipe = StonecuttingRecipe.builder(outKey, outItem, input.matcher.toTestableItem())
                .inputDisplay(input.displayItem)
                .also { builder -> config.withPermission { builder.permission(it) } }
                .build()
            val outMeta = parseMeta(id, config, RecipeDisplayType.STONECUTTER, outputConfig, index)
            registerWithMeta(recipe, outMeta.copy(groupKey = groupKey))
            outputKeys += outKey
        }
    }

    recipeService.registerGroup(groupKey, outputKeys.toList())
}

internal fun RecipeLoader.loadBrewing(id: String, config: Config) {
    val base = parseIngredient(config.getStringOrNull("base").orEmpty())
    val ingredient = parseIngredient(config.getString("ingredient"))
    val requiredFuel = config.requiredFuelOrNull()
    val recipe = BrewingRecipe.builder(
        key = key(id),
        output = parseOutputItem(config),
        base = base.matcher.toTestableItem(),
        ingredient = ingredient.matcher.toTestableItem()
    )
        .brewTime(config.getIntOrNull("brew-time") ?: DEFAULT_BREW_TIME)
        .fuelCost(config.getIntOrNull("fuel-cost") ?: BrewingRecipe.DEFAULT_FUEL_COST)
        .also { builder -> if (requiredFuel != null) builder.requiredFuel(requiredFuel) }
        .also { builder -> config.withPermission { builder.permission(it) } }
        .build()
    registerWithMeta(recipe, parseMeta(id, config, RecipeDisplayType.BREWING))
}

internal fun RecipeLoader.loadGrindstone(id: String, config: Config) {
    val item1 = parseIngredient(config.getString("item1"))
    val item2 = config.getStringOrNull("item2")?.let { parseIngredient(it) }
    val recipe = GrindstoneRecipe.builder(key(id), parseOutputItem(config), item1.matcher.toTestableItem())
        .item2(item2?.run { matcher.toTestableItem() })
        .item1Display(item1.displayItem)
        .item2Display(item2?.displayItem)
        .also { builder -> config.withPermission { builder.permission(it) } }
        .build()
    registerWithMeta(recipe, parseMeta(id, config, RecipeDisplayType.GRINDSTONE))
}

internal fun RecipeLoader.loadAnvil(id: String, config: Config) {
    val base = parseIngredient(config.getString("base"))
    val material = config.getStringOrNull("material")?.let { parseIngredient(it) }
    val recipe = AnvilRecipe.builder(key(id), parseOutputItem(config), base.matcher.toTestableItem())
        .material(material?.run { matcher.toTestableItem() })
        .baseDisplay(base.displayItem)
        .materialDisplay(material?.displayItem)
        .resultName(config.getStringOrNull("result-name")?.takeIf { it.isNotBlank() })
        .repairCost(config.getIntOrNull("repair-cost") ?: 1)
        .also { builder -> config.withPermission { builder.permission(it) } }
        .build()
    registerWithMeta(recipe, parseMeta(id, config, RecipeDisplayType.ANVIL))
}

internal fun RecipeLoader.loadVillager(id: String, config: Config) {
    val input1 = parseIngredient(config.getString("input1"))
    val input2 = config.getStringOrNull("input2")?.let { parseIngredient(it) }
    val recipe = VillagerRecipe.builder(key(id), parseOutputItem(config), input1.matcher.toTestableItem())
        .input1Display(input1.displayItem)
        .input2(input2?.run { matcher.toTestableItem() })
        .input2Display(input2?.displayItem)
        .profession(
            parseVillagerProfession(config.getStringOrNull("profession"), Registry.VILLAGER_PROFESSION)
                ?.run { key.toString() }
        )
        .minLevel(config.getIntOrNull("min-level") ?: 0)
        .chance(parseVillagerChance(config.getStringOrNull("chance")))
        .wanderingTrader(config.getBool("wandering-trader"))
        .villagerXp(config.getIntOrNull("villager-xp") ?: 0)
        .also { builder -> config.withPermission { builder.permission(it) } }
        .build()
    registerWithMeta(recipe, parseMeta(id, config, RecipeDisplayType.VILLAGER))
}

private fun Config.requiredFuelOrNull(): TestableItem? =
    getStringOrNull("required-fuel")?.let { Items.lookup(it) }
