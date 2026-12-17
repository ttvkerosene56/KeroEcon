package dev.kero.keroecon.shop;

import dev.kero.keroecon.KeroEconPlugin;
import dev.kero.keroecon.util.Msg;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.List;

public final class ShopCommand implements CommandExecutor, TabCompleter {

    private final KeroEconPlugin plugin;

    public ShopCommand(KeroEconPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            Msg.send(sender, "&cOnly players can use the shop.");
            return true;
        }
        if (args.length >= 1) {
            ShopManager.Category category = plugin.shop().category(args[0]);
            if (category == null) {
                Msg.send(player, "&cUnknown category. Categories: &f" + categoryNames());
                return true;
            }
            player.openInventory(new ShopGui(plugin.shop(), category, 0).getInventory());
            return true;
        }
        player.openInventory(new ShopMenuGui(plugin.shop()).getInventory());
        return true;
    }

    private String categoryNames() {
        StringBuilder out = new StringBuilder();
        for (ShopManager.Category c : plugin.shop().categories()) {
            if (out.length() > 0) {
                out.append(", ");
            }
            out.append(c.key());
        }
        return out.toString();
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] args) {
        if (args.length == 1) {
            return plugin.shop().categories().stream().map(ShopManager.Category::key).toList();
        }
        return List.of();
    }
}
