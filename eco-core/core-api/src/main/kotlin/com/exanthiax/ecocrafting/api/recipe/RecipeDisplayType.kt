package com.exanthiax.ecocrafting.api.recipe

/** The workstation a recipe is made at, from its `type` or the recipe section it is in. */
enum class RecipeDisplayType {
    /** Crafting table. */
    CRAFTING,
    /** Furnace. */
    SMELTING,
    /** Blast furnace. */
    BLAST_FURNACE,
    /** Smoker. */
    SMOKER,
    /** Campfire. */
    CAMPFIRE,
    /** Smithing table. */
    SMITHING,
    /** Stonecutter. */
    STONECUTTER,
    /** Crafter block. */
    CRAFTER,
    /** Brewing stand. */
    BREWING,
    /** Grindstone. */
    GRINDSTONE,
    /** Anvil. */
    ANVIL,
    /** Villager trade. */
    VILLAGER
}
