package com.exanthiax.ecocrafting.recipe.model

import com.exanthiax.ecocrafting.api.recipe.RecipeDisplayType

enum class RecipeSource {
    ECO,
    BUKKIT,
    CUSTOM,
    UNKNOWN
}

val RecipeDisplayType.supportsCraftLimits: Boolean
    get() = this != RecipeDisplayType.BREWING
