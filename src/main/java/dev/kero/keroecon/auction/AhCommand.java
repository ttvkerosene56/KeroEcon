package dev.kero.keroecon.auction;

import dev.kero.keroecon.KeroEconPlugin;
import dev.kero.keroecon.util.Msg;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class AhCommand implements CommandExecutor {

    private final KeroEconPlugin plugin;

    public AhCommand(KeroEconPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            Msg.send(sender, "&cOnly players can use the auction house.");
            return true;
        }
        if (args.length >= 1 && args[0].equalsIgnoreCase("sell")) {
            if (args.length < 2) {
                Msg.send(player, "&cUsage: /" + label + " sell <price>");
                return true;
            }
            double price;
            try {
                price = Double.parseDouble(args[1]);
            } catch (NumberFormatException e) {
                Msg.send(player, "&cInvalid price: " + args[1]);
                return true;
            }
            plugin.auction().create(player, price);
            return true;
        }
        if (args.length >= 1 && args[0].equalsIgnoreCase("expired")) {
            var listings = plugin.auction().expiredOf(player.getUniqueId());
            if (listings.isEmpty()) {
                Msg.send(player, "&7You have no expired listings to claim.");
                return true;
            }
            String title = Msg.color("&8Your Expired Listings");
            player.openInventory(new AuctionGui(listings, true, title, 0).getInventory());
            return true;
        }
        String title = Msg.color(plugin.getConfig().getString("auction.browse-title", "&8Auction House"));
        player.openInventory(new AuctionGui(plugin.auction().active(), false, title, 0).getInventory());
        return true;
    }
}
