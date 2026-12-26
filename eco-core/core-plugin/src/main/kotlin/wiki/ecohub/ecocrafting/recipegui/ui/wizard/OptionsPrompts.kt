package wiki.ecohub.ecocrafting.recipegui.ui.wizard

import wiki.ecohub.ecocrafting.recipegui.integration.parseLimitInput
import wiki.ecohub.ecocrafting.recipegui.service.WizardState
import wiki.ecohub.ecocrafting.recipegui.ui.RecipeCreatorGUI
import org.bukkit.NamespacedKey
import org.bukkit.entity.Player
import wiki.ecohub.modules.recipe.workstation.WorkstationRecipes
import wiki.ecohub.ui.text.formatEco

internal const val MAX_CHANCE = 100.0

private val invalidIdChars = Regex("[^a-z0-9_]")

private fun isClear(input: String): Boolean =
    input.equals("none", ignoreCase = true) || input.equals("default", ignoreCase = true)

/**
 * The chat-input prompts for the options screen's fields.
 *
 * [accept] is given the trimmed input and stores it in the state, returning false when
 * the input is invalid so the prompt is asked again. `%professions%` in [request] is
 * replaced with the villager professions.
 */
internal enum class WizardPrompt(
    val request: String,
    val error: String,
    val accept: (RecipeCreatorGUI, WizardState, String) -> Boolean
) {
    PERMISSION("&aType a permission node, or &enone &ato clear it:", error = "", { _, state, input ->
        state.permission = if (isClear(input)) "" else input
        true
    }),

    CATEGORY("&aType a category ID, or &enone &ato clear it:", error = "", { _, state, input ->
        state.category = if (isClear(input)) "" else input
        true
    }),

    COOK_TIME(
        "&aType the cook time in ticks (e.g. 200), or &enone &afor the default:",
        error = "&cInvalid cook time, try again.",
        { _, state, input ->
            val ticks = input.toIntOrNull()?.takeIf { it > 0 }
            val isAccepted = isClear(input) || ticks != null

            if (isAccepted) {
                state.cookTime = ticks
            }

            isAccepted
        }
    ),

    REPAIR_COST(
        "&aType the repair cost in levels (e.g. 3), or &enone &afor 1:",
        error = "&cInvalid repair cost, try again.",
        { _, state, input ->
            val cost = if (isClear(input)) 1 else input.toIntOrNull()?.takeIf { it >= 0 }
            cost?.let { state.repairCost = it } != null
        }
    ),

    BREW_TIME(
        "&aType the brew time in ticks (e.g. 400), or &enone &afor the default:",
        error = "&cInvalid brew time, try again.",
        { _, state, input ->
            val ticks = input.toIntOrNull()?.takeIf { it > 0 }
            val isAccepted = isClear(input) || ticks != null

            if (isAccepted) {
                state.brewTime = ticks
            }

            isAccepted
        }
    ),

    FUEL_COST(
        "&aType the fuel used per brew (e.g. 2), or &enone &afor the default:",
        error = "&cInvalid fuel cost, try again.",
        { _, state, input ->
            val cost = input.toIntOrNull()?.takeIf { it >= 0 }
            val isAccepted = isClear(input) || cost != null

            if (isAccepted) {
                state.fuelCost = cost
            }

            isAccepted
        }
    ),

    REQUIRED_FUEL(
        "&aType the only fuel item allowed (e.g. coal), or &enone &afor any fuel:",
        error = "",
        { _, state, input ->
            state.requiredFuel = if (isClear(input)) "" else input
            true
        }
    ),

    EXPERIENCE(
        "&aType the XP given per craft (e.g. 0.35), or &enone &afor 0:",
        error = "&cInvalid XP value, try again.",
        { _, state, input ->
            val xp = if (isClear(input)) 0.0 else input.toDoubleOrNull()?.takeIf { it >= 0 }
            xp?.let { state.experience = it } != null
        }
    ),

    PROFESSION(
        "&aType a villager profession (%professions%), or &enone &afor any:",
        error = "&cUnknown profession, try again.",
        { gui, state, input ->
            val lowered = input.lowercase()
            val profession = if (isClear(lowered)) "" else lowered.takeIf { it in gui.villagerProfessionKeys }
            profession?.let { state.profession = it } != null
        }
    ),

    MIN_LEVEL(
        "&aType the minimum villager level required (1-5), or &enone &afor 0:",
        error = "&cInvalid level, try again.",
        { _, state, input ->
            val level = if (isClear(input)) 0 else input.toIntOrNull()?.takeIf { it >= 0 }
            level?.let { state.minLevel = it } != null
        }
    ),

    CHANCE(
        "&aType the trade chance (0-100), or &enone &afor 100:",
        error = "&cInvalid chance, try again.",
        { _, state, input ->
            val chance = if (isClear(input)) MAX_CHANCE else input.toDoubleOrNull()?.takeIf { it in 0.0..MAX_CHANCE }
            chance?.let { state.chance = it } != null
        }
    ),

    VILLAGER_XP(
        "&aType the XP given to the villager per trade, or &enone &afor 0:",
        error = "&cInvalid XP value, try again.",
        { _, state, input ->
            val xp = if (isClear(input)) 0 else input.toIntOrNull()?.takeIf { it >= 0 }
            xp?.let { state.villagerXp = it } != null
        }
    ),

    PLAYER_CRAFT_LIMIT(
        "&aType how many times each player can craft this, or &eunlimited&a:",
        error = "&cInvalid limit, try again.",
        { _, state, input -> parseLimitInput(input)?.let { state.playerCraftLimit = it } != null }
    ),

    GLOBAL_CRAFT_LIMIT(
        "&aType how many times the whole server can craft this, or &eunlimited&a:",
        error = "&cInvalid limit, try again.",
        { _, state, input -> parseLimitInput(input)?.let { state.globalCraftLimit = it } != null }
    )
}

