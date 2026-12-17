package dev.kero.keroecon.home;

import dev.kero.keroecon.KeroEconPlugin;
import dev.kero.keroecon.data.Database;
import dev.kero.keroecon.data.Home;
import dev.kero.keroecon.rank.RankService;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class HomeManager {

    private final KeroEconPlugin plugin;
    private final Database db;
    private final RankService ranks;
    private final Map<UUID, Map<String, Home>> homes = new HashMap<>();
    private int maxNameLength;

    public HomeManager(KeroEconPlugin plugin, Database db, RankService ranks) {
        this.plugin = plugin;
        this.db = db;
        this.ranks = ranks;
        reload();
        homes.putAll(db.loadHomes());
    }

    public void reload() {
        maxNameLength = plugin.getConfig().getInt("homes.max-name-length", 16);
    }

    public int limit(Player player) {
        return ranks.rankOf(player).homeLimit();
    }

    public Map<String, Home> homesOf(UUID owner) {
        return homes.computeIfAbsent(owner, u -> new HashMap<>());
    }

    public void setHome(Player player, String rawName) {
        String name = rawName.toLowerCase();
        if (name.isBlank() || name.length() > maxNameLength) {
            dev.kero.keroecon.util.Msg.send(player, "&cHome name must be 1-" + maxNameLength + " characters.");
            return;
        }
        Map<String, Home> owned = homesOf(player.getUniqueId());
        if (!owned.containsKey(name) && owned.size() >= limit(player)) {
            dev.kero.keroecon.util.Msg.send(player, "&cHome limit reached (&e" + limit(player) + "&7). Higher ranks get more homes.");
            return;
        }
        Home home = Home.of(player.getUniqueId(), name, player.getLocation());
        owned.put(name, home);
        db.saveHome(home);
        dev.kero.keroecon.util.Msg.send(player, "Home &e" + name + "&7 set. &7(&e" + owned.size() + "&7/&e" + limit(player) + "&7)");
    }

    public Home getHome(UUID owner, String name) {
        return homesOf(owner).get(name.toLowerCase());
    }

    public boolean deleteHome(UUID owner, String name) {
        Map<String, Home> owned = homesOf(owner);
        Home removed = owned.remove(name.toLowerCase());
        if (removed == null) {
            return false;
        }
        db.deleteHome(owner, name);
        return true;
    }

    public void saveAll() {
        for (Map<String, Home> owned : homes.values()) {
            for (Home home : owned.values()) {
                db.saveHome(home);
            }
        }
    }
}
