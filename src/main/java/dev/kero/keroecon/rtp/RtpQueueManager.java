package dev.kero.keroecon.rtp;

import dev.kero.keroecon.KeroEconPlugin;
import dev.kero.keroecon.util.Msg;
import dev.kero.keroecon.util.SafeLocations;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public final class RtpQueueManager {

    private final KeroEconPlugin plugin;
    private final Deque<UUID> queue = new ArrayDeque<>();
    private final Set<UUID> inMatch = new java.util.HashSet<>();
    private final Map<UUID, UUID> partners = new HashMap<>();
    private final Map<UUID, BukkitTask> countdownTasks = new HashMap<>();
    private int radius;
    private int gapBlocks;
    private int countdownSeconds;
    private int maxAttempts;

    public RtpQueueManager(KeroEconPlugin plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        radius = plugin.getConfig().getInt("rtp.radius", 10000);
        gapBlocks = plugin.getConfig().getInt("rtp.gap-blocks", 15);
        countdownSeconds = plugin.getConfig().getInt("rtp.countdown-seconds", 5);
        maxAttempts = plugin.getConfig().getInt("rtp.max-attempts", 200);
    }

    public boolean isQueued(UUID uuid) {
        return queue.contains(uuid);
    }

    public boolean isActive(UUID uuid) {
        return inMatch.contains(uuid);
    }

    public int queueSize() {
        return queue.size();
    }

    public void join(Player player) {
        UUID uuid = player.getUniqueId();
        if (inMatch.contains(uuid)) {
            Msg.send(player, "&cYou are already in an RTP match.");
            return;
        }
        if (queue.remove(uuid)) {
            Msg.send(player, "&7You left the RTP queue.");
            return;
        }
        UUID waiting = queue.pollFirst();
        Player opponent = waiting == null ? null : Bukkit.getPlayer(waiting);
        if (opponent == null || !opponent.isOnline()) {
            queue.addLast(uuid);
            Msg.send(player, "&7You joined the RTP queue. Waiting for an opponent...");
            return;
        }
        startMatch(player, opponent);
    }

    private void startMatch(Player a, Player b) {
        inMatch.add(a.getUniqueId());
        inMatch.add(b.getUniqueId());
        partners.put(a.getUniqueId(), b.getUniqueId());
        partners.put(b.getUniqueId(), a.getUniqueId());
        Msg.send(a, "&aOpponent found: &e" + b.getName() + "&7. Searching for an arena...");
        Msg.send(b, "&aOpponent found: &e" + a.getName() + "&7. Searching for an arena...");
        search(a.getUniqueId(), b.getUniqueId(), maxAttempts);
    }

    private void search(UUID a, UUID b, int attemptsLeft) {
        if (!inMatch.contains(a) || !inMatch.contains(b)) {
            return;
        }
        Player pa = Bukkit.getPlayer(a);
        Player pb = Bukkit.getPlayer(b);
        if (pa == null || pb == null) {
            cancelMatch(a, b);
            return;
        }
        World world = overworld();
        if (world == null || attemptsLeft <= 0) {
            Msg.send(pa, "&cNo safe arena could be found. Use &e/rtpq&c to try again.");
            Msg.send(pb, "&cNo safe arena could be found. Use &e/rtpq&c to try again.");
            endMatch(a, b);
            return;
        }
        Location spawn = world.getSpawnLocation();
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        double distance = radius * Math.sqrt(rng.nextDouble());
        double angle = rng.nextDouble() * Math.PI * 2.0D;
        int x = spawn.getBlockX() + (int) Math.round(Math.cos(angle) * distance);
        int z = spawn.getBlockZ() + (int) Math.round(Math.sin(angle) * distance);
        int left = attemptsLeft - 1;
        world.getChunkAtAsync(x >> 4, z >> 4).thenAccept(chunk ->
                Bukkit.getScheduler().runTask(plugin, () -> {
                    if (!inMatch.contains(a) || !inMatch.contains(b)) {
                        return;
                    }
                    Location first = SafeLocations.safeSpot(world, x, z);
                    if (first == null) {
                        search(a, b, left);
                        return;
                    }
                    double gapAngle = rng.nextDouble() * Math.PI * 2.0D;
                    int bx = x + (int) Math.round(Math.cos(gapAngle) * gapBlocks);
                    int bz = z + (int) Math.round(Math.sin(gapAngle) * gapBlocks);
                    Location second = SafeLocations.safeSpot(world, bx, bz);
                    if (second == null) {
                        search(a, b, left);
                        return;
                    }
                    launch(a, b, first, second);
                }));
    }

    private void launch(UUID a, UUID b, Location first, Location second) {
        Player pa = Bukkit.getPlayer(a);
        Player pb = Bukkit.getPlayer(b);
        if (pa == null || pb == null) {
            cancelMatch(a, b);
            return;
        }
        Location la = first.clone();
        Location lb = second.clone();
        la.setDirection(lb.toVector().subtract(la.toVector()));
        lb.setDirection(la.toVector().subtract(lb.toVector()));
        pa.teleport(la);
        pb.teleport(lb);
        int seconds = Math.max(1, countdownSeconds);
        PotionEffect resistance = new PotionEffect(PotionEffectType.RESISTANCE,
                (seconds + 2) * 20, 4, false, false, true);
        pa.addPotionEffect(resistance);
        pb.addPotionEffect(resistance);
        plugin.combatTag().tag(pa);
        plugin.combatTag().tag(pb);
        Msg.send(pa, "&7Arena found vs &e" + pb.getName() + "&7. You are combat-tagged.");
        Msg.send(pb, "&7Arena found vs &e" + pa.getName() + "&7. You are combat-tagged.");
        countdown(pa, pb, seconds);
    }

    private void countdown(Player a, Player b, int secondsLeft) {
        if (secondsLeft <= 0) {
            beginFight(a, b);
            return;
        }
        Msg.send(a, "&e" + secondsLeft + "s&7 until the fight starts...");
        Msg.send(b, "&e" + secondsLeft + "s&7 until the fight starts...");
        a.playSound(a.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1.0F, 1.0F);
        b.playSound(b.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1.0F, 1.0F);
        BukkitTask task = Bukkit.getScheduler().runTaskLater(plugin,
                () -> countdown(a, b, secondsLeft - 1), 20L);
        countdownTasks.put(a.getUniqueId(), task);
        countdownTasks.put(b.getUniqueId(), task);
    }

    private void beginFight(Player a, Player b) {
        Msg.send(a, "&c&lFIGHT!");
        Msg.send(b, "&c&lFIGHT!");
        a.playSound(a.getLocation(), Sound.ENTITY_ENDER_DRAGON_GROWL, 1.0F, 0.8F);
        b.playSound(b.getLocation(), Sound.ENTITY_ENDER_DRAGON_GROWL, 1.0F, 0.8F);
        endMatch(a.getUniqueId(), b.getUniqueId());
    }

    private void endMatch(UUID a, UUID b) {
        inMatch.remove(a);
        inMatch.remove(b);
        partners.remove(a);
        partners.remove(b);
        countdownTasks.remove(a);
        countdownTasks.remove(b);
    }

    private void cancelMatch(UUID a, UUID b) {
        BukkitTask task = countdownTasks.get(a);
        if (task == null) {
            task = countdownTasks.get(b);
        }
        if (task != null) {
            task.cancel();
        }
        endMatch(a, b);
        Player pa = Bukkit.getPlayer(a);
        Player pb = Bukkit.getPlayer(b);
        if (pa != null) {
            Msg.send(pa, "&cYour RTP opponent left. Use &e/rtpq&c to queue again.");
        }
        if (pb != null) {
            Msg.send(pb, "&cYour RTP opponent left. Use &e/rtpq&c to queue again.");
        }
    }

    public void handleQuit(Player player) {
        UUID uuid = player.getUniqueId();
        queue.remove(uuid);
        UUID partner = partners.remove(uuid);
        BukkitTask task = countdownTasks.remove(uuid);
        if (task != null) {
            task.cancel();
        }
        if (partner == null) {
            return;
        }
        inMatch.remove(uuid);
        inMatch.remove(partner);
        partners.remove(partner);
        countdownTasks.remove(partner);
        Player other = Bukkit.getPlayer(partner);
        if (other != null) {
            Msg.send(other, "&cYour RTP opponent left. Use &e/rtpq&c to queue again.");
        }
    }

    public void shutdown() {
        for (BukkitTask task : countdownTasks.values()) {
            task.cancel();
        }
        countdownTasks.clear();
        queue.clear();
        inMatch.clear();
        partners.clear();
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
