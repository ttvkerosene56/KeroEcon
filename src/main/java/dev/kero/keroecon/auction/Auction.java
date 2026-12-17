package dev.kero.keroecon.auction;

import java.util.UUID;

public final class Auction {

    public enum Status {
        ACTIVE, EXPIRED, SOLD, CLAIMED, CANCELLED
    }

    private final int id;
    private final UUID seller;
    private final String sellerName;
    private final byte[] item;
    private final double price;
    private final long created;
    private final long expires;
    private Status status;

    public Auction(int id, UUID seller, String sellerName, byte[] item, double price,
                   long created, long expires, Status status) {
        this.id = id;
        this.seller = seller;
        this.sellerName = sellerName;
        this.item = item;
        this.price = price;
        this.created = created;
        this.expires = expires;
        this.status = status;
    }

    public int id() {
        return id;
    }

    public UUID seller() {
        return seller;
    }

    public String sellerName() {
        return sellerName;
    }

    public byte[] item() {
        return item;
    }

    public double price() {
        return price;
    }

    public long created() {
        return created;
    }

    public long expires() {
        return expires;
    }

    public Status status() {
        return status;
    }

    public void status(Status status) {
        this.status = status;
    }

    public boolean isExpired(long now) {
        return status == Status.ACTIVE && expires <= now;
    }

    public static String formatRemaining(long millis) {
        if (millis <= 0) {
            return "expired";
        }
        long minutes = millis / 60000L;
        long hours = minutes / 60L;
        minutes %= 60L;
        if (hours > 0) {
            return hours + "h " + minutes + "m";
        }
        return minutes + "m";
    }
}
