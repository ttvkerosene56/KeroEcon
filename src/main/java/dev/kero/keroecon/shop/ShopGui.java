package dev.kero.keroecon.shop;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class ShopGui implements InventoryHolder {

    public static final int SLOT_PREV = 45;
    public static final int SLOT_BACK = 49;
    public static final int SLOT_NEXT = 53;

    private final Inventory inv;
    private final ShopManager.Category category;
    private final int page;
    private final int pages;
    private final Map<Integer, ShopManager.ShopItem> slots = new HashMap<>();

    public ShopGui(ShopManager shop, ShopManager.Category category, int page) {
        this.category = category;
        int size = category.items().size();
        this.pages = Math.max(1, (size + 44) / 45);
        this.page = Math.max(0, Math.min(page, pages - 1));
        String title = shop.categoryTitle(category);
        if (pages > 1) {
            title = title + " &8(" + (this.page + 1) + "/" + pages + ")";
        }
        this.inv = Bukkit.createInventory(this, 54, title);
        for (int i = 0; i < 54; i++) {
            inv.setItem(i, filler());
        }
        int start = this.page * 45;
        for (int i = 0; i < 45 && start + i < size; i++) {
            ShopManager.ShopItem shopItem = category.items().get(start + i);
            inv.setItem(i, shop.shopIcon(shopItem));
            slots.put(i, shopItem);
        }
        inv.setItem(SLOT_BACK, nav(Material.BARRIER, "&cBack"));
        if (this.page > 0) {
            inv.setItem(SLOT_PREV, nav(Material.ARROW, "&ePrevious page"));
        }
        if (this.page < pages - 1) {
            inv.setItem(SLOT_NEXT, nav(Material.ARROW, "&eNext page"));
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

    private ItemStack nav(Material material, String name) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name.replace("&", "§"));
            item.setItemMeta(meta);
        }
        return item;
    }

    public ShopManager.Category category() {
        return category;
    }

    public int page() {
        return page;
    }

    public ShopManager.ShopItem itemAt(int slot) {
        return slots.get(slot);
    }

    @Override
    public Inventory getInventory() {
        return inv;
    }
}
