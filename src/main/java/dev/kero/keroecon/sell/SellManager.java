package dev.kero.keroecon.sell;

import dev.kero.keroecon.KeroEconPlugin;
import dev.kero.keroecon.rank.RankService;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;

public final class SellManager {

    public record SaleResult(double total, Map<Material, Integer> counts) {
    }

    private final KeroEconPlugin plugin;
    private final RankService ranks;
    private final Map<Material, Double> prices = new EnumMap<>(Material.class);
    private double defaultPrice;

    public SellManager(KeroEconPlugin plugin, RankService ranks) {
        this.plugin = plugin;
        this.ranks = ranks;
        reload();
    }

    public void reload() {
        prices.clear();
        defaultPrice = plugin.getConfig().getDouble("sell.default-price", 0.0D);
        ConfigurationSection sec = plugin.getConfig().getConfigurationSection("sell.prices");
        if (sec == null) {
            return;
        }
        for (String key : sec.getKeys(false)) {
            Material mat = Material.matchMaterial(key);
            if (mat == null) {
                plugin.getLogger().warning("Unknown material in sell prices: " + key);
                continue;
            }
            prices.put(mat, Math.max(0.0D, sec.getDouble(key)));
        }
    }

    public double priceOf(Material material) {
        return prices.getOrDefault(material, defaultPrice);
    }

    public boolean sellable(Material material) {
        return priceOf(material) > 0.0D;
    }

    public double multiplier(Player player) {
        return ranks.rankOf(player).sellMultiplier();
    }

    private boolean sellable(ItemStack item) {
        return item != null && !item.getType().isAir() && sellable(item.getType());
    }

    public double worth(Player player, boolean handOnly) {
        PlayerInventory inv = player.getInventory();
        if (handOnly) {
            ItemStack hand = inv.getItemInMainHand();
            return sellable(hand) ? priceOf(hand.getType()) * hand.getAmount() : 0.0D;
        }
        double total = 0.0D;
        for (ItemStack item : inv.getStorageContents()) {
            if (sellable(item)) {
                total += priceOf(item.getType()) * item.getAmount();
            }
        }
        ItemStack off = inv.getItemInOffHand();
        if (sellable(off)) {
            total += priceOf(off.getType()) * off.getAmount();
        }
        return total;
    }

    public SaleResult sell(Player player, boolean handOnly) {
        PlayerInventory inv = player.getInventory();
        double total = 0.0D;
        Map<Material, Integer> counts = new LinkedHashMap<>();
        if (handOnly) {
            ItemStack hand = inv.getItemInMainHand();
            if (!sellable(hand)) {
                return null;
            }
            total = priceOf(hand.getType()) * hand.getAmount();
            counts.merge(hand.getType(), hand.getAmount(), Integer::sum);
            inv.setItemInMainHand(null);
        } else {
            for (int i = 0; i <= 35; i++) {
                ItemStack item = inv.getItem(i);
                if (sellable(item)) {
                    total += priceOf(item.getType()) * item.getAmount();
                    counts.merge(item.getType(), item.getAmount(), Integer::sum);
                    inv.setItem(i, null);
                }
            }
            ItemStack off = inv.getItemInOffHand();
            if (sellable(off)) {
                total += priceOf(off.getType()) * off.getAmount();
                counts.merge(off.getType(), off.getAmount(), Integer::sum);
                inv.setItemInOffHand(null);
            }
        }
        if (total <= 0.0D) {
            return null;
        }
        double mult = multiplier(player);
        return new SaleResult(total * mult, counts);
    }
}
