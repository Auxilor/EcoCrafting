package wiki.ecohub.ecocrafting.recipe.service

import wiki.ecohub.ecocrafting.EcoCraftingPlugin
import wiki.ecohub.ecocrafting.api.recipe.CustomRecipe
import wiki.ecohub.ecocrafting.api.recipe.RecipesManager
import wiki.ecohub.ecocrafting.recipe.model.EcoCraftingMeta
import wiki.ecohub.ecocrafting.recipe.model.RecipeEntry
import org.bukkit.NamespacedKey
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap

class RecipeService(private val plugin: EcoCraftingPlugin) : RecipesManager {
    private val meta: MutableMap<NamespacedKey, EcoCraftingMeta> = Collections.synchronizedMap(linkedMapOf())
    private val groups = ConcurrentHashMap<NamespacedKey, List<NamespacedKey>>()
    private val autoUnlocks: MutableSet<NamespacedKey> = Collections.synchronizedSet(linkedSetOf())
    private val warnedInvalidRecipeIds: MutableSet<String> = ConcurrentHashMap.newKeySet()

    /** The rotated and mirrored copies of each recipe. */
    val variants = RecipeVariants()

    val keys: Set<NamespacedKey>
        get() = synchronized(meta) { meta.keys.toSet() }

    val allMeta: Collection<EcoCraftingMeta>
        get() = synchronized(meta) { meta.values.toList() }

    /** The recipes that unlock on their own once their conditions are met. */
    val autoUnlockKeys: Set<NamespacedKey>
        get() = synchronized(autoUnlocks) { autoUnlocks.toSet() }

    fun register(key: NamespacedKey, meta: EcoCraftingMeta) {
        this.meta[key] = meta
        if (meta.lockedByDefault && meta.unlockConditions.isNotEmpty()) autoUnlocks += key else autoUnlocks -= key
    }

    fun getMeta(key: NamespacedKey): EcoCraftingMeta? = meta[key]

    override fun getRecipes(): List<CustomRecipe> = synchronized(meta) { meta.map { RecipeEntry(it.key, it.value) } }

    override fun getRecipe(key: NamespacedKey): CustomRecipe? = getMeta(key)?.let { RecipeEntry(key, it) }

    override fun isCustomRecipe(key: NamespacedKey): Boolean = getMeta(key) != null

    fun registerGroup(groupKey: NamespacedKey, outputKeys: List<NamespacedKey>) {
        groups[groupKey] = outputKeys
    }

    override fun groupOutputs(groupKey: NamespacedKey): List<NamespacedKey>? = groups[groupKey]

    override fun groupKeys(): Set<NamespacedKey> = groups.keys.toSet()

    override fun resolveBaseKey(key: NamespacedKey): NamespacedKey = variants.resolveBaseKey(key)

    fun clear() {
        meta.clear()
        variants.clear()
        groups.clear()
        autoUnlocks.clear()
    }

    // Builds an "ecocrafting"-namespaced NamespacedKey from a config-supplied recipe id,
    // lowercasing it first since NamespacedKey rejects uppercase. Returns null (and logs a
    // one-time warning per offending value) instead of throwing on an invalid id.
    fun keyOrWarn(recipeId: String): NamespacedKey? {
        val key = runCatching { NamespacedKey("ecocrafting", recipeId.lowercase()) }.getOrNull()

        if (key == null && warnedInvalidRecipeIds.add(recipeId)) {
            plugin.logger.warning("Invalid recipe id in config: '$recipeId'")
        }

        return key
    }
}
