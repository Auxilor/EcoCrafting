package wiki.ecohub.ecocrafting.recipe.service

import org.bukkit.NamespacedKey
import java.util.concurrent.ConcurrentHashMap

/** Which base recipe each rotated or mirrored copy of a recipe was generated from. */
class RecipeVariants {
    private val variantToBase = ConcurrentHashMap<NamespacedKey, NamespacedKey>()

    fun register(variantKey: NamespacedKey, baseKey: NamespacedKey) {
        variantToBase[variantKey] = baseKey
    }

    fun baseKeyFor(key: NamespacedKey): NamespacedKey = variantToBase[key] ?: key

    /**
     * Normalizes ANY eco-generated crafting-recipe key to its base recipe key: strips the
     * `_displayed`/`_crafter` Bukkit suffixes eco appends when registering, then maps a
     * symmetry-variant key (`<id>_rot90`, `<id>_rot90_displayed`, ...) back to the base
     * recipe it was generated from. This is the single point every craft/resolve path uses
     * so rotated placements inherit the base recipe's lock/price/conditions and collapse to
     * one entry in the recipe book.
     */
    fun resolveBaseKey(key: NamespacedKey): NamespacedKey {
        val stripped = ECO_KEY_SUFFIXES.firstOrNull { key.key.endsWith(it) }
            ?.let { NamespacedKey(key.namespace, key.key.removeSuffix(it)) }
            ?: key
        return baseKeyFor(stripped)
    }

    fun clear() {
        variantToBase.clear()
    }

    private companion object {
        val ECO_KEY_SUFFIXES = listOf("_displayed", "_crafter")
    }
}
