package wiki.ecohub.ecocrafting.crafting.integration

import org.bukkit.Bukkit
import org.bukkit.Keyed
import org.bukkit.NamespacedKey
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.inventory.CraftItemEvent
import org.bukkit.event.inventory.PrepareItemCraftEvent
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.SmithingInventory
import org.bukkit.inventory.StonecutterInventory
import wiki.ecohub.ecocrafting.EcoCraftingPlugin
import wiki.ecohub.ecocrafting.api.event.CustomCraftEvent
import wiki.ecohub.ecocrafting.crafting.service.CraftingChecks
import wiki.ecohub.ecocrafting.crafting.service.fireCraftEffects
import wiki.ecohub.ecocrafting.crafting.service.priceAffordableAmount
import wiki.ecohub.ecocrafting.effectssystem.triggers.TriggerCraft
import wiki.ecohub.ecocrafting.limit.service.CraftLimitService
import wiki.ecohub.ecocrafting.recipe.model.EcoCraftingMeta
import wiki.ecohub.ecocrafting.recipe.service.RecipeService
import wiki.ecohub.ecocrafting.unlock.service.RecipeUnlockService
import wiki.ecohub.game.entity.player.giveOrDrop
import wiki.ecohub.game.item.locationOrNull
import wiki.ecohub.modules.recipe.workstation.CrafterRecipe
import wiki.ecohub.modules.recipe.workstation.WorkstationRecipes

/**
 * Eco registers a crafting recipe's Bukkit twin with material-only ingredients, so recipes
 * that differ only by which custom item a part tests for (several player_head-backed
 * EcoItems, say) collapse onto one Bukkit recipe and CraftItemEvent can name any of them.
 * The grid is the authority, so only trust the event's key when the two agree; a
 * disagreement drops back to the matrix match, which takes the craft over manually.
 */
internal fun trustedEventRecipe(fromEvent: CrafterRecipe?, fromGrid: CrafterRecipe?): CrafterRecipe? =
    fromEvent?.takeIf { fromGrid == null || it.key == fromGrid.key }

internal fun craftedItemAmount(outputAmount: Int, crafts: Int): Int = outputAmount * crafts

internal fun takesOverCraft(needsTakeover: Boolean, meta: EcoCraftingMeta): Boolean =
    (needsTakeover || meta.supportCrafter || meta.hasCraftLimit) && meta.giveResultItem

private fun ItemStack.addLore(lines: List<String>) {
    val itemMeta = itemMeta

    if (itemMeta != null) {
        itemMeta.lore = itemMeta.lore.orEmpty() + lines
        this.itemMeta = itemMeta
    }
}

private fun findCraftingTableRecipe(matrix: Array<out ItemStack?>): CrafterRecipe? =
    WorkstationRecipes.getAll(CrafterRecipe::class.java)
        .firstOrNull { recipe ->
            if (recipe.isShapeless) {
                shapelessMatch(recipe, matrix)
            } else {
                shapedMatch(recipe, matrix)
            }
        }

private fun shapedMatch(recipe: CrafterRecipe, matrix: Array<out ItemStack?>): Boolean =
    matrix.size == recipe.parts.size &&
        recipe.parts.zip(matrix.toList()).all { (part, slot) ->
            part?.matches(slot) ?: (slot == null || slot.type.isAir)
        }

private fun shapelessMatch(recipe: CrafterRecipe, matrix: Array<out ItemStack?>): Boolean {
    val required = recipe.parts.filterNotNull().toMutableList()
    val present = matrix.filter { it != null && !it.type.isAir }

    return required.size == present.size &&
        present.all { slot ->
            val index = required.indexOfFirst { it.matches(slot) }

            if (index >= 0) {
                required.removeAt(index)
            }

            index >= 0
        }
}

private fun consumeCraftingGrid(event: CraftItemEvent, amount: Int) {
    val matrix = event.inventory.matrix

    for (slot in matrix.indices) {
        val stack = matrix[slot]

        if (stack != null && !stack.type.isAir) {
            val remaining = stack.amount - amount
            matrix[slot] = if (remaining <= 0) null else stack.apply { this.amount = remaining }
        }
    }

    event.inventory.matrix = matrix
}

/**
 * Crafting table / Crafter block craft handling. CraftItemEvent is authoritative here
 * (topInventory really is a CraftingInventory), unlike the stonecutter/smithing table
 * where it's only an informational event and the real gate is an InventoryClickEvent -
 * see StonecutterListener/SmithingListener. The type guard in onCraft is just defensive.
 *
 * `handleCraft`: Fall back to matrix match when a vanilla recipe fires first (same shape/material),
 * then to the fully-normalized base key - this last step catches a rotated symmetry
 * variant fired under its `_displayed`/`_crafter` key, whose rotated matrix won't
 * match the base orientation above. It routes through the manual-takeover path
 * (needsTakeover stays true) just like the base recipe, so it can't skip the
 * lock/price/condition checks below.
 *
 * support-crafter recipes also register a second, ambiguous Bukkit recipe
 * (RecipeChoice.ExactChoice on the same shape) so the vanilla Crafter block
 * can match them. That duplicate breaks vanilla's own shift-click "craft all"
 * repeat loop at a normal crafting table, so those recipes always take over
 * the craft manually instead of trusting the vanilla native path.
 *
 * `craft`: Vanilla would craft all that is possible, so making fewer takes over too.
 * Claim the event before dispatching, so the trigger's own vanilla CraftItemEvent
 * handler doesn't fire `craft` a second time for this same craft.
 */
