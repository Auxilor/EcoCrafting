package com.exanthiax.ecocrafting.recipe.integration

import com.exanthiax.ecocrafting.BuildConfig
import com.exanthiax.ecocrafting.EcoCraftingPlugin
import com.exanthiax.ecocrafting.category.service.CategoryService
import com.exanthiax.ecocrafting.core.error.LoadReport
import com.exanthiax.ecocrafting.limit.model.UNLIMITED
import com.exanthiax.ecocrafting.limit.model.normaliseLimit
import com.exanthiax.ecocrafting.recipe.model.EcoCraftingMeta
import com.exanthiax.ecocrafting.recipe.model.IngredientMatcher
import com.exanthiax.ecocrafting.api.recipe.RecipeDisplayType
import com.exanthiax.ecocrafting.recipe.model.RecipeIngredient
import com.exanthiax.ecocrafting.recipe.model.RecipeSymmetry
import com.exanthiax.ecocrafting.recipe.model.asDisplayAlternatives
import com.exanthiax.ecocrafting.recipe.service.allDisplayItems
import com.exanthiax.ecocrafting.recipe.model.supportsCraftLimits
import com.exanthiax.ecocrafting.recipe.service.RecipeService
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer
import org.bukkit.Bukkit
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.entity.AbstractVillager
import org.bukkit.inventory.ItemStack
import wiki.ecohub.config.Config
import wiki.ecohub.config.ViolationContext
import wiki.ecohub.config.category.NativeConfigCategory
import wiki.ecohub.core.plugin.EcoPlugin
import wiki.ecohub.core.plugin.startup.FoliaSupport
import wiki.ecohub.core.plugin.startup.Prerequisite
import wiki.ecohub.core.price.ConfiguredPrice
import wiki.ecohub.game.item.Items
import wiki.ecohub.game.item.lookup.EmptyTestableItem
import wiki.ecohub.modules.recipe.workstation.VillagerRecipe
import wiki.ecohub.modules.recipe.workstation.WorkstationRecipe
import wiki.ecohub.modules.recipe.workstation.WorkstationRecipes
import wiki.ecohub.rules.condition.Conditions
import wiki.ecohub.rules.effect.Effects
import java.util.concurrent.atomic.AtomicInteger
import wiki.ecohub.modules.recipe.workstation.SmeltingType as WSmeltingType

private val symmetrySuffixes = listOf(
    "_rot90" to RecipeSymmetry.ROT_90_CW,
    "_rot180" to RecipeSymmetry.ROT_180,
    "_rot270" to RecipeSymmetry.ROT_270_CW,
    "_mir" to RecipeSymmetry.MIRROR_H,
    "_mir90" to RecipeSymmetry.MIRROR_H.map { RecipeSymmetry.ROT_90_CW[it] }.toIntArray(),
    "_mir180" to RecipeSymmetry.MIRROR_H.map { RecipeSymmetry.ROT_180[it] }.toIntArray(),
    "_mir270" to RecipeSymmetry.MIRROR_H.map { RecipeSymmetry.ROT_270_CW[it] }.toIntArray()
)

private fun List<RecipeIngredient>.fingerprint(): List<RecipeIngredient?> = map { if (it.empty) null else it }

internal fun key(id: String) = NamespacedKey("ecocrafting", id.lowercase())

internal fun parseOutputItem(config: Config): ItemStack =
    withLore(Items.lookup(config.getString("output")).getItem(), config.getFormattedStrings("lore"))

internal fun withLore(item: ItemStack, lore: List<String>): ItemStack {
    val meta = item.itemMeta?.takeIf { lore.isNotEmpty() }

    if (meta != null) {
        if (Prerequisite.HAS_PAPER.isMet) {
            meta.lore(lore.map { LegacyComponentSerializer.legacySection().deserialize(it) })
        } else {
            meta.lore = lore
        }
        item.itemMeta = meta
    }

    return item
}

internal fun parseIngredient(lookup: String): RecipeIngredient {
    if (lookup.isBlank() || lookup == "*") {
        return RecipeIngredient(ItemStack(Material.AIR), IngredientMatcher.AnyItem)
    }

    val testable = Items.lookup(lookup)
    check(testable !is EmptyTestableItem) { "Cannot resolve item: $lookup" }
    val displayItems = testable.allDisplayItems()

    return RecipeIngredient(
        displayItem = displayItems.first(),
        matcher = IngredientMatcher.EcoPart(testable),
        displayAlternatives = displayItems.asDisplayAlternatives()
    )
}

