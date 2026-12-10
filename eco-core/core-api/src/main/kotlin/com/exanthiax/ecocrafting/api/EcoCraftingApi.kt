package com.exanthiax.ecocrafting.api

import com.exanthiax.ecocrafting.api.category.CategoriesManager
import com.exanthiax.ecocrafting.api.limit.CraftLimitsManager
import com.exanthiax.ecocrafting.api.recipe.RecipesManager
import com.exanthiax.ecocrafting.api.unlock.UnlocksManager
import org.bukkit.Bukkit

/** The EcoCrafting API, registered with the Bukkit services manager while EcoCrafting is enabled. */
interface EcoCraftingApi {
    /** Every category in `categories/`, and what each player sees in them. */
    val categories: CategoriesManager

    /** Every recipe in `recipes/`, with its settings. */
    val recipes: RecipesManager

    /** Which recipes each player has unlocked, and unlocking or locking them. */
    val unlocks: UnlocksManager

    /** Craft counts against recipe craft limits, and resetting them. */
    val limits: CraftLimitsManager

    /** Gets the registered API. */
    companion object {
        /**
         * Gets the API registered with the Bukkit services manager.
         *
         * @return The API.
         * @throws IllegalStateException If EcoCrafting is not enabled.
         */
        @JvmStatic
        fun get(): EcoCraftingApi =
            Bukkit.getServicesManager().load(EcoCraftingApi::class.java)
                ?: error("EcoCraftingApi is not registered - is EcoCrafting enabled?")
    }
}