class CraftingTableListener(
    private val plugin: EcoCraftingPlugin,
    private val recipeService: RecipeService,
    private val unlockService: RecipeUnlockService,
    private val limitService: CraftLimitService
) : Listener {
    private val checks = CraftingChecks(plugin, unlockService, limitService)

    @EventHandler(priority = EventPriority.HIGHEST)
    fun onPrepareCraft(event: PrepareItemCraftEvent) {
        val recipe = findCraftingTableRecipe(event.inventory.matrix) ?: return
        val output = recipe.output?.clone() ?: return
        val player = event.view.player as? Player
        val lockedMeta = recipeService.getMeta(recipe.key)?.takeIf { it.showWhenLocked }

        if (player != null && lockedMeta != null && unlockService.isLocked(player, recipe.key, lockedMeta)) {
            output.addLore(lockedMeta.lockedLore)
        }

        event.inventory.result = output
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    fun onCraft(event: CraftItemEvent) {
        val topInventory = event.view.topInventory
        val isCraftingTable = topInventory !is StonecutterInventory && topInventory !is SmithingInventory
        val player = event.whoClicked as? Player
        val recipeKey = (event.recipe as? Keyed)?.key

        if (isCraftingTable && player != null && recipeKey != null) {
            handleCraft(event, player, recipeKey)
        }
    }

    private fun handleCraft(event: CraftItemEvent, player: Player, recipeKey: NamespacedKey) {
        val matrixMatch = findCraftingTableRecipe(event.inventory.matrix)
        val directMatch = trustedEventRecipe(
            fromEvent = WorkstationRecipes.getByKey(recipeService.variants.baseKeyFor(recipeKey)) as? CrafterRecipe,
            fromGrid = matrixMatch
        )
        val recipe = directMatch
            ?: matrixMatch
            ?: WorkstationRecipes.getByKey(recipeService.resolveBaseKey(recipeKey)) as? CrafterRecipe
        val meta = recipe?.let { recipeService.getMeta(it.key) }

        if (recipe != null && meta != null) {
            if (checks.allows(player, recipe, meta)) {
                craft(event, recipe, meta, needsTakeover = directMatch == null)
            } else {
                deny(event, player, recipe, meta)
            }
        }
    }

    private fun deny(event: CraftItemEvent, player: Player, recipe: CrafterRecipe, meta: EcoCraftingMeta) {
        event.isCancelled = true

        if (meta.showWhenLocked && unlockService.isLocked(player, recipe.key, meta)) {
            val lockedOutput = recipe.output?.clone()

            if (lockedOutput != null) {
                lockedOutput.addLore(meta.lockedLore)
                event.inventory.result = lockedOutput
            }
        }

        plugin.scheduler.onEntity(player).run { player.updateInventory() }
    }

    private fun craft(event: CraftItemEvent, recipe: CrafterRecipe, meta: EcoCraftingMeta, needsTakeover: Boolean) {
        val player = event.whoClicked as Player
        val output = recipe.output ?: return
        val possible = calculateCraftAmount(plugin, event, maxCraftsFromGrid(event.inventory.matrix))
        val amount = priceAffordableAmount(
            player,
            meta.price,
            minOf(a = possible, b = limitService.craftsAllowed(player, recipe.key, meta))
        ).coerceAtLeast(1)
        val item = output.clone()
        item.amount = craftedItemAmount(outputAmount = item.amount, crafts = amount)

        val customEvent = CustomCraftEvent(player, recipe.key, item, amount)
        Bukkit.getPluginManager().callEvent(customEvent)

        if (customEvent.isCancelled) {
            event.isCancelled = true
            return
        }

        val tookOver = takesOverCraft(needsTakeover || amount < possible, meta)
        meta.price.pay(player, amount.toDouble())

        if (tookOver || !meta.giveResultItem) {
            event.isCancelled = true
            consumeCraftingGrid(event, amount)
        }

        if (tookOver) {
            giveCraftedItem(event, player, item)
        }

        limitService.record(player, recipe.key, meta, amount)
        TriggerCraft.markDispatched(event)
        meta.fireCraftEffects(player, recipe, item, amount, event.view.topInventory.locationOrNull?.block)
    }

    private fun giveCraftedItem(event: CraftItemEvent, player: Player, item: ItemStack) {
        val cursor = event.cursor

        when {
            event.isShiftClick -> {
                player.giveOrDrop(item)
            }

            cursor == null || cursor.type.isAir -> {
                player.setItemOnCursor(item)
            }

            cursor.isSimilar(item) && cursor.amount + item.amount <= item.maxStackSize -> {
                cursor.amount += item.amount
                player.setItemOnCursor(cursor)
            }

            else -> {
                player.giveOrDrop(item)
            }
        }
    }
}
