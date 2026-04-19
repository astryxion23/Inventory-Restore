package com.astryxion.inventoryrestore;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.common.NeoForge;

@Mod(InventoryRestore.MODID)
public class InventoryRestore {
    public static final String MODID = "inventoryrestore";
    public static final Logger LOGGER = LogUtils.getLogger();

    public InventoryRestore(IEventBus modEventBus, ModContainer ignored) {
        NeoForge.EVENT_BUS.register(new DeathRestoreHandler());
    }
}
