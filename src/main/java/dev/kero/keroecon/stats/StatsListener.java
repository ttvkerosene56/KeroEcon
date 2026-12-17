package dev.kero.keroecon.stats;

import dev.kero.keroecon.KeroEconPlugin;
import dev.kero.keroecon.data.PlayerData;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class StatsListener implements Listener {

    private final KeroEconPlugin plugin;
    private final Map<UUID, Long> joinTime = new HashMap<>();

    public StatsListener(KeroEconPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        PlayerData data = plugin.economy().get(player);
        data.name(player.getName());
        plugin.database().savePlayer(data);
        joinTime.put(player.getUniqueId(), System.currentTimeMillis());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        flush(player);
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        Player victim = event.getEntity();
        PlayerData victimData = plugin.economy().get(victim);
        victimData.addDeath();
        plugin.database().savePlayer(victimData);
        Player killer = victim.getKiller();
        if (killer != null && !killer.equals(victim)) {
            PlayerData killerData = plugin.economy().get(killer);
            killerData.addKill();
            plugin.database().savePlayer(killerData);
            if (killerData.streak() >= 3) {
                dev.kero.keroecon.util.Msg.send(killer, "&6Kill streak: &e" + killerData.streak() + "&7!");
            }
        }
    }

    private void flush(Player player) {
        Long start = joinTime.remove(player.getUniqueId());
        if (start == null) {
            return;
        }
        long seconds = (System.currentTimeMillis() - start) / 1000L;
        if (seconds > 0) {
            PlayerData data = plugin.economy().get(player);
            data.addPlaytime(seconds);
            plugin.database().savePlayer(data);
        }
    }

    public void flushAll() {
        long now = System.currentTimeMillis();
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            Long start = joinTime.get(player.getUniqueId());
            if (start == null) {
                joinTime.put(player.getUniqueId(), now);
                continue;
            }
            long seconds = (now - start) / 1000L;
            if (seconds > 0) {
                PlayerData data = plugin.economy().get(player);
                data.addPlaytime(seconds);
                plugin.database().savePlayer(data);
            }
            joinTime.put(player.getUniqueId(), now);
        }
    }
}