internal fun parsePrice(config: Config): ConfiguredPrice =
    config.getSubsectionOrNull("price")?.let { ConfiguredPrice.createOrFree(it) } ?: ConfiguredPrice.FREE

internal fun parseCraftLimit(config: Config, limit: String): Int =
    normaliseLimit(config.getIntOrNull("craft-limits.$limit"))

internal fun generateSymmetryVariants(parts: List<RecipeIngredient>): List<Pair<String, List<RecipeIngredient>>> {
    val seen = mutableSetOf(parts.fingerprint())

    return symmetrySuffixes.mapNotNull { (suffix, remap) ->
        val remapped = remap.map { parts[it] }
        if (seen.add(remapped.fingerprint())) suffix to remapped else null
    }
}

private val typeLoaders: Map<String, RecipeLoader.(String, Config) -> Unit> = mapOf(
    "crafting_table" to RecipeLoader::loadCraftingTable,
    "furnace" to { id, config -> loadSmelting(id, config, WSmeltingType.FURNACE) },
    "blast_furnace" to { id, config -> loadSmelting(id, config, WSmeltingType.BLAST_FURNACE) },
    "smoker" to { id, config -> loadSmelting(id, config, WSmeltingType.SMOKER) },
    "campfire" to { id, config -> loadSmelting(id, config, WSmeltingType.CAMPFIRE) },
    "smithing_table" to RecipeLoader::loadSmithing,
    "stonecutter" to RecipeLoader::loadStonecutter,
    "brewing_stand" to RecipeLoader::loadBrewing,
    "grindstone" to RecipeLoader::loadGrindstone,
    "anvil" to RecipeLoader::loadAnvil,
    "villager" to RecipeLoader::loadVillager
)

/**
 * In `scanVillagers`: "recipebook" is the namespace eco used to store these rolls under. Its own
 * migration only moves keys for recipes that still exist, so orphans in either
 * namespace are cleaned up here; live legacy keys are left for it to migrate.
 */
