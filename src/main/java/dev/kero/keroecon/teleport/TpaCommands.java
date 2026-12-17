package dev.kero.keroecon.teleport;

import dev.kero.keroecon.KeroEconPlugin;
import dev.kero.keroecon.util.Msg;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class TpaCommands implements CommandExecutor {

    private final KeroEconPlugin plugin;

    public TpaCommands(KeroEconPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            Msg.send(sender, "&cOnly players can use teleport commands.");
            return true;
        }
        switch (cmd.getName().toLowerCase()) {
            case "tpa" -> {
                if (args.length < 1) {
                    Msg.send(player, "&cUsage: /tpa <player>");
                    return true;
                }
                Player target = Bukkit.getPlayerExact(args[0]);
                if (target == null) {
                    Msg.send(player, "&cPlayer not found: " + args[0]);
                    return true;
                }
                plugin.tpa().request(player, target, false);
            }
            case "tpahere" -> {
                if (args.length < 1) {
                    Msg.send(player, "&cUsage: /tpahere <player>");
                    return true;
                }
                Player target = Bukkit.getPlayerExact(args[0]);
                if (target == null) {
                    Msg.send(player, "&cPlayer not found: " + args[0]);
                    return true;
                }
                plugin.tpa().request(player, target, true);
            }
            case "tpaccept" -> plugin.tpa().accept(player, args.length >= 1 ? args[0] : null);
            case "tpadeny" -> plugin.tpa().deny(player, args.length >= 1 ? args[0] : null);
            case "tpacancel" -> plugin.tpa().cancelOutgoing(player);
            case "tpatoggle" -> plugin.tpa().toggle(player);
            default -> {
                return false;
            }
        }
        return true;
    }
}
