package dev.kero.keroecon.teleport;

import dev.kero.keroecon.KeroEconPlugin;
import dev.kero.keroecon.util.Msg;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

public final class TpaManager {

    public record Request(UUID from, UUID to, boolean here, long expires) {
        public boolean isExpired(long now) {
            return now >= expires;
        }
    }

    public final class Warmup {
        final Location start;
        final BukkitTask task;

        Warmup(Location start, BukkitTask task) {
            this.start = start;
            this.task = task;
        }
    }

    private final KeroEconPlugin plugin;
    private final Map<UUID, Request> incoming = new HashMap<>();
    private final Map<UUID, Long> cooldowns = new HashMap<>();
    private final Map<UUID, Warmup> warmups = new HashMap<>();
    private final java.util.Set<UUID> toggledOff = new java.util.HashSet<>();
    private long cooldownMillis;
    private long timeoutMillis;
    private long warmupTicks;
    private boolean cancelOnMove;
    private boolean cancelOnDamage;

    public TpaManager(KeroEconPlugin plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        cooldownMillis = plugin.getConfig().getLong("tpa.cooldown-seconds", 30L) * 1000L;
        timeoutMillis = plugin.getConfig().getLong("tpa.request-timeout-seconds", 60L) * 1000L;
        warmupTicks = plugin.getConfig().getLong("tpa.warmup-seconds", 5L) * 20L;
        cancelOnMove = plugin.getConfig().getBoolean("tpa.cancel-on-move", true);
        cancelOnDamage = plugin.getConfig().getBoolean("tpa.cancel-on-damage", true);
    }

    public void tickTimeouts() {
        long now = System.currentTimeMillis();
        Iterator<Map.Entry<UUID, Request>> it = incoming.entrySet().iterator();
        while (it.hasNext()) {
            Request request = it.next().getValue();
            if (request.isExpired(now)) {
                it.remove();
                Player from = Bukkit.getPlayer(request.from());
                Player to = Bukkit.getPlayer(request.to());
                if (from != null) {
                    Msg.send(from, "&7Your teleport request to &e" + safeName(request.to()) + "&7 expired.");
                }
                if (to != null) {
                    Msg.send(to, "&7The teleport request from &e" + safeName(request.from()) + "&7 expired.");
                }
            }
        }
    }

    private String safeName(UUID uuid) {
        Player p = Bukkit.getPlayer(uuid);
        return p != null ? p.getName() : "unknown";
    }

    public boolean request(Player from, Player to, boolean here) {
        if (from.getUniqueId().equals(to.getUniqueId())) {
            Msg.send(from, "&cYou cannot teleport to yourself.");
            return false;
        }
        if (toggledOff.contains(to.getUniqueId())) {
            Msg.send(from, "&cThat player has teleport requests disabled.");
            return false;
        }
        Long last = cooldowns.get(from.getUniqueId());
        long now = System.currentTimeMillis();
        if (last != null && now - last < cooldownMillis) {
            Msg.send(from, "&cWait &e" + ((cooldownMillis - (now - last)) / 1000L + 1) + "s &7before requesting again.");
            return false;
        }
        if (incoming.containsKey(to.getUniqueId()) && incoming.get(to.getUniqueId()).from().equals(from.getUniqueId())
                && !incoming.get(to.getUniqueId()).isExpired(now)) {
            Msg.send(from, "&cYou already have a pending request with that player.");
            return false;
        }
        cooldowns.put(from.getUniqueId(), now);
        incoming.put(to.getUniqueId(), new Request(from.getUniqueId(), to.getUniqueId(), here, now + timeoutMillis));
        String kind = here ? "&6/tpahere" : "&6/tpa";
        Msg.send(to, "&e" + from.getName() + " &7wants " + (here ? "you to teleport to them" : "to teleport to you")
                + ". Type " + kind + " accept &7or &6/tpa deny&7.");
        Msg.send(from, "Request sent to &e" + to.getName() + "&7. It expires in &e" + (timeoutMillis / 1000L) + "s&7.");
        return true;
    }

