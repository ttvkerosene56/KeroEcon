package dev.kero.keroecon.rank;

import dev.kero.keroecon.KeroEconPlugin;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

public final class RankService {

    public record Rank(String key, double sellMultiplier, int homeLimit) {
    }

    private final KeroEconPlugin plugin;

    public RankService(KeroEconPlugin plugin) {
        this.plugin = plugin;
    }

    public Rank rankOf(Player player) {
        ConfigurationSection sec = plugin.getConfig().getConfigurationSection("ranks");
        int defaultLimit = plugin.getConfig().getInt("homes.default-limit", 3);
        Rank current = new Rank("default", 1.0D, defaultLimit);
        if (sec == null) {
            return current;
        }
        for (String key : sec.getKeys(false)) {
            boolean isDefault = key.equalsIgnoreCase("default");
            if (isDefault || player.hasPermission("keroecon.rank." + key)) {
                current = new Rank(key,
                        sec.getDouble(key + ".sell-multiplier", 1.0D),
                        sec.getInt(key + ".home-limit", defaultLimit));
            }
        }
        return current;
    }
}
