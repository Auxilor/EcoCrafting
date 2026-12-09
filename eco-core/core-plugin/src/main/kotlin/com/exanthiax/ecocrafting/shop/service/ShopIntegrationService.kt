package com.exanthiax.ecocrafting.shop.service

import com.exanthiax.ecocrafting.BuildConfig
import com.exanthiax.ecocrafting.EcoCraftingPlugin
import com.willfp.ecoshop.shop.BuyStatus
import com.willfp.ecoshop.shop.BuyType
import com.willfp.ecoshop.shop.ShopItem
import com.willfp.ecoshop.shop.shopItem
import org.bukkit.Bukkit
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack

// Optional EcoShop integration boundary. Keep all direct EcoShop calls here so
// weekly EcoShop API changes are isolated.
class ShopIntegrationService(private val plugin: EcoCraftingPlugin) {
    @Volatile
    private var pluginAvailable = false

    @Volatile
    private var configEnabled = false

    @Volatile
    private var showPrices = true

    @Volatile
    private var autoBuy = false

    @Volatile
    private var requireShiftClick = true

    fun init() {
        pluginAvailable = Bukkit.getPluginManager().isPluginEnabled("EcoShop")

        if (ShopIntegrationPolicy.shouldLogUpsell(BuildConfig.FREE_VERSION, pluginAvailable)) {
            plugin.logger.warning("EcoShop was found, but shop integration is a premium-only feature.")
            plugin.logger.warning("Purchase the full version of EcoCrafting to enable it!")
        }

        if (!ShopIntegrationPolicy.isIntegrationAllowed(BuildConfig.FREE_VERSION)) {
            configEnabled = false
            return
        }

        configEnabled = plugin.configYml.getBool("shop-integration.enabled")
        showPrices = plugin.configYml.getBool("shop-integration.show-prices")
        autoBuy = plugin.configYml.getBool("shop-integration.auto-buy-missing-materials")
        requireShiftClick = plugin.configYml.getBool("shop-integration.require-shift-click")

        when {
            pluginAvailable && configEnabled -> plugin.logger.info("EcoShop integration enabled")
            pluginAvailable -> plugin.logger.info("EcoShop found but integration disabled in config")
        }
    }

    fun isEnabled(): Boolean = pluginAvailable && configEnabled

    fun shouldShowPrices(): Boolean = isEnabled() && showPrices

    fun isAutoBuyEnabled(): Boolean = isEnabled() && autoBuy

    fun canAutoBuy(shiftClick: Boolean): Boolean = isAutoBuyEnabled() && (!requireShiftClick || shiftClick)

    fun getMaterialShopInfo(player: Player, material: ItemStack, amountNeeded: Int): MaterialShopInfo? {
        val shopItem = if (isEnabled() && amountNeeded > 0) {
            material.clone().apply { amount = 1 }.shopItem?.takeIf { it.isBuyable }
        } else {
            null
        }
        val price = shopItem?.buyPrice

        return if (shopItem != null && price != null) {
            val purchaseTimes = shopItem.getPurchaseTimesFor(amountNeeded)
            val status = shopItem.getBuyStatus(player, purchaseTimes, BuyType.NORMAL)

            MaterialShopInfo(
                amountNeeded = amountNeeded,
                canAfford = status == BuyStatus.ALLOW,
                canBuy = status == BuyStatus.ALLOW,
                status = status.name,
                priceDisplay = price.getDisplay(
                    player,
                    purchaseTimes * shopItem.getEffectiveBuyMultiplier(BuyType.NORMAL, player)
                )
            )
        } else {
            null
        }
    }

