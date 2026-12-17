package dev.kero.keroecon.shop;

import dev.kero.keroecon.KeroEconPlugin;
import dev.kero.keroecon.util.Msg;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class ShopManager {

    public record ShopItem(Material material, int amount, double price) {
    }

    public record Category(String key, String name, Material icon, int slot, List<ShopItem> items) {
    }

    private final KeroEconPlugin plugin;
    private final List<Category> categories = new ArrayList<>();
    private String mainTitle;
    private String categoryTitle;

    public ShopManager(KeroEconPlugin plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        categories.clear();
        mainTitle = plugin.getConfig().getString("shop.main-title", "&8Shop");
        categoryTitle = plugin.getConfig().getString("shop.category-title", "&8Shop &8» {category}");
        ConfigurationSection sec = plugin.getConfig().getConfigurationSection("shop.categories");
        if (sec == null) {
            return;
        }
        for (String key : sec.getKeys(false)) {
            Material icon = Material.matchMaterial(sec.getString(key + ".icon", "STONE"));
            if (icon == null) {
                icon = Material.STONE;
            }
            List<ShopItem> items = new ArrayList<>();
            List<Map<?, ?>> raw = sec.getMapList(key + ".items");
            for (Map<?, ?> entry : raw) {
                Material mat = Material.matchMaterial(String.valueOf(entry.get("material")));
                if (mat == null) {
                    plugin.getLogger().warning("Unknown shop material in category " + key + ": " + entry.get("material"));
                    continue;
                }
                int amount = entry.get("amount") instanceof Number n ? n.intValue() : 1;
                double price = entry.get("price") instanceof Number n ? n.doubleValue() : 0.0D;
                if (amount <= 0 || price < 0) {
                    continue;
                }
                items.add(new ShopItem(mat, amount, price));
            }
            categories.add(new Category(key, sec.getString(key + ".name", key), icon,
                    sec.getInt(key + ".slot", categories.size()), items));
        }
    }

    public List<Category> categories() {
        return categories;
    }

    public Category category(String key) {
        for (Category c : categories) {
            if (c.key().equalsIgnoreCase(key)) {
                return c;
            }
        }
        return null;
    }

    public String mainTitle() {
        return Msg.color(mainTitle);
    }

    public String categoryTitle(Category category) {
        return Msg.color(categoryTitle.replace("{category}", stripColorRaw(category.name())));
    }

    private String stripColorRaw(String name) {
        return name.replace("&", "");
    }

    public ItemStack categoryIcon(Category category) {
        ItemStack item = new ItemStack(category.icon());
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(Msg.color(category.name()));
            meta.setLore(Msg.lore(List.of("&7" + category.items().size() + " items", "&eClick to browse")));
            item.setItemMeta(meta);
        }
        return item;
    }

    public ItemStack shopIcon(ShopItem shopItem) {
        ItemStack item = new ItemStack(shopItem.material(), shopItem.amount());
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(Msg.color("&f" + pretty(shopItem.material().name())));
            meta.setLore(Msg.lore(List.of(
                    "&7Amount: &e" + shopItem.amount(),
                    "&7Price: &e" + Msg.money(shopItem.price()),
                    "",
                    "&eClick to buy")));
            item.setItemMeta(meta);
        }
        return item;
    }

    public static String pretty(String materialName) {
        String[] parts = materialName.toLowerCase().split("_");
        StringBuilder out = new StringBuilder();
        for (String part : parts) {
            if (!part.isEmpty()) {
                out.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1)).append(' ');
            }
        }
        return out.toString().trim();
    }
}
