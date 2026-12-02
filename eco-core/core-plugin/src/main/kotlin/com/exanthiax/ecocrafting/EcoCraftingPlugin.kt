package com.exanthiax.ecocrafting

import com.exanthiax.ecocrafting.api.EcoCraftingApi
import com.exanthiax.ecocrafting.api.EcoCraftingApiImpl
import com.exanthiax.ecocrafting.category.integration.CategoriesManagerImpl
import com.exanthiax.ecocrafting.category.integration.CategoryLoader
import com.exanthiax.ecocrafting.category.service.CategoryService
import com.exanthiax.ecocrafting.commands.cancelCommand
import com.exanthiax.ecocrafting.commands.confirmCommand
import com.exanthiax.ecocrafting.commands.createCommand
import com.exanthiax.ecocrafting.commands.ecoCraftingCommand
import com.exanthiax.ecocrafting.commands.editCommand
import com.exanthiax.ecocrafting.commands.openCommand
import com.exanthiax.ecocrafting.commands.openTradeCommand
import com.exanthiax.ecocrafting.commands.recipeAccessCommand
import com.exanthiax.ecocrafting.commands.resetLimitsCommand
import com.exanthiax.ecocrafting.core.persistence.PlayerDataKeys
import com.exanthiax.ecocrafting.crafting.integration.BrewingListener
import com.exanthiax.ecocrafting.crafting.integration.CrafterBlockListener
import com.exanthiax.ecocrafting.crafting.integration.CraftingTableListener
import com.exanthiax.ecocrafting.crafting.integration.SmeltingListener
import com.exanthiax.ecocrafting.crafting.integration.SmithingListener
import com.exanthiax.ecocrafting.crafting.integration.StonecutterListener
import com.exanthiax.ecocrafting.crafting.integration.WorkbenchListener
import com.exanthiax.ecocrafting.crafting.service.BlockOwnerService
import com.exanthiax.ecocrafting.libreforge.ConditionHasCraftsRemaining
import com.exanthiax.ecocrafting.libreforge.ConditionHasUnlockedRecipe
import com.exanthiax.ecocrafting.libreforge.EffectLockRecipe
import com.exanthiax.ecocrafting.libreforge.EffectRecipeUnlockCheck
import com.exanthiax.ecocrafting.libreforge.EffectUnlockRecipe
import com.exanthiax.ecocrafting.libreforge.FilterRecipe
import com.exanthiax.ecocrafting.libreforge.FilterWorkstation
import com.exanthiax.ecocrafting.libreforge.TriggerCraft
import com.exanthiax.ecocrafting.libreforge.TriggerRecipeLocked
import com.exanthiax.ecocrafting.libreforge.TriggerRecipeUnlocked
import com.exanthiax.ecocrafting.limit.integration.registerCraftLimitPlaceholders
import com.exanthiax.ecocrafting.limit.service.CraftLimitService
import com.exanthiax.ecocrafting.recipe.integration.RecipeCapEnforcer
import com.exanthiax.ecocrafting.recipe.integration.RecipeLoader
import com.exanthiax.ecocrafting.recipe.integration.VanillaRecipeScanner
import com.exanthiax.ecocrafting.recipe.service.RecipeResolverService
import com.exanthiax.ecocrafting.recipe.service.RecipeService
import com.exanthiax.ecocrafting.recipegui.service.RecipeGuiServices
import com.exanthiax.ecocrafting.recipegui.ui.RecipeCreatorChatListener
import com.exanthiax.ecocrafting.recipegui.ui.RecipeCreatorGUI
import com.exanthiax.ecocrafting.shop.service.ShopIntegrationService
import com.exanthiax.ecocrafting.trade.service.TradeMerchantFactory
import com.exanthiax.ecocrafting.trade.service.TradeSessionService
import com.exanthiax.ecocrafting.unlock.integration.RecipeUnlockHolderProvider
import com.exanthiax.ecocrafting.unlock.integration.RecipeUnlockListener
import com.exanthiax.ecocrafting.unlock.service.RecipeUnlockService
import org.bukkit.event.Listener
import org.bukkit.plugin.ServicePriority
import wiki.ecohub.config.ViolationContext
import wiki.ecohub.config.category.NativeConfigCategory
import wiki.ecohub.config.config
import wiki.ecohub.core.command.EcoCommand
import wiki.ecohub.core.command.reloadSubcommand
import wiki.ecohub.core.plugin.EcoPlugin
import wiki.ecohub.provider.metrics.EcoMetricsChart
import wiki.ecohub.rules.condition.Conditions
import wiki.ecohub.rules.effect.Effects
import wiki.ecohub.rules.filter.Filters
import wiki.ecohub.rules.holder.registerHolderProvider
import wiki.ecohub.rules.trigger.Triggers

