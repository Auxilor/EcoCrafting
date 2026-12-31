package wiki.ecohub.ecocrafting.recipe.service

import wiki.ecohub.ecocrafting.EcoCraftingPlugin
import wiki.ecohub.ecocrafting.api.recipe.RecipeDisplayType
import wiki.ecohub.ecocrafting.recipe.model.RecipeIngredient
import wiki.ecohub.ecocrafting.recipe.model.RecipeSource
import wiki.ecohub.ecocrafting.recipe.model.RecipeSymmetry
import wiki.ecohub.ecocrafting.recipe.model.ResolvedRecipe
import wiki.ecohub.ecocrafting.unlock.service.RecipeUnlockService
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import wiki.ecohub.game.item.Items
import wiki.ecohub.modules.recipe.crafting.Recipes
import wiki.ecohub.modules.recipe.workstation.WorkstationRecipe
import wiki.ecohub.modules.recipe.workstation.WorkstationRecipes

private const val CACHE_CAPACITY = 16
private const val CACHE_LOAD_FACTOR = 0.75f
private const val MAX_CACHE_SIZE = 2000
private const val RECIPE_WILDCARD_PERMISSION = "ecocrafting.recipe.*"

private val identity = intArrayOf(0, 1, 2, 3, 4, 5, 6, 7, 8)
private val transposeMirrorRot90 = intArrayOf(0, 3, 6, 1, 4, 7, 2, 5, 8)
private val verticalFlipMirrorRot180 = intArrayOf(6, 7, 8, 3, 4, 5, 0, 1, 2)
private val antiDiagonalMirrorRot270 = intArrayOf(8, 5, 2, 7, 4, 1, 6, 3, 0)

private val symmetryTransforms = listOf(
    identity,
    RecipeSymmetry.ROT_90_CW,
    RecipeSymmetry.ROT_180,
    RecipeSymmetry.ROT_270_CW,
    RecipeSymmetry.MIRROR_H,
    transposeMirrorRot90,
    verticalFlipMirrorRot180,
    antiDiagonalMirrorRot270
)

private fun List<RecipeIngredient>.symmetryKey(): String {
    val types = map { it.displayItem.type.name }
    return symmetryTransforms
        .map { transform -> transform.map { types[it] }.joinToString(",") }
        .min()
}

private fun customOrExplicitPermission(recipe: ResolvedRecipe): String? =
    recipe.permission ?: recipe.key?.key
        ?.takeIf { recipe.source == RecipeSource.CUSTOM }
        ?.let { id -> "ecocrafting.recipe.$id" }

private fun ResolvedRecipe.isShapedGrid(): Boolean =
    !shapeless && (displayType == RecipeDisplayType.CRAFTING || displayType == RecipeDisplayType.CRAFTER)

private fun List<ResolvedRecipe>.withoutSymmetricalDuplicates(): List<ResolvedRecipe> {
    val seen = mutableSetOf<String>()

    return filter { recipe ->
        !recipe.isShapedGrid() || seen.add("${recipe.output.type.name}:${recipe.ingredients.symmetryKey()}")
    }
}

/**
 * Resolves an ItemStack to whichever recipe produces it (eco's own registry, EcoCrafting's
 * workstation recipes, or a plain Bukkit recipe) and checks permission to craft it. The
 * three "external recipe -> ResolvedRecipe" mapping bodies live in their own files
 * (EcoRecipeMapping / WorkstationRecipeMapping / BukkitRecipeMapping) since each is a
 * sizeable per-type when-block in its own right.
 *
 * `customOrExplicitPermission`: Explicit `permission:` in the recipe config wins outright. Otherwise custom
 * recipes (ones with a stable id from RecipeLoader) fall back to a per-id node so server
 * owners can gate individual recipes without setting `permission:` on each one; that
 * node is covered by ecocrafting.recipe.* (default: true in plugin.yml) unless revoked.
 *
 * `withoutSymmetricalDuplicates`: Keeps the first of each set of recipes that are the same grid under
 * rotation or mirroring.
 *
 * `clearCache`: Other plugins can change recipes without eco knowing, so a reload always reads them again.
 *
 * `resolveCache`: Bounded LRU so the cache can't grow unbounded over a long-running server.
 */