/**
 * Asks [player] for [field] in chat, then reopens the options screen. Registers a one-shot
 * handler in RecipeCreatorGUI.awaitingInput, consumed by RecipeCreatorChatListener.
 * The handler is registered before the question is sent, so a quick answer does not reach public chat.
 */
internal fun RecipeCreatorGUI.prompt(player: Player, state: WizardState, field: WizardPrompt) {
    val request = field.request.replace(
        oldValue = "%professions%",
        newValue = villagerProfessionKeys.joinToString(", ")
    )

    awaitingInput[player.uniqueId] = { input ->
        if (field.accept(this, state, input.trim())) {
            openOptions(player, state)
        } else {
            player.sendMessage(field.error.formatEco())
            prompt(player, state, field)
        }
    }

    player.sendMessage(request.formatEco())
}

internal fun RecipeCreatorGUI.promptId(player: Player, state: WizardState) {
    val existingId = state.editingId

    if (existingId != null) {
        openPreview(player, state.toPendingRecipe(existingId))
    } else {
        awaitingInput[player.uniqueId] = { id ->
            val cleanId = id.lowercase().replace(oldValue = " ", newValue = "_").replace(invalidIdChars, "")
            val error = when {
                cleanId.isBlank() -> {
                    "&cID cannot be blank."
                }

                WorkstationRecipes.getByKey(NamespacedKey("ecocrafting", cleanId)) != null -> {
                    "&cRecipe '$cleanId' already exists."
                }

                else -> {
                    null
                }
            }

            if (error == null) {
                openPreview(player, state.toPendingRecipe(cleanId))
            } else {
                player.sendMessage(error.formatEco())
                promptId(player, state)
            }
        }

        player.sendMessage("&aType the recipe ID (lowercase, no spaces) in chat, or &ccancel &ato abort.".formatEco())
    }
}