class EcoCraftingPlugin : EcoPlugin() {
    private val dataKeys = PlayerDataKeys(this)

    private val recipeService = RecipeService(this)
    private val resolverService = RecipeResolverService(this, recipeService)
    private val recipeCapEnforcer = RecipeCapEnforcer()
    private val vanillaRecipeScanner = VanillaRecipeScanner()

    private val categoryLoader = CategoryLoader(resolverService, vanillaRecipeScanner)
    private val categoryService = CategoryService(this, categoryLoader, resolverService)
    private val categoriesManager = CategoriesManagerImpl(categoryLoader)

    private val recipeLoader = RecipeLoader(this, recipeService, recipeCapEnforcer, categoryLoader)

    private val unlockService = RecipeUnlockService(dataKeys, recipeService)
    private val craftLimitService = CraftLimitService(dataKeys, recipeService)
    private val unlockListener = RecipeUnlockListener(unlockService)
    private lateinit var unlockHolderProvider: RecipeUnlockHolderProvider

    // crafting slice - one listener per workstation type instead of one god-listener
    private val blockOwnerService = BlockOwnerService(this)
    private val craftingTableListener = CraftingTableListener(this, recipeService, unlockService, craftLimitService)
    private val smithingListener = SmithingListener(this, recipeService, unlockService, craftLimitService)
    private val stonecutterListener = StonecutterListener(this, recipeService, unlockService, craftLimitService)
    private val crafterBlockListener = CrafterBlockListener(this, recipeService, unlockService, craftLimitService, blockOwnerService)
    private val smeltingListener = SmeltingListener(this, recipeService, unlockService, craftLimitService, blockOwnerService)
    private val brewingListener = BrewingListener(this, recipeService, unlockService, craftLimitService, blockOwnerService)
    private val tradeSessionService = TradeSessionService()
    private val tradeMerchantFactory = TradeMerchantFactory(this, recipeService, unlockService, tradeSessionService)
    private val workbenchListener = WorkbenchListener(this, recipeService, unlockService, craftLimitService, tradeSessionService)

    private val shopIntegrationService = ShopIntegrationService(this)

    private val guiServices = RecipeGuiServices(this, recipeService, resolverService, unlockService, craftLimitService, shopIntegrationService)
    private val recipeCreatorGUI = RecipeCreatorGUI(this, guiServices)
    private val recipeCreatorChatListener = RecipeCreatorChatListener(this, recipeCreatorGUI)

    private val apiImpl = EcoCraftingApiImpl(categoriesManager, recipeService, unlockService, craftLimitService)

