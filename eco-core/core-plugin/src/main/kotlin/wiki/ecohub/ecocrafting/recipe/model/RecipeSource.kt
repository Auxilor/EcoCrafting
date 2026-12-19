package wiki.ecohub.ecocrafting.recipe.model

import wiki.ecohub.ecocrafting.api.recipe.RecipeDisplayType

enum class RecipeSource {
    ECO,
    BUKKIT,
    CUSTOM,
    UNKNOWN
}

val RecipeDisplayType.supportsCraftLimits: Boolean
    get() = this != RecipeDisplayType.BREWING
