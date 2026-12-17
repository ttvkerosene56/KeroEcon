package dev.kero.keroecon.data;

import java.util.UUID;

public final class PlayerData {

    private final UUID uuid;
    private String name;
    private double balance;
    private int kills;
    private int deaths;
    private int streak;
    private int bestStreak;
    private long playtimeSeconds;

    public PlayerData(UUID uuid, String name, double balance, int kills, int deaths,
                      int streak, int bestStreak, long playtimeSeconds) {
        this.uuid = uuid;
        this.name = name;
        this.balance = balance;
        this.kills = kills;
        this.deaths = deaths;
        this.streak = streak;
        this.bestStreak = bestStreak;
        this.playtimeSeconds = playtimeSeconds;
    }

    public UUID uuid() {
        return uuid;
    }

    public String name() {
        return name;
    }

    public void name(String name) {
        if (name != null && !name.isBlank()) {
            this.name = name;
        }
    }

    public double balance() {
        return balance;
    }

    public void balance(double balance) {
        this.balance = Math.max(0.0D, balance);
    }

    public int kills() {
        return kills;
    }

    public int deaths() {
        return deaths;
    }

    public int streak() {
        return streak;
    }

    public int bestStreak() {
        return bestStreak;
    }

    public void addKill() {
        kills++;
        streak++;
        if (streak > bestStreak) {
            bestStreak = streak;
        }
    }

    public void addDeath() {
        deaths++;
        streak = 0;
    }

    public long playtimeSeconds() {
        return playtimeSeconds;
    }

    public void addPlaytime(long seconds) {
        if (seconds > 0) {
            playtimeSeconds += seconds;
        }
    }
}
