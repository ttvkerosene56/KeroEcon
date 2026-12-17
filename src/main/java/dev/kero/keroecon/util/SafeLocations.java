package dev.kero.keroecon.util;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.plugin.Plugin;

import java.util.EnumSet;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;

public final class SafeLocations {

    private static final Set<Material> UNSAFE_GROUND = EnumSet.of(
            Material.MAGMA_BLOCK,
            Material.CACTUS,
            Material.CAMPFIRE,
            Material.SOUL_CAMPFIRE,
            Material.POWDER_SNOW);

    private SafeLocations() {
    }

    public static Location safeSpot(World world, int x, int z) {
        Location probe = new Location(world, x, 0, z);
        if (!world.getWorldBorder().isInside(probe)) {
            return null;
        }
        Block ground = world.getHighestBlockAt(x, z);
        int y = ground.getY();
        if (y <= world.getMinHeight() || y >= world.getMaxHeight() - 2) {
            return null;
        }
        if (!ground.getType().isSolid() || UNSAFE_GROUND.contains(ground.getType())) {
            return null;
        }
        Block feet = ground.getRelative(BlockFace.UP);
        Block head = feet.getRelative(BlockFace.UP);
        if (!feet.isPassable() || feet.isLiquid() || !head.isPassable() || head.isLiquid()) {
            return null;
        }
        return new Location(world, x + 0.5D, y + 1.0D, z + 0.5D);
    }

    public static void find(Plugin plugin, World world, Location center, int radius, int maxAttempts,
                            Consumer<Location> onFound, Runnable onFail) {
        find(plugin, world, center, radius, maxAttempts, onFound, onFail, maxAttempts);
    }

    private static void find(Plugin plugin, World world, Location center, int radius, int attemptsLeft,
                             Consumer<Location> onFound, Runnable onFail, int totalAttempts) {
        if (attemptsLeft <= 0) {
            onFail.run();
            return;
        }
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        double distance = radius * Math.sqrt(rng.nextDouble());
        double angle = rng.nextDouble() * Math.PI * 2.0D;
        int x = center.getBlockX() + (int) Math.round(Math.cos(angle) * distance);
        int z = center.getBlockZ() + (int) Math.round(Math.sin(angle) * distance);
        world.getChunkAtAsync(x >> 4, z >> 4).thenAccept(chunk ->
                Bukkit.getScheduler().runTask(plugin, () -> {
                    Location spot = safeSpot(world, x, z);
                    if (spot != null) {
                        onFound.accept(spot);
                    } else {
                        find(plugin, world, center, radius, attemptsLeft - 1, onFound, onFail, totalAttempts);
                    }
                }));
    }
}
