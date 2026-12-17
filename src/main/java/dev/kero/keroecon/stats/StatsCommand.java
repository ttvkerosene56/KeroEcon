package dev.kero.keroecon.stats;

import dev.kero.keroecon.KeroEconPlugin;
import dev.kero.keroecon.data.PlayerData;
import dev.kero.keroecon.util.Msg;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class StatsCommand implements CommandExecutor {

    private final KeroEconPlugin plugin;

    public StatsCommand(KeroEconPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        PlayerData data;
        if (args.length >= 1) {
            data = plugin.economy().byName(args[0]);
            if (data == null) {
                Msg.send(sender, "&cNo stats found for " + args[0] + ".");
                return true;
            }
        } else {
            if (!(sender instanceof Player player)) {
                Msg.send(sender, "&cConsole must use /stats <player>.");
                return true;
            }
            data = plugin.economy().get(player);
        }
        double kd = data.deaths() == 0 ? data.kills() : (double) data.kills() / data.deaths();
        Msg.send(sender, "&6--- Stats: &e" + data.name() + " &6---");
        Msg.sendRaw(sender, "&7Kills: &e" + data.kills() + " &8| &7Deaths: &e" + data.deaths()
                + " &8| &7K/D: &e" + String.format("%.2f", kd));
        Msg.sendRaw(sender, "&7Current streak: &e" + data.streak() + " &8| &7Best streak: &e" + data.bestStreak());
        Msg.sendRaw(sender, "&7Playtime: &e" + formatPlaytime(data.playtimeSeconds()));
        return true;
    }

    private String formatPlaytime(long seconds) {
        long days = seconds / 86400L;
        long hours = (seconds % 86400L) / 3600L;
        long minutes = (seconds % 3600L) / 60L;
        StringBuilder out = new StringBuilder();
        if (days > 0) {
            out.append(days).append("d ");
        }
        if (days > 0 || hours > 0) {
            out.append(hours).append("h ");
        }
        out.append(minutes).append("m");
        return out.toString();
    }
}
