package wiki.ecohub.ecocrafting.effectssystem.triggers

import wiki.ecohub.rules.trigger.Trigger
import wiki.ecohub.rules.trigger.TriggerParameter

object TriggerRecipeLocked : Trigger("recipe_locked") {
    override val description = "Fires when a custom recipe is locked for the player."

    override val categories = setOf("crafting")

    override val parameters = setOf(
        TriggerParameter.PLAYER,
        TriggerParameter.TEXT
    )
}
