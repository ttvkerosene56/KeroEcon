package dev.kero.keroecon.rtp;

import dev.kero.keroecon.KeroEconPlugin;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

public final class RtpListener implements Listener {

    private final KeroEconPlugin plugin;

    public RtpListener(KeroEconPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        plugin.rtp().handleQuit(event.getPlayer());
    }
}
