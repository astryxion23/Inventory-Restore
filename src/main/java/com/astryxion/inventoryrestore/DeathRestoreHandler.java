package com.astryxion.inventoryrestore;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.TriState;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gamerules.GameRules;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * Remembers inventory layout on death and steers pickups back into the same slots.
 */
public final class DeathRestoreHandler {

    private static final Map<UUID, List<SlotRemainder>> PENDING_DEATH_LAYOUT = new ConcurrentHashMap<>();

    @SubscribeEvent
    public void onLivingDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (Boolean.TRUE.equals(player.level().getGameRules().get(GameRules.KEEP_INVENTORY))) {
            return;
        }
        Inventory inv = player.getInventory();
        List<SlotRemainder> layout = new ArrayList<>();
        for (int slot = 0; slot < inv.getContainerSize(); slot++) {
            ItemStack stack = inv.getItem(slot);
            if (!stack.isEmpty()) {
                layout.add(new SlotRemainder(slot, stack.copy()));
            }
        }
        if (!layout.isEmpty()) {
            PENDING_DEATH_LAYOUT.put(player.getUUID(), layout);
        }
    }

    @SubscribeEvent
    public void onLivingDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        List<SlotRemainder> layout = PENDING_DEATH_LAYOUT.remove(player.getUUID());
        if (layout == null || layout.isEmpty()) {
            return;
        }
        for (ItemEntity drop : event.getDrops()) {
            ItemStack stack = drop.getItem();
            if (stack.isEmpty()) {
                continue;
            }
            OptionalInt tagged = tryTagDrop(stack, layout);
            if (tagged.isPresent()) {
                DeathSlotTags.tag(stack, tagged.getAsInt());
            }
        }
    }

    private static OptionalInt tryTagDrop(ItemStack drop, List<SlotRemainder> layout) {
        for (SlotRemainder remainder : layout) {
            if (remainder.amount <= 0) {
                continue;
            }
            if (!ItemStack.isSameItemSameComponents(remainder.template, drop)) {
                continue;
            }
            if (drop.getCount() <= remainder.amount) {
                int slot = remainder.slot;
                remainder.amount -= drop.getCount();
                return OptionalInt.of(slot);
            }
        }
        return OptionalInt.empty();
    }

    @SubscribeEvent
    public void onItemPickupPre(ItemEntityPickupEvent.Pre event) {
        if (!(event.getPlayer() instanceof ServerPlayer player)) {
            return;
        }
        ItemEntity entity = event.getItemEntity();
        ItemStack stack = entity.getItem();
        OptionalInt slotOpt = DeathSlotTags.read(stack);
        if (slotOpt.isEmpty()) {
            return;
        }
        int slot = slotOpt.getAsInt();
        Inventory inv = player.getInventory();
        if (slot < 0 || slot >= inv.getContainerSize()) {
            DeathSlotTags.clear(stack);
            return;
        }

        event.setCanPickup(TriState.FALSE);

        ItemStack incoming = stack.copy();
        DeathSlotTags.clear(incoming);
        int picked = incoming.getCount();

        ItemStack leftover = insertIntoSlot(player, slot, incoming);
        entity.setItem(leftover);

        int absorbed = picked - leftover.getCount();
        if (absorbed > 0) {
            player.awardStat(Stats.ITEM_PICKED_UP.get(incoming.getItem()), absorbed);
            player.level().playSound(
                    null,
                    player.getX(),
                    player.getY(),
                    player.getZ(),
                    SoundEvents.ITEM_PICKUP,
                    SoundSource.PLAYERS,
                    0.2F,
                    ((player.getRandom().nextFloat() - player.getRandom().nextFloat()) * 0.7F + 1.0F) * 2.0F);
        }

        if (leftover.isEmpty()) {
            entity.discard();
        } else {
            entity.setPickUpDelay(10);
        }
    }

    @SubscribeEvent
    public void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        PENDING_DEATH_LAYOUT.remove(event.getEntity().getUUID());
    }

    /**
     * Puts as much of {@code incoming} into {@code slot} as fits; returns overflow.
     */
    private static ItemStack insertIntoSlot(ServerPlayer player, int slot, ItemStack incoming) {
        if (incoming.isEmpty()) {
            return ItemStack.EMPTY;
        }
        Inventory inv = player.getInventory();
        ItemStack cur = inv.getItem(slot);
        if (cur.isEmpty()) {
            inv.setItem(slot, incoming);
            inv.setChanged();
            return ItemStack.EMPTY;
        }
        if (ItemStack.isSameItemSameComponents(cur, incoming)) {
            int room = cur.getMaxStackSize() - cur.getCount();
            if (room >= incoming.getCount()) {
                cur.grow(incoming.getCount());
                inv.setItem(slot, cur);
                inv.setChanged();
                return ItemStack.EMPTY;
            }
            if (room > 0) {
                cur.grow(room);
                incoming.shrink(room);
                inv.setItem(slot, cur);
            }
            inv.setChanged();
            if (!incoming.isEmpty()) {
                inv.placeItemBackInInventory(incoming, true);
            }
            return ItemStack.EMPTY;
        }
        inv.setItem(slot, incoming);
        inv.setChanged();
        inv.placeItemBackInInventory(cur, true);
        return ItemStack.EMPTY;
    }

    private static final class SlotRemainder {
        final int slot;
        final ItemStack template;
        int amount;

        SlotRemainder(int slot, ItemStack stack) {
            this.slot = slot;
            this.template = stack;
            this.amount = stack.getCount();
        }
    }
}
