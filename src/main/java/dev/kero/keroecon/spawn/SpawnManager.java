package dev.kero.keroecon.spawn;

import dev.kero.keroecon.KeroEconPlugin;
import dev.kero.keroecon.util.Msg;
import dev.kero.keroecon.util.SafeLocations;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

public final class SpawnManager {

    private final KeroEconPlugin plugin;

    public SpawnManager(KeroEconPlugin plugin) {
        this.plugin = plugin;
    }

    public boolean isSet() {
        return plugin.getConfig().contains("spawn.world");
    }

    public Location spawnLocation() {
        String worldName = plugin.getConfig().getString("spawn.world");
        if (worldName == null) {
            return null;
        }
        World world = Bukkit.getWorld(worldName);
        if (world == null) {
            return null;
        }
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("spawn");
        if (section == null) {
            return null;
        }
        return new Location(world,
                section.getDouble("x"),
                section.getDouble("y"),
                section.getDouble("z"),
                (float) section.getDouble("yaw"),
                (float) section.getDouble("pitch"));
    }

    public void setSpawn(Location location) {
        plugin.getConfig().set("spawn.world", location.getWorld().getName());
        plugin.getConfig().set("spawn.x", location.getX());
        plugin.getConfig().set("spawn.y", location.getY());
        plugin.getConfig().set("spawn.z", location.getZ());
        plugin.getConfig().set("spawn.yaw", location.getYaw());
        plugin.getConfig().set("spawn.pitch", location.getPitch());
        plugin.saveConfig();
    }

    public void send(Player player) {
        Location spawn = spawnLocation();
        if (spawn != null) {
            player.teleport(spawn);
            Msg.send(player, "&aTeleported to spawn.");
            return;
        }
        rtp(player);
    }

    public void rtp(Player player) {
        World world = overworld();
        if (world == null) {
            Msg.send(player, "&cNo overworld found.");
            return;
        }
        Msg.send(player, "&7No spawn set. Searching for a safe random location...");
        SafeLocations.find(plugin, world, world.getSpawnLocation(),
                plugin.getConfig().getInt("rtp.radius", 10000),
                plugin.getConfig().getInt("rtp.max-attempts", 200),
                spot -> {
                    if (player.isOnline()) {
                        player.teleport(spot);
                        Msg.send(player, "&aTeleported to a safe random location.");
                    }
                },
                () -> Msg.send(player, "&cCould not find a safe location. Try again."));
    }

    private World overworld() {
        for (World world : Bukkit.getWorlds()) {
            if (world.getEnvironment() == World.Environment.NORMAL) {
                return world;
            }
        }
        return null;
    }
}
