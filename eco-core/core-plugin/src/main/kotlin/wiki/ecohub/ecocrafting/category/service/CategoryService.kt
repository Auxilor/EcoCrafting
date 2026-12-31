package wiki.ecohub.ecocrafting.category.service

import wiki.ecohub.ecocrafting.EcoCraftingPlugin
import wiki.ecohub.ecocrafting.api.category.CategoriesManager
import wiki.ecohub.ecocrafting.api.category.Category
import wiki.ecohub.ecocrafting.category.model.CategoryStack
import wiki.ecohub.ecocrafting.category.model.RecipeCategory
import wiki.ecohub.ecocrafting.core.registry.ConfigDrivenRegistry
import wiki.ecohub.ecocrafting.recipe.service.RecipeResolverService
import wiki.ecohub.ecocrafting.recipe.service.RecipeVisibility
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack

// Orchestration for category browsing: which items a player sees and can craft.
// The category itself (category/model/RecipeCategory) is data-only; this is the behaviour.
class CategoryService(
    private val plugin: EcoCraftingPlugin,
    private val categories: ConfigDrivenRegistry<RecipeCategory>,
    private val resolverService: RecipeResolverService,
    private val visibility: RecipeVisibility
) : CategoriesManager {
    override fun getCategory(id: String): RecipeCategory? = categories.find(id)

    override fun getCategories(): List<RecipeCategory> = categories.all().toList()

    override fun getVisibleItems(player: Player, category: Category): List<ItemStack> =
        getCategory(category.id)?.let { getMemberItemsRecipes(it, player) }.orEmpty()

    override fun canCraft(player: Player, itemStack: ItemStack): Boolean = resolverService.canCraft(player, itemStack)

    fun getMemberItemsRecipes(category: RecipeCategory, player: Player): List<ItemStack> {
        val filterNoRecipe = !plugin.configYml.getBool("show-items-without-recipes")
        val configured = category.items.mapNotNull { filterConfiguredItem(player, it, filterNoRecipe) }
        val extra = category.extraItemStacks().filter { itemStack ->
            (!filterNoRecipe || resolverService.hasAnyRecipe(itemStack)) &&
                visibility.isVisible(player, itemStack) &&
                canCraft(player, itemStack)
        }
        return configured + extra
    }

    private fun filterConfiguredItem(player: Player, stack: CategoryStack, filterNoRecipe: Boolean): ItemStack? {
        val itemStack = stack.item.getItem()
        if (filterNoRecipe && !resolverService.hasAnyRecipe(itemStack) || !visibility.isVisible(player, itemStack)) {
            return null
        }

        return if (canCraft(player, itemStack)) {
            itemStack
        } else if (stack.displayNoPerm) {
            stack.noPermItem ?: lockedFallback(itemStack)
        } else {
            null
        }
    }

    private fun lockedFallback(item: ItemStack): ItemStack = item.clone().apply { amount = 1 }
}
