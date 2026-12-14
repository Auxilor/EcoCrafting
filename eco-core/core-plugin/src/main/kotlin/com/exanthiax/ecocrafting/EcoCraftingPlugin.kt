package com.exanthiax.ecocrafting

import com.exanthiax.ecocrafting.api.EcoCraftingApi
import com.exanthiax.ecocrafting.category.integration.CategoryLoader
import com.exanthiax.ecocrafting.category.integration.CategoryRefresh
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
import com.exanthiax.ecocrafting.core.api.EcoCraftingServices
import com.exanthiax.ecocrafting.core.error.LoadReport
import com.exanthiax.ecocrafting.core.event.BukkitEventDispatcher
import com.exanthiax.ecocrafting.core.persistence.PlayerDataKeys
import com.exanthiax.ecocrafting.core.placeholders.PlaceholderRegistrar
import com.exanthiax.ecocrafting.core.registry.ConfigDrivenRegistry
import com.exanthiax.ecocrafting.crafting.integration.BrewingListener
import com.exanthiax.ecocrafting.crafting.integration.CrafterBlockListener
import com.exanthiax.ecocrafting.crafting.integration.CraftingTableListener
import com.exanthiax.ecocrafting.crafting.integration.SmeltingListener
import com.exanthiax.ecocrafting.crafting.integration.SmithingListener
import com.exanthiax.ecocrafting.crafting.integration.StonecutterListener
import com.exanthiax.ecocrafting.crafting.integration.WorkbenchListener
import com.exanthiax.ecocrafting.crafting.service.BlockOwnerService
import com.exanthiax.ecocrafting.libreforge.LibreforgeRegistrations
import com.exanthiax.ecocrafting.limit.integration.CraftLimitPlaceholders
import com.exanthiax.ecocrafting.limit.service.CraftCountStore
import com.exanthiax.ecocrafting.limit.service.CraftLimitService
import com.exanthiax.ecocrafting.recipe.integration.RecipeCapEnforcer
import com.exanthiax.ecocrafting.recipe.integration.RecipeDiscoveryListener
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
import com.exanthiax.ecocrafting.unlock.service.RecipeUnlockStore
import org.bukkit.event.Listener
import org.bukkit.plugin.ServicePriority
import wiki.ecohub.config.ViolationContext
import wiki.ecohub.config.category.NativeConfigCategory
import wiki.ecohub.config.config
import wiki.ecohub.core.command.EcoCommand
import wiki.ecohub.core.command.reloadSubcommand
import wiki.ecohub.core.plugin.EcoPlugin
import wiki.ecohub.provider.metrics.EcoMetricsChart
import wiki.ecohub.rules.effect.Effects
import wiki.ecohub.rules.holder.registerHolderProvider

class EcoCraftingPlugin : EcoPlugin() {
    private val report = LoadReport().apply { quiet = true }
    private val placeholderRegistrar = PlaceholderRegistrar(this)
    private val dataKeys = PlayerDataKeys(this)

    private val recipeService = RecipeService(this)
    private val resolverService = RecipeResolverService(this, recipeService)
    private val recipeCapEnforcer = RecipeCapEnforcer()
    private val vanillaRecipeScanner = VanillaRecipeScanner()

    private val categoryLoader = CategoryLoader()
    private val categoryRegistry = ConfigDrivenRegistry(
        id = "category",
        directory = "categories",
        displayName = "categories",
        loader = categoryLoader,
        report = report,
        onBeforeReload = {
            categoryLoader.reset()
            resolverService.clearCache()
        }
    )
    private val categoryService = CategoryService(this, categoryRegistry, resolverService)
    private val categoryRefresh = CategoryRefresh(this, resolverService, vanillaRecipeScanner)

    private val recipeLoader = RecipeLoader(this, recipeService, recipeCapEnforcer, categoryService, report)
    private val recipeDiscoveryListener = RecipeDiscoveryListener(this, recipeService)

    private val unlockService = RecipeUnlockService(RecipeUnlockStore(dataKeys), recipeService, BukkitEventDispatcher)
    private val craftLimitService = CraftLimitService(CraftCountStore(dataKeys), recipeService)
    private val unlockListener = RecipeUnlockListener(unlockService)
    private val libreforge = LibreforgeRegistrations(recipeService, unlockService, craftLimitService)
    private val unlockHolderProvider = RecipeUnlockHolderProvider(this, recipeService, unlockService) {
        Effects.compile(
            listOf(config { "id" to libreforge.unlockCheck.id }),
            ViolationContext(this, "unlock-conditions")
        )
    }

    // crafting slice - one listener per workstation type instead of one god-listener
    private val blockOwnerService = BlockOwnerService(this)
    private val craftingTableListener = CraftingTableListener(this, recipeService, unlockService, craftLimitService)
    private val smithingListener = SmithingListener(this, recipeService, unlockService, craftLimitService)
    private val stonecutterListener = StonecutterListener(this, recipeService, unlockService, craftLimitService)
    private val crafterBlockListener = CrafterBlockListener(
        this,
        recipeService,
        unlockService,
        craftLimitService,
        blockOwnerService
    )
    private val smeltingListener = SmeltingListener(
        this,
        recipeService,
        unlockService,
        craftLimitService,
        blockOwnerService
    )
    private val brewingListener = BrewingListener(
        this,
        recipeService,
        unlockService,
        craftLimitService,
        blockOwnerService
    )
    private val tradeSessionService = TradeSessionService()
    private val tradeMerchantFactory = TradeMerchantFactory(this, recipeService, unlockService, tradeSessionService)
    private val workbenchListener = WorkbenchListener(
        this,
        recipeService,
        unlockService,
        craftLimitService,
        tradeSessionService
    )

    private val shopIntegrationService = ShopIntegrationService(this)

    private val guiServices = RecipeGuiServices(
        this,
        recipeService,
        resolverService,
        unlockService,
        craftLimitService,
        shopIntegrationService
    )
    private val recipeCreatorGUI = RecipeCreatorGUI(this, guiServices)
    private val recipeCreatorChatListener = RecipeCreatorChatListener(this, recipeCreatorGUI)

    private val api = EcoCraftingServices(categoryService, recipeService, unlockService, craftLimitService)

    override fun handleEnable() {
        libreforge.register()
        brewingListener.registerBrewHook()
        shopIntegrationService.init()
        registerHolderProvider(unlockHolderProvider)

        server.servicesManager.register(EcoCraftingApi::class.java, api, this, ServicePriority.Normal)
    }

    override fun handleReload() {
        categoryRefresh.refresh(categoryService.getCategories())
        shopIntegrationService.init()
        recipeDiscoveryListener.discoverForOnlinePlayers()
        placeholderRegistrar.registerAll(listOf(CraftLimitPlaceholders(recipeService, craftLimitService)))
        unlockHolderProvider.warnIfHeavy()

        if (!report.quiet) {
            logger.info(report.summary())
        }
        report.reset()
    }

    override fun handleAfterLoad() {
        report.quiet = false
    }

    override fun loadConfigCategories(): List<NativeConfigCategory> = listOf(categoryRegistry, recipeLoader)

    override fun loadPluginCommands(): List<EcoCommand> {
        return listOf(
            ecoCraftingCommand(categoryService, guiServices) {
                reloadSubcommand(
                    "ecocrafting.command.reload",
                    "count" to { recipeService.allKeys().size }
                )
                openCommand(categoryService, guiServices)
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
            recipeCreatorChatListener.chatListener(),
            recipeDiscoveryListener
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
