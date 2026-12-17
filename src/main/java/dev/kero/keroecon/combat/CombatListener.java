package dev.kero.keroecon.combat;

import dev.kero.keroecon.KeroEconPlugin;
import dev.kero.keroecon.util.Msg;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class CombatListener implements Listener {

    private final KeroEconPlugin plugin;
    private final Set<UUID> combatLogDeaths = new HashSet<>();

    public CombatListener(KeroEconPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onCommand(PlayerCommandPreprocessEvent event) {
        CombatTagManager tag = plugin.combatTag();
        if (!tag.isTagged(event.getPlayer())) {
            return;
        }
        if (tag.isBlocked(event.getMessage())) {
            event.setCancelled(true);
            Msg.send(event.getPlayer(), "&cYou are combat-tagged for &e"
                    + tag.remainingSeconds(event.getPlayer()) + "s&7. This command is blocked.");
        }
    }

    @EventHandler
    public void onPvPDamage(EntityDamageByEntityEvent event) {
        if (!plugin.getConfig().getBoolean("combat.tag-on-pvp", true)) {
            return;
        }
        if (!(event.getEntity() instanceof Player victim)) {
            return;
        }
        Player damager = null;
        if (event.getDamager() instanceof Player attacker) {
            damager = attacker;
        } else if (event.getDamager() instanceof Projectile projectile
                && projectile.getShooter() instanceof Player shooter) {
            damager = shooter;
        }
        if (damager == null || damager.getUniqueId().equals(victim.getUniqueId())) {
            return;
        }
        CombatTagManager tag = plugin.combatTag();
        tag.tag(victim);
        tag.tag(damager);
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        plugin.combatTag().untag(event.getEntity().getUniqueId());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        CombatTagManager tag = plugin.combatTag();
        if (!tag.isTagged(player)) {
            return;
        }
        tag.untag(player.getUniqueId());
        if (!plugin.getConfig().getBoolean("combat.combat-log-death", true)) {
            return;
        }
        combatLogDeaths.add(player.getUniqueId());
        for (Player online : Bukkit.getOnlinePlayers()) {
            Msg.send(online, "&e" + player.getName() + " &7combat logged and died.");
        }
        player.setHealth(0.0D);
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        if (!combatLogDeaths.remove(player.getUniqueId())) {
            return;
        }
        Location spawn = plugin.spawns().spawnLocation();
        if (spawn != null) {
            event.setRespawnLocation(spawn);
            return;
        }
        World world = overworld();
        if (world == null) {
            return;
        }
        event.setRespawnLocation(world.getSpawnLocation());
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (player.isOnline()) {
                plugin.spawns().rtp(player);
            }
        }, 5L);
    }

    private World overworld() {
        for (World world : Bukkit.getWorlds()) {
            if (world.getEnvironment() == World.Environment.NORMAL) {
                return world;
            }
        }
        return null;
    }
}
