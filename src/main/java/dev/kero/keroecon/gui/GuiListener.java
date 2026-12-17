package dev.kero.keroecon.gui;

import dev.kero.keroecon.KeroEconPlugin;
import dev.kero.keroecon.auction.AuctionGui;
import dev.kero.keroecon.shop.ShopGui;
import dev.kero.keroecon.shop.ShopMenuGui;
import dev.kero.keroecon.util.Msg;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;

public final class GuiListener implements Listener {

    private final KeroEconPlugin plugin;

    public GuiListener(KeroEconPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        var holder = event.getView().getTopInventory().getHolder();
        if (holder instanceof ShopMenuGui menu) {
            event.setCancelled(true);
            if (event.getClickedInventory() != event.getView().getTopInventory()
                    || !(event.getWhoClicked() instanceof Player player)) {
                return;
            }
            var category = menu.categoryAt(event.getRawSlot());
            if (category != null) {
                player.openInventory(new ShopGui(plugin.shop(), category, 0).getInventory());
            }
            return;
        }
        if (holder instanceof ShopGui shop) {
            event.setCancelled(true);
            if (event.getClickedInventory() != event.getView().getTopInventory()
                    || !(event.getWhoClicked() instanceof Player player)) {
                return;
            }
            int slot = event.getRawSlot();
            if (slot == ShopGui.SLOT_BACK) {
                player.openInventory(new ShopMenuGui(plugin.shop()).getInventory());
                return;
            }
            if (slot == ShopGui.SLOT_PREV) {
                player.openInventory(new ShopGui(plugin.shop(), shop.category(), shop.page() - 1).getInventory());
                return;
            }
            if (slot == ShopGui.SLOT_NEXT) {
                player.openInventory(new ShopGui(plugin.shop(), shop.category(), shop.page() + 1).getInventory());
                return;
            }
            var shopItem = shop.itemAt(slot);
            if (shopItem == null) {
                return;
            }
            if (!plugin.economy().withdraw(player, shopItem.price())) {
                Msg.send(player, "&cYou cannot afford &e" + Msg.money(shopItem.price()) + "&7.");
                return;
            }
            var leftover = player.getInventory().addItem(new org.bukkit.inventory.ItemStack(shopItem.material(), shopItem.amount()));
            leftover.values().forEach(rest -> player.getWorld().dropItemNaturally(player.getLocation(), rest));
            Msg.send(player, "Bought &e" + shopItem.amount() + "x "
                    + pretty(shopItem) + " &7for &e" + Msg.money(shopItem.price()) + "&7.");
            return;
        }
        if (holder instanceof AuctionGui gui) {
            event.setCancelled(true);
            if (event.getClickedInventory() != event.getView().getTopInventory()
                    || !(event.getWhoClicked() instanceof Player player)) {
                return;
            }
            int slot = event.getRawSlot();
            if (slot == AuctionGui.SLOT_BACK) {
                player.closeInventory();
                return;
            }
            if (slot == AuctionGui.SLOT_PREV || slot == AuctionGui.SLOT_NEXT) {
                int delta = slot == AuctionGui.SLOT_NEXT ? 1 : -1;
                if (gui.expiredView()) {
                    var listings = plugin.auction().expiredOf(player.getUniqueId());
                    player.openInventory(new AuctionGui(listings, true, "§8Your Expired Listings", gui.page() + delta).getInventory());
                } else {
                    String title = Msg.color(plugin.getConfig().getString("auction.browse-title", "&8Auction House"));
                    player.openInventory(new AuctionGui(plugin.auction().active(), false, title, gui.page() + delta).getInventory());
                }
                return;
            }
            var auction = gui.auctionAt(slot);
            if (auction == null) {
                return;
            }
            if (gui.expiredView()) {
                plugin.auction().claim(player, auction);
                return;
            }
            if (event.isShiftClick() && auction.seller().equals(player.getUniqueId())) {
                plugin.auction().cancel(player, auction);
                String title = Msg.color(plugin.getConfig().getString("auction.browse-title", "&8Auction House"));
                player.openInventory(new AuctionGui(plugin.auction().active(), false, title, gui.page()).getInventory());
                return;
            }
            if (plugin.auction().buy(player, auction)) {
                String title = Msg.color(plugin.getConfig().getString("auction.browse-title", "&8Auction House"));
                player.openInventory(new AuctionGui(plugin.auction().active(), false, title, gui.page()).getInventory());
            }
        }
    }

    private String pretty(dev.kero.keroecon.shop.ShopManager.ShopItem item) {
        return dev.kero.keroecon.shop.ShopManager.pretty(item.material().name());
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        var holder = event.getView().getTopInventory().getHolder();
        if (holder instanceof ShopMenuGui || holder instanceof ShopGui || holder instanceof AuctionGui) {
            event.setCancelled(true);
        }
    }
}
