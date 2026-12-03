package com.exanthiax.ecocrafting.api.recipe

/**
 * @property lockedByDefault `locked-by-default`: if players start without the recipe.
 * @property showsWhenLocked `show-when-locked`: if the recipe shows in menus while locked.
 * @property lockedLore `locked-lore`: added to the result item while locked.
 */
data class RecipeLock(val lockedByDefault: Boolean, val showsWhenLocked: Boolean, val lockedLore: List<String>)
