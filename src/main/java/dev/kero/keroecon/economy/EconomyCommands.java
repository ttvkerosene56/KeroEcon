package dev.kero.keroecon.economy;

import dev.kero.keroecon.KeroEconPlugin;
import dev.kero.keroecon.data.PlayerData;
import dev.kero.keroecon.util.Msg;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;

public final class EconomyCommands implements CommandExecutor, TabCompleter {

    private final KeroEconPlugin plugin;

    public EconomyCommands(KeroEconPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        switch (cmd.getName().toLowerCase()) {
            case "balance" -> balance(sender, args);
            case "baltop" -> baltop(sender);
            case "pay" -> pay(sender, args);
            default -> {
                return false;
            }
        }
        return true;
    }

    private void balance(CommandSender sender, String[] args) {
        if (args.length >= 1 && sender.hasPermission("keroecon.admin")) {
            PlayerData target = plugin.economy().byName(args[0]);
            if (target == null) {
                Msg.send(sender, "&cUnknown player: " + args[0]);
                return;
            }
            Msg.send(sender, "&e" + target.name() + "&7 has &e" + Msg.money(target.balance()) + "&7.");
            return;
        }
        if (!(sender instanceof Player player)) {
            Msg.send(sender, "&cConsole must use /balance <player>.");
            return;
        }
        double bal = plugin.economy().get(player).balance();
        Msg.send(player, "Your balance: &e" + Msg.money(bal) + "&7.");
    }

    private void baltop(CommandSender sender) {
        List<PlayerData> top = plugin.economy().top(10);
        Msg.send(sender, "&6--- Balance Top ---");
        int i = 1;
        for (PlayerData data : top) {
            Msg.sendRaw(sender, "&7#" + i++ + " &e" + data.name() + " &7- &e" + Msg.money(data.balance()));
        }
    }

    private void pay(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            Msg.send(sender, "&cOnly players can use /pay.");
            return;
        }
        if (args.length < 2) {
            Msg.send(player, "&cUsage: /pay <player> <amount>");
            return;
        }
        PlayerData target = plugin.economy().byName(args[0]);
        if (target == null) {
            Msg.send(player, "&cUnknown player: " + args[0]);
            return;
        }
        if (target.uuid().equals(player.getUniqueId())) {
            Msg.send(player, "&cYou cannot pay yourself.");
            return;
        }
        double amount;
        try {
            amount = Double.parseDouble(args[1]);
        } catch (NumberFormatException e) {
            Msg.send(player, "&cInvalid amount: " + args[1]);
            return;
        }
        double minPay = plugin.getConfig().getDouble("economy.min-pay", 1.0D);
        if (amount < minPay) {
            Msg.send(player, "&cAmount must be at least &e" + Msg.money(minPay) + "&7.");
            return;
        }
        if (!plugin.economy().withdraw(player, amount)) {
            Msg.send(player, "&cYou cannot afford that.");
            return;
        }
        double tax = plugin.getConfig().getDouble("economy.pay-tax-percent", 0.0D);
        double received = amount * (1.0D - tax / 100.0D);
        plugin.economy().deposit(Bukkit_offline(target), received);
        Msg.send(player, "Paid &e" + Msg.money(received) + " &7to &e" + target.name() + "&7.");
        Player online = plugin.getServer().getPlayer(target.uuid());
        if (online != null) {
            Msg.send(online, "You received &e" + Msg.money(received) + " &7from &e" + player.getName() + "&7.");
        }
    }

    private org.bukkit.OfflinePlayer Bukkit_offline(PlayerData target) {
        return plugin.getServer().getOfflinePlayer(target.uuid());
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] args) {
        if (args.length == 1 && ("pay".equalsIgnoreCase(cmd.getName()) || "balance".equalsIgnoreCase(cmd.getName()))) {
            return null;
        }
        return Collections.emptyList();
    }
}
