package dev.kero.keroecon.util;

import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;

public final class Msg {

    private static String prefix = "";
    private static String symbol = "$";
    private static final DecimalFormat MONEY = new DecimalFormat("#,##0.##");

    private Msg() {
    }

    public static void init(JavaPlugin plugin) {
        prefix = ChatColor.translateAlternateColorCodes('&',
                plugin.getConfig().getString("messages.prefix", ""));
        symbol = plugin.getConfig().getString("economy.currency-symbol", "$");
    }

    public static void reload(JavaPlugin plugin) {
        init(plugin);
    }

    public static String color(String raw) {
        return ChatColor.translateAlternateColorCodes('&', raw);
    }

    public static void send(CommandSender to, String raw) {
        to.sendMessage(prefix + color(raw));
    }

    public static void sendRaw(CommandSender to, String raw) {
        to.sendMessage(color(raw));
    }

    public static String money(double amount) {
        return symbol + MONEY.format(amount);
    }

    public static List<String> lore(List<String> raw) {
        List<String> out = new ArrayList<>();
        for (String line : raw) {
            out.add(color(line));
        }
        return out;
    }
}
