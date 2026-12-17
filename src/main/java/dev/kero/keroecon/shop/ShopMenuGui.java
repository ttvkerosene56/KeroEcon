package dev.kero.keroecon.shop;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;

public final class ShopMenuGui implements InventoryHolder {

    private final Inventory inv;
    private final List<ShopManager.Category> categories;

    public ShopMenuGui(ShopManager shop) {
        this.categories = shop.categories();
        this.inv = Bukkit.createInventory(this, 54, shop.mainTitle());
        ItemStack filler = filler();
        for (int i = 0; i < 54; i++) {
            inv.setItem(i, filler);
        }
        for (ShopManager.Category category : categories) {
            int slot = Math.max(0, Math.min(53, category.slot()));
            inv.setItem(slot, shop.categoryIcon(category));
        }
    }

    private ItemStack filler() {
        ItemStack item = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(" ");
            item.setItemMeta(meta);
        }
        return item;
    }

    public ShopManager.Category categoryAt(int slot) {
        for (ShopManager.Category category : categories) {
            if (category.slot() == slot) {
                return category;
            }
        }
        return null;
    }

    @Override
    public Inventory getInventory() {
        return inv;
    }
}
