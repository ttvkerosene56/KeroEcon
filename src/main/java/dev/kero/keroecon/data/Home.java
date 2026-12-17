package dev.kero.keroecon.data;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

import java.util.UUID;

public record Home(UUID owner, String name, Location location) {

    public static Home of(UUID owner, String name, Location loc) {
        return new Home(owner, name.toLowerCase(), loc);
    }

    public String worldName() {
        return location.getWorld().getName();
    }

    public static Home fromRow(UUID owner, String name, String world, double x, double y, double z,
                               float yaw, float pitch) {
        World w = Bukkit.getWorld(world);
        if (w == null) {
            return null;
        }
        return new Home(owner, name.toLowerCase(), new Location(w, x, y, z, yaw, pitch));
    }
}