    override fun handleEnable() {
        EffectLockRecipe.recipeService = recipeService
        EffectLockRecipe.unlockService = unlockService
        EffectUnlockRecipe.recipeService = recipeService
        EffectUnlockRecipe.unlockService = unlockService
        EffectRecipeUnlockCheck.unlockService = unlockService
        ConditionHasUnlockedRecipe.recipeService = recipeService
        ConditionHasUnlockedRecipe.unlockService = unlockService
        ConditionHasCraftsRemaining.recipeService = recipeService
        FilterRecipe.recipeService = recipeService
        ConditionHasCraftsRemaining.limitService = craftLimitService

        Triggers.register(TriggerCraft)
        Triggers.register(TriggerRecipeUnlocked)
        Triggers.register(TriggerRecipeLocked)

        Effects.register(EffectUnlockRecipe)
        Effects.register(EffectLockRecipe)
        Effects.register(EffectRecipeUnlockCheck)
        Conditions.register(ConditionHasUnlockedRecipe)
        Conditions.register(ConditionHasCraftsRemaining)

        Filters.register(FilterWorkstation)
        Filters.register(FilterRecipe)

        brewingListener.registerBrewHook()
        shopIntegrationService.init()
        registerCraftLimitPlaceholders(this, recipeService, craftLimitService)
        unlockHolderProvider = RecipeUnlockHolderProvider(this, recipeService, unlockService) {
            Effects.compile(listOf(config { "id" to EffectRecipeUnlockCheck.id }), ViolationContext(this, "unlock-conditions"))
        }
        registerHolderProvider(unlockHolderProvider)

        server.servicesManager.register(
            EcoCraftingApi::class.java,
            apiImpl,
            this,
            ServicePriority.Normal
        )
    }

    override fun handleReload() {
        shopIntegrationService.init()
        val liveUnlockRecipes = recipeService.autoUnlockKeys().size
        if (unlockHolderProvider.isLive && liveUnlockRecipes > 50) {
            logger.warning("$liveUnlockRecipes recipes use live unlock checks. If you see lag, set unlock-conditions.live: false in config.yml.")
        }
    }

    override fun handleDisable() {
    }

    override fun loadConfigCategories(): List<NativeConfigCategory> {
        return listOf(
            categoryLoader,
            recipeLoader
        )
    }

    override fun loadPluginCommands(): List<EcoCommand> {
        return listOf(
            ecoCraftingCommand(categoryLoader, categoryService, guiServices) {
                reloadSubcommand(
                    "ecocrafting.command.reload",
                    "count" to { recipeService.allKeys().size }
                )
                openCommand(categoryLoader, categoryService, guiServices)
                openTradeCommand(recipeService, tradeMerchantFactory)
                createCommand(recipeCreatorGUI)
                editCommand(recipeCreatorGUI)
                recipeAccessCommand(name = "unlock", done = "Unlocked", recipeService = recipeService) { player, key ->
                    unlockService.unlock(player, key)
                }
                recipeAccessCommand(name = "lock", done = "Locked", recipeService = recipeService) { player, key ->
                    unlockService.lock(player, key)
                }
                resetLimitsCommand(recipeService, craftLimitService)
                confirmCommand(recipeCreatorGUI)
                cancelCommand(recipeCreatorGUI)
            }
        )
    }

    override fun loadListeners(): List<Listener> {
        return listOf(
            blockOwnerService,
            unlockListener,
            craftingTableListener,
            smithingListener,
            stonecutterListener,
            crafterBlockListener,
            smeltingListener,
            brewingListener,
            workbenchListener,
            tradeSessionService,
            recipeCreatorChatListener,
            recipeCreatorChatListener.chatListener()
        )
    }

    override fun getCustomCharts() = listOf(
        EcoMetricsChart.SimplePie("ecoshop_integration_enabled") {
            shopIntegrationService.isEnabled().toString()
        },
        EcoMetricsChart.SimplePie("ecoshop_auto_buy_enabled") {
            shopIntegrationService.isAutoBuyEnabled().toString()
        },
        EcoMetricsChart.SimplePie("plugin_version") {
            if (BuildConfig.FREE_VERSION) "Free" else "Premium"
        },
        EcoMetricsChart.AdvancedPie("recipes_per_workstation") {
            recipeService.allMeta()
                .groupingBy { it.displayType.name }
                .eachCount()
                .ifEmpty { null }
        },
        EcoMetricsChart.SingleLine("total_recipes") {
            recipeService.allMeta().size
        },
        EcoMetricsChart.AdvancedPie("recipes_give_result_item") {
            recipeService.allMeta()
                .groupingBy { it.giveResultItem.toString() }
                .eachCount()
                .ifEmpty { null }
        }
    )

    fun debug(message: String) {
        if (configYml.getBool("debug")) {
            logger.info("[debug] $message")
        }
    }
}
