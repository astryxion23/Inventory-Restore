package com.astryxion.inventoryrestore;

import java.util.OptionalInt;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

/**
 * Persists the inventory slot index on dropped items so pickups can restore layout.
 */
public final class DeathSlotTags {
    private static final String SLOT_KEY = "InventoryRestoreDeathSlot";

    private DeathSlotTags() {}

    public static void tag(ItemStack stack, int slot) {
        CompoundTag tag = stack.getOrCreateTag();
        tag.putInt(SLOT_KEY, slot);
    }

    public static OptionalInt read(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(SLOT_KEY, Tag.TAG_INT)) {
            return OptionalInt.empty();
        }
        return OptionalInt.of(tag.getInt(SLOT_KEY));
    }

    public static void clear(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null) {
            return;
        }
        tag.remove(SLOT_KEY);
        if (tag.isEmpty()) {
            stack.setTag(null);
        }
    }
}
