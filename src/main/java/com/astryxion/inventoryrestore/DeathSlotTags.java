package com.astryxion.inventoryrestore;

import java.util.OptionalInt;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/**
 * Persists the inventory slot index on dropped items so pickups can restore layout.
 */
public final class DeathSlotTags {
    private static final String SLOT_KEY = "InventoryRestoreDeathSlot";

    private DeathSlotTags() {}

    public static void tag(ItemStack stack, int slot) {
        var tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        tag.putInt(SLOT_KEY, slot);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    public static OptionalInt read(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) {
            return OptionalInt.empty();
        }
        var tag = data.copyTag();
        if (!tag.contains(SLOT_KEY)) {
            return OptionalInt.empty();
        }
        var value = tag.getInt(SLOT_KEY);
        return value.isPresent() ? OptionalInt.of(value.get()) : OptionalInt.empty();
    }

    public static void clear(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) {
            return;
        }
        var tag = data.copyTag();
        tag.remove(SLOT_KEY);
        if (tag.isEmpty()) {
            stack.remove(DataComponents.CUSTOM_DATA);
        } else {
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        }
    }
}
