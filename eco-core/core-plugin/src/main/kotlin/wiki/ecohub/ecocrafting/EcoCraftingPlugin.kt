package wiki.ecohub.ecocrafting

import org.bukkit.event.Listener
import org.bukkit.plugin.ServicePriority
import wiki.ecohub.config.ViolationContext
import wiki.ecohub.config.category.NativeConfigCategory
import wiki.ecohub.config.config
import wiki.ecohub.core.command.EcoCommand
import wiki.ecohub.core.command.reloadSubcommand
import wiki.ecohub.core.plugin.EcoPlugin
import wiki.ecohub.ecocrafting.api.EcoCraftingApi
import wiki.ecohub.ecocrafting.category.integration.CategoryLoader
import wiki.ecohub.ecocrafting.category.integration.CategoryRefresh
import wiki.ecohub.ecocrafting.category.service.CategoryService
import wiki.ecohub.ecocrafting.commands.cancelCommand
import wiki.ecohub.ecocrafting.commands.confirmCommand
import wiki.ecohub.ecocrafting.commands.createCommand
import wiki.ecohub.ecocrafting.commands.ecoCraftingCommand
import wiki.ecohub.ecocrafting.commands.editCommand
import wiki.ecohub.ecocrafting.commands.openCommand
import wiki.ecohub.ecocrafting.commands.openTradeCommand
import wiki.ecohub.ecocrafting.commands.recipeAccessCommand
import wiki.ecohub.ecocrafting.commands.resetLimitsCommand
import wiki.ecohub.ecocrafting.core.api.EcoCraftingServices
import wiki.ecohub.ecocrafting.core.error.LoadReport
import wiki.ecohub.ecocrafting.core.event.BukkitEventDispatcher
import wiki.ecohub.ecocrafting.core.persistence.PlayerDataKeys
import wiki.ecohub.ecocrafting.core.placeholders.PlaceholderRegistrar
import wiki.ecohub.ecocrafting.core.registry.ConfigDrivenRegistry
import wiki.ecohub.ecocrafting.crafting.integration.BrewingListener
import wiki.ecohub.ecocrafting.crafting.integration.CrafterBlockListener
import wiki.ecohub.ecocrafting.crafting.integration.CraftingTableListener
import wiki.ecohub.ecocrafting.crafting.integration.SmeltingListener
import wiki.ecohub.ecocrafting.crafting.integration.SmithingListener
import wiki.ecohub.ecocrafting.crafting.integration.StonecutterListener
import wiki.ecohub.ecocrafting.crafting.integration.WorkbenchListener
import wiki.ecohub.ecocrafting.crafting.service.BlockOwnerService
import wiki.ecohub.ecocrafting.effectssystem.EffectsSystemRegistrations
import wiki.ecohub.ecocrafting.limit.integration.CraftLimitPlaceholders
import wiki.ecohub.ecocrafting.limit.service.CraftCountStore
import wiki.ecohub.ecocrafting.limit.service.CraftLimitService
import wiki.ecohub.ecocrafting.recipe.integration.RecipeCapEnforcer
import wiki.ecohub.ecocrafting.recipe.integration.RecipeDiscoveryListener
import wiki.ecohub.ecocrafting.recipe.integration.RecipeLoader
import wiki.ecohub.ecocrafting.recipe.integration.VanillaRecipeScanner
import wiki.ecohub.ecocrafting.recipe.service.RecipeResolverService
import wiki.ecohub.ecocrafting.recipe.service.RecipeService
import wiki.ecohub.ecocrafting.recipe.service.RecipeVisibility
import wiki.ecohub.ecocrafting.recipegui.service.RecipeGuiServices
import wiki.ecohub.ecocrafting.recipegui.ui.RecipeCreatorChatListener
import wiki.ecohub.ecocrafting.recipegui.ui.RecipeCreatorGUI
import wiki.ecohub.ecocrafting.shop.service.ShopIntegrationService
import wiki.ecohub.ecocrafting.trade.service.TradeMerchantFactory
import wiki.ecohub.ecocrafting.trade.service.TradeSessionService
import wiki.ecohub.ecocrafting.unlock.integration.RecipeUnlockHolderProvider
import wiki.ecohub.ecocrafting.unlock.integration.RecipeUnlockListener
import wiki.ecohub.ecocrafting.unlock.service.RecipeUnlockService
import wiki.ecohub.ecocrafting.unlock.service.RecipeUnlockStore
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
    private val unlockService = RecipeUnlockService(RecipeUnlockStore(dataKeys), recipeService, BukkitEventDispatcher)
    private val recipeVisibility = RecipeVisibility(recipeService, unlockService, resolverService)
    private val categoryService = CategoryService(this, categoryRegistry, resolverService, recipeVisibility)
    private val categoryRefresh = CategoryRefresh(this, resolverService, vanillaRecipeScanner)

    private val recipeLoader = RecipeLoader(this, recipeService, recipeCapEnforcer, categoryService, report)
    private val recipeDiscoveryListener = RecipeDiscoveryListener(this, recipeService)

    private val craftLimitService = CraftLimitService(CraftCountStore(dataKeys), recipeService)
    private val unlockListener = RecipeUnlockListener(unlockService)
    private val effectsSystem = EffectsSystemRegistrations(recipeService, unlockService, craftLimitService)
    private val unlockHolderProvider = RecipeUnlockHolderProvider(this, recipeService, unlockService) {
        Effects.compile(
            listOf(config { "id" setTo effectsSystem.unlockCheck.id }),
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
        effectsSystem.register()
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
                    "count" to { recipeService.keys.size }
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
            recipeService.allMeta
                .groupingBy { it.displayType.name }
                .eachCount()
                .ifEmpty { null }
        },
        EcoMetricsChart.SingleLine("total_recipes") {
            recipeService.allMeta.size
        },
        EcoMetricsChart.AdvancedPie("recipes_give_result_item") {
            recipeService.allMeta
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