class RecipeResolverService(
    private val plugin: EcoCraftingPlugin,
    private val recipeService: RecipeService
) {
    private val air = ItemStack(Material.AIR)

    private val resolveCache = object : LinkedHashMap<Any, ResolvedRecipe?>(CACHE_CAPACITY, CACHE_LOAD_FACTOR, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Any, ResolvedRecipe?>): Boolean =
            size > MAX_CACHE_SIZE
    }

    fun clearCache() {
        Recipes.invalidateBukkitRecipes()
        synchronized(resolveCache) { resolveCache.clear() }
    }

    fun warmCache(items: Collection<ItemStack>) {
        for (item in items) resolve(item)
    }

    fun hasAnyRecipe(itemStack: ItemStack): Boolean = resolve(itemStack) != null

    fun canCraft(player: Player, recipe: ResolvedRecipe): Boolean {
        val explicit = recipe.permission
        val derived = customOrExplicitPermission(recipe)

        return when {
            explicit != null -> player.hasPermission(explicit)
            derived == null -> true
            else -> player.hasPermission(derived) || player.hasPermission(RECIPE_WILDCARD_PERMISSION)
        }
    }

    fun canCraft(player: Player, itemStack: ItemStack): Boolean {
        val recipe = resolve(itemStack)

        return recipe == null || canCraft(player, recipe)
    }

    /**
     * Registered eco custom items cache by their stable key; everything else caches by
     * (Material, meta-hash) so NBT/meta-variants of the same Material (potions, renamed
     * items, enchanted books, ...) don't collapse onto one shared cache entry.
     */
    fun resolve(itemStack: ItemStack): ResolvedRecipe? {
        val clean = itemStack.clone().apply { amount = 1 }
        val metaHash = if (clean.hasItemMeta()) clean.itemMeta.hashCode() else 0
        val cacheKey: Any = Items.getCustomItem(clean)?.getKey() ?: clean.type.to(metaHash)
        val cached = synchronized(resolveCache) {
            if (resolveCache.containsKey(cacheKey)) Cached(resolveCache[cacheKey]) else null
        }

        return if (cached != null) {
            cached.recipe
        } else {
            val result = resolveUncached(clean)
            synchronized(resolveCache) { resolveCache[cacheKey] = result }
            result
        }
    }

    private fun resolveUncached(clean: ItemStack): ResolvedRecipe? =
        Items.getCustomItem(clean)?.let { findEcoRecipe(it, air) }
            ?: WorkstationRecipes.getAll().firstNotNullOfOrNull { resolvedIfProduces(it, clean) }
            ?: findBukkitRecipe(clean, air, plugin.configYml.getBool("strict-item-matching"))

    /**
     * Same recipe registered under both eco's CraftingRecipe system and
     * WorkstationRecipes (e.g. crafting-table recipes). Prefer the CUSTOM
     * copy since only it carries lock-state via withLockState().
     *
     * Collapse eco `_displayed`/`_crafter` ghosts and symmetry variants
     * (`<id>_rot90`, `<id>_rot90_displayed`, ...) onto the base recipe. The base is
     * already present as the CUSTOM entry, so only add a bukkit recipe that IS its
     * own base - i.e. a plain vanilla / other-plugin recipe.
     */
    fun resolveAll(itemStack: ItemStack): List<ResolvedRecipe> {
        val clean = itemStack.clone().apply { amount = 1 }
        val results = Items.getCustomItem(clean)
            ?.let { findEcoRecipe(it, air) }
            .let { listOfNotNull(it).toMutableList() }

        workstationRecipesFor(clean).forEach { workstation ->
            val existingIndex = results.indexOfFirst { it.key == workstation.key }
            if (existingIndex == -1) {
                results += workstation
            } else if (results[existingIndex].source != RecipeSource.CUSTOM) {
                results[existingIndex] = workstation
            }
        }

        val strict = plugin.configYml.getBool("strict-item-matching")
        findAllBukkitRecipes(clean, air, strict).forEach { bukkit ->
            val bukkitKey = bukkit.key
            val base = bukkitKey?.let(recipeService::resolveBaseKey)
            val isVariantOrGhost = base != null && base != bukkitKey
            if (!isVariantOrGhost && results.none { it.key == bukkitKey }) results += bukkit
        }

        val sorted = results.sortedBy { it.displayType.name }

        val deduplicate = plugin.configYml.getBool("deduplicate-symmetrical")

        return if (deduplicate) sorted.withoutSymmetricalDuplicates() else sorted
    }

    fun resolveForPlayer(itemStack: ItemStack, player: Player, unlockService: RecipeUnlockService): ResolvedRecipe? =
        resolve(itemStack)?.withLockState(player, recipeService, unlockService)

    private fun workstationRecipesFor(clean: ItemStack): List<ResolvedRecipe> =
        WorkstationRecipes.getAll().mapNotNull { resolvedIfProduces(it, clean) }

    private fun resolvedIfProduces(recipe: WorkstationRecipe, clean: ItemStack): ResolvedRecipe? {
        val meta = recipeService.getMeta(recipe.key)
        val matches = recipe.output?.isSimilar(clean) == true

        return if (matches && meta != null) recipe.toResolvedRecipe(air, meta) else null
    }
}

private class Cached(val recipe: ResolvedRecipe?)
