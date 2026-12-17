package dev.kero.keroecon.sell;

import dev.kero.keroecon.KeroEconPlugin;
import dev.kero.keroecon.util.Msg;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Map;

public final class SellCommands implements CommandExecutor {

    private final KeroEconPlugin plugin;

    public SellCommands(KeroEconPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            Msg.send(sender, "&cOnly players can use this command.");
            return true;
        }
        switch (cmd.getName().toLowerCase()) {
            case "sell" -> sell(player, true);
            case "sellall" -> sell(player, false);
            case "worth" -> worth(player);
            default -> {
                return false;
            }
        }
        return true;
    }

    private void sell(Player player, boolean handOnly) {
        SellManager.SaleResult result = plugin.sell().sell(player, handOnly);
        if (result == null) {
            Msg.send(player, "&cNothing sellable " + (handOnly ? "in your hand." : "in your inventory."));
            return;
        }
        plugin.economy().deposit(player, result.total());
        StringBuilder summary = new StringBuilder();
        int shown = 0;
        for (Map.Entry<Material, Integer> e : result.counts().entrySet()) {
            if (shown++ == 5) {
                summary.append(" &8(+more)");
                break;
            }
            if (shown > 1) {
                summary.append("&7, ");
            }
            summary.append("&e").append(e.getValue()).append("x ").append(pretty(e.getKey()));
        }
        Msg.send(player, "Sold &f" + summary + " &7for &e" + Msg.money(result.total()) + "&7.");
    }

    private void worth(Player player) {
        double total = plugin.sell().worth(player, false);
        double hand = plugin.sell().worth(player, true);
        Msg.send(player, "Inventory worth: &e" + Msg.money(total) + "&7 (hand: &e" + Msg.money(hand) + "&7). Use &f/sellall &7to sell.");
    }

    private String pretty(Material material) {
        String[] parts = material.name().toLowerCase().split("_");
        StringBuilder out = new StringBuilder();
        for (String part : parts) {
            if (!part.isEmpty()) {
                out.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1)).append(' ');
            }
        }
        return out.toString().trim();
    }
}
