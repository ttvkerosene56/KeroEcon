package dev.kero.keroecon.combat;

import dev.kero.keroecon.KeroEconPlugin;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class CombatTagManager {

    private static final List<String> DEFAULT_BLOCKED = List.of(
            "spawn", "setspawn", "tpa", "tpahere", "tpaccept", "tpadeny", "tpacancel", "tpatoggle",
            "home", "sethome", "delhome", "homes", "shop", "ah", "auction", "auctionhouse",
            "orders", "order", "rtp", "rtpq", "rtpqueue", "sell", "sellall", "worth", "pay");

    private final KeroEconPlugin plugin;
    private final Map<UUID, Long> taggedUntil = new HashMap<>();
    private long durationMillis;
    private boolean refreshOnDamage;
    private Set<String> blockedCommands = new HashSet<>();

    public CombatTagManager(KeroEconPlugin plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        durationMillis = plugin.getConfig().getLong("combat.tag-seconds", 30L) * 1000L;
        refreshOnDamage = plugin.getConfig().getBoolean("combat.refresh-on-damage", true);
        Set<String> blocked = new HashSet<>();
        if (plugin.getConfig().isList("combat.blocked-commands")) {
            for (String raw : plugin.getConfig().getStringList("combat.blocked-commands")) {
                blocked.add(strip(raw));
            }
        } else {
            for (String raw : DEFAULT_BLOCKED) {
                blocked.add(raw);
            }
        }
        blockedCommands = blocked;
    }

    private String strip(String input) {
        String cmd = input.toLowerCase(Locale.ROOT);
        if (cmd.startsWith("/")) {
            cmd = cmd.substring(1);
        }
        int colon = cmd.indexOf(':');
        if (colon >= 0) {
            cmd = cmd.substring(colon + 1);
        }
        int space = cmd.indexOf(' ');
        if (space >= 0) {
            cmd = cmd.substring(0, space);
        }
        return cmd;
    }

    public void tag(Player player) {
        taggedUntil.put(player.getUniqueId(), System.currentTimeMillis() + durationMillis);
    }

    public boolean isTagged(Player player) {
        return until(player.getUniqueId()) > 0L;
    }

    public long remainingSeconds(Player player) {
        return Math.max(0L, (until(player.getUniqueId()) - System.currentTimeMillis() + 999L) / 1000L);
    }

    private long until(UUID uuid) {
        Long expiry = taggedUntil.get(uuid);
        if (expiry == null) {
            return 0L;
        }
        if (expiry <= System.currentTimeMillis()) {
            taggedUntil.remove(uuid);
            return 0L;
        }
        return expiry;
    }

    public void untag(UUID uuid) {
        taggedUntil.remove(uuid);
    }

    public void untagAll() {
        taggedUntil.clear();
    }

    public boolean refreshOnDamage() {
        return refreshOnDamage;
    }

    public boolean isBlocked(String message) {
        return blockedCommands.contains(strip(message));
    }
}