    /**
     * EcoShop's buy() has no transactional rollback, so buy each item
     * independently and report which succeeded.
     */
    fun purchaseMaterials(player: Player, materials: List<Pair<ItemStack, Int>>): PurchaseResult {
        if (!isEnabled() || !autoBuy) {
            return PurchaseResult(false, plugin.langYml.getString("messages.failed-reason.shop-auto-buy-disabled"))
        }

        val plan = planPurchases(player, materials)

        return when {
            plan.unavailable.isNotEmpty() -> {
                PurchaseResult(false, itemsMessage("messages.failed-reason.shop-unavailable", plan.unavailable))
            }

            plan.unaffordable.isNotEmpty() -> {
                PurchaseResult(false, itemsMessage("messages.failed-reason.shop-cannot-afford", plan.unaffordable))
            }

            else -> {
                buyAll(player, plan.purchases)
            }
        }
    }

    private fun planPurchases(player: Player, materials: List<Pair<ItemStack, Int>>): PurchasePlan {
        val purchases = mutableListOf<Purchase>()
        val unavailable = mutableListOf<String>()
        val unaffordable = mutableListOf<String>()

        for ((material, amount) in materials.filter { (_, amount) -> amount > 0 }) {
            val name = material.type.name
            val shopItem = material.clone().apply { this.amount = 1 }.shopItem?.takeIf { it.isBuyable }
            val purchaseTimes = shopItem?.getPurchaseTimesFor(amount)
            val status = purchaseTimes?.let { shopItem.getBuyStatus(player, it, BuyType.NORMAL) }

            when {
                shopItem == null || purchaseTimes == null || status == null -> unavailable += name
                status == BuyStatus.ALLOW -> purchases += Purchase(shopItem, purchaseTimes, name)
                status == BuyStatus.CANNOT_AFFORD -> unaffordable += "$name x$amount"
                else -> unavailable += "$name (${status.name})"
            }
        }

        return PurchasePlan(purchases, unavailable, unaffordable)
    }

    private fun buyAll(player: Player, purchases: List<Purchase>): PurchaseResult {
        val purchased = mutableListOf<String>()
        val failed = mutableListOf<String>()

        for (purchase in purchases) {
            try {
                purchase.shopItem.buy(player, purchase.times, BuyType.NORMAL)
                purchased += purchase.name
            } catch (e: Exception) {
                failed += purchase.name
                plugin.logger.warning("Failed to buy '${purchase.name}' for ${player.name}: ${e.message ?: e}")
            }
        }

        return when {
            failed.isEmpty() -> {
                PurchaseResult(true, "", purchased = purchased)
            }

            purchased.isEmpty() -> {
                PurchaseResult(false, itemsMessage("messages.failed-reason.shop-purchase-failed", failed))
            }

            else -> {
                PurchaseResult(
                    false,
                    plugin.langYml.getFormattedString("messages.failed-reason.shop-purchase-partial")
                        .replace(oldValue = "%purchased%", newValue = purchased.joinToString(", "))
                        .replace(oldValue = "%failed%", newValue = failed.joinToString(", ")),
                    partial = true,
                    purchased = purchased
                )
            }
        }
    }

    private fun itemsMessage(path: String, items: List<String>): String =
        plugin.langYml.getFormattedString(path).replace(oldValue = "%items%", newValue = items.joinToString(", "))

    private fun ShopItem.getPurchaseTimesFor(amountNeeded: Int): Int {
        val buyAmount = this.buyAmount.coerceAtLeast(1)
        return ((amountNeeded + buyAmount - 1) / buyAmount).coerceAtLeast(1)
    }
}

private class Purchase(val shopItem: ShopItem, val times: Int, val name: String)

private class PurchasePlan(
    val purchases: List<Purchase>,
    val unavailable: List<String>,
    val unaffordable: List<String>
)

data class MaterialShopInfo(
    val amountNeeded: Int,
    val canAfford: Boolean,
    val canBuy: Boolean,
    val status: String,
    val priceDisplay: String
)

data class PurchaseResult(
    val success: Boolean,
    val message: String,
    val partial: Boolean = false,
    val purchased: List<String> = emptyList()
)
