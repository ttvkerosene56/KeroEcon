package dev.kero.keroecon.teleport;

import org.bukkit.Location;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public final class TpaListener implements Listener {

    private final TpaManager tpa;

    public TpaListener(TpaManager tpa) {
        this.tpa = tpa;
    }

    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        if (!tpa.cancelOnMove()) {
            return;
        }
        TpaManager.Warmup warmup = tpa.warmup(event.getPlayer());
        if (warmup == null) {
            return;
        }
        Location from = warmup.start;
        Location to = event.getTo();
        if (to == null || from.getWorld() != to.getWorld()
                || from.distanceSquared(to) > 1.0D) {
            tpa.cancelWarmup(event.getPlayer(), "you moved.");
        }
    }

    @EventHandler
    public void onDamage(EntityDamageEvent event) {
        if (!tpa.cancelOnDamage() || !(event.getEntity() instanceof org.bukkit.entity.Player player)) {
            return;
        }
        if (tpa.warmup(player) != null) {
            tpa.cancelWarmup(player, "you took damage.");
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        tpa.cancelWarmup(event.getPlayer(), null);
    }
}