class RecipeLoader(
    internal val plugin: EcoCraftingPlugin,
    internal val recipeService: RecipeService,
    private val capEnforcer: RecipeCapEnforcer,
    private val categoryService: CategoryService,
    private val report: LoadReport
) : NativeConfigCategory("recipes", "recipe") {
    private val loadedCount = AtomicInteger(0)

    /**
     * Only ours: the workstation registry is shared with every other plugin that
     * uses it, so clearing all of it would drop their recipes until they happened
     * to reload too.
     */
    override fun clear(plugin: EcoPlugin) {
        WorkstationRecipes.clear("ecocrafting")
        recipeService.clear()
        capEnforcer.clear()
        loadedCount.set(0)
    }

    override fun acceptConfig(plugin: EcoPlugin, id: String, config: Config) {
        val type = config.getString("type").lowercase()
        val enabled = !config.has("enabled") || config.getBool("enabled")

        if (enabled && !capEnforcer.tryRegister(BuildConfig.FREE_VERSION, type, id)) {
            val cap = capEnforcer.capFor(type)
            plugin.logger.warning("The free version of EcoCrafting only supports $cap recipes for type '$type'.")
            plugin.logger.warning("Purchase the full version of EcoCrafting to remove this restriction!")
            report.recordSkip()
        } else if (enabled) {
            load(id, config, type)
        }
    }

    private fun load(id: String, config: Config, type: String) {
        try {
            val loader = checkNotNull(typeLoaders[type]) { "Unknown recipe type: $type" }
            loader(this, id, config)
            loadedCount.incrementAndGet()
        } catch (e: Exception) {
            capEnforcer.release(type, id)
            plugin.logger.warning("Failed to load recipe $id: ${e.message ?: e}")
        }
    }

    override fun afterReload(plugin: EcoPlugin) {
        report.recordLoaded("recipes", loadedCount.get())
        if (plugin.configYml.getBool("villager-scan-on-reload")) scanVillagers()
        recipeService.allKeys().forEach { key -> registerInCategory(key) }
    }

    private fun registerInCategory(key: NamespacedKey) {
        val categoryId = recipeService.getMeta(key)?.categoryId
        val output = categoryId?.let { WorkstationRecipes.getAll().firstOrNull { recipe -> recipe.key == key }?.output }
        val category = categoryId?.let { categoryService.getCategory(it) }

        when {
            output == null -> Unit
            category != null -> category.registerCustomRecipe(output.clone())
            else -> plugin.logger.fine("[EcoCrafting] Unknown category '$categoryId' for recipe '${key.key}', skipping")
        }
    }

    private fun scanVillagers() {
        if (FoliaSupport.isUnsupported("Villager scan on reload")) return
        val validKeyNames = WorkstationRecipes.getAll(VillagerRecipe::class.java)
            .map { "vr_${it.key.key}" }
            .toSet()
        Bukkit.getWorlds().flatMap { it.entities }
            .filterIsInstance<AbstractVillager>()
            .forEach { villager ->
                val persistentDataContainer = villager.persistentDataContainer
                persistentDataContainer.keys
                    .filter { it.namespace == "ecocrafting" || it.namespace == "recipebook" }
                    .filter { it.key.startsWith("vr_") && it.key !in validKeyNames }
                    .forEach { persistentDataContainer.remove(it) }
            }
    }

    /**
     * Build the meta for a recipe. With [output] (one stonecutter output), each per-output key is
     * read from the output when it sets it, else from the recipe; recipe-wide keys stay top-level.
     */
    internal fun parseMeta(
        id: String,
        config: Config,
        displayType: RecipeDisplayType,
        output: Config? = null,
        outputIndex: Int? = null
    ): EcoCraftingMeta {
        val ctx = ViolationContext(plugin, "recipe-$id")
        val source = { key: String -> if (output?.has(key) == true) output else config }
        val giveResultItem = source("give-result-item").getBoolOrNull("give-result-item") != false
        val effectsContext = if (outputIndex == null) "effects" else "effects-$outputIndex"
        val effectsChain = Effects.compileChain(source("effects").getSubsections("effects"), ctx.with(effectsContext))
        val supportsCraftLimits = displayType.supportsCraftLimits
        val craftLimits = source("craft-limits")
        if (!supportsCraftLimits && config.has("craft-limits")) {
            plugin.logger.warning("Recipe $id: craft-limits is not supported on brewing_stand recipes and is ignored.")
        }
        return EcoCraftingMeta(
            giveResultItem = giveResultItem,
            effectsChain = effectsChain,
            visibilityConditions = Conditions.compile(
                source("visibility-conditions").getSubsections("visibility-conditions"),
                ctx.with("visibility-conditions")
            ),
            craftingConditions = Conditions.compile(
                craftingConditionsOf(id, config, output),
                ctx.with("crafting-conditions")
            ),
            lockedByDefault = config.getBool("locked-by-default"),
            showWhenLocked = config.getBool("show-when-locked"),
            lockedLore = config.getFormattedStrings("locked-lore"),
            unlockConditions = Conditions.compile(
                config.getSubsections("unlock-conditions"),
                ctx.with("unlock-conditions")
            ),
            displayType = displayType,
            supportCrafter = config.getBool("support-crafter"),
            categoryId = config.getStringOrNull("category")?.takeIf { it.isNotBlank() },
            price = parsePrice(source("price")),
            maxUses = config.getIntOrNull("max-uses") ?: 0,
            playerCraftLimit = if (supportsCraftLimits) parseCraftLimit(craftLimits, "player") else UNLIMITED,
            globalCraftLimit = if (supportsCraftLimits) parseCraftLimit(craftLimits, "global") else UNLIMITED,
            discoverRecipe = config.getBoolOrNull("discover-recipe")
        )
    }

    private fun craftingConditionsOf(id: String, config: Config, output: Config?): List<Config> {
        if (output == null || output === config) {
            return config.getSubsections("crafting-conditions")
        }

        if (output.has("crafting-conditions") && output.has("conditions")) {
            plugin.logger.warning(
                "Recipe $id: an output sets both crafting-conditions and conditions, conditions is ignored."
            )
        }

        return when {
            output.has("crafting-conditions") -> output.getSubsections("crafting-conditions")
            output.has("conditions") -> output.getSubsections("conditions")
            else -> config.getSubsections("crafting-conditions")
        }
    }

    internal fun registerWithMeta(recipe: WorkstationRecipe, meta: EcoCraftingMeta) {
        recipe.register()
        recipeService.register(recipe.key, meta)
    }
}
