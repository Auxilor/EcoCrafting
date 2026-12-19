package wiki.ecohub.ecocrafting.recipegui.ui.component

import wiki.ecohub.ecocrafting.EcoCraftingPlugin
import wiki.ecohub.game.sound.PlayableSound

internal fun configSound(plugin: EcoCraftingPlugin, key: String) =
    plugin.configYml.getSubsectionOrNull("sounds.$key")
        ?.let { PlayableSound.create(it) }
