package wiki.ecohub.ecocrafting.recipegui.service

import wiki.ecohub.ecocrafting.limit.model.UNLIMITED
import org.bukkit.inventory.ItemStack

/**
 * What the ingredient and output screens pass between each other before the options
 * screen has a [WizardState] to edit.
 *
 * [state] is the options already chosen, carried back through the earlier screens so
 * stepping back doesn't lose them.
 */
data class WizardDraft(
    val typeKey: String,
    val parts: Map<Int, ItemStack> = emptyMap(),
    val output: ItemStack? = null,
    val shapeless: Boolean = false,
    val symmetry: Boolean = false,
    val supportCrafter: Boolean = false,
    val editingId: String? = null,
    val editingPermission: String? = null,
    val state: WizardState? = null
)

class WizardState(draft: WizardDraft, val output: ItemStack) {
    val typeKey: String = draft.typeKey
    val parts: Map<Int, ItemStack> = draft.parts
    val editingId: String? = draft.editingId
    val editingPermission: String? = draft.editingPermission
    var shapeless: Boolean = draft.shapeless
    var symmetry: Boolean = draft.symmetry
    var supportCrafter: Boolean = draft.supportCrafter
    var cookTime: Int? = null
    var experience: Double = 0.0
    var profession: String = ""
    var minLevel: Int = 0
    var chance: Double = 100.0
    var wanderingTrader: Boolean = false
    var villagerXp: Int = 0
    var permission: String = editingPermission.orEmpty()
    var category: String = ""
    var lockedByDefault: Boolean = false
    var showWhenLocked: Boolean = false
    var repairCost: Int = 1
    var brewTime: Int? = null
    var fuelCost: Int? = null
    var requiredFuel: String = ""
    var giveResultItem: Boolean = true
    var playerCraftLimit: Int = UNLIMITED
    var globalCraftLimit: Int = UNLIMITED

    /** This state's ingredients and output, for stepping back to the earlier screens. */
    fun toDraft(): WizardDraft = WizardDraft(
        typeKey = typeKey,
        parts = parts,
        output = output,
        shapeless = shapeless,
        symmetry = symmetry,
        supportCrafter = supportCrafter,
        editingId = editingId,
        editingPermission = editingPermission,
        state = this
    )

    /**
     * Takes the options chosen in [other], once the output screen has rebuilt the state.
     * The shape flags are not carried over.
     */
    fun copyOptionsFrom(other: WizardState) {
        cookTime = other.cookTime
        experience = other.experience
        profession = other.profession
        minLevel = other.minLevel
        chance = other.chance
        wanderingTrader = other.wanderingTrader
        villagerXp = other.villagerXp
        permission = other.permission
        category = other.category
        lockedByDefault = other.lockedByDefault
        showWhenLocked = other.showWhenLocked
        repairCost = other.repairCost
        brewTime = other.brewTime
        fuelCost = other.fuelCost
        requiredFuel = other.requiredFuel
        giveResultItem = other.giveResultItem
        playerCraftLimit = other.playerCraftLimit
        globalCraftLimit = other.globalCraftLimit
    }

    fun toPendingRecipe(id: String) = PendingRecipe(
        typeKey = typeKey,
        parts = parts,
        output = output,
        shapeless = shapeless,
        symmetry = symmetry,
        supportCrafter = supportCrafter,
        cookTime = cookTime,
        experience = experience,
        profession = profession,
        minLevel = minLevel,
        chance = chance,
        wanderingTrader = wanderingTrader,
        villagerXp = villagerXp,
        id = id,
        permission = permission,
        category = category,
        lockedByDefault = lockedByDefault,
        showWhenLocked = showWhenLocked,
        repairCost = repairCost,
        brewTime = brewTime,
        fuelCost = fuelCost,
        requiredFuel = requiredFuel,
        giveResultItem = giveResultItem,
        playerCraftLimit = playerCraftLimit,
        globalCraftLimit = globalCraftLimit
    )
}

data class PendingRecipe(
    val typeKey: String,
    val parts: Map<Int, ItemStack>,
    val output: ItemStack,
    val shapeless: Boolean,
    val symmetry: Boolean,
    val supportCrafter: Boolean,
    val cookTime: Int?,
    val experience: Double,
    val profession: String,
    val minLevel: Int,
    val chance: Double,
    val wanderingTrader: Boolean,
    val villagerXp: Int,
    val id: String,
    val permission: String,
    val category: String,
    val lockedByDefault: Boolean,
    val showWhenLocked: Boolean,
    val repairCost: Int,
    val brewTime: Int?,
    val fuelCost: Int? = null,
    val requiredFuel: String = "",
    val giveResultItem: Boolean = true,
    val playerCraftLimit: Int = UNLIMITED,
    val globalCraftLimit: Int = UNLIMITED
)
