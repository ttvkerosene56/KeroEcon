package dev.kero.keroecon.auction;

import dev.kero.keroecon.KeroEconPlugin;
import dev.kero.keroecon.data.Database;
import dev.kero.keroecon.economy.EconomyManager;
import dev.kero.keroecon.util.ItemCodec;
import dev.kero.keroecon.util.Msg;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

public final class AuctionManager {

    private final KeroEconPlugin plugin;
    private final Database db;
    private final EconomyManager economy;
    private final List<Auction> auctions = new ArrayList<>();
    private double minPrice;
    private double taxPercent;
    private int maxListings;
    private long listingMillis;

    public AuctionManager(KeroEconPlugin plugin, Database db, EconomyManager economy) {
        this.plugin = plugin;
        this.db = db;
        this.economy = economy;
        reload();
        load();
    }

    public void reload() {
        minPrice = plugin.getConfig().getDouble("auction.min-price", 1.0D);
        taxPercent = plugin.getConfig().getDouble("auction.tax-percent", 0.0D);
        maxListings = plugin.getConfig().getInt("auction.max-listings", 10);
        listingMillis = plugin.getConfig().getLong("auction.listing-hours", 48L) * 3600_000L;
    }

    private void load() {
        // Stored auctions are persisted through the database across restarts; re-list them
        // in memory from the auctions table so expiry and claims survive downtime.
        try (var ps = db.connection().prepareStatement(
                "SELECT id, seller, seller_name, buyer, item, price, created, expires, status FROM auctions");
             var rs = ps.executeQuery()) {
            while (rs.next()) {
                String status = rs.getString(9);
                if ("SOLD".equalsIgnoreCase(status) || "CLAIMED".equalsIgnoreCase(status)
                        || "CANCELLED".equalsIgnoreCase(status)) {
                    continue;
                }
                auctions.add(new Auction(
                        rs.getInt(1),
                        UUID.fromString(rs.getString(2)),
                        rs.getString(3),
                        rs.getBytes(5),
                        rs.getDouble(6),
                        rs.getLong(7),
                        rs.getLong(8),
                        Auction.Status.valueOf(status.toUpperCase())));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to load auctions", e);
        }
    }

    public List<Auction> active() {
        return auctions.stream().filter(a -> a.status() == Auction.Status.ACTIVE).toList();
    }

    public List<Auction> expiredOf(UUID owner) {
        return auctions.stream()
                .filter(a -> a.status() == Auction.Status.EXPIRED && a.seller().equals(owner))
                .toList();
    }

    public int listingsOf(UUID seller) {
        return (int) auctions.stream()
                .filter(a -> a.status() == Auction.Status.ACTIVE && a.seller().equals(seller))
                .count();
    }

    public double taxPercent() {
        return taxPercent;
    }

    public void create(Player seller, double price) {
        if (price < minPrice) {
            Msg.send(seller, "&cMinimum listing price is &e" + Msg.money(minPrice) + "&7.");
            return;
        }
        if (listingsOf(seller.getUniqueId()) >= maxListings) {
            Msg.send(seller, "&cYou already have the maximum of &e" + maxListings + "&7 active listings.");
            return;
        }
        ItemStack hand = seller.getInventory().getItemInMainHand();
        if (hand.getType().isAir()) {
            Msg.send(seller, "&cHold the item you want to list.");
            return;
        }
        byte[] bytes = ItemCodec.encode(hand);
        long now = System.currentTimeMillis();
        int id = db.insertAuction(seller.getUniqueId().toString(), seller.getName(), bytes, price, now, now + listingMillis);
        if (id < 0) {
            Msg.send(seller, "&cCould not create the listing, try again.");
            return;
        }
        auctions.add(new Auction(id, seller.getUniqueId(), seller.getName(), bytes, price, now, now + listingMillis, Auction.Status.ACTIVE));
        seller.getInventory().setItemInMainHand(null);
        Msg.send(seller, "Listed &f" + hand.getAmount() + "x &e" + hand.getType().name() + " &7for &e" + Msg.money(price) + "&7.");
    }

    public boolean buy(Player buyer, Auction auction) {
        if (auction.status() != Auction.Status.ACTIVE) {
            return false;
        }
        if (auction.seller().equals(buyer.getUniqueId())) {
            Msg.send(buyer, "&cYou cannot buy your own listing. Shift-click it to cancel.");
            return false;
        }
        ItemStack item = ItemCodec.decode(auction.item());
        if (buyer.getInventory().firstEmpty() == -1) {
            Msg.send(buyer, "&cYour inventory is full.");
            return false;
        }
        if (!economy.withdraw(buyer, auction.price())) {
            Msg.send(buyer, "&cYou cannot afford &e" + Msg.money(auction.price()) + "&7.");
            return false;
        }
        double proceeds = auction.price() * (1.0D - taxPercent / 100.0D);
        economy.deposit(Bukkit.getOfflinePlayer(auction.seller()), proceeds);
        finish(auction, Auction.Status.SOLD, buyer.getUniqueId());
        var leftover = buyer.getInventory().addItem(item);
        leftover.values().forEach(rest -> buyer.getWorld().dropItemNaturally(buyer.getLocation(), rest));
        Msg.send(buyer, "Bought &e" + item.getType().name() + " &7from &e" + auction.sellerName()
                + " &7for &e" + Msg.money(auction.price()) + "&7.");
        Player seller = Bukkit.getPlayer(auction.seller());
        if (seller != null) {
            Msg.send(seller, "Your listing sold to &e" + buyer.getName() + " &7for &e" + Msg.money(proceeds) + "&7.");
        }
        return true;
    }

    public void cancel(Player player, Auction auction) {
        if (auction.status() != Auction.Status.ACTIVE || !auction.seller().equals(player.getUniqueId())) {
            return;
        }
        ItemStack item = ItemCodec.decode(auction.item());
        finish(auction, Auction.Status.CANCELLED, null);
        var leftover = player.getInventory().addItem(item);
        leftover.values().forEach(rest -> player.getWorld().dropItemNaturally(player.getLocation(), rest));
        Msg.send(player, "Cancelled your listing for &e" + item.getType().name() + "&7.");
    }

    public void claim(Player player, Auction auction) {
        if (auction.status() != Auction.Status.EXPIRED || !auction.seller().equals(player.getUniqueId())) {
            return;
        }
        ItemStack item = ItemCodec.decode(auction.item());
        if (player.getInventory().firstEmpty() == -1) {
            Msg.send(player, "&cYour inventory is full.");
            return;
        }
        finish(auction, Auction.Status.CLAIMED, null);
        var leftover = player.getInventory().addItem(item);
        leftover.values().forEach(rest -> player.getWorld().dropItemNaturally(player.getLocation(), rest));
        Msg.send(player, "Claimed your expired &e" + item.getType().name() + "&7.");
    }

    private void finish(Auction auction, Auction.Status status, UUID buyer) {
        auction.status(status);
        if (status == Auction.Status.SOLD || status == Auction.Status.CLAIMED || status == Auction.Status.CANCELLED) {
            db.deleteAuction(auction.id());
            auctions.remove(auction);
        } else {
            db.updateAuctionStatus(auction.id(), status.name(), buyer);
        }
    }

    public void tickExpiry() {
        long now = System.currentTimeMillis();
        Iterator<Auction> it = auctions.iterator();
        while (it.hasNext()) {
            Auction auction = it.next();
            if (auction.isExpired(now)) {
                auction.status(Auction.Status.EXPIRED);
                db.updateAuctionStatus(auction.id(), Auction.Status.EXPIRED.name(), null);
                Player seller = Bukkit.getPlayer(auction.seller());
                if (seller != null) {
                    Msg.send(seller, "Your listing of &e" + auction.sellerName() + "&7 expired. Use &f/ah expired &7to claim it.");
                }
            }
        }
    }
}
