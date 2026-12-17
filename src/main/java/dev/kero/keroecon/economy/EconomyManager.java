package dev.kero.keroecon.economy;

import dev.kero.keroecon.KeroEconPlugin;
import dev.kero.keroecon.data.Database;
import dev.kero.keroecon.data.PlayerData;
import org.bukkit.OfflinePlayer;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class EconomyManager {

    private final KeroEconPlugin plugin;
    private final Database db;
    private final Map<UUID, PlayerData> cache = new HashMap<>();
    private final Map<String, UUID> byName = new HashMap<>();
    private double startingBalance;

    public EconomyManager(KeroEconPlugin plugin, Database db) {
        this.plugin = plugin;
        this.db = db;
        reload();
        for (PlayerData data : db.loadPlayers().values()) {
            cache.put(data.uuid(), data);
            byName.put(data.name().toLowerCase(), data.uuid());
        }
    }

    public void reload() {
        startingBalance = plugin.getConfig().getDouble("economy.starting-balance", 500.0D);
    }

    public PlayerData get(OfflinePlayer player) {
        PlayerData data = cache.get(player.getUniqueId());
        if (data == null) {
            String name = player.getName() == null ? "unknown" : player.getName();
            data = new PlayerData(player.getUniqueId(), name, startingBalance, 0, 0, 0, 0, 0);
            cache.put(data.uuid(), data);
            byName.put(name.toLowerCase(), data.uuid());
            db.savePlayer(data);
        }
        data.name(player.getName());
        return data;
    }

    public PlayerData byName(String name) {
        UUID uuid = byName.get(name.toLowerCase());
        return uuid == null ? null : cache.get(uuid);
    }

    public boolean hasAccount(String name) {
        return byName.containsKey(name.toLowerCase());
    }

    public boolean has(OfflinePlayer player, double amount) {
        return get(player).balance() >= amount;
    }

    public void deposit(OfflinePlayer player, double amount) {
        if (amount <= 0) {
            return;
        }
        get(player).balance(get(player).balance() + amount);
        db.savePlayer(get(player));
    }

    public boolean withdraw(OfflinePlayer player, double amount) {
        if (amount <= 0) {
            return true;
        }
        PlayerData data = get(player);
        if (data.balance() < amount) {
            return false;
        }
        data.balance(data.balance() - amount);
        db.savePlayer(data);
        return true;
    }

    public void set(OfflinePlayer player, double amount) {
        get(player).balance(amount);
        db.savePlayer(get(player));
    }

    public void saveAll() {
        for (PlayerData data : cache.values()) {
            db.savePlayer(data);
        }
    }

    public List<PlayerData> top(int limit) {
        return db.topBalances(limit);
    }
}
