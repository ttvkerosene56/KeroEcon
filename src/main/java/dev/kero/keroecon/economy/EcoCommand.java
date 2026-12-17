package dev.kero.keroecon.economy;

import dev.kero.keroecon.KeroEconPlugin;
import dev.kero.keroecon.data.PlayerData;
import dev.kero.keroecon.util.Msg;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;

public final class EcoCommand implements CommandExecutor {

    private final KeroEconPlugin plugin;

    public EcoCommand(KeroEconPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (args.length == 0) {
            Msg.send(sender, "&cUsage: /" + label + " <reload|give|take|set> [player] [amount]");
            return true;
        }
        if (args[0].equalsIgnoreCase("reload")) {
            plugin.reloadAll();
            Msg.send(sender, "&aKeroEcon configuration reloaded.");
            return true;
        }
        if (args.length < 3) {
            Msg.send(sender, "&cUsage: /" + label + " <give|take|set> <player> <amount>");
            return true;
        }
        PlayerData target = plugin.economy().byName(args[1]);
        if (target == null) {
            Msg.send(sender, "&cUnknown player: " + args[1]);
            return true;
        }
        double amount;
        try {
            amount = Double.parseDouble(args[2]);
        } catch (NumberFormatException e) {
            Msg.send(sender, "&cInvalid amount: " + args[2]);
            return true;
        }
        if (amount < 0) {
            Msg.send(sender, "&cAmount must be positive.");
            return true;
        }
        switch (args[0].toLowerCase()) {
            case "give" -> plugin.economy().deposit(plugin.getServer().getOfflinePlayer(target.uuid()), amount);
            case "take" -> plugin.economy().withdraw(plugin.getServer().getOfflinePlayer(target.uuid()), amount);
            case "set" -> plugin.economy().set(plugin.getServer().getOfflinePlayer(target.uuid()), amount);
            default -> {
                Msg.send(sender, "&cUsage: /" + label + " <give|take|set> <player> <amount>");
                return true;
            }
        }
        Msg.send(sender, "&e" + target.name() + "&7 now has &e" + Msg.money(target.balance()) + "&7.");
        return true;
    }
}