    public boolean accept(Player target, String fromName) {
        Request request = incoming.get(target.getUniqueId());
        if (request == null || request.isExpired(System.currentTimeMillis())) {
            incoming.remove(target.getUniqueId());
            Msg.send(target, "&cYou have no pending teleport request.");
            return false;
        }
        if (fromName != null && !safeName(request.from()).toLowerCase().startsWith(fromName.toLowerCase())) {
            Msg.send(target, "&cNo pending request from " + fromName + ".");
            return false;
        }
        incoming.remove(target.getUniqueId());
        Player moving = request.here() ? target : Bukkit.getPlayer(request.from());
        Player destination = request.here() ? Bukkit.getPlayer(request.from()) : target;
        if (moving == null || destination == null || !moving.isOnline() || !destination.isOnline()) {
            Msg.send(target, "&cThat player is no longer online.");
            return false;
        }
        if (plugin.combatTag().isTagged(moving)) {
            Msg.send(moving, "&cYou are combat-tagged and cannot teleport right now.");
            if (!moving.getUniqueId().equals(destination.getUniqueId())) {
                Msg.send(destination, "&c" + moving.getName() + " &7is combat-tagged; teleport cancelled.");
            }
            return false;
        }
        startWarmup(moving, destination.getLocation());
        return true;
    }

    public void startWarmup(Player player, Location destination) {
        cancelWarmup(player, null);
        if (warmupTicks <= 0) {
            player.teleport(destination);
            Msg.send(player, "&aTeleported.");
            return;
        }
        Msg.send(player, "&7Teleporting in &e" + (warmupTicks / 20L) + "s&7. Do not move or take damage.");
        Warmup warmup = new Warmup(player.getLocation().clone(), null);
        BukkitTask task = Bukkit.getScheduler().runTaskLater(plugin, () -> {
            warmups.remove(player.getUniqueId());
            if (player.isOnline()) {
                if (plugin.combatTag().isTagged(player)) {
                    Msg.send(player, "&cYou entered combat; teleport cancelled.");
                    return;
                }
                player.teleport(destination);
                Msg.send(player, "&aTeleported.");
            }
        }, warmupTicks);
        warmups.put(player.getUniqueId(), new Warmup(warmup.start, task));
    }

    public void cancelWarmup(Player player, String reason) {
        Warmup warmup = warmups.remove(player.getUniqueId());
        if (warmup != null) {
            warmup.task.cancel();
            if (reason != null) {
                Msg.send(player, "&cTeleport cancelled: " + reason);
            }
        }
    }

    public Warmup warmup(Player player) {
        return warmups.get(player.getUniqueId());
    }

    public boolean cancelOnMove() {
        return cancelOnMove;
    }

    public boolean cancelOnDamage() {
        return cancelOnDamage;
    }

    public boolean deny(Player target, String fromName) {
        Request request = incoming.remove(target.getUniqueId());
        if (request == null || request.isExpired(System.currentTimeMillis())) {
            Msg.send(target, "&cYou have no pending teleport request.");
            return false;
        }
        Player from = Bukkit.getPlayer(request.from());
        if (from != null) {
            Msg.send(from, "&e" + target.getName() + " &7denied your teleport request.");
        }
        Msg.send(target, "&7Request denied.");
        return true;
    }

    public void cancelOutgoing(Player player) {
        Request request = null;
        for (Request r : incoming.values()) {
            if (r.from().equals(player.getUniqueId())) {
                request = r;
                break;
            }
        }
        if (request == null) {
            Msg.send(player, "&cYou have no outgoing teleport request.");
            return;
        }
        incoming.remove(request.to());
        Player to = Bukkit.getPlayer(request.to());
        if (to != null) {
            Msg.send(to, "&e" + player.getName() + " &7cancelled their teleport request.");
        }
        Msg.send(player, "&7Request cancelled.");
    }

    public void toggle(Player player) {
        if (toggledOff.remove(player.getUniqueId())) {
            Msg.send(player, "&aTeleport requests enabled.");
        } else {
            toggledOff.add(player.getUniqueId());
            Msg.send(player, "&cTeleport requests disabled.");
        }
    }
}
