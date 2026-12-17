package dev.kero.keroecon.home;

import dev.kero.keroecon.KeroEconPlugin;
import dev.kero.keroecon.data.Home;
import dev.kero.keroecon.util.Msg;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class HomeCommands implements CommandExecutor {

    private final KeroEconPlugin plugin;

    public HomeCommands(KeroEconPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            Msg.send(sender, "&cOnly players can use home commands.");
            return true;
        }
        switch (cmd.getName().toLowerCase()) {
            case "sethome" -> setHome(player, args);
            case "home" -> goHome(player, args);
            case "delhome" -> delHome(player, args);
            case "homes" -> listHomes(player);
            default -> {
                return false;
            }
        }
        return true;
    }

    private void setHome(Player player, String[] args) {
        if (args.length < 1) {
            Msg.send(player, "&cUsage: /sethome <name>");
            return;
        }
        plugin.homes().setHome(player, args[0]);
    }

    private void goHome(Player player, String[] args) {
        var owned = plugin.homes().homesOf(player.getUniqueId());
        String name;
        if (args.length >= 1) {
            name = args[0].toLowerCase();
        } else if (owned.size() == 1) {
            name = owned.keySet().iterator().next();
        } else {
            listHomes(player);
            return;
        }
        Home home = owned.get(name);
        if (home == null) {
            Msg.send(player, "&cYou have no home called &e" + name + "&7.");
            return;
        }
        player.teleport(home.location());
        Msg.send(player, "Teleported to home &e" + name + "&7.");
    }

    private void delHome(Player player, String[] args) {
        if (args.length < 1) {
            Msg.send(player, "&cUsage: /delhome <name>");
            return;
        }
        if (plugin.homes().deleteHome(player.getUniqueId(), args[0])) {
            Msg.send(player, "Deleted home &e" + args[0].toLowerCase() + "&7.");
        } else {
            Msg.send(player, "&cYou have no home called &e" + args[0] + "&7.");
        }
    }

    private void listHomes(Player player) {
        var owned = plugin.homes().homesOf(player.getUniqueId());
        Msg.send(player, "Homes &7(" + owned.size() + "/" + plugin.homes().limit(player) + "): &e"
                + String.join("&7, &e", owned.keySet()));
    }
}
