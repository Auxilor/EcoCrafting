package com.exanthiax.ecocrafting.recipe.integration

import java.util.concurrent.ConcurrentHashMap

private const val CRAFTING_TABLE_CAP = 10
private const val OTHER_TYPE_CAP = 5

/**
 * Enforces free-version recipe caps per workstation `type` string.
 * `crafting_table` gets a 10-recipe cap; every other type gets 5, tracked independently.
 */
class RecipeCapEnforcer {
    private val registeredIdsByType = ConcurrentHashMap<String, MutableSet<String>>()

    fun capFor(type: String): Int = if (type == "crafting_table") CRAFTING_TABLE_CAP else OTHER_TYPE_CAP

    /**
     * Re-checking an already-registered id (e.g. on config reload) always succeeds
     * without consuming another slot.
     */
    fun tryRegister(freeVersion: Boolean, type: String, id: String): Boolean {
        val registered = registeredIdsByType.getOrPut(type) { ConcurrentHashMap.newKeySet() }
        val allowed = !freeVersion || id in registered || registered.size < capFor(type)

        if (freeVersion && allowed) {
            registered += id
        }

        return allowed
    }

    fun release(type: String, id: String) {
        registeredIdsByType[type]?.remove(id)
    }

    fun clear() {
        registeredIdsByType.clear()
    }
}
