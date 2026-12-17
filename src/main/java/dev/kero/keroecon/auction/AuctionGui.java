package dev.kero.keroecon.auction;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class AuctionGui implements InventoryHolder {

    public static final int SLOT_PREV = 45;
    public static final int SLOT_BACK = 49;
    public static final int SLOT_NEXT = 53;

    private final Inventory inv;
    private final boolean expiredView;
    private final int page;
    private final int pages;
    private final Map<Integer, Auction> slots = new HashMap<>();

    public AuctionGui(List<Auction> listings, boolean expiredView, String title, int page) {
        this.expiredView = expiredView;
        int size = listings.size();
        this.pages = Math.max(1, (size + 44) / 45);
        this.page = Math.max(0, Math.min(page, pages - 1));
        String fullTitle = title + (pages > 1 ? " §8(" + (this.page + 1) + "/" + pages + ")" : "");
        this.inv = Bukkit.createInventory(this, 54, fullTitle);
        for (int i = 0; i < 54; i++) {
            inv.setItem(i, filler());
        }
        int start = this.page * 45;
        for (int i = 0; i < 45 && start + i < size; i++) {
            Auction auction = listings.get(start + i);
            inv.setItem(i, display(auction, expiredView));
            slots.put(i, auction);
        }
        inv.setItem(SLOT_BACK, nav(Material.BARRIER, "§cClose"));
        if (this.page > 0) {
            inv.setItem(SLOT_PREV, nav(Material.ARROW, "§ePrevious page"));
        }
        if (this.page < pages - 1) {
            inv.setItem(SLOT_NEXT, nav(Material.ARROW, "§eNext page"));
        }
    }

    private ItemStack display(Auction auction, boolean expired) {
        ItemStack item = ItemStack.deserializeBytes(auction.item());
        ItemMeta meta = item.getItemMeta();
        long now = System.currentTimeMillis();
        if (meta != null) {
            List<String> lore = meta.hasLore() ? meta.getLore() : new java.util.ArrayList<>();
            if (lore == null) {
                lore = new java.util.ArrayList<>();
            }
            if (expired) {
                lore.add("§8Status: §7expired");
                lore.add("§eClick to claim");
            } else {
                lore.add("§8Seller: §7" + auction.sellerName());
                lore.add("§8Price: §e" + String.format("%,.2f", auction.price()));
                lore.add("§8Time left: §7" + Auction.formatRemaining(auction.expires() - now));
                lore.add("§eClick to buy");
                lore.add("§6Shift-click to cancel §7(if yours)");
            }
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        return item;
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
            meta.setDisplayName(name);
            item.setItemMeta(meta);
        }
        return item;
    }

    public boolean expiredView() {
        return expiredView;
    }

    public int page() {
        return page;
    }

    public Auction auctionAt(int slot) {
        return slots.get(slot);
    }

    @Override
    public Inventory getInventory() {
        return inv;
    }
}
