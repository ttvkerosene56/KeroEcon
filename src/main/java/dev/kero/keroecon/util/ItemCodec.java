package dev.kero.keroecon.util;

import org.bukkit.inventory.ItemStack;

public final class ItemCodec {

    private ItemCodec() {
    }

    public static byte[] encode(ItemStack item) {
        return item.serializeAsBytes();
    }

    public static ItemStack decode(byte[] bytes) {
        return ItemStack.deserializeBytes(bytes);
    }
}
