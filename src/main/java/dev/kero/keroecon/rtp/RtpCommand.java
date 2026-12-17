package dev.kero.keroecon.rtp;

import dev.kero.keroecon.util.Msg;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class RtpCommand implements CommandExecutor {

    private final RtpQueueManager queue;

    public RtpCommand(RtpQueueManager queue) {
        this.queue = queue;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            Msg.send(sender, "&cOnly players can use the RTP queue.");
            return true;
        }
        if (queue.isActive(player.getUniqueId())) {
            Msg.send(player, "&cYou are already in an RTP match.");
            return true;
        }
        queue.join(player);
        return true;
    }
}
