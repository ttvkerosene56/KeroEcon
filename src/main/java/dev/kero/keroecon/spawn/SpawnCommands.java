package dev.kero.keroecon.spawn;

import dev.kero.keroecon.KeroEconPlugin;
import dev.kero.keroecon.util.Msg;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class SpawnCommands implements CommandExecutor {

    private final KeroEconPlugin plugin;

    public SpawnCommands(KeroEconPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            Msg.send(sender, "&cOnly players can use spawn commands.");
            return true;
        }
        switch (cmd.getName().toLowerCase()) {
            case "spawn" -> plugin.spawns().send(player);
            case "setspawn" -> {
                if (!player.hasPermission("keroecon.setspawn") && !player.hasPermission("keroecon.admin")) {
                    Msg.send(player, "&cYou do not have permission to set spawn.");
                    return true;
                }
                plugin.spawns().setSpawn(player.getLocation());
                Msg.send(player, "&aServer spawn set to your current position.");
            }
            default -> {
                return false;
            }
        }
        return true;
    }
}
